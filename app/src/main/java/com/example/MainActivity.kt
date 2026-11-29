package com.example

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.prefs.UserAgentMode
import com.example.data.storage.UsbStorageVolume
import com.example.ui.components.AddBookmarkDialog
import com.example.ui.components.AddManualDownloadDialog
import com.example.ui.components.AppDestination
import com.example.ui.components.ConfirmDownloadDialog
import com.example.ui.components.SearchEnginePickerDialog
import com.example.ui.components.TvActionPill
import com.example.ui.components.TvNavigationRail
import com.example.ui.screens.BrowserScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.UsbFilesScreen
import com.example.ui.strings.stringsFor
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CineDriveTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBgGlow
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SoftSilver
import com.example.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        val app = application as CineDriveApp
        MainViewModel.Factory(
            preferencesRepository = app.preferencesRepository,
            usbStorageManager = app.usbStorageManager,
            downloadEngine = app.downloadEngine,
            bookmarkDao = app.database.bookmarkDao(),
            historyDao = app.database.historyDao()
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        handleIncomingUrlIntent(intent)

        setContent {
            CineDriveTheme {
                CineDriveRootScreen(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingUrlIntent(intent)
    }

    private fun handleIncomingUrlIntent(intent: Intent?) {
        val dataUri: Uri? = intent?.data
        if (intent?.action == Intent.ACTION_VIEW && dataUri != null) {
            val urlStr = dataUri.toString()
            if (urlStr.startsWith("http://") || urlStr.startsWith("https://")) {
                viewModel.openUrlInBrowser(urlStr, openInNewTab = true)
            }
        }
    }
}

@Composable
private fun CineDriveRootScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val storageVolumes by viewModel.storageVolumes.collectAsStateWithLifecycle()
    val isUsbConnected by viewModel.isUsbConnected.collectAsStateWithLifecycle()
    val usbWriteTestResult by viewModel.usbWriteTestResult.collectAsStateWithLifecycle()
    val isTestingUsb by viewModel.isTestingUsb.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val activeDownloadCount by viewModel.activeDownloadCount.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val quickDials by viewModel.quickDials.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val usbFiles by viewModel.usbFiles.collectAsStateWithLifecycle()
    val isScanningFiles by viewModel.isScanningFiles.collectAsStateWithLifecycle()
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val activeTabId by viewModel.activeTabId.collectAsStateWithLifecycle()
    val remoteNavMode by viewModel.remoteNavMode.collectAsStateWithLifecycle()
    val blockedAdsCount by viewModel.blockedAdsCount.collectAsStateWithLifecycle()
    val blockedPopupsCount by viewModel.blockedPopupsCount.collectAsStateWithLifecycle()
    val blockedEvents by viewModel.blockedEvents.collectAsStateWithLifecycle()
    val pendingDownload by viewModel.pendingDownload.collectAsStateWithLifecycle()

    val strings = remember(preferences.appLanguage) { stringsFor(preferences.appLanguage) }

    var showManualDownloadDialog by remember { mutableStateOf(false) }
    var showSearchEngineDialog by remember { mutableStateOf(false) }
    var bookmarkDialogSeed by remember { mutableStateOf<Pair<String, String>?>(null) }
    var fullscreenVideoState by remember { mutableStateOf<Pair<View, WebChromeClient.CustomViewCallback>?>(null) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val safTreeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.data?.data
        if (uri != null) {
            viewModel.onSafTreeSelected(uri)
        }
    }

    fun launchSafFolderPicker(targetVolume: UsbStorageVolume?) {
        try {
            val intent = viewModel.buildSafIntent(targetVolume)
            safTreeLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            viewModel.emitMessage(strings.safNotSupportedMsg)
        } catch (_: Exception) {
            viewModel.emitMessage(strings.safNotSupportedMsg)
        }
    }

    fun openExternalFile(uriString: String, mimeType: String) {
        val intent = viewModel.createOpenFileIntent(uriString, mimeType)
        if (intent == null) {
            viewModel.emitMessage(strings.openFileErrorMsg)
            return
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            viewModel.emitMessage(strings.openFileErrorMsg)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.uiMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AppDestination.HOME.route

    fun navigateTo(dest: AppDestination) {
        navController.navigate(dest.route) {
            popUpTo(AppDestination.HOME.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spokenQuery = matches?.firstOrNull()?.trim()
            if (!spokenQuery.isNullOrBlank()) {
                viewModel.openUrlInBrowser(spokenQuery)
                navigateTo(AppDestination.BROWSER)
            }
        }
    }

    fun launchVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, strings.voiceSearchLabel)
        }
        try {
            voiceSearchLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            viewModel.emitMessage(strings.voiceSearchUnavailableMsg)
        } catch (_: Exception) {
            viewModel.emitMessage(strings.voiceSearchUnavailableMsg)
        }
    }

    Scaffold(
        containerColor = ObsidianBg,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(ObsidianBgGlow, ObsidianBg)
                    )
                )
                .padding(innerPadding)
        ) {
            val useTvRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useTvRail) {
                    TvNavigationRail(
                        currentRoute = currentRoute,
                        activeDownloadCount = activeDownloadCount,
                        strings = strings,
                        onNavigate = ::navigateTo
                    )
                }

                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                    Box(modifier = Modifier.weight(1f)) {
                        NavHost(
                            navController = navController,
                            startDestination = AppDestination.HOME.route
                        ) {
                            composable(AppDestination.HOME.route) {
                                HomeScreen(
                                    preferences = preferences,
                                    storageVolumes = storageVolumes,
                                    isUsbConnected = isUsbConnected,
                                    quickDials = quickDials,
                                    recentDownloads = downloads,
                                    strings = strings,
                                    onSearchOrOpenUrl = { input ->
                                        viewModel.openUrlInBrowser(input)
                                        navigateTo(AppDestination.BROWSER)
                                    },
                                    onOpenStorageSettings = { navigateTo(AppDestination.SETTINGS) },
                                    onOpenManualDownloadDialog = { showManualDownloadDialog = true },
                                    onOpenAddBookmarkDialog = { bookmarkDialogSeed = "" to "https://" },
                                    onDeleteBookmark = viewModel::deleteBookmark,
                                    onOpenAllDownloads = { navigateTo(AppDestination.DOWNLOADS) },
                                    onToggleLanguage = viewModel::setAppLanguage,
                                    onOpenSearchEnginePicker = { showSearchEngineDialog = true },
                                    onVoiceSearch = ::launchVoiceSearch
                                )
                            }

                            composable(AppDestination.BROWSER.route) {
                                BrowserScreen(
                                    tabs = tabs,
                                    activeTabId = activeTabId,
                                    preferences = preferences,
                                    remoteNavMode = remoteNavMode,
                                    blockedAdsCount = blockedAdsCount,
                                    blockedPopupsCount = blockedPopupsCount,
                                    blockedLogs = blockedEvents,
                                    bookmarks = bookmarks,
                                    history = history,
                                    webViewController = viewModel.webViewController,
                                    strings = strings,
                                    onNavigateUrl = { input -> viewModel.openUrlInBrowser(input) },
                                    onSelectTab = viewModel::selectTab,
                                    onCreateTab = { url, incognito ->
                                        viewModel.createNewTab(url = url, incognito = incognito)
                                    },
                                    onCloseTab = viewModel::closeTab,
                                    onCycleRemoteMode = viewModel::cycleRemoteNavMode,
                                    onSelectRemoteMode = viewModel::setActiveRemoteNavMode,
                                    onToggleWhitelistForUrl = viewModel::toggleWhitelistForUrl,
                                    onToggleForceDarkWeb = { viewModel.setForceDarkWeb(!preferences.forceDarkWeb) },
                                    onCycleUserAgent = {
                                        val modes = UserAgentMode.entries
                                        val next = modes[(modes.indexOf(preferences.userAgentMode) + 1) % modes.size]
                                        viewModel.setUserAgentMode(next)
                                    },
                                    onOpenBookmarkDialog = { title, url ->
                                        bookmarkDialogSeed = title to url
                                    },
                                    onClearHistory = {
                                        viewModel.clearBrowsingData(
                                            clearHistory = true,
                                            clearCache = false,
                                            clearCookies = false,
                                            clearFormData = false
                                        )
                                    },
                                    onOpenDownloads = { navigateTo(AppDestination.DOWNLOADS) },
                                    onOpenSettings = { navigateTo(AppDestination.SETTINGS) },
                                    onSwitchAdjacentTab = viewModel::switchAdjacentTab,
                                    onPageUpdated = viewModel::onPageUpdated,
                                    onVisitRecorded = viewModel::recordVisit,
                                    onRequestBlocked = viewModel::recordBlockedRequest,
                                    onPopupBlocked = viewModel::recordPopupBlocked,
                                    onDownloadRequested = viewModel::onDownloadIntercepted,
                                    onDirectLinkDownload = { url, label ->
                                        viewModel.promptDirectUrlDownload(url, label)
                                    },
                                    onOpenSearchEnginePicker = { showSearchEngineDialog = true },
                                    onVoiceSearch = ::launchVoiceSearch,
                                    onEnterFullscreenVideo = { view, callback ->
                                        fullscreenVideoState = view to callback
                                    },
                                    onExitFullscreenVideo = {
                                        fullscreenVideoState = null
                                    },
                                    onEmitMessage = viewModel::emitMessage,
                                    onBackToHome = { navigateTo(AppDestination.HOME) }
                                )
                            }

                            composable(AppDestination.DOWNLOADS.route) {
                                DownloadsScreen(
                                    downloads = downloads,
                                    preferences = preferences,
                                    isUsbConnected = isUsbConnected,
                                    strings = strings,
                                    onOpenManualDownloadDialog = { showManualDownloadDialog = true },
                                    onOpenStorageSettings = { navigateTo(AppDestination.SETTINGS) },
                                    onPause = viewModel::pauseDownload,
                                    onResume = viewModel::resumeDownload,
                                    onCancel = viewModel::cancelDownload,
                                    onRetry = viewModel::retryDownload,
                                    onOpenFile = { task ->
                                        openExternalFile(task.savedFileUri, task.mimeType)
                                    },
                                    onDelete = { task ->
                                        viewModel.deleteDownload(task, deleteFileToo = false)
                                    },
                                    onBack = { navigateTo(AppDestination.HOME) }
                                )
                            }

                            composable(AppDestination.USB_FILES.route) {
                                UsbFilesScreen(
                                    files = usbFiles,
                                    isScanning = isScanningFiles,
                                    preferences = preferences,
                                    isUsbConnected = isUsbConnected,
                                    strings = strings,
                                    onRefresh = viewModel::refreshStorageAndFiles,
                                    onOpenStorageSettings = { navigateTo(AppDestination.SETTINGS) },
                                    onOpenFile = { file ->
                                        openExternalFile(file.uriString, file.mimeType)
                                    },
                                    onDeleteFile = viewModel::deleteDriveFile,
                                    onBack = { navigateTo(AppDestination.HOME) }
                                )
                            }

                            composable(AppDestination.SETTINGS.route) {
                                SettingsScreen(
                                    preferences = preferences,
                                    storageVolumes = storageVolumes,
                                    isUsbConnected = isUsbConnected,
                                    usbWriteTestResult = usbWriteTestResult,
                                    isTestingUsb = isTestingUsb,
                                    strings = strings,
                                    onRefreshDrives = viewModel::refreshStorageAndFiles,
                                    onRunUsbWriteTest = viewModel::runUsbWriteTest,
                                    onPickSafFolder = ::launchSafFolderPicker,
                                    onSelectAppUsbVolume = viewModel::onSelectAppUsbVolume,
                                    onSelectInternalStorage = viewModel::onSelectInternalStorage,
                                    onSetFallbackToInternal = viewModel::setFallbackToInternal,
                                    onSetAutoSortSubfolders = viewModel::setAutoSortUsbSubfolders,
                                    onSetSearchEngine = viewModel::setSearchEngine,
                                    onSetUserAgent = viewModel::setUserAgentMode,
                                    onSetHomepageUrl = viewModel::setHomepageUrl,
                                    onSetDefaultPageZoom = viewModel::setDefaultPageZoom,
                                    onSetForceDarkWeb = viewModel::setForceDarkWeb,
                                    onSetHttpsOnly = viewModel::setHttpsOnlyMode,
                                    onSetCookies = viewModel::setCookiesEnabled,
                                    onSetThirdPartyCookies = viewModel::setThirdPartyCookiesEnabled,
                                    onSetDoNotTrack = viewModel::setDoNotTrackEnabled,
                                    onSetSafeBrowsing = viewModel::setSafeBrowsingEnabled,
                                    onSetAdBlockStrictness = viewModel::setAdBlockStrictness,
                                    onSetCosmeticFiltering = viewModel::setCosmeticFilteringEnabled,
                                    onSetBlockPopups = viewModel::setBlockPopupsEnabled,
                                    onRemoveWhitelistedDomain = viewModel::removeWhitelistedDomain,
                                    onSetJavascript = viewModel::setJavascriptEnabled,
                                    onSetRemoteNavMode = viewModel::setDefaultRemoteNavMode,
                                    onSetCursorSpeed = viewModel::setCursorSpeed,
                                    onSetChannelKeysScroll = viewModel::setChannelKeysScrollEnabled,
                                    onSetMediaKeysTabSwitch = viewModel::setMediaKeysSwitchTabsEnabled,
                                    onSetMaxConcurrentDownloads = viewModel::setMaxConcurrentDownloads,
                                    onSetLanguage = viewModel::setAppLanguage,
                                    onClearBrowsingData = viewModel::clearBrowsingData,
                                    onBack = { navigateTo(AppDestination.HOME) }
                                )
                            }
                        }
                    }

                    if (!useTvRail) {
                        NavigationBar(
                            containerColor = ObsidianSurface,
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            val navItems = listOf(
                                Triple(AppDestination.HOME, strings.navHome, Icons.Filled.Home),
                                Triple(AppDestination.BROWSER, strings.navBrowser, Icons.Filled.Language),
                                Triple(AppDestination.DOWNLOADS, strings.navDownloads, Icons.Filled.Download),
                                Triple(AppDestination.USB_FILES, strings.navUsbFiles, Icons.Filled.FolderOpen),
                                Triple(AppDestination.SETTINGS, strings.navSettings, Icons.Filled.Settings)
                            )
                            navItems.forEach { (dest, label, icon) ->
                                NavigationBarItem(
                                    selected = currentRoute == dest.route,
                                    onClick = { navigateTo(dest) },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = AmberGold,
                                        selectedTextColor = AmberGold,
                                        unselectedIconColor = SoftSilver,
                                        unselectedTextColor = SoftSilver
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val activePending = pendingDownload
    if (activePending != null) {
        ConfirmDownloadDialog(
            info = activePending,
            activeStorageLabel = preferences.activeStorageLabel,
            activeStorageType = preferences.activeStorageType,
            isUsbConnected = isUsbConnected,
            strings = strings,
            onOpenSettings = { navigateTo(AppDestination.SETTINGS) },
            onDismiss = viewModel::dismissPendingDownload,
            onConfirm = { editedName, overrideInternal ->
                viewModel.confirmPendingDownload(activePending, editedName, overrideInternal)
                navigateTo(AppDestination.DOWNLOADS)
            }
        )
    }

    if (showManualDownloadDialog) {
        AddManualDownloadDialog(
            activeStorageLabel = preferences.activeStorageLabel,
            strings = strings,
            onDismiss = { showManualDownloadDialog = false },
            onStart = { url, name ->
                showManualDownloadDialog = false
                viewModel.enqueueManualDownload(url, name)
                navigateTo(AppDestination.DOWNLOADS)
            }
        )
    }

    val bmSeed = bookmarkDialogSeed
    if (bmSeed != null) {
        AddBookmarkDialog(
            initialTitle = bmSeed.first,
            initialUrl = bmSeed.second,
            strings = strings,
            onDismiss = { bookmarkDialogSeed = null },
            onSave = { title, url, isQuickDial ->
                bookmarkDialogSeed = null
                viewModel.saveBookmark(title, url, isQuickDial)
            }
        )
    }

    if (showSearchEngineDialog) {
        SearchEnginePickerDialog(
            currentEngine = preferences.searchEngine,
            strings = strings,
            onSelect = { engine ->
                viewModel.setSearchEngine(engine)
                showSearchEngineDialog = false
            },
            onDismiss = { showSearchEngineDialog = false }
        )
    }

    val activeFullscreen = fullscreenVideoState
    if (activeFullscreen != null) {
        BackHandler {
            val (_, callback) = activeFullscreen
            fullscreenVideoState = null
            callback.onCustomViewHidden()
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        val videoView = activeFullscreen.first
                        (videoView.parent as? ViewGroup)?.removeView(videoView)
                        addView(
                            videoView,
                            FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        )
                    }
                }
            )
            TvActionPill(
                label = strings.exitFullscreenLabel,
                icon = Icons.Filled.Close,
                accentColor = AmberGold,
                onClick = {
                    val (_, callback) = activeFullscreen
                    fullscreenVideoState = null
                    callback.onCustomViewHidden()
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(20.dp)
            )
        }
    }
}
