package com.example.data.storage

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import android.os.storage.StorageVolume
import android.provider.DocumentsContract
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import com.example.data.db.StorageDestinationType
import com.example.data.prefs.UserPreferences
import com.example.data.prefs.UserPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class UsbStorageVolume(
    val id: String,
    val label: String,
    val uuid: String?,
    val isRemovable: Boolean,
    val isMounted: Boolean,
    val totalBytes: Long,
    val freeBytes: Long,
    val appExternalDirPath: String?,
    val volume: StorageVolume? = null
)

data class DriveFileItem(
    val id: String,
    val name: String,
    val uriString: String,
    val isSafUri: Boolean,
    val sizeBytes: Long,
    val mimeType: String,
    val lastModified: Long,
    val isDirectory: Boolean
)

sealed interface ResolvedDestination {
    data class SafTree(
        val treeUri: Uri,
        val treeDoc: DocumentFile,
        val label: String
    ) : ResolvedDestination

    data class FileDir(
        val dir: File,
        val type: StorageDestinationType,
        val label: String
    ) : ResolvedDestination

    data class Unavailable(
        val reason: String
    ) : ResolvedDestination
}

class UsbStorageManager(
    private val context: Context,
    private val preferencesRepository: UserPreferencesRepository
) {
    private val storageManager: StorageManager? =
        context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager

    fun observeStorageChanges(): Flow<Unit> = callbackFlow {
        trySend(Unit)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                trySend(Unit)
            }
        }
        val mediaFilter = IntentFilter().apply {
            addAction(Intent.ACTION_MEDIA_MOUNTED)
            addAction(Intent.ACTION_MEDIA_UNMOUNTED)
            addAction(Intent.ACTION_MEDIA_EJECT)
            addAction(Intent.ACTION_MEDIA_REMOVED)
            addDataScheme("file")
        }
        val usbFilter = IntentFilter().apply {
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, mediaFilter, Context.RECEIVER_NOT_EXPORTED)
            context.registerReceiver(receiver, usbFilter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            context.registerReceiver(receiver, mediaFilter)
            @Suppress("DEPRECATION")
            context.registerReceiver(receiver, usbFilter)
        }
        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    suspend fun scanStorageVolumes(): List<UsbStorageVolume> = withContext(Dispatchers.IO) {
        val externalDownloadDirs = context.getExternalFilesDirs(Environment.DIRECTORY_DOWNLOADS)
            .filterNotNull()

        val volumes = storageManager?.storageVolumes.orEmpty()
        if (volumes.isEmpty()) {
            val internalDir = getInternalDownloadDir()
            val stats = readStatFs(internalDir)
            return@withContext listOf(
                UsbStorageVolume(
                    id = "internal_primary",
                    label = "TV Internal Storage",
                    uuid = null,
                    isRemovable = false,
                    isMounted = true,
                    totalBytes = stats.first,
                    freeBytes = stats.second,
                    appExternalDirPath = internalDir.absolutePath,
                    volume = null
                )
            )
        }

        volumes.mapIndexed { index, volume ->
            val mounted = volume.state == Environment.MEDIA_MOUNTED
            val label = runCatching { volume.getDescription(context) }.getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: if (volume.isRemovable) "USB Pendrive" else "TV Internal Storage"
            val uuid = volume.uuid
            val volumeDir: File? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                volume.directory
            } else {
                null
            }
            val matchedAppDir = findMatchingAppDir(
                volume = volume,
                volumeDir = volumeDir,
                externalDownloadDirs = externalDownloadDirs,
                fallbackIndex = index
            )
            val statTarget = volumeDir ?: matchedAppDir ?: if (!volume.isRemovable) getInternalDownloadDir() else null
            val stats = if (mounted && statTarget != null && statTarget.exists()) {
                readStatFs(statTarget)
            } else {
                0L to 0L
            }

            UsbStorageVolume(
                id = uuid ?: if (volume.isPrimary) "primary" else "vol_$index",
                label = label,
                uuid = uuid,
                isRemovable = volume.isRemovable,
                isMounted = mounted,
                totalBytes = stats.first,
                freeBytes = stats.second,
                appExternalDirPath = matchedAppDir?.absolutePath,
                volume = volume
            )
        }.sortedByDescending { it.isRemovable }
    }

    private fun findMatchingAppDir(
        volume: StorageVolume,
        volumeDir: File?,
        externalDownloadDirs: List<File>,
        fallbackIndex: Int
    ): File? {
        if (volumeDir != null) {
            val prefix = volumeDir.absolutePath
            val byPrefix = externalDownloadDirs.firstOrNull { it.absolutePath.startsWith(prefix) }
            if (byPrefix != null) return byPrefix
        }
        val uuid = volume.uuid
        if (!uuid.isNullOrBlank()) {
            val byUuid = externalDownloadDirs.firstOrNull { it.absolutePath.contains(uuid, ignoreCase = true) }
            if (byUuid != null) return byUuid
        }
        if (!volume.isRemovable) {
            return externalDownloadDirs.firstOrNull() ?: getInternalDownloadDir()
        }
        return externalDownloadDirs.getOrNull(fallbackIndex)
    }

    fun getInternalDownloadDir(): File {
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(context.filesDir, "downloads")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun readStatFs(dir: File): Pair<Long, Long> {
        return runCatching {
            val stat = StatFs(dir.absolutePath)
            stat.totalBytes to stat.availableBytes
        }.getOrDefault(0L to 0L)
    }

    fun buildOpenDocumentTreeIntent(targetVolume: UsbStorageVolume?): Intent {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && targetVolume?.volume != null) {
            targetVolume.volume.createOpenDocumentTreeIntent()
        } else {
            Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
        }
        intent.addFlags(
            Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
                Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
        )
        return intent
    }

    suspend fun persistSafTreeUri(uri: Uri): String {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, flags)
        }
        val docFile = DocumentFile.fromTreeUri(context, uri)
        val folderName = docFile?.name?.takeIf { it.isNotBlank() } ?: extractFolderLabel(uri)
        val isUsbVolume = isLikelyUsbTreeUri(uri)
        val label = if (isUsbVolume) "USB • /$folderName" else "Folder • /$folderName"
        preferencesRepository.setActiveStorage(
            type = StorageDestinationType.USB_SAF,
            uriOrPath = uri.toString(),
            label = label
        )
        return label
    }

    suspend fun selectAppUsbDirectory(volume: UsbStorageVolume): Boolean {
        val path = volume.appExternalDirPath ?: return false
        val dir = File(path)
        if (!dir.exists() && !dir.mkdirs()) return false
        val label = "${volume.label} (App/Downloads)"
        preferencesRepository.setActiveStorage(
            type = if (volume.isRemovable) StorageDestinationType.USB_APP_DIR else StorageDestinationType.INTERNAL,
            uriOrPath = dir.absolutePath,
            label = label
        )
        return true
    }

    suspend fun selectInternalStorage() {
        val dir = getInternalDownloadDir()
        preferencesRepository.setActiveStorage(
            type = StorageDestinationType.INTERNAL,
            uriOrPath = dir.absolutePath,
            label = "TV Internal Downloads"
        )
    }

    fun resolveDestination(prefs: UserPreferences): ResolvedDestination {
        when (prefs.activeStorageType) {
            StorageDestinationType.USB_SAF -> {
                if (prefs.activeStorageUri.isNotBlank()) {
                    val treeUri = Uri.parse(prefs.activeStorageUri)
                    val doc = DocumentFile.fromTreeUri(context, treeUri)
                    if (doc != null && doc.exists() && doc.canWrite()) {
                        return ResolvedDestination.SafTree(treeUri, doc, prefs.activeStorageLabel)
                    }
                }
            }
            StorageDestinationType.USB_APP_DIR -> {
                if (prefs.activeStorageUri.isNotBlank()) {
                    val dir = File(prefs.activeStorageUri)
                    if ((dir.exists() || dir.mkdirs()) && dir.canWrite()) {
                        return ResolvedDestination.FileDir(dir, StorageDestinationType.USB_APP_DIR, prefs.activeStorageLabel)
                    }
                }
            }
            StorageDestinationType.INTERNAL -> {
                val dir = if (prefs.activeStorageUri.isNotBlank()) {
                    File(prefs.activeStorageUri)
                } else {
                    getInternalDownloadDir()
                }
                if (dir.exists() || dir.mkdirs()) {
                    return ResolvedDestination.FileDir(dir, StorageDestinationType.INTERNAL, prefs.activeStorageLabel)
                }
            }
        }

        if (prefs.fallbackToInternalIfUsbMissing) {
            val fallbackDir = getInternalDownloadDir()
            return ResolvedDestination.FileDir(
                dir = fallbackDir,
                type = StorageDestinationType.INTERNAL,
                label = "TV Internal Downloads (Fallback)"
            )
        }

        return ResolvedDestination.Unavailable("Selected USB pendrive is not connected or writable.")
    }

    fun isConfiguredUsbConnected(prefs: UserPreferences): Boolean {
        return when (prefs.activeStorageType) {
            StorageDestinationType.USB_SAF -> {
                if (prefs.activeStorageUri.isBlank()) false
                else {
                    val doc = DocumentFile.fromTreeUri(context, Uri.parse(prefs.activeStorageUri))
                    doc != null && doc.exists() && doc.canWrite()
                }
            }
            StorageDestinationType.USB_APP_DIR -> {
                if (prefs.activeStorageUri.isBlank()) false
                else {
                    val dir = File(prefs.activeStorageUri)
                    dir.exists() && dir.canWrite()
                }
            }
            StorageDestinationType.INTERNAL -> false
        }
    }

    suspend fun listFilesInActiveDestination(prefs: UserPreferences): List<DriveFileItem> =
        withContext(Dispatchers.IO) {
            when (val dest = resolveDestination(prefs)) {
                is ResolvedDestination.SafTree -> {
                    dest.treeDoc.listFiles()
                        .filter { it.isFile && !it.name.isNullOrBlank() }
                        .map { doc ->
                            val name = doc.name ?: "file"
                            DriveFileItem(
                                id = doc.uri.toString(),
                                name = name,
                                uriString = doc.uri.toString(),
                                isSafUri = true,
                                sizeBytes = doc.length(),
                                mimeType = doc.type ?: guessMimeType(name),
                                lastModified = doc.lastModified(),
                                isDirectory = doc.isDirectory
                            )
                        }
                        .sortedByDescending { it.lastModified }
                }
                is ResolvedDestination.FileDir -> {
                    dest.dir.listFiles()
                        ?.filter { it.isFile }
                        ?.map { file ->
                            DriveFileItem(
                                id = file.absolutePath,
                                name = file.name,
                                uriString = file.absolutePath,
                                isSafUri = false,
                                sizeBytes = file.length(),
                                mimeType = guessMimeType(file.name),
                                lastModified = file.lastModified(),
                                isDirectory = false
                            )
                        }
                        ?.sortedByDescending { it.lastModified }
                        .orEmpty()
                }
                is ResolvedDestination.Unavailable -> emptyList()
            }
        }

    suspend fun deleteDriveFile(item: DriveFileItem): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            if (item.isSafUri) {
                DocumentsContract.deleteDocument(context.contentResolver, Uri.parse(item.uriString))
            } else {
                File(item.uriString).delete()
            }
        }.getOrDefault(false)
    }

    fun createOpenFileIntent(uriString: String, mimeType: String): Intent? {
        if (uriString.isBlank()) return null
        val contentUri: Uri = if (uriString.startsWith("content://")) {
            Uri.parse(uriString)
        } else {
            val file = File(uriString.removePrefix("file://"))
            if (!file.exists()) return null
            runCatching {
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
            }.getOrNull() ?: return null
        }

        val resolvedMime = mimeType.takeIf { it.isNotBlank() && it != "*/*" }
            ?: guessMimeType(uriString)

        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, resolvedMime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun extractFolderLabel(uri: Uri): String {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull() ?: return "USB"
        val afterColon = docId.substringAfter(':', docId).trim('/')
        return afterColon.ifBlank { docId.substringBefore(':').ifBlank { "USB Root" } }
    }

    private fun isLikelyUsbTreeUri(uri: Uri): Boolean {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull() ?: return false
        val root = docId.substringBefore(':', "")
        return root.isNotBlank() && !root.equals("primary", ignoreCase = true)
    }

    companion object {
        fun guessMimeType(fileName: String): String {
            val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
            return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                ?: "application/octet-stream"
        }

        fun formatBytes(bytes: Long): String {
            if (bytes <= 0L) return "0 B"
            val units = arrayOf("B", "KB", "MB", "GB", "TB")
            var value = bytes.toDouble()
            var idx = 0
            while (value >= 1024.0 && idx < units.lastIndex) {
                value /= 1024.0
                idx++
            }
            return if (idx <= 1) {
                String.format(Locale.US, "%.0f %s", value, units[idx])
            } else {
                String.format(Locale.US, "%.2f %s", value, units[idx])
            }
        }
    }
}
