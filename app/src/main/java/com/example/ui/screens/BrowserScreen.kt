package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.View
import android.webkit.WebChromeClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.browser.AdBlocker
import com.example.browser.BlockedRequestLog
import com.example.browser.BrowserTab
import com.example.browser.ContextLinkTarget
import com.example.browser.PendingDownloadInfo
import com.example.browser.TvWebViewContainer
import com.example.browser.WebViewController
import com.example.data.db.BookmarkEntity
import com.example.data.db.HistoryEntity
import com.example.data.prefs.AdBlockStrictness
import com.example.data.prefs.RemoteNavMode
import com.example.data.prefs.UserAgentMode
import com.example.data.prefs.UserPreferences
import com.example.ui.components.DetectedMediaDialog
import com.example.ui.components.LinkContextMenuDialog
import com.example.ui.components.SiteFaviconLogo
import com.example.ui.components.SiteShieldDialog
import com.example.ui.components.TvActionPill
import com.example.ui.components.TvRemoteQuickHudDialog
import com.example.ui.strings.AppStrings
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldContainer
import com.example.ui.theme.CharcoalGlass
import com.example.ui.theme.CrispPearl
import com.example.ui.theme.CyanWeb
import com.example.ui.theme.EmeraldUsb
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SoftSilver

private enum class BrowserPanel {
    NONE,
    BOOKMARKS,
    HISTORY
}

@Composable
fun BrowserScreen(
    tabs: List<BrowserTab>,
    activeTabId: String,
    preferences: UserPreferences,
    remoteNavMode: RemoteNavMode,
    blockedAdsCount: Int,
    blockedPopupsCount: Int,
    blockedLogs: List<BlockedRequestLog>,
    bookmarks: List<BookmarkEntity>,
    history: List<HistoryEntity>,
    webViewController: WebViewController,
    strings: AppStrings,
    onNavigateUrl: (String) -> Unit,
    onSelectTab: (String) -> Unit,
    onCreateTab: (url: String?, incognito: Boolean) -> Unit,
    onCloseTab: (String) -> Unit,
    onCycleRemoteMode: () -> Unit,
    onSelectRemoteMode: (RemoteNavMode) -> Unit,
    onToggleWhitelistForUrl: (String) -> Unit,
    onToggleForceDarkWeb: () -> Unit,
    onCycleUserAgent: () -> Unit,
    onOpenBookmarkDialog: (title: String, url: String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
    onSwitchAdjacentTab: (Boolean) -> Unit,
    onPageUpdated: (String, String?, String?, Boolean, Int, Boolean, Boolean) -> Unit,
    onVisitRecorded: (String, String) -> Unit,
    onRequestBlocked: (BlockedRequestLog) -> Unit,
    onPopupBlocked: (String) -> Unit,
    onDownloadRequested: (PendingDownloadInfo) -> Unit,
    onDirectLinkDownload: (url: String, label: String?) -> Unit,
    onOpenSearchEnginePicker: () -> Unit,
    onVoiceSearch: () -> Unit,
    onEnterFullscreenVideo: (View, WebChromeClient.CustomViewCallback) -> Unit,
    onExitFullscreenVideo: () -> Unit,
    onEmitMessage: (String) -> Unit,
    onBackToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
    var urlText by remember(activeTab.id) { mutableStateOf(activeTab.url) }
    var isEditingOmnibox by remember { mutableStateOf(false) }
    var toolbarVisible by remember { mutableStateOf(true) }
    var activePanel by remember { mutableStateOf(BrowserPanel.NONE) }
    var showShieldDialog by remember { mutableStateOf(false) }
    var showQuickHud by remember { mutableStateOf(false) }
    var contextLinkTarget by remember { mutableStateOf<ContextLinkTarget?>(null) }
    var detectedMediaUrls by remember { mutableStateOf<List<String>?>(null) }
    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var findActiveIdx by remember { mutableIntStateOf(0) }
    var findTotalCount by remember { mutableIntStateOf(0) }
    var tabZoomOverride by remember(activeTab.id) { mutableStateOf<Int?>(null) }

    fun scanPageMedia() {
        webViewController.extractPageMediaUrls { urls ->
            if (urls.isEmpty()) {
                onEmitMessage(strings.noMediaDetectedMsg)
            } else {
                detectedMediaUrls = urls
            }
        }
    }

    val effectiveZoom = tabZoomOverride ?: preferences.defaultPageZoom
    val isSiteWhitelisted = remember(activeTab.url, preferences.whitelistedDomains) {
        AdBlocker.isSiteWhitelisted(activeTab.url, preferences.whitelistedDomains)
    }

    val omniboxSuggestions = remember(urlText, isEditingOmnibox, bookmarks, history) {
        if (!isEditingOmnibox || urlText.isBlank() || urlText == activeTab.url) {
            emptyList()
        } else {
            val q = urlText.trim().lowercase()
            val bmMatches = bookmarks.filter {
                it.title.lowercase().contains(q) || it.url.lowercase().contains(q)
            }.map { it.title to it.url }
            val histMatches = history.filter {
                it.title.lowercase().contains(q) || it.url.lowercase().contains(q)
            }.map { it.title to it.url }
            (bmMatches + histMatches).distinctBy { it.second }.take(5)
        }
    }

    LaunchedEffect(activeTab.url) {
        urlText = activeTab.url
        isEditingOmnibox = false
    }

    BackHandler {
        when {
            showFindBar -> {
                showFindBar = false
                webViewController.clearFindMatches()
            }
            activePanel != BrowserPanel.NONE -> activePanel = BrowserPanel.NONE
            webViewController.goBack() -> Unit
            else -> onBackToHome()
        }
    }

    Column(modifier = modifier.fillMaxSize().background(ObsidianBg)) {
        // Chrome-style Tab Strip + Omnibox Header
        AnimatedVisibility(visible = toolbarVisible) {
            Surface(
                color = ObsidianSurface,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Chrome Horizontal Tab Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LazyRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(tabs, key = { it.id }) { tab ->
                                val isSelected = tab.id == activeTabId
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) AmberGoldContainer else CharcoalGlass)
                                        .border(
                                            1.dp,
                                            if (isSelected) AmberGold else HairlineBorder,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { onSelectTab(tab.id) }
                                        .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (tab.isIncognito) Icons.Filled.VisibilityOff else Icons.Filled.Public,
                                        contentDescription = null,
                                        tint = if (tab.isIncognito) CyanWeb else if (isSelected) AmberGold else SoftSilver,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = tab.title.ifBlank { "Tab" },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) CrispPearl else SoftSilver,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.width(120.dp)
                                    )
                                    IconButton(
                                        onClick = { onCloseTab(tab.id) },
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Close Tab",
                                            tint = MutedSlate,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }

                        TvActionPill(
                            label = "+",
                            icon = Icons.Filled.Add,
                            onClick = { onCreateTab(null, false) },
                            modifier = Modifier.testTag("chrome_new_tab_btn")
                        )
                        TvActionPill(
                            label = strings.incognitoTab,
                            icon = Icons.Filled.VisibilityOff,
                            accentColor = CyanWeb,
                            onClick = { onCreateTab(null, true) },
                            modifier = Modifier.testTag("chrome_incognito_tab_btn")
                        )
                    }

                    // Chrome Omnibox Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = { if (!webViewController.goBack()) onBackToHome() },
                            modifier = Modifier.testTag("browser_back_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = if (activeTab.canGoBack) CrispPearl else MutedSlate
                            )
                        }
                        IconButton(
                            onClick = { webViewController.goForward() },
                            enabled = activeTab.canGoForward,
                            modifier = Modifier.testTag("browser_forward_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Forward",
                                tint = if (activeTab.canGoForward) CrispPearl else MutedSlate
                            )
                        }
                        IconButton(
                            onClick = {
                                if (activeTab.isLoading) webViewController.stopLoading()
                                else webViewController.reload()
                            },
                            modifier = Modifier.testTag("browser_reload_btn")
                        ) {
                            Icon(
                                imageVector = if (activeTab.isLoading) Icons.Filled.Close else Icons.Filled.Refresh,
                                contentDescription = "Reload",
                                tint = CrispPearl
                            )
                        }

                        // Search Engine Quick Switcher Pill
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = CharcoalGlass,
                            border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(onClick = onOpenSearchEnginePicker)
                                .testTag("browser_search_engine_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                SiteFaviconLogo(
                                    urlOrDomain = preferences.searchEngine.domain,
                                    title = preferences.searchEngine.label,
                                    accentColor = AmberGold,
                                    size = 24.dp
                                )
                                Text(
                                    text = preferences.searchEngine.badge,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CrispPearl,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Rounded Chrome Omnibox with Shield & Security Lock
                        OutlinedTextField(
                            value = urlText,
                            onValueChange = {
                                urlText = it
                                isEditingOmnibox = true
                            },
                            singleLine = true,
                            placeholder = { Text(strings.searchOrUrlHint, color = MutedSlate) },
                            leadingIcon = {
                                IconButton(
                                    onClick = { showShieldDialog = true },
                                    modifier = Modifier.testTag("browser_shield_btn")
                                ) {
                                    val shieldTint = when {
                                        preferences.adBlockStrictness == AdBlockStrictness.OFF || isSiteWhitelisted -> MutedSlate
                                        activeTab.url.startsWith("https://") -> EmeraldUsb
                                        else -> AmberGold
                                    }
                                    Icon(
                                        imageVector = if (activeTab.url.startsWith("https://")) {
                                            Icons.Filled.Shield
                                        } else {
                                            Icons.Filled.Lock
                                        },
                                        contentDescription = strings.shieldTitle,
                                        tint = shieldTint
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    isEditingOmnibox = false
                                    onNavigateUrl(urlText)
                                }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AmberGold,
                                unfocusedBorderColor = HairlineBorder,
                                focusedContainerColor = CharcoalGlass,
                                unfocusedContainerColor = CharcoalGlass,
                                focusedTextColor = CrispPearl,
                                unfocusedTextColor = CrispPearl
                            ),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("browser_url_input")
                        )

                        IconButton(
                            onClick = onVoiceSearch,
                            modifier = Modifier.testTag("browser_voice_search_btn")
                        ) {
                            Icon(Icons.Filled.Mic, contentDescription = strings.voiceSearchLabel, tint = CyanWeb)
                        }
                        IconButton(
                            onClick = { onOpenBookmarkDialog(activeTab.title, activeTab.url) },
                            modifier = Modifier.testTag("browser_bookmark_btn")
                        ) {
                            Icon(Icons.Filled.BookmarkAdd, contentDescription = strings.addBookmark, tint = AmberGold)
                        }
                        IconButton(
                            onClick = onOpenDownloads,
                            modifier = Modifier.testTag("browser_downloads_btn")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = strings.navDownloads, tint = EmeraldUsb)
                        }
                        IconButton(
                            onClick = { showQuickHud = true },
                            modifier = Modifier.testTag("browser_chrome_menu_btn")
                        ) {
                            Icon(Icons.Filled.MoreVert, contentDescription = strings.chromeMenuTitle, tint = CrispPearl)
                        }
                        IconButton(onClick = { toolbarVisible = false }) {
                            Icon(Icons.Filled.ExpandLess, contentDescription = "Hide Toolbar", tint = SoftSilver)
                        }
                    }

                    // Omnibox Autocomplete Dropdown
                    if (omniboxSuggestions.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CharcoalGlass,
                            border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(6.dp)) {
                                omniboxSuggestions.forEach { (title, url) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                isEditingOmnibox = false
                                                urlText = url
                                                onNavigateUrl(url)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Filled.Public, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = CrispPearl,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(0.4f)
                                        )
                                        Text(
                                            text = url,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MutedSlate,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(0.6f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // TV Controls & Ad-Shield Pill Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TvActionPill(
                            label = when (remoteNavMode) {
                                RemoteNavMode.CURSOR -> strings.remoteModeCursor
                                RemoteNavMode.FAST_SCROLL -> strings.remoteModeScroll
                                RemoteNavMode.DPAD_FOCUS -> strings.remoteModeDpad
                            },
                            icon = Icons.Filled.Mouse,
                            selected = remoteNavMode != RemoteNavMode.DPAD_FOCUS,
                            accentColor = AmberGold,
                            onClick = onCycleRemoteMode,
                            modifier = Modifier.testTag("browser_cursor_toggle")
                        )
                        TvActionPill(
                            label = when (preferences.userAgentMode) {
                                UserAgentMode.TV_DESKTOP -> strings.desktopUa
                                UserAgentMode.ANDROID_TV -> strings.tvUa
                                UserAgentMode.MOBILE -> strings.mobileUa
                            },
                            icon = Icons.Filled.DesktopWindows,
                            onClick = onCycleUserAgent,
                            modifier = Modifier.testTag("browser_ua_toggle")
                        )
                        TvActionPill(
                            label = if (preferences.adBlockStrictness != AdBlockStrictness.OFF && !isSiteWhitelisted) {
                                "${strings.adBlockOn} (${blockedAdsCount + blockedPopupsCount})"
                            } else {
                                strings.adBlockOff
                            },
                            icon = Icons.Filled.Shield,
                            selected = preferences.adBlockStrictness != AdBlockStrictness.OFF && !isSiteWhitelisted,
                            accentColor = EmeraldUsb,
                            onClick = { showShieldDialog = true },
                            modifier = Modifier.testTag("browser_adblock_toggle")
                        )
                        TvActionPill(
                            label = strings.detectPageMediaAction,
                            icon = Icons.Filled.Movie,
                            accentColor = CyanWeb,
                            onClick = ::scanPageMedia,
                            modifier = Modifier.testTag("browser_grab_media_btn")
                        )
                        TvActionPill(
                            label = strings.bookmarksTitle,
                            icon = Icons.Filled.Bookmark,
                            selected = activePanel == BrowserPanel.BOOKMARKS,
                            onClick = {
                                activePanel = if (activePanel == BrowserPanel.BOOKMARKS) BrowserPanel.NONE else BrowserPanel.BOOKMARKS
                            }
                        )
                        TvActionPill(
                            label = strings.historyTitle,
                            icon = Icons.Filled.History,
                            selected = activePanel == BrowserPanel.HISTORY,
                            onClick = {
                                activePanel = if (activePanel == BrowserPanel.HISTORY) BrowserPanel.NONE else BrowserPanel.HISTORY
                            }
                        )
                    }
                }
            }
        }

        // Find-in-Page Bar
        AnimatedVisibility(visible = showFindBar) {
            Surface(
                color = CharcoalGlass,
                border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = findQuery,
                        onValueChange = { q ->
                            findQuery = q
                            webViewController.findAll(q) { active, total ->
                                findActiveIdx = active
                                findTotalCount = total
                            }
                        },
                        placeholder = { Text(strings.findInPageHint, color = MutedSlate) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "$findActiveIdx / $findTotalCount",
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberGold
                    )
                    IconButton(onClick = { webViewController.findNext(false) }) {
                        Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Previous", tint = CrispPearl)
                    }
                    IconButton(onClick = { webViewController.findNext(true) }) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Next", tint = CrispPearl)
                    }
                    IconButton(onClick = {
                        showFindBar = false
                        findQuery = ""
                        webViewController.clearFindMatches()
                    }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Find", tint = SoftSilver)
                    }
                }
            }
        }

        if (activeTab.isLoading) {
            LinearProgressIndicator(
                progress = { (activeTab.progress / 100f).coerceIn(0.05f, 1f) },
                color = AmberGold,
                trackColor = ObsidianSurface,
                modifier = Modifier.fillMaxWidth().height(3.dp)
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            TvWebViewContainer(
                tab = activeTab,
                controller = webViewController,
                preferences = preferences,
                remoteNavMode = remoteNavMode,
                pageZoomOverride = tabZoomOverride,
                remoteHintText = if (remoteNavMode == RemoteNavMode.FAST_SCROLL) strings.scrollHint else strings.cursorHint,
                onPageUpdated = onPageUpdated,
                onVisitRecorded = onVisitRecorded,
                onRequestBlocked = onRequestBlocked,
                onPopupBlocked = onPopupBlocked,
                onDownloadRequested = onDownloadRequested,
                onContextLinkDetected = { target -> contextLinkTarget = target },
                onOpenQuickHud = { showQuickHud = true },
                onSwitchAdjacentTab = onSwitchAdjacentTab,
                onEnterFullscreenVideo = onEnterFullscreenVideo,
                onExitFullscreenVideo = onExitFullscreenVideo
            )

            if (!toolbarVisible) {
                Surface(
                    shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
                    color = ObsidianSurface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .clickable { toolbarVisible = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.ExpandMore, contentDescription = "Show Bar", tint = AmberGold)
                        Text(
                            text = activeTab.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = CrispPearl,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Slide-out Side Panel for Bookmarks / History
            androidx.compose.animation.AnimatedVisibility(
                visible = activePanel != BrowserPanel.NONE,
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Surface(
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.width(340.dp).fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when (activePanel) {
                                    BrowserPanel.BOOKMARKS -> strings.bookmarksTitle
                                    BrowserPanel.HISTORY -> strings.historyTitle
                                    BrowserPanel.NONE -> ""
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = CrispPearl
                            )
                            IconButton(onClick = { activePanel = BrowserPanel.NONE }) {
                                Icon(Icons.Filled.Close, contentDescription = "Close", tint = SoftSilver)
                            }
                        }

                        when (activePanel) {
                            BrowserPanel.BOOKMARKS -> {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(bookmarks, key = { it.id }) { bm ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(CharcoalGlass)
                                                .clickable {
                                                    onNavigateUrl(bm.url)
                                                    activePanel = BrowserPanel.NONE
                                                }
                                                .padding(12.dp)
                                        ) {
                                            Text(
                                                text = bm.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = CrispPearl,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = bm.url,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MutedSlate,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            BrowserPanel.HISTORY -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(onClick = onClearHistory) {
                                        Text(strings.clearHistory, color = AmberGold)
                                    }
                                }
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(history, key = { it.id }) { item ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(CharcoalGlass)
                                                .clickable {
                                                    onNavigateUrl(item.url)
                                                    activePanel = BrowserPanel.NONE
                                                }
                                                .padding(12.dp)
                                        ) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = CrispPearl,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = item.url,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MutedSlate,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            BrowserPanel.NONE -> Unit
                        }
                    }
                }
            }
        }
    }

    if (showShieldDialog) {
        SiteShieldDialog(
            currentUrl = activeTab.url,
            whitelistedDomains = preferences.whitelistedDomains,
            blockedAdsCount = blockedAdsCount,
            blockedPopupsCount = blockedPopupsCount,
            blockedLogs = blockedLogs,
            strings = strings,
            onToggleWhitelist = { onToggleWhitelistForUrl(activeTab.url) },
            onDismiss = { showShieldDialog = false }
        )
    }

    val linkTarget = contextLinkTarget
    if (linkTarget != null) {
        LinkContextMenuDialog(
            target = linkTarget,
            strings = strings,
            onDownloadDirectToPendrive = { url, label ->
                onDirectLinkDownload(url, label)
            },
            onOpenNewTab = { url, incognito ->
                onCreateTab(url, incognito)
            },
            onCopyUrl = { url ->
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.setPrimaryClip(ClipData.newPlainText("URL", url))
                onEmitMessage(strings.linkCopiedMsg)
            },
            onDismiss = { contextLinkTarget = null }
        )
    }

    if (showQuickHud) {
        TvRemoteQuickHudDialog(
            remoteNavMode = remoteNavMode,
            currentZoom = effectiveZoom,
            forceDarkEnabled = preferences.forceDarkWeb,
            strings = strings,
            onBack = { if (!webViewController.goBack()) onBackToHome() },
            onForward = { webViewController.goForward() },
            onReload = { webViewController.reload() },
            onSelectRemoteMode = onSelectRemoteMode,
            onZoomChange = { tabZoomOverride = it },
            onToggleForceDark = onToggleForceDarkWeb,
            onOpenFindInPage = {
                toolbarVisible = true
                showFindBar = true
            },
            onDetectPageMedia = ::scanPageMedia,
            onBookmarkPage = { onOpenBookmarkDialog(activeTab.title, activeTab.url) },
            onOpenDownloads = onOpenDownloads,
            onOpenSettings = onOpenSettings,
            onDismiss = { showQuickHud = false }
        )
    }

    val mediaList = detectedMediaUrls
    if (mediaList != null) {
        DetectedMediaDialog(
            mediaUrls = mediaList,
            strings = strings,
            onDownloadMedia = { mediaUrl ->
                onDirectLinkDownload(mediaUrl, activeTab.title)
            },
            onDismiss = { detectedMediaUrls = null }
        )
    }
}
