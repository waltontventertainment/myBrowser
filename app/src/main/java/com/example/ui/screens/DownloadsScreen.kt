package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.example.data.db.DownloadStatus
import com.example.data.db.DownloadTaskEntity
import com.example.data.db.StorageDestinationType
import com.example.data.prefs.UserPreferences
import com.example.data.storage.UsbStorageManager
import com.example.ui.components.TvActionPill
import com.example.ui.components.TvFocusCard
import com.example.ui.components.TvStorageStatusPill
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
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SoftSilver

private enum class DownloadFilter {
    ALL,
    ACTIVE,
    COMPLETED,
    FAILED
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DownloadsScreen(
    downloads: List<DownloadTaskEntity>,
    preferences: UserPreferences,
    isUsbConnected: Boolean,
    strings: AppStrings,
    onOpenManualDownloadDialog: () -> Unit,
    onOpenStorageSettings: () -> Unit,
    onPause: (Long) -> Unit,
    onResume: (Long) -> Unit,
    onCancel: (Long) -> Unit,
    onRetry: (Long) -> Unit,
    onOpenFile: (DownloadTaskEntity) -> Unit,
    onDelete: (DownloadTaskEntity) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var filter by remember { mutableStateOf(DownloadFilter.ALL) }

    val filtered = remember(downloads, filter) {
        when (filter) {
            DownloadFilter.ALL -> downloads
            DownloadFilter.ACTIVE -> downloads.filter {
                it.status == DownloadStatus.DOWNLOADING.name ||
                    it.status == DownloadStatus.QUEUED.name ||
                    it.status == DownloadStatus.PAUSED.name
            }
            DownloadFilter.COMPLETED -> downloads.filter { it.status == DownloadStatus.COMPLETED.name }
            DownloadFilter.FAILED -> downloads.filter {
                it.status == DownloadStatus.FAILED.name || it.status == DownloadStatus.CANCELLED.name
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.downloadsTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = CrispPearl
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    TvStorageStatusPill(
                        storageLabel = preferences.activeStorageLabel,
                        storageType = preferences.activeStorageType,
                        isUsbConnected = isUsbConnected,
                        strings = strings,
                        onClick = onOpenStorageSettings
                    )
                }

                TvActionPill(
                    label = strings.newUrlDownload,
                    icon = Icons.Filled.AddLink,
                    selected = true,
                    accentColor = AmberGold,
                    onClick = onOpenManualDownloadDialog,
                    modifier = Modifier.testTag("downloads_add_url_btn")
                )
            }
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TvActionPill(
                    label = "${strings.filterAll} (${downloads.size})",
                    selected = filter == DownloadFilter.ALL,
                    onClick = { filter = DownloadFilter.ALL }
                )
                TvActionPill(
                    label = strings.filterActive,
                    selected = filter == DownloadFilter.ACTIVE,
                    onClick = { filter = DownloadFilter.ACTIVE }
                )
                TvActionPill(
                    label = strings.filterCompleted,
                    selected = filter == DownloadFilter.COMPLETED,
                    accentColor = EmeraldUsb,
                    onClick = { filter = DownloadFilter.COMPLETED }
                )
                TvActionPill(
                    label = strings.filterFailed,
                    selected = filter == DownloadFilter.FAILED,
                    accentColor = CoralAlert,
                    onClick = { filter = DownloadFilter.FAILED }
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .background(CharcoalGlass, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = null,
                                tint = AmberGold,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Text(
                            text = strings.noDownloadsTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = CrispPearl
                        )
                        Text(
                            text = strings.noDownloadsHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSlate
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { task ->
                DownloadTaskCard(
                    task = task,
                    strings = strings,
                    onPause = { onPause(task.id) },
                    onResume = { onResume(task.id) },
                    onCancel = { onCancel(task.id) },
                    onRetry = { onRetry(task.id) },
                    onOpen = { onOpenFile(task) },
                    onDelete = { onDelete(task) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DownloadTaskCard(
    task: DownloadTaskEntity,
    strings: AppStrings,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val status = runCatching { DownloadStatus.valueOf(task.status) }.getOrDefault(DownloadStatus.QUEUED)
    val isUsbTarget = task.destinationType != StorageDestinationType.INTERNAL.name
    val statusColor = when (status) {
        DownloadStatus.COMPLETED -> EmeraldUsb
        DownloadStatus.DOWNLOADING -> AmberGold
        DownloadStatus.QUEUED -> CyanWeb
        DownloadStatus.PAUSED -> SoftSilver
        DownloadStatus.FAILED, DownloadStatus.CANCELLED -> CoralAlert
    }
    val statusText = when (status) {
        DownloadStatus.QUEUED -> strings.statusQueued
        DownloadStatus.DOWNLOADING -> strings.statusDownloading
        DownloadStatus.PAUSED -> strings.statusPaused
        DownloadStatus.COMPLETED -> strings.statusCompleted
        DownloadStatus.FAILED -> strings.statusFailed
        DownloadStatus.CANCELLED -> strings.statusCancelled
    }

    val progress = if (task.totalBytes > 0) {
        (task.bytesDownloaded.toFloat() / task.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    TvFocusCard(
        onClick = {
            if (status == DownloadStatus.COMPLETED) onOpen()
        },
        modifier = Modifier.fillMaxWidth().testTag("download_card_${task.id}"),
        focusBorderColor = statusColor,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(statusColor.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (status) {
                        DownloadStatus.COMPLETED -> Icons.Filled.CheckCircle
                        DownloadStatus.FAILED, DownloadStatus.CANCELLED -> Icons.Filled.ErrorOutline
                        else -> Icons.Filled.Download
                    },
                    contentDescription = statusText,
                    tint = statusColor
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.fileName,
                    style = MaterialTheme.typography.titleMedium,
                    color = CrispPearl,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isUsbTarget) EmeraldUsbContainer else CharcoalGlass
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Usb,
                                contentDescription = null,
                                tint = if (isUsbTarget) EmeraldUsb else SoftSilver,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = task.destinationLabel.ifBlank { "Storage" },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUsbTarget) EmeraldUsb else SoftSilver
                            )
                        }
                    }

                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                val downloadedStr = UsbStorageManager.formatBytes(task.bytesDownloaded)
                val totalStr = if (task.totalBytes > 0) UsbStorageManager.formatBytes(task.totalBytes) else "—"
                Text(
                    text = "$downloadedStr / $totalStr",
                    style = MaterialTheme.typography.labelMedium,
                    color = CrispPearl
                )
                if (status == DownloadStatus.DOWNLOADING && task.speedBytesPerSec > 0) {
                    Text(
                        text = "${UsbStorageManager.formatBytes(task.speedBytesPerSec)}/s",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberGold
                    )
                }
            }
        }

        if (status == DownloadStatus.DOWNLOADING || status == DownloadStatus.PAUSED || status == DownloadStatus.QUEUED) {
            Spacer(modifier = Modifier.height(12.dp))
            if (task.totalBytes > 0) {
                LinearProgressIndicator(
                    progress = { progress },
                    color = statusColor,
                    trackColor = ObsidianSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            } else if (status == DownloadStatus.DOWNLOADING) {
                LinearProgressIndicator(
                    color = statusColor,
                    trackColor = ObsidianSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }
        }

        if (!task.errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = task.errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = CoralAlert
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (status) {
                DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                    TvActionPill(
                        label = strings.pauseAction,
                        icon = Icons.Filled.Pause,
                        onClick = onPause
                    )
                    TvActionPill(
                        label = strings.cancelAction,
                        icon = Icons.Filled.Close,
                        accentColor = CoralAlert,
                        onClick = onCancel
                    )
                }
                DownloadStatus.PAUSED -> {
                    TvActionPill(
                        label = strings.resumeAction,
                        icon = Icons.Filled.PlayArrow,
                        accentColor = EmeraldUsb,
                        onClick = onResume
                    )
                    TvActionPill(
                        label = strings.cancelAction,
                        icon = Icons.Filled.Close,
                        accentColor = CoralAlert,
                        onClick = onCancel
                    )
                }
                DownloadStatus.COMPLETED -> {
                    TvActionPill(
                        label = strings.openAction,
                        icon = Icons.Filled.OpenInNew,
                        selected = true,
                        accentColor = EmeraldUsb,
                        onClick = onOpen
                    )
                }
                DownloadStatus.FAILED, DownloadStatus.CANCELLED -> {
                    TvActionPill(
                        label = strings.retryAction,
                        icon = Icons.Filled.Refresh,
                        accentColor = AmberGold,
                        onClick = onRetry
                    )
                }
            }
            TvActionPill(
                label = strings.deleteAction,
                icon = Icons.Filled.DeleteOutline,
                accentColor = CoralAlert,
                onClick = onDelete
            )
        }
    }
}
