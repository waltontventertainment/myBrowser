package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.browser.PendingDownloadInfo
import com.example.data.db.StorageDestinationType
import com.example.data.storage.UsbStorageManager
import com.example.ui.strings.AppStrings
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldContainer
import com.example.ui.theme.CharcoalGlass
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CrispPearl
import com.example.ui.theme.EmeraldUsb
import com.example.ui.theme.EmeraldUsbContainer
import com.example.ui.theme.FocusedCardSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SoftSilver

enum class AppDestination(val route: String) {
    HOME("home"),
    BROWSER("browser"),
    DOWNLOADS("downloads"),
    USB_FILES("usb_files"),
    SETTINGS("settings")
}

@Composable
fun TvFocusCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = CharcoalGlass,
    focusedColor: Color = FocusedCardSurface,
    focusBorderColor: Color = AmberGold,
    unfocusedBorderColor: Color = HairlineBorder,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.035f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tvCardScale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isFocused) focusedColor else containerColor,
        label = "tvCardBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) focusBorderColor else unfocusedBorderColor,
        label = "tvCardBorder"
    )

    Surface(
        modifier = modifier
            .scale(scale)
            .minimumInteractiveComponentSize()
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = androidx.compose.material3.ripple(color = AmberGold),
                onClick = onClick
            ),
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        border = BorderStroke(if (isFocused) 2.5.dp else 1.dp, borderColor),
        tonalElevation = if (isFocused) 8.dp else 2.dp
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun TvActionPill(
    label: String,
    icon: ImageVector? = null,
    selected: Boolean = false,
    accentColor: Color = AmberGold,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.05f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pillScale"
    )
    val bg = when {
        selected -> accentColor.copy(alpha = 0.2f)
        isFocused -> FocusedCardSurface
        else -> CharcoalGlass
    }
    val border = when {
        isFocused -> AmberGold
        selected -> accentColor
        else -> HairlineBorder
    }

    Surface(
        modifier = modifier
            .scale(scale)
            .minimumInteractiveComponentSize()
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(if (isFocused) 2.dp else 1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected || isFocused) accentColor else SoftSilver,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected || isFocused) CrispPearl else SoftSilver,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TvStorageStatusPill(
    storageLabel: String,
    storageType: StorageDestinationType,
    isUsbConnected: Boolean,
    strings: AppStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isUsbTarget = storageType != StorageDestinationType.INTERNAL
    val badgeColor = when {
        isUsbTarget && isUsbConnected -> EmeraldUsb
        isUsbTarget && !isUsbConnected -> CoralAlert
        else -> AmberGold
    }
    val statusText = when {
        isUsbTarget && isUsbConnected -> strings.usbStatusConnected
        isUsbTarget && !isUsbConnected -> strings.usbStatusDisconnected
        else -> strings.usbStatusNotSelected
    }
    val icon = if (isUsbTarget && !isUsbConnected) Icons.Filled.WarningAmber else Icons.Filled.Usb

    TvFocusCard(
        onClick = onClick,
        modifier = modifier.testTag("storage_status_pill"),
        containerColor = if (isUsbTarget && isUsbConnected) EmeraldUsbContainer.copy(alpha = 0.45f) else CharcoalGlass,
        focusBorderColor = badgeColor,
        unfocusedBorderColor = badgeColor.copy(alpha = 0.55f),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(badgeColor.copy(alpha = 0.18f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = statusText,
                    tint = badgeColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor,
                    maxLines = 1
                )
                Text(
                    text = storageLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = CrispPearl,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun TvNavigationRail(
    currentRoute: String,
    activeDownloadCount: Int,
    strings: AppStrings,
    onNavigate: (AppDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        Triple(AppDestination.HOME, strings.navHome, Icons.Filled.Home to Icons.Outlined.Home),
        Triple(AppDestination.BROWSER, strings.navBrowser, Icons.Filled.Language to Icons.Outlined.Language),
        Triple(AppDestination.DOWNLOADS, strings.navDownloads, Icons.Filled.Download to Icons.Outlined.Download),
        Triple(AppDestination.USB_FILES, strings.navUsbFiles, Icons.Filled.FolderOpen to Icons.Outlined.FolderOpen),
        Triple(AppDestination.SETTINGS, strings.navSettings, Icons.Filled.Settings to Icons.Outlined.Settings)
    )

    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(96.dp)
            .background(ObsidianSurface)
            .border(width = 1.dp, color = HairlineBorder)
            .padding(vertical = 18.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .background(AmberGoldContainer, RoundedCornerShape(14.dp))
                .border(1.dp, AmberGold.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Usb,
                contentDescription = strings.appTitle,
                tint = AmberGold,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))

        items.forEach { (dest, label, icons) ->
            val selected = currentRoute == dest.route
            var isFocused by remember { mutableStateOf(false) }
            val scale by animateFloatAsState(
                targetValue = if (isFocused) 1.06f else 1f,
                label = "railItemScale"
            )
            val bg = when {
                selected -> AmberGoldContainer
                isFocused -> FocusedCardSurface
                else -> Color.Transparent
            }
            val border = if (isFocused) AmberGold else if (selected) AmberGold.copy(alpha = 0.4f) else Color.Transparent

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .scale(scale)
                    .minimumInteractiveComponentSize()
                    .testTag("nav_${dest.route}")
                    .clip(RoundedCornerShape(14.dp))
                    .background(bg)
                    .border(1.5.dp, border, RoundedCornerShape(14.dp))
                    .onFocusChanged { isFocused = it.isFocused }
                    .focusable()
                    .clickable { onNavigate(dest) }
                    .padding(vertical = 10.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                BadgedBox(
                    badge = {
                        if (dest == AppDestination.DOWNLOADS && activeDownloadCount > 0) {
                            Badge(containerColor = AmberGold, contentColor = ObsidianBg) {
                                Text(activeDownloadCount.toString())
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (selected) icons.first else icons.second,
                        contentDescription = label,
                        tint = if (selected || isFocused) AmberGold else SoftSilver,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected || isFocused) CrispPearl else MutedSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ConfirmDownloadDialog(
    info: PendingDownloadInfo,
    activeStorageLabel: String,
    activeStorageType: StorageDestinationType,
    isUsbConnected: Boolean,
    strings: AppStrings,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (editedFileName: String, useInternalOverride: Boolean?) -> Unit
) {
    var fileName by remember(info) { mutableStateOf(info.suggestedFileName) }
    var saveToInternalInstead by remember(info) { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.5.dp, AmberGold.copy(alpha = 0.7f))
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
                            .size(42.dp)
                            .background(AmberGoldContainer, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            tint = AmberGold
                        )
                    }
                    Column {
                        Text(
                            text = strings.confirmDownloadTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = CrispPearl
                        )
                        Text(
                            text = info.url,
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    label = { Text(strings.fileNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("confirm_download_filename")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.fileSizeLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                    Text(
                        text = if (info.contentLength > 0) {
                            UsbStorageManager.formatBytes(info.contentLength)
                        } else {
                            strings.unknownSize
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = CrispPearl
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CharcoalGlass,
                    border = BorderStroke(
                        1.dp,
                        if (isUsbConnected || activeStorageType == StorageDestinationType.INTERNAL) {
                            EmeraldUsb.copy(alpha = 0.6f)
                        } else {
                            CoralAlert
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.saveToLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlate
                            )
                            Text(
                                text = if (saveToInternalInstead) "TV Internal Downloads" else activeStorageLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (!saveToInternalInstead && isUsbConnected) EmeraldUsb else CrispPearl,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        TextButton(onClick = {
                            onDismiss()
                            onOpenSettings()
                        }) {
                            Text(strings.changePendriveFolder, color = AmberGold)
                        }
                    }
                }

                if (activeStorageType != StorageDestinationType.INTERNAL) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { saveToInternalInstead = !saveToInternalInstead }
                            .padding(vertical = 4.dp)
                    ) {
                        Checkbox(
                            checked = saveToInternalInstead,
                            onCheckedChange = { saveToInternalInstead = it }
                        )
                        Text(
                            text = strings.useInternalFallbackButton,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftSilver
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("cancel_download_dialog_btn")
                    ) {
                        Text(strings.cancelLabel)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = {
                            onConfirm(
                                fileName.trim(),
                                if (saveToInternalInstead) true else null
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberGold,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier.testTag("confirm_download_start_btn")
                    ) {
                        Text(strings.startDownload, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AddManualDownloadDialog(
    activeStorageLabel: String,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onStart: (url: String, customName: String) -> Unit
) {
    var url by remember { mutableStateOf("") }
    var customName by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.5.dp, AmberGold.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = strings.newUrlDownload,
                    style = MaterialTheme.typography.headlineSmall,
                    color = CrispPearl
                )
                Text(
                    text = "${strings.saveToLabel}: $activeStorageLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = EmeraldUsb
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(strings.pasteUrlHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("manual_download_url_input")
                )
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("${strings.fileNameLabel} (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("manual_download_name_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(onClick = onDismiss) {
                        Text(strings.cancelLabel)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        enabled = url.isNotBlank(),
                        onClick = { onStart(url, customName) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberGold,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier.testTag("manual_download_submit_btn")
                    ) {
                        Text(strings.startDownload, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AddBookmarkDialog(
    initialTitle: String,
    initialUrl: String,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (title: String, url: String, isQuickDial: Boolean) -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var url by remember { mutableStateOf(initialUrl) }
    var isQuickDial by remember { mutableStateOf(true) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(max = 500.dp).fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.5.dp, AmberGold.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.BookmarkAdd, contentDescription = null, tint = AmberGold)
                    Text(
                        text = strings.addBookmark,
                        style = MaterialTheme.typography.headlineSmall,
                        color = CrispPearl
                    )
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.titleLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(strings.urlLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { isQuickDial = !isQuickDial }
                ) {
                    Checkbox(checked = isQuickDial, onCheckedChange = { isQuickDial = it })
                    Text(strings.pinToHomeLabel, color = SoftSilver)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(onClick = onDismiss) { Text(strings.cancelLabel) }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        enabled = url.isNotBlank(),
                        onClick = { onSave(title, url, isQuickDial) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberGold,
                            contentColor = ObsidianBg
                        )
                    ) {
                        Text(strings.saveAction, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
