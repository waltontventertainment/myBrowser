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
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.prefs.UserPreferences
import com.example.data.storage.DriveFileItem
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
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianSurface
import java.text.DateFormat
import java.util.Date
import java.util.Locale

private enum class FileCategoryFilter {
    ALL,
    VIDEO,
    AUDIO,
    DOCS,
    ARCHIVES
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UsbFilesScreen(
    files: List<DriveFileItem>,
    isScanning: Boolean,
    preferences: UserPreferences,
    isUsbConnected: Boolean,
    strings: AppStrings,
    onRefresh: () -> Unit,
    onOpenStorageSettings: () -> Unit,
    onOpenFile: (DriveFileItem) -> Unit,
    onDeleteFile: (DriveFileItem) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var category by remember { mutableStateOf(FileCategoryFilter.ALL) }

    val filteredFiles = remember(files, category) {
        when (category) {
            FileCategoryFilter.ALL -> files
            FileCategoryFilter.VIDEO -> files.filter {
                it.mimeType.startsWith("video/") || hasExt(it.name, "mp4", "mkv", "avi", "mov", "webm")
            }
            FileCategoryFilter.AUDIO -> files.filter {
                it.mimeType.startsWith("audio/") || hasExt(it.name, "mp3", "aac", "flac", "wav", "m4a")
            }
            FileCategoryFilter.DOCS -> files.filter {
                it.mimeType.startsWith("text/") || it.mimeType.contains("pdf") ||
                    hasExt(it.name, "pdf", "doc", "docx", "txt", "epub")
            }
            FileCategoryFilter.ARCHIVES -> files.filter {
                hasExt(it.name, "apk", "zip", "rar", "7z", "tar", "gz")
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
                        text = strings.usbFilesTitle,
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
                    label = strings.refreshDrives,
                    icon = Icons.Filled.Refresh,
                    accentColor = AmberGold,
                    onClick = onRefresh,
                    modifier = Modifier.testTag("usb_files_refresh_btn")
                )
            }
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TvActionPill(
                    label = "${strings.filterAll} (${files.size})",
                    selected = category == FileCategoryFilter.ALL,
                    onClick = { category = FileCategoryFilter.ALL }
                )
                TvActionPill(
                    label = strings.filterVideo,
                    icon = Icons.Filled.Movie,
                    selected = category == FileCategoryFilter.VIDEO,
                    accentColor = AmberGold,
                    onClick = { category = FileCategoryFilter.VIDEO }
                )
                TvActionPill(
                    label = strings.filterAudio,
                    icon = Icons.Filled.AudioFile,
                    selected = category == FileCategoryFilter.AUDIO,
                    accentColor = CyanWeb,
                    onClick = { category = FileCategoryFilter.AUDIO }
                )
                TvActionPill(
                    label = strings.filterDocs,
                    icon = Icons.Filled.Description,
                    selected = category == FileCategoryFilter.DOCS,
                    accentColor = EmeraldUsb,
                    onClick = { category = FileCategoryFilter.DOCS }
                )
                TvActionPill(
                    label = strings.filterArchives,
                    icon = Icons.Filled.Archive,
                    selected = category == FileCategoryFilter.ARCHIVES,
                    onClick = { category = FileCategoryFilter.ARCHIVES }
                )
            }
        }

        if (isScanning) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = AmberGold)
                }
            }
        } else if (filteredFiles.isEmpty()) {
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
                                imageVector = Icons.Filled.FolderOpen,
                                contentDescription = null,
                                tint = AmberGold,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Text(
                            text = strings.noFilesTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = CrispPearl
                        )
                        Text(
                            text = strings.noFilesHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSlate
                        )
                        TvActionPill(
                            label = strings.setupPendriveNow,
                            selected = true,
                            onClick = onOpenStorageSettings
                        )
                    }
                }
            }
        } else {
            items(filteredFiles, key = { it.id }) { file ->
                DriveFileRowCard(
                    item = file,
                    strings = strings,
                    onOpen = { onOpenFile(file) },
                    onDelete = { onDeleteFile(file) }
                )
            }
        }
    }
}

@Composable
private fun DriveFileRowCard(
    item: DriveFileItem,
    strings: AppStrings,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val icon = when {
        item.mimeType.startsWith("video/") || hasExt(item.name, "mp4", "mkv", "avi", "mov") -> Icons.Filled.Movie
        item.mimeType.startsWith("audio/") || hasExt(item.name, "mp3", "aac", "flac", "wav") -> Icons.Filled.AudioFile
        hasExt(item.name, "apk", "zip", "rar", "7z") -> Icons.Filled.Archive
        hasExt(item.name, "pdf", "doc", "docx", "txt") -> Icons.Filled.Description
        else -> Icons.Filled.InsertDriveFile
    }
    val dateLabel = remember(item.lastModified) {
        if (item.lastModified > 0) {
            DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                .format(Date(item.lastModified))
        } else {
            ""
        }
    }

    TvFocusCard(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(AmberGold.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = AmberGold)
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = CrispPearl
                )
                val folderPrefix = if (item.subfolderLabel.isNotBlank()) "${item.subfolderLabel} • " else ""
                Text(
                    text = "$folderPrefix${UsbStorageManager.formatBytes(item.sizeBytes)} • $dateLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlate
                )
            }

            TvActionPill(
                label = strings.openAction,
                icon = Icons.Filled.OpenInNew,
                accentColor = EmeraldUsb,
                onClick = onOpen
            )
            TvActionPill(
                label = strings.deleteAction,
                icon = Icons.Filled.DeleteOutline,
                accentColor = CoralAlert,
                onClick = onDelete
            )
        }
    }
}

private fun hasExt(fileName: String, vararg exts: String): Boolean {
    val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
    return exts.any { it == ext }
}
