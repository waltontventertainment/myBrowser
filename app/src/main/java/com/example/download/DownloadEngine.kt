package com.example.download

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.webkit.URLUtil
import androidx.documentfile.provider.DocumentFile
import com.example.data.db.DownloadDao
import com.example.data.db.DownloadStatus
import com.example.data.db.DownloadTaskEntity
import com.example.data.db.StorageDestinationType
import com.example.data.prefs.UserPreferences
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.storage.ResolvedDestination
import com.example.data.storage.UsbStorageManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class DownloadEngine(
    private val context: Context,
    private val downloadDao: DownloadDao,
    private val usbStorageManager: UsbStorageManager,
    private val preferencesRepository: UserPreferencesRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<Long, Job>()
    private val schedulerMutex = Mutex()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    val allDownloads: Flow<List<DownloadTaskEntity>> = downloadDao.observeAll()

    suspend fun enqueueDownload(
        url: String,
        suggestedFileName: String? = null,
        mimeType: String? = null,
        contentLength: Long = -1L,
        userAgent: String? = null,
        useInternalFallbackOverride: Boolean? = null
    ): Long {
        val prefs = preferencesRepository.preferencesFlow.first()
        val effectivePrefs = if (useInternalFallbackOverride != null) {
            prefs.copy(fallbackToInternalIfUsbMissing = useInternalFallbackOverride)
        } else {
            prefs
        }

        val resolved = usbStorageManager.resolveDestination(effectivePrefs)
        val cleanName = sanitizeFileName(
            suggestedFileName?.takeIf { it.isNotBlank() }
                ?: URLUtil.guessFileName(url, null, mimeType)
        )
        val resolvedMime = mimeType?.takeIf { it.isNotBlank() && it != "*/*" }
            ?: UsbStorageManager.guessMimeType(cleanName)

        val (destType, destTreeUri, destLabel) = when (resolved) {
            is ResolvedDestination.SafTree -> Triple(
                StorageDestinationType.USB_SAF.name,
                resolved.treeUri.toString(),
                resolved.label
            )
            is ResolvedDestination.FileDir -> Triple(
                resolved.type.name,
                resolved.dir.absolutePath,
                resolved.label
            )
            is ResolvedDestination.Unavailable -> Triple(
                prefs.activeStorageType.name,
                prefs.activeStorageUri,
                prefs.activeStorageLabel
            )
        }

        val task = DownloadTaskEntity(
            url = url.trim(),
            fileName = cleanName,
            mimeType = resolvedMime,
            destinationType = destType,
            destinationTreeUri = destTreeUri,
            destinationLabel = destLabel,
            totalBytes = contentLength,
            status = DownloadStatus.QUEUED.name
        )
        val taskId = downloadDao.insert(task)
        scheduleNext(userAgent)
        return taskId
    }

    fun pauseDownload(taskId: Long) {
        scope.launch {
            activeJobs.remove(taskId)?.cancel()
            downloadDao.updateStatus(taskId, DownloadStatus.PAUSED.name, null)
            scheduleNext()
        }
    }

    fun resumeDownload(taskId: Long) {
        scope.launch {
            val task = downloadDao.getById(taskId) ?: return@launch
            if (task.status == DownloadStatus.COMPLETED.name) return@launch
            downloadDao.updateStatus(taskId, DownloadStatus.QUEUED.name, null)
            scheduleNext()
        }
    }

    fun cancelDownload(taskId: Long) {
        scope.launch {
            activeJobs.remove(taskId)?.cancel()
            downloadDao.updateStatus(taskId, DownloadStatus.CANCELLED.name, null)
            scheduleNext()
        }
    }

    fun retryDownload(taskId: Long) {
        scope.launch {
            val task = downloadDao.getById(taskId) ?: return@launch
            downloadDao.update(
                task.copy(
                    status = DownloadStatus.QUEUED.name,
                    errorMessage = null,
                    speedBytesPerSec = 0L
                )
            )
            scheduleNext()
        }
    }

    fun deleteTask(task: DownloadTaskEntity, deleteSavedFile: Boolean = false) {
        scope.launch {
            activeJobs.remove(task.id)?.cancel()
            if (deleteSavedFile && task.savedFileUri.isNotBlank()) {
                runCatching {
                    if (task.savedFileUri.startsWith("content://")) {
                        DocumentsContract.deleteDocument(
                            context.contentResolver,
                            Uri.parse(task.savedFileUri)
                        )
                    } else {
                        File(task.savedFileUri).delete()
                    }
                }
            }
            downloadDao.deleteById(task.id)
            scheduleNext()
        }
    }

    private fun scheduleNext(userAgent: String? = null) {
        scope.launch {
            schedulerMutex.withLock {
                val prefs = preferencesRepository.preferencesFlow.first()
                val maxConcurrent = prefs.maxConcurrentDownloads.coerceIn(1, 3)
                val queue = downloadDao.getActiveOrQueued()
                val currentlyRunningCount = activeJobs.count { it.value.isActive }
                val availableSlots = (maxConcurrent - currentlyRunningCount).coerceAtLeast(0)

                val toStart = queue
                    .filter { it.status == DownloadStatus.QUEUED.name && !activeJobs.containsKey(it.id) }
                    .take(availableSlots)

                if (toStart.isNotEmpty() || currentlyRunningCount > 0) {
                    startForegroundServiceIfNeeded()
                }

                toStart.forEach { task ->
                    val job = scope.launch {
                        executeDownload(task.id, prefs, userAgent)
                    }
                    activeJobs[task.id] = job
                }
            }
        }
    }

    private suspend fun executeDownload(
        taskId: Long,
        prefs: UserPreferences,
        userAgent: String?
    ) {
        try {
            val task = downloadDao.getById(taskId) ?: return
            val destination = resolveTaskDestination(task, prefs)
            if (destination is ResolvedDestination.Unavailable) {
                downloadDao.updateStatus(taskId, DownloadStatus.PAUSED.name, destination.reason)
                return
            }

            var existingBytes = 0L
            var targetFileUriString = task.savedFileUri
            var resolvedFileName = task.fileName

            if (targetFileUriString.isNotBlank()) {
                existingBytes = getExistingFileSize(targetFileUriString)
                if (existingBytes < 0L) {
                    targetFileUriString = ""
                    existingBytes = 0L
                }
            }

            val requestBuilder = Request.Builder()
                .url(task.url)
                .header(
                    "User-Agent",
                    userAgent ?: prefs.userAgentMode.userAgentString
                )

            if (existingBytes > 0L) {
                requestBuilder.header("Range", "bytes=$existingBytes-")
            }

            val response = okHttpClient.newCall(requestBuilder.build()).execute()
            response.use { res ->
                if (!res.isSuccessful && res.code != 206) {
                    downloadDao.updateStatus(
                        taskId,
                        DownloadStatus.FAILED.name,
                        "HTTP ${res.code}: ${res.message}"
                    )
                    return
                }

                val isResuming = res.code == 206 && existingBytes > 0L && targetFileUriString.isNotBlank()
                if (!isResuming) {
                    existingBytes = 0L
                    val contentDisposition = res.header("Content-Disposition")
                    val serverMime = res.header("Content-Type")?.substringBefore(';')?.trim()
                    val headerFileName = if (!contentDisposition.isNullOrBlank()) {
                        sanitizeFileName(URLUtil.guessFileName(task.url, contentDisposition, serverMime ?: task.mimeType))
                    } else {
                        task.fileName
                    }

                    val created = createOutputTarget(
                        destination = destination,
                        desiredName = headerFileName,
                        mimeType = serverMime ?: task.mimeType,
                        autoSort = prefs.autoSortUsbSubfolders
                    )
                    if (created == null) {
                        downloadDao.updateStatus(
                            taskId,
                            DownloadStatus.FAILED.name,
                            "Cannot create file in selected USB / storage folder."
                        )
                        return
                    }
                    targetFileUriString = created.first
                    resolvedFileName = created.second
                    downloadDao.updateTargetFile(taskId, targetFileUriString, resolvedFileName)
                }

                val body = res.body ?: run {
                    downloadDao.updateStatus(taskId, DownloadStatus.FAILED.name, "Empty response body")
                    return
                }

                val bodyLength = body.contentLength()
                val totalSize = when {
                    isResuming && bodyLength > 0 -> existingBytes + bodyLength
                    bodyLength > 0 -> bodyLength
                    task.totalBytes > 0 -> task.totalBytes
                    else -> -1L
                }

                downloadDao.updateProgress(
                    id = taskId,
                    bytesDownloaded = existingBytes,
                    totalBytes = totalSize,
                    speed = 0L,
                    status = DownloadStatus.DOWNLOADING.name
                )

                val outStream = openOutputStream(targetFileUriString, append = isResuming)
                if (outStream == null) {
                    downloadDao.updateStatus(
                        taskId,
                        DownloadStatus.FAILED.name,
                        "Unable to open write stream on destination drive."
                    )
                    return
                }

                outStream.use { output ->
                    body.byteStream().use { input ->
                        val buffer = ByteArray(64 * 1024)
                        var bytesRead: Int
                        var downloaded = existingBytes
                        var lastUiUpdateMs = System.currentTimeMillis()
                        var bytesSinceLastUpdate = 0L

                        while (input.read(buffer).also { bytesRead = it } != -1) {
                            if (!kotlinx.coroutines.currentCoroutineContext()[Job]!!.isActive) {
                                throw CancellationException("Download job cancelled")
                            }
                            output.write(buffer, 0, bytesRead)
                            downloaded += bytesRead
                            bytesSinceLastUpdate += bytesRead

                            val now = System.currentTimeMillis()
                            val elapsedMs = now - lastUiUpdateMs
                            if (elapsedMs >= 450L) {
                                val speed = (bytesSinceLastUpdate * 1000L) / elapsedMs.coerceAtLeast(1L)
                                downloadDao.updateProgress(
                                    id = taskId,
                                    bytesDownloaded = downloaded,
                                    totalBytes = totalSize,
                                    speed = speed,
                                    status = DownloadStatus.DOWNLOADING.name
                                )
                                lastUiUpdateMs = now
                                bytesSinceLastUpdate = 0L
                            }
                        }
                        output.flush()
                        downloadDao.markCompleted(
                            id = taskId,
                            finalBytes = downloaded,
                            completedAt = System.currentTimeMillis()
                        )
                    }
                }
            }
        } catch (_: CancellationException) {
            // Pause or Cancel already updated DB status
        } catch (e: Exception) {
            downloadDao.updateStatus(
                taskId,
                DownloadStatus.FAILED.name,
                e.localizedMessage ?: "Network or storage error"
            )
        } finally {
            activeJobs.remove(taskId)
            scheduleNext()
        }
    }

    private fun resolveTaskDestination(
        task: DownloadTaskEntity,
        prefs: UserPreferences
    ): ResolvedDestination {
        val type = runCatching { StorageDestinationType.valueOf(task.destinationType) }
            .getOrDefault(prefs.activeStorageType)
        val uriStr = task.destinationTreeUri.ifBlank { prefs.activeStorageUri }
        val customPrefs = prefs.copy(
            activeStorageType = type,
            activeStorageUri = uriStr,
            activeStorageLabel = task.destinationLabel.ifBlank { prefs.activeStorageLabel }
        )
        return usbStorageManager.resolveDestination(customPrefs)
    }

    private fun createOutputTarget(
        destination: ResolvedDestination,
        desiredName: String,
        mimeType: String,
        autoSort: Boolean
    ): Pair<String, String>? {
        return when (destination) {
            is ResolvedDestination.SafTree -> {
                val targetDir = usbStorageManager.resolveTargetSafDir(
                    destination.treeDoc,
                    mimeType,
                    desiredName,
                    autoSort
                )
                val uniqueName = makeUniqueSafName(targetDir, desiredName)
                val doc = targetDir.createFile(mimeType, uniqueName) ?: return null
                doc.uri.toString() to (doc.name ?: uniqueName)
            }
            is ResolvedDestination.FileDir -> {
                val targetDir = usbStorageManager.resolveTargetFileDir(
                    destination.dir,
                    mimeType,
                    desiredName,
                    autoSort
                )
                if (!targetDir.exists()) targetDir.mkdirs()
                val uniqueFile = makeUniqueLocalFile(targetDir, desiredName)
                uniqueFile.absolutePath to uniqueFile.name
            }
            is ResolvedDestination.Unavailable -> null
        }
    }

    private fun openOutputStream(targetUri: String, append: Boolean): OutputStream? {
        return runCatching {
            if (targetUri.startsWith("content://")) {
                val mode = if (append) "wa" else "w"
                context.contentResolver.openOutputStream(Uri.parse(targetUri), mode)
            } else {
                FileOutputStream(File(targetUri), append)
            }
        }.getOrNull()
    }

    private fun getExistingFileSize(targetUri: String): Long {
        return runCatching {
            if (targetUri.startsWith("content://")) {
                val doc = DocumentFile.fromSingleUri(context, Uri.parse(targetUri))
                if (doc != null && doc.exists()) doc.length() else -1L
            } else {
                val f = File(targetUri)
                if (f.exists()) f.length() else -1L
            }
        }.getOrDefault(-1L)
    }

    private fun makeUniqueSafName(dir: DocumentFile, name: String): String {
        val existing = dir.listFiles().mapNotNull { it.name }.toHashSet()
        if (!existing.contains(name)) return name
        val dotIdx = name.lastIndexOf('.')
        val base = if (dotIdx > 0) name.substring(0, dotIdx) else name
        val ext = if (dotIdx > 0) name.substring(dotIdx) else ""
        var counter = 1
        while (existing.contains("$base ($counter)$ext")) {
            counter++
        }
        return "$base ($counter)$ext"
    }

    private fun makeUniqueLocalFile(dir: File, name: String): File {
        var candidate = File(dir, name)
        if (!candidate.exists()) return candidate
        val dotIdx = name.lastIndexOf('.')
        val base = if (dotIdx > 0) name.substring(0, dotIdx) else name
        val ext = if (dotIdx > 0) name.substring(dotIdx) else ""
        var counter = 1
        while (candidate.exists()) {
            candidate = File(dir, "$base ($counter)$ext")
            counter++
        }
        return candidate
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim()
        return cleaned.ifBlank { "download_${System.currentTimeMillis()}.bin" }
    }

    private fun startForegroundServiceIfNeeded() {
        val intent = Intent(context, DownloadForegroundService::class.java)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
