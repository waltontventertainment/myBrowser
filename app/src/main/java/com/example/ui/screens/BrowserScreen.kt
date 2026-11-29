package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tab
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.browser.BrowserTab
import com.example.browser.PendingDownloadInfo
import com.example.browser.TvWebViewContainer
import com.example.browser.WebViewController
import com.example.data.db.BookmarkEntity
import com.example.data.db.HistoryEntity
import com.example.data.prefs.UserAgentMode
import com.example.data.prefs.UserPreferences
import com.example.ui.components.TvActionPill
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
    TABS,
    BOOKMARKS,
    HISTORY
}

@Composable
fun BrowserScreen(
    tabs: List<BrowserTab>,
    activeTabId: String,
    preferences: UserPreferences,
    cursorModeEnabled: Boolean,
    blockedAdsCount: Int,
    bookmarks: List<BookmarkEntity>,
    history: List<HistoryEntity>,
    webViewController: WebViewController,
    strings: AppStrings,
    onNavigateUrl: (String) -> Unit,
    onSelectTab: (String) -> Unit,
    onCreateTab: (Boolean) -> Unit,
    onCloseTab: (String) -> Unit,
    onToggleCursorMode: () -> Unit,
    onToggleAdBlock: () -> Unit,
    onCycleUserAgent: () -> Unit,
    onOpenBookmarkDialog: (title: String, url: String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onPageUpdated: (String, String?, String?, Boolean, Int, Boolean, Boolean) -> Unit,
    onVisitRecorded: (String, String) -> Unit,
    onAdBlocked: () -> Unit,
    onDownloadRequested: (PendingDownloadInfo) -> Unit,
    onBackToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
    var urlText by remember(activeTab.id) { mutableStateOf(activeTab.url) }
    var toolbarVisible by remember { mutableStateOf(true) }
    var activePanel by remember { mutableStateOf(BrowserPanel.NONE) }

    LaunchedEffect(activeTab.url) {
        urlText = activeTab.url
    }

    BackHandler {
        when {
            activePanel != BrowserPanel.NONE -> activePanel = BrowserPanel.NONE
            webViewController.goBack() -> Unit
            else -> onBackToHome()
        }
    }

    Column(modifier = modifier.fillMaxSize().background(ObsidianBg)) {
        // Collapsible Browser Toolbar
        AnimatedVisibility(visible = toolbarVisible) {
            Surface(
                color = ObsidianSurface,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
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

                        OutlinedTextField(
                            value = urlText,
                            onValueChange = { urlText = it },
                            singleLine = true,
                            placeholder = { Text(strings.searchOrUrlHint, color = MutedSlate) },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(
                                onGo = { onNavigateUrl(urlText) }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AmberGold,
                                unfocusedBorderColor = HairlineBorder,
                                focusedContainerColor = CharcoalGlass,
                                unfocusedContainerColor = CharcoalGlass,
                                focusedTextColor = CrispPearl,
                                unfocusedTextColor = CrispPearl
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("browser_url_input")
                        )

                        IconButton(
                            onClick = { onOpenBookmarkDialog(activeTab.title, activeTab.url) },
                            modifier = Modifier.testTag("browser_bookmark_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BookmarkAdd,
                                contentDescription = strings.addBookmark,
                                tint = AmberGold
                            )
                        }
                        IconButton(
                            onClick = onOpenDownloads,
                            modifier = Modifier.testTag("browser_downloads_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = strings.navDownloads,
                                tint = EmeraldUsb
                            )
                        }
                        IconButton(onClick = { toolbarVisible = false }) {
                            Icon(
                                imageVector = Icons.Filled.ExpandLess,
                                contentDescription = "Hide Toolbar",
                                tint = SoftSilver
                            )
                        }
                    }

                    // Secondary TV Controls Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TvActionPill(
                            label = if (cursorModeEnabled) strings.cursorModeOn else strings.cursorModeOff,
                            icon = Icons.Filled.Mouse,
                            selected = cursorModeEnabled,
                            accentColor = AmberGold,
                            onClick = onToggleCursorMode,
                            modifier = Modifier.testTag("browser_cursor_toggle")
                        )
                        TvActionPill(
                            label = "${strings.tabsTitle} (${tabs.size})",
                            icon = Icons.Filled.Tab,
                            selected = activePanel == BrowserPanel.TABS,
                            accentColor = CyanWeb,
                            onClick = {
                                activePanel = if (activePanel == BrowserPanel.TABS) BrowserPanel.NONE else BrowserPanel.TABS
                            },
                            modifier = Modifier.testTag("browser_tabs_btn")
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
                            label = if (preferences.adBlockEnabled) {
                                "${strings.adBlockOn} ($blockedAdsCount)"
                            } else {
                                strings.adBlockOff
                            },
                            icon = Icons.Filled.Shield,
                            selected = preferences.adBlockEnabled,
                            accentColor = EmeraldUsb,
                            onClick = onToggleAdBlock,
                            modifier = Modifier.testTag("browser_adblock_toggle")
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
                userAgent = preferences.userAgentMode.userAgentString,
                javascriptEnabled = preferences.javascriptEnabled,
                adBlockEnabled = preferences.adBlockEnabled,
                cursorModeEnabled = cursorModeEnabled,
                cursorSpeedMultiplier = preferences.cursorSpeed,
                cursorHintText = strings.cursorHint,
                onPageUpdated = onPageUpdated,
                onVisitRecorded = onVisitRecorded,
                onAdBlocked = onAdBlocked,
                onDownloadRequested = onDownloadRequested
            )

            // Floating restore toolbar pill when collapsed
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

            // Slide-out Side Panel for Tabs / Bookmarks / History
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
                                    BrowserPanel.TABS -> strings.tabsTitle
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
                            BrowserPanel.TABS -> {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TvActionPill(
                                        label = strings.newTab,
                                        icon = Icons.Filled.Add,
                                        onClick = {
                                            onCreateTab(false)
                                            activePanel = BrowserPanel.NONE
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    TvActionPill(
                                        label = strings.incognitoTab,
                                        icon = Icons.Filled.VisibilityOff,
                                        accentColor = CyanWeb,
                                        onClick = {
                                            onCreateTab(true)
                                            activePanel = BrowserPanel.NONE
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(tabs, key = { it.id }) { tab ->
                                        val selected = tab.id == activeTabId
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (selected) AmberGoldContainer else CharcoalGlass)
                                                .border(
                                                    1.dp,
                                                    if (selected) AmberGold else HairlineBorder,
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .clickable {
                                                    onSelectTab(tab.id)
                                                    activePanel = BrowserPanel.NONE
                                                }
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (tab.isIncognito) {
                                                Icon(
                                                    Icons.Filled.Security,
                                                    contentDescription = null,
                                                    tint = CyanWeb,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = tab.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = CrispPearl,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = tab.url,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MutedSlate,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(onClick = { onCloseTab(tab.id) }) {
                                                Icon(
                                                    Icons.Filled.Close,
                                                    contentDescription = "Close Tab",
                                                    tint = SoftSilver,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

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
}
