package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.browser.AdBlocker
import com.example.browser.BlockCategory
import com.example.browser.BlockedRequestLog
import com.example.browser.ContextLinkTarget
import com.example.data.prefs.RemoteNavMode
import com.example.data.prefs.SearchEngine
import com.example.ui.strings.AppStrings
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CharcoalGlass
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CrispPearl
import com.example.ui.theme.CyanWeb
import com.example.ui.theme.EmeraldUsb
import com.example.ui.theme.EmeraldUsbContainer
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SoftSilver

@Composable
fun SiteShieldDialog(
    currentUrl: String,
    whitelistedDomains: Set<String>,
    blockedAdsCount: Int,
    blockedPopupsCount: Int,
    blockedLogs: List<BlockedRequestLog>,
    strings: AppStrings,
    onToggleWhitelist: () -> Unit,
    onDismiss: () -> Unit
) {
    val host = remember(currentUrl) { AdBlocker.extractNormalizedHost(currentUrl) }
    val isWhitelisted = remember(currentUrl, whitelistedDomains) {
        AdBlocker.isSiteWhitelisted(currentUrl, whitelistedDomains)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.5.dp, if (isWhitelisted) AmberGold else EmeraldUsb)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(
                                if (isWhitelisted) CharcoalGlass else EmeraldUsbContainer,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = if (isWhitelisted) AmberGold else EmeraldUsb
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.shieldTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = CrispPearl
                        )
                        Text(
                            text = host.ifBlank { currentUrl },
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedSlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CharcoalGlass,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = String.format(strings.blockedAdsFormat, blockedAdsCount),
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldUsb,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CharcoalGlass,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = String.format(strings.blockedPopupsFormat, blockedPopupsCount),
                            style = MaterialTheme.typography.labelLarge,
                            color = CyanWeb,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (host.isNotBlank()) {
                    TvActionPill(
                        label = if (isWhitelisted) strings.whitelistedSiteActive else strings.whitelistThisSite,
                        icon = Icons.Filled.Shield,
                        selected = isWhitelisted,
                        accentColor = AmberGold,
                        onClick = onToggleWhitelist,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text(
                    text = strings.recentBlockedTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = SoftSilver
                )

                if (blockedLogs.isEmpty()) {
                    Text(
                        text = strings.noBlockedItems,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(blockedLogs.take(15), key = { it.id }) { log ->
                            val tagColor = when (log.category) {
                                BlockCategory.POPUP -> CoralAlert
                                BlockCategory.TRACKER -> CyanWeb
                                BlockCategory.AD -> AmberGold
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(CharcoalGlass, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = log.host,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CrispPearl,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = log.category.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tagColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = onDismiss) { Text(strings.cancelLabel) }
                }
            }
        }
    }
}

@Composable
fun LinkContextMenuDialog(
    target: ContextLinkTarget,
    strings: AppStrings,
    onDownloadDirectToPendrive: (url: String, label: String?) -> Unit,
    onOpenNewTab: (url: String, incognito: Boolean) -> Unit,
    onCopyUrl: (url: String) -> Unit,
    onDismiss: () -> Unit
) {
    val actionUrl = target.linkUrl ?: target.mediaUrl ?: return

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(max = 500.dp).fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.5.dp, AmberGold)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.linkContextTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = CrispPearl
                )
                if (!target.label.isNullOrBlank()) {
                    Text(
                        text = target.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = AmberGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = actionUrl,
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlate,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                TvFocusCard(
                    onClick = {
                        onDismiss()
                        onDownloadDirectToPendrive(actionUrl, target.label)
                    },
                    focusBorderColor = EmeraldUsb,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, tint = EmeraldUsb)
                        Text(
                            text = strings.downloadLinkToPendrive,
                            style = MaterialTheme.typography.titleSmall,
                            color = CrispPearl
                        )
                    }
                }

                TvFocusCard(
                    onClick = {
                        onDismiss()
                        onOpenNewTab(actionUrl, false)
                    },
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = CyanWeb)
                        Text(strings.openInNewTab, color = CrispPearl)
                    }
                }

                TvFocusCard(
                    onClick = {
                        onDismiss()
                        onOpenNewTab(actionUrl, true)
                    },
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.VisibilityOff, contentDescription = null, tint = AmberGold)
                        Text(strings.openInPrivateTab, color = CrispPearl)
                    }
                }

                TvFocusCard(
                    onClick = {
                        onDismiss()
                        onCopyUrl(actionUrl)
                    },
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = SoftSilver)
                        Text(strings.copyLinkUrl, color = CrispPearl)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = onDismiss) { Text(strings.cancelLabel) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TvRemoteQuickHudDialog(
    remoteNavMode: RemoteNavMode,
    currentZoom: Int,
    forceDarkEnabled: Boolean,
    strings: AppStrings,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onSelectRemoteMode: (RemoteNavMode) -> Unit,
    onZoomChange: (Int) -> Unit,
    onToggleForceDark: () -> Unit,
    onOpenFindInPage: () -> Unit,
    onDetectPageMedia: () -> Unit,
    onBookmarkPage: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(max = 580.dp).fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.5.dp, AmberGold.copy(alpha = 0.8f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = strings.quickRemoteHudTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = CrispPearl
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TvActionPill(
                        label = "Back",
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = { onDismiss(); onBack() }
                    )
                    TvActionPill(
                        label = "Forward",
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        onClick = { onDismiss(); onForward() }
                    )
                    TvActionPill(
                        label = "Reload",
                        icon = Icons.Filled.Refresh,
                        onClick = { onDismiss(); onReload() }
                    )
                    TvActionPill(
                        label = strings.findInPageAction,
                        icon = Icons.Filled.FindInPage,
                        onClick = { onDismiss(); onOpenFindInPage() }
                    )
                    TvActionPill(
                        label = strings.detectPageMediaAction,
                        icon = Icons.Filled.Movie,
                        accentColor = CyanWeb,
                        onClick = { onDismiss(); onDetectPageMedia() }
                    )
                    TvActionPill(
                        label = strings.addBookmark,
                        icon = Icons.Filled.BookmarkAdd,
                        onClick = { onDismiss(); onBookmarkPage() }
                    )
                    TvActionPill(
                        label = strings.navDownloads,
                        icon = Icons.Filled.Download,
                        accentColor = EmeraldUsb,
                        onClick = { onDismiss(); onOpenDownloads() }
                    )
                    TvActionPill(
                        label = strings.navSettings,
                        icon = Icons.Filled.Settings,
                        onClick = { onDismiss(); onOpenSettings() }
                    )
                }

                Text(
                    text = strings.defaultRemoteModeTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = SoftSilver
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TvActionPill(
                        label = strings.remoteModeCursor,
                        icon = Icons.Filled.Mouse,
                        selected = remoteNavMode == RemoteNavMode.CURSOR,
                        onClick = { onSelectRemoteMode(RemoteNavMode.CURSOR) }
                    )
                    TvActionPill(
                        label = strings.remoteModeScroll,
                        selected = remoteNavMode == RemoteNavMode.FAST_SCROLL,
                        accentColor = CyanWeb,
                        onClick = { onSelectRemoteMode(RemoteNavMode.FAST_SCROLL) }
                    )
                    TvActionPill(
                        label = strings.remoteModeDpad,
                        selected = remoteNavMode == RemoteNavMode.DPAD_FOCUS,
                        onClick = { onSelectRemoteMode(RemoteNavMode.DPAD_FOCUS) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TvActionPill(
                        label = "Zoom -",
                        icon = Icons.Filled.ZoomOut,
                        onClick = { onZoomChange((currentZoom - 15).coerceAtLeast(50)) }
                    )
                    Text(
                        text = "$currentZoom%",
                        style = MaterialTheme.typography.titleMedium,
                        color = AmberGold
                    )
                    TvActionPill(
                        label = "Zoom +",
                        icon = Icons.Filled.ZoomIn,
                        onClick = { onZoomChange((currentZoom + 15).coerceAtMost(200)) }
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    TvActionPill(
                        label = "Dark Web",
                        icon = Icons.Filled.DarkMode,
                        selected = forceDarkEnabled,
                        onClick = onToggleForceDark
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = onDismiss) { Text(strings.cancelLabel) }
                }
            }
        }
    }
}

@Composable
fun ClearBrowsingDataDialog(
    strings: AppStrings,
    onClear: (history: Boolean, cache: Boolean, cookies: Boolean, formData: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var clearHistory by remember { mutableStateOf(true) }
    var clearCache by remember { mutableStateOf(true) }
    var clearCookies by remember { mutableStateOf(false) }
    var clearFormData by remember { mutableStateOf(true) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.5.dp, CoralAlert.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = CoralAlert)
                    Text(
                        text = strings.clearDataDialogTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = CrispPearl
                    )
                }

                ClearOptionRow(strings.clearHistoryItem, clearHistory) { clearHistory = it }
                ClearOptionRow(strings.clearCacheItem, clearCache) { clearCache = it }
                ClearOptionRow(strings.clearCookiesItem, clearCookies) { clearCookies = it }
                ClearOptionRow(strings.clearFormDataItem, clearFormData) { clearFormData = it }

                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = onDismiss) { Text(strings.cancelLabel) }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        enabled = clearHistory || clearCache || clearCookies || clearFormData,
                        onClick = {
                            onDismiss()
                            onClear(clearHistory, clearCache, clearCookies, clearFormData)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoralAlert,
                            contentColor = CrispPearl
                        )
                    ) {
                        Text(strings.clearSelectedAction, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ClearOptionRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(CharcoalGlass)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = CrispPearl)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchEnginePickerDialog(
    currentEngine: SearchEngine,
    strings: AppStrings,
    onSelect: (SearchEngine) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.5.dp, AmberGold.copy(alpha = 0.85f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = AmberGold)
                    Text(
                        text = strings.selectSearchEngineTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = CrispPearl
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SearchEngine.entries.forEach { engine ->
                                val selected = engine == currentEngine
                                TvFocusCard(
                                    onClick = { onSelect(engine) },
                                    focusBorderColor = if (selected) EmeraldUsb else AmberGold,
                                    containerColor = if (selected) EmeraldUsbContainer.copy(alpha = 0.65f) else CharcoalGlass,
                                    contentPadding = PaddingValues(12.dp),
                                    modifier = Modifier
                                        .width(172.dp)
                                        .testTag("search_engine_option_${engine.name.lowercase()}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        SiteFaviconLogo(
                                            urlOrDomain = engine.domain,
                                            title = engine.label,
                                            accentColor = if (selected) EmeraldUsb else AmberGold,
                                            size = 34.dp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = engine.label,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = CrispPearl,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = engine.domain,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MutedSlate,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = strings.activeBadge,
                                                tint = EmeraldUsb,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = onDismiss) { Text(strings.cancelLabel) }
                }
            }
        }
    }
}

@Composable
fun DetectedMediaDialog(
    mediaUrls: List<String>,
    strings: AppStrings,
    onDownloadMedia: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.5.dp, CyanWeb.copy(alpha = 0.85f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Movie, contentDescription = null, tint = CyanWeb)
                    Text(
                        text = strings.detectedMediaTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = CrispPearl
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(mediaUrls) { mediaUrl ->
                        TvFocusCard(
                            onClick = {
                                onDismiss()
                                onDownloadMedia(mediaUrl)
                            },
                            focusBorderColor = EmeraldUsb,
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = strings.downloadLinkToPendrive,
                                    tint = EmeraldUsb
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mediaUrl.substringAfterLast('/').substringBefore('?')
                                            .ifBlank { "media_stream" },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = CrispPearl,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = mediaUrl,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedSlate,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = onDismiss) { Text(strings.cancelLabel) }
                }
            }
        }
    }
}
