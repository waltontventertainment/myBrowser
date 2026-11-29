package com.example.viewmodel

import android.net.Uri
import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.browser.BrowserTab
import com.example.browser.PendingDownloadInfo
import com.example.browser.WebViewController
import com.example.data.db.BookmarkDao
import com.example.data.db.BookmarkEntity
import com.example.data.db.DownloadStatus
import com.example.data.db.DownloadTaskEntity
import com.example.data.db.HistoryDao
import com.example.data.db.HistoryEntity
import com.example.data.db.StorageDestinationType
import com.example.data.prefs.SearchEngine
import com.example.data.prefs.UserAgentMode
import com.example.data.prefs.UserPreferences
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.storage.DriveFileItem
import com.example.data.storage.UsbStorageManager
import com.example.data.storage.UsbStorageVolume
import com.example.download.DownloadEngine
import com.example.ui.strings.AppLanguage
import com.example.ui.strings.stringsFor
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val usbStorageManager: UsbStorageManager,
    private val downloadEngine: DownloadEngine,
    private val bookmarkDao: BookmarkDao,
    private val historyDao: HistoryDao
) : ViewModel() {

    val webViewController = WebViewController()

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    private val _storageVolumes = MutableStateFlow<List<UsbStorageVolume>>(emptyList())
    val storageVolumes: StateFlow<List<UsbStorageVolume>> = _storageVolumes.asStateFlow()

    val isUsbConnected: StateFlow<Boolean> = combine(preferences, _storageVolumes) { prefs, _ ->
        usbStorageManager.isConfiguredUsbConnected(prefs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val downloads: StateFlow<List<DownloadTaskEntity>> = downloadEngine.allDownloads
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val activeDownloadCount: StateFlow<Int> = combine(downloads) { (list) ->
        list.count {
            it.status == DownloadStatus.DOWNLOADING.name || it.status == DownloadStatus.QUEUED.name
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val bookmarks: StateFlow<List<BookmarkEntity>> = bookmarkDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quickDials: StateFlow<List<BookmarkEntity>> = bookmarkDao.observeQuickDial()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<HistoryEntity>> = historyDao.observeRecent()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _usbFiles = MutableStateFlow<List<DriveFileItem>>(emptyList())
    val usbFiles: StateFlow<List<DriveFileItem>> = _usbFiles.asStateFlow()

    private val _isScanningFiles = MutableStateFlow(false)
    val isScanningFiles: StateFlow<Boolean> = _isScanningFiles.asStateFlow()

    private val initialTab = BrowserTab(
        title = "Google",
        url = "https://www.google.com"
    )
    private val _tabs = MutableStateFlow(listOf(initialTab))
    val tabs: StateFlow<List<BrowserTab>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow(initialTab.id)
    val activeTabId: StateFlow<String> = _activeTabId.asStateFlow()

    private val _cursorModeEnabled = MutableStateFlow(true)
    val cursorModeEnabled: StateFlow<Boolean> = _cursorModeEnabled.asStateFlow()

    private val _blockedAdsCount = MutableStateFlow(0)
    val blockedAdsCount: StateFlow<Int> = _blockedAdsCount.asStateFlow()

    private val _pendingDownload = MutableStateFlow<PendingDownloadInfo?>(null)
    val pendingDownload: StateFlow<PendingDownloadInfo?> = _pendingDownload.asStateFlow()

    private val _uiMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val uiMessages: SharedFlow<String> = _uiMessages.asSharedFlow()

    init {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            _cursorModeEnabled.value = prefs.defaultCursorMode
            usbStorageManager.observeStorageChanges().collect {
                refreshStorageAndFiles()
            }
        }
        viewModelScope.launch {
            downloads.collect { list ->
                if (list.any { it.status == DownloadStatus.COMPLETED.name }) {
                    refreshFilesOnly()
                }
            }
        }
    }

    fun refreshStorageAndFiles() {
        viewModelScope.launch {
            _storageVolumes.value = usbStorageManager.scanStorageVolumes()
            refreshFilesOnly()
        }
    }

    fun refreshFilesOnly() {
        viewModelScope.launch {
            _isScanningFiles.value = true
            _usbFiles.value = usbStorageManager.listFilesInActiveDestination(preferences.value)
            _isScanningFiles.value = false
        }
    }

    fun buildSafIntent(volume: UsbStorageVolume?) = usbStorageManager.buildOpenDocumentTreeIntent(volume)

    fun onSafTreeSelected(uri: Uri) {
        viewModelScope.launch {
            val label = usbStorageManager.persistSafTreeUri(uri)
            val s = stringsFor(preferences.value.appLanguage)
            _uiMessages.tryEmit(String.format(s.pendriveSelectedMsg, label))
            refreshStorageAndFiles()
        }
    }

    fun onSelectAppUsbVolume(volume: UsbStorageVolume) {
        viewModelScope.launch {
            val ok = usbStorageManager.selectAppUsbDirectory(volume)
            val s = stringsFor(preferences.value.appLanguage)
            if (ok) {
                _uiMessages.tryEmit(String.format(s.pendriveSelectedMsg, volume.label))
                refreshStorageAndFiles()
            } else {
                _uiMessages.tryEmit(s.noUsbWarningMsg)
            }
        }
    }

    fun onSelectInternalStorage() {
        viewModelScope.launch {
            usbStorageManager.selectInternalStorage()
            val s = stringsFor(preferences.value.appLanguage)
            _uiMessages.tryEmit(String.format(s.pendriveSelectedMsg, "TV Internal Downloads"))
            refreshStorageAndFiles()
        }
    }

    fun openUrlInBrowser(rawInput: String, openInNewTab: Boolean = false) {
        val targetUrl = normalizeUrlOrSearch(rawInput, preferences.value.searchEngine)
        if (openInNewTab) {
            val newTab = BrowserTab(title = targetUrl, url = targetUrl)
            _tabs.value = _tabs.value + newTab
            _activeTabId.value = newTab.id
        } else {
            val currentId = _activeTabId.value
            _tabs.value = _tabs.value.map { tab ->
                if (tab.id == currentId) tab.copy(url = targetUrl, isLoading = true) else tab
            }
            webViewController.loadUrl(currentId, targetUrl)
        }
    }

    fun createNewTab(url: String = "https://www.google.com", incognito: Boolean = false) {
        val tab = BrowserTab(
            title = if (incognito) "Private Tab" else "New Tab",
            url = url,
            isIncognito = incognito
        )
        _tabs.value = _tabs.value + tab
        _activeTabId.value = tab.id
    }

    fun selectTab(tabId: String) {
        if (_tabs.value.any { it.id == tabId }) {
            _activeTabId.value = tabId
        }
    }

    fun closeTab(tabId: String) {
        val remaining = _tabs.value.filterNot { it.id == tabId }
        webViewController.destroyTab(tabId)
        if (remaining.isEmpty()) {
            val fresh = BrowserTab(title = "Google", url = "https://www.google.com")
            _tabs.value = listOf(fresh)
            _activeTabId.value = fresh.id
        } else {
            _tabs.value = remaining
            if (_activeTabId.value == tabId) {
                _activeTabId.value = remaining.last().id
            }
        }
    }

    fun onPageUpdated(
        tabId: String,
        title: String?,
        url: String?,
        isLoading: Boolean,
        progress: Int,
        canBack: Boolean,
        canForward: Boolean
    ) {
        _tabs.value = _tabs.value.map { tab ->
            if (tab.id == tabId) {
                tab.copy(
                    title = title?.takeIf { it.isNotBlank() } ?: tab.title,
                    url = url?.takeIf { it.isNotBlank() } ?: tab.url,
                    isLoading = isLoading,
                    progress = progress,
                    canGoBack = canBack,
                    canGoForward = canForward
                )
            } else {
                tab
            }
        }
    }

    fun recordVisit(title: String, url: String) {
        viewModelScope.launch {
            historyDao.insert(HistoryEntity(title = title.ifBlank { url }, url = url))
        }
    }

    fun incrementBlockedAd() {
        _blockedAdsCount.value = _blockedAdsCount.value + 1
    }

    fun toggleCursorMode() {
        _cursorModeEnabled.value = !_cursorModeEnabled.value
    }

    fun onDownloadIntercepted(info: PendingDownloadInfo) {
        _pendingDownload.value = info
    }

    fun dismissPendingDownload() {
        _pendingDownload.value = null
    }

    fun confirmPendingDownload(
        info: PendingDownloadInfo,
        editedFileName: String,
        useInternalOverride: Boolean? = null
    ) {
        _pendingDownload.value = null
        viewModelScope.launch {
            val prefs = preferences.value
            val destLabel = if (useInternalOverride == true) {
                "TV Internal Downloads"
            } else {
                prefs.activeStorageLabel
            }
            if (prefs.activeStorageType != StorageDestinationType.INTERNAL &&
                !usbStorageManager.isConfiguredUsbConnected(prefs) &&
                !prefs.fallbackToInternalIfUsbMissing &&
                useInternalOverride != true
            ) {
                _uiMessages.tryEmit(stringsFor(prefs.appLanguage).noUsbWarningMsg)
                return@launch
            }
            downloadEngine.enqueueDownload(
                url = info.url,
                suggestedFileName = editedFileName.ifBlank { info.suggestedFileName },
                mimeType = info.mimeType,
                contentLength = info.contentLength,
                userAgent = info.userAgent,
                useInternalFallbackOverride = useInternalOverride
            )
            _uiMessages.tryEmit(String.format(stringsFor(prefs.appLanguage).downloadStartedMsg, destLabel))
        }
    }

    fun enqueueManualDownload(url: String, customName: String = "") {
        val cleanUrl = normalizeDirectDownloadUrl(url)
        viewModelScope.launch {
            val prefs = preferences.value
            if (prefs.activeStorageType != StorageDestinationType.INTERNAL &&
                !usbStorageManager.isConfiguredUsbConnected(prefs) &&
                !prefs.fallbackToInternalIfUsbMissing
            ) {
                _uiMessages.tryEmit(stringsFor(prefs.appLanguage).noUsbWarningMsg)
                return@launch
            }
            downloadEngine.enqueueDownload(
                url = cleanUrl,
                suggestedFileName = customName.takeIf { it.isNotBlank() }
            )
            _uiMessages.tryEmit(
                String.format(stringsFor(prefs.appLanguage).downloadStartedMsg, prefs.activeStorageLabel)
            )
        }
    }

    fun pauseDownload(id: Long) = downloadEngine.pauseDownload(id)
    fun resumeDownload(id: Long) = downloadEngine.resumeDownload(id)
    fun cancelDownload(id: Long) = downloadEngine.cancelDownload(id)
    fun retryDownload(id: Long) = downloadEngine.retryDownload(id)
    fun deleteDownload(task: DownloadTaskEntity, deleteFileToo: Boolean) {
        downloadEngine.deleteTask(task, deleteFileToo)
        refreshFilesOnly()
    }

    fun deleteDriveFile(item: DriveFileItem) {
        viewModelScope.launch {
            usbStorageManager.deleteDriveFile(item)
            refreshFilesOnly()
        }
    }

    fun createOpenFileIntent(uriString: String, mimeType: String) =
        usbStorageManager.createOpenFileIntent(uriString, mimeType)

    fun saveBookmark(title: String, url: String, isQuickDial: Boolean) {
        viewModelScope.launch {
            val normalized = normalizeUrlOrSearch(url, preferences.value.searchEngine)
            bookmarkDao.insert(
                BookmarkEntity(
                    title = title.ifBlank { normalized },
                    url = normalized,
                    isQuickDial = isQuickDial,
                    accentHex = 0xFFF5A623
                )
            )
            _uiMessages.tryEmit(stringsFor(preferences.value.appLanguage).homeBookmarkSavedMsg)
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { bookmarkDao.deleteById(id) }
    }

    fun clearHistoryAndCache() {
        viewModelScope.launch {
            historyDao.clearAll()
            webViewController.clearAllCaches()
            _uiMessages.tryEmit(stringsFor(preferences.value.appLanguage).dataClearedMsg)
        }
    }

    fun setFallbackToInternal(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setFallbackToInternal(enabled) }
    }

    fun setSearchEngine(engine: SearchEngine) {
        viewModelScope.launch { preferencesRepository.setSearchEngine(engine) }
    }

    fun setUserAgentMode(mode: UserAgentMode) {
        viewModelScope.launch {
            preferencesRepository.setUserAgentMode(mode)
            webViewController.reload()
        }
    }

    fun setAdBlockEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAdBlockEnabled(enabled) }
    }

    fun setJavascriptEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setJavascriptEnabled(enabled) }
    }

    fun setDefaultCursorMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setDefaultCursorMode(enabled)
            _cursorModeEnabled.value = enabled
        }
    }

    fun setCursorSpeed(speed: Float) {
        viewModelScope.launch { preferencesRepository.setCursorSpeed(speed) }
    }

    fun setMaxConcurrentDownloads(count: Int) {
        viewModelScope.launch { preferencesRepository.setMaxConcurrentDownloads(count) }
    }

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch { preferencesRepository.setAppLanguage(language) }
    }

    fun emitMessage(message: String) {
        _uiMessages.tryEmit(message)
    }

    private fun normalizeUrlOrSearch(input: String, engine: SearchEngine): String {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return "https://www.google.com"
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return trimmed
        }
        val looksLikeDomain = !trimmed.contains(" ") &&
            (Patterns.WEB_URL.matcher(trimmed).matches() || trimmed.contains("."))
        return if (looksLikeDomain) {
            "https://$trimmed"
        } else {
            engine.searchUrlPrefix + Uri.encode(trimmed)
        }
    }

    private fun normalizeDirectDownloadUrl(input: String): String {
        val trimmed = input.trim()
        return if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    class Factory(
        private val preferencesRepository: UserPreferencesRepository,
        private val usbStorageManager: UsbStorageManager,
        private val downloadEngine: DownloadEngine,
        private val bookmarkDao: BookmarkDao,
        private val historyDao: HistoryDao
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(
                preferencesRepository,
                usbStorageManager,
                downloadEngine,
                bookmarkDao,
                historyDao
            ) as T
        }
    }
}
