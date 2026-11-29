package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.db.BookmarkEntity
import com.example.data.db.DownloadStatus
import com.example.data.db.DownloadTaskEntity
import com.example.data.prefs.UserPreferences
import com.example.data.storage.UsbStorageManager
import com.example.data.storage.UsbStorageVolume
import com.example.ui.components.SiteFaviconLogo
import com.example.ui.components.TvActionPill
import com.example.ui.components.TvFocusCard
import com.example.ui.components.TvStorageStatusPill
import com.example.ui.strings.AppLanguage
import com.example.ui.strings.AppStrings
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CharcoalGlass
import com.example.ui.theme.CrispPearl
import com.example.ui.theme.CyanWeb
import com.example.ui.theme.EmeraldUsb
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SoftSilver

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    preferences: UserPreferences,
    storageVolumes: List<UsbStorageVolume>,
    isUsbConnected: Boolean,
    quickDials: List<BookmarkEntity>,
    recentDownloads: List<DownloadTaskEntity>,
    strings: AppStrings,
    onSearchOrOpenUrl: (String) -> Unit,
    onOpenStorageSettings: () -> Unit,
    onOpenManualDownloadDialog: () -> Unit,
    onOpenAddBookmarkDialog: () -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onOpenAllDownloads: () -> Unit,
    onToggleLanguage: (AppLanguage) -> Unit,
    onOpenSearchEnginePicker: () -> Unit,
    onVoiceSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    val primaryUsbVolume = storageVolumes.firstOrNull { it.isRemovable && it.isMounted }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val horizontalPad = if (maxWidth > 720.dp) 28.dp else 16.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = horizontalPad,
                end = horizontalPad,
                top = 20.dp,
                bottom = 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // Hero Header with TV Banner + Live USB Storage Pill
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_tv_banner_1795918874244),
                            contentDescription = strings.appTitle,
                            contentScale = ContentScale.Crop,
                            alpha = 0.34f,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            ObsidianBg.copy(alpha = 0.94f),
                                            ObsidianBg.copy(alpha = 0.72f),
                                            ObsidianBg.copy(alpha = 0.88f)
                                        )
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.appTitle,
                                        style = MaterialTheme.typography.displaySmall,
                                        color = CrispPearl
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = strings.appSubtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SoftSilver
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TvActionPill(
                                        label = if (preferences.appLanguage == AppLanguage.BN) "English" else "বাংলা",
                                        icon = Icons.Filled.Translate,
                                        onClick = {
                                            val next = if (preferences.appLanguage == AppLanguage.BN) {
                                                AppLanguage.EN
                                            } else {
                                                AppLanguage.BN
                                            }
                                            onToggleLanguage(next)
                                        },
                                        modifier = Modifier.testTag("home_language_toggle")
                                    )
                                }
                            }

                            // Storage & URL Omni Bar row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TvStorageStatusPill(
                                    storageLabel = buildStorageDisplayLabel(preferences, primaryUsbVolume, strings),
                                    storageType = preferences.activeStorageType,
                                    isUsbConnected = isUsbConnected,
                                    strings = strings,
                                    onClick = onOpenStorageSettings,
                                    modifier = Modifier.weight(1f)
                                )

                                TvActionPill(
                                    label = strings.newUrlDownload,
                                    icon = Icons.Filled.AddLink,
                                    accentColor = CyanWeb,
                                    onClick = onOpenManualDownloadDialog,
                                    modifier = Modifier.testTag("home_manual_download_btn")
                                )
                            }

                            // Search / Website Address Input with Search Engine Switcher & Voice Mic
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = ObsidianBg.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(onClick = onOpenSearchEnginePicker)
                                        .testTag("home_search_engine_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        SiteFaviconLogo(
                                            urlOrDomain = preferences.searchEngine.domain,
                                            title = preferences.searchEngine.label,
                                            accentColor = AmberGold,
                                            size = 28.dp
                                        )
                                        Text(
                                            text = preferences.searchEngine.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = CrispPearl,
                                            maxLines = 1
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.ExpandMore,
                                            contentDescription = strings.searchEngineTitle,
                                            tint = AmberGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    placeholder = {
                                        Text(strings.searchOrUrlHint, color = MutedSlate)
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Search,
                                            contentDescription = null,
                                            tint = AmberGold
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                    keyboardActions = KeyboardActions(
                                        onGo = {
                                            onSearchOrOpenUrl(query)
                                        }
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = AmberGold,
                                        unfocusedBorderColor = HairlineBorder,
                                        focusedContainerColor = ObsidianBg.copy(alpha = 0.85f),
                                        unfocusedContainerColor = ObsidianBg.copy(alpha = 0.7f),
                                        focusedTextColor = CrispPearl,
                                        unfocusedTextColor = CrispPearl
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_url_input")
                                )

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = ObsidianBg.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, CyanWeb.copy(alpha = 0.5f)),
                                    modifier = Modifier.size(54.dp)
                                ) {
                                    IconButton(
                                        onClick = onVoiceSearch,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("home_voice_search_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Mic,
                                            contentDescription = strings.voiceSearchLabel,
                                            tint = CyanWeb
                                        )
                                    }
                                }

                                Button(
                                    onClick = { onSearchOrOpenUrl(query) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AmberGold,
                                        contentColor = ObsidianBg
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 16.dp),
                                    modifier = Modifier.testTag("home_go_btn")
                                ) {
                                    Text(strings.goButton, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = strings.goButton,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick Dial Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.quickDialTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = CrispPearl
                        )
                        TvActionPill(
                            label = strings.addBookmark,
                            icon = Icons.Filled.Add,
                            onClick = onOpenAddBookmarkDialog,
                            modifier = Modifier.testTag("home_add_bookmark_btn")
                        )
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        quickDials.forEach { bookmark ->
                            val accent = Color(bookmark.accentHex)
                            TvFocusCard(
                                onClick = { onSearchOrOpenUrl(bookmark.url) },
                                modifier = Modifier
                                    .width(196.dp)
                                    .testTag("quick_dial_${bookmark.id}"),
                                focusBorderColor = accent,
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SiteFaviconLogo(
                                        urlOrDomain = bookmark.url,
                                        title = bookmark.title,
                                        accentColor = accent,
                                        size = 40.dp
                                    )
                                    IconButton(
                                        onClick = { onDeleteBookmark(bookmark.id) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = strings.deleteAction,
                                            tint = MutedSlate,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = bookmark.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CrispPearl,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = bookmark.url.removePrefix("https://").removePrefix("http://"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Recent Downloads Strip
            if (recentDownloads.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.recentDownloads,
                                style = MaterialTheme.typography.headlineSmall,
                                color = CrispPearl
                            )
                            TextButton(onClick = onOpenAllDownloads) {
                                Text(strings.viewAll, color = AmberGold)
                            }
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(recentDownloads.take(6), key = { it.id }) { task ->
                                RecentDownloadMiniCard(
                                    task = task,
                                    onClick = onOpenAllDownloads
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentDownloadMiniCard(
    task: DownloadTaskEntity,
    onClick: () -> Unit
) {
    val isDone = task.status == DownloadStatus.COMPLETED.name
    val progress = if (task.totalBytes > 0) {
        (task.bytesDownloaded.toFloat() / task.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    TvFocusCard(
        onClick = onClick,
        modifier = Modifier.width(260.dp),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(
                        if (isDone) EmeraldUsb.copy(alpha = 0.18f) else AmberGold.copy(alpha = 0.18f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Filled.Download,
                    contentDescription = null,
                    tint = if (isDone) EmeraldUsb else AmberGold,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.fileName,
                    style = MaterialTheme.typography.titleSmall,
                    color = CrispPearl,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = task.destinationLabel.ifBlank { "Storage" },
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldUsb,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        if (!isDone && task.totalBytes > 0) {
            LinearProgressIndicator(
                progress = { progress },
                color = AmberGold,
                trackColor = CharcoalGlass,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        } else {
            Text(
                text = UsbStorageManager.formatBytes(task.bytesDownloaded),
                style = MaterialTheme.typography.labelMedium,
                color = MutedSlate
            )
        }
    }
}

private fun buildStorageDisplayLabel(
    preferences: UserPreferences,
    usbVolume: UsbStorageVolume?,
    strings: AppStrings
): String {
    val base = preferences.activeStorageLabel
    return if (usbVolume != null && usbVolume.totalBytes > 0) {
        val free = UsbStorageManager.formatBytes(usbVolume.freeBytes)
        val total = UsbStorageManager.formatBytes(usbVolume.totalBytes)
        "$base • ${String.format(strings.freeSpaceFormat, free, total)}"
    } else {
        base
    }
}
