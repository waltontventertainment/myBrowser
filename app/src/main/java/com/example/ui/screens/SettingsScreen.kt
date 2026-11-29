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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.example.data.db.StorageDestinationType
import com.example.data.prefs.AdBlockStrictness
import com.example.data.prefs.RemoteNavMode
import com.example.data.prefs.SearchEngine
import com.example.data.prefs.UserAgentMode
import com.example.data.prefs.UserPreferences
import com.example.data.storage.UsbStorageManager
import com.example.data.storage.UsbStorageVolume
import com.example.data.storage.UsbWriteTestResult
import com.example.ui.components.ClearBrowsingDataDialog
import com.example.ui.components.TvActionPill
import com.example.ui.components.TvFocusCard
import com.example.ui.strings.AppLanguage
import com.example.ui.strings.AppStrings
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberGoldContainer
import com.example.ui.theme.CharcoalGlass
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralAlertContainer
import com.example.ui.theme.CrispPearl
import com.example.ui.theme.CyanWeb
import com.example.ui.theme.EmeraldUsb
import com.example.ui.theme.EmeraldUsbContainer
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SoftSilver

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    storageVolumes: List<UsbStorageVolume>,
    isUsbConnected: Boolean,
    usbWriteTestResult: UsbWriteTestResult?,
    isTestingUsb: Boolean,
    strings: AppStrings,
    onRefreshDrives: () -> Unit,
    onRunUsbWriteTest: () -> Unit,
    onPickSafFolder: (UsbStorageVolume?) -> Unit,
    onSelectAppUsbVolume: (UsbStorageVolume) -> Unit,
    onSelectInternalStorage: () -> Unit,
    onSetFallbackToInternal: (Boolean) -> Unit,
    onSetAutoSortSubfolders: (Boolean) -> Unit,
    onSetSearchEngine: (SearchEngine) -> Unit,
    onSetUserAgent: (UserAgentMode) -> Unit,
    onSetHomepageUrl: (String) -> Unit,
    onSetDefaultPageZoom: (Int) -> Unit,
    onSetForceDarkWeb: (Boolean) -> Unit,
    onSetHttpsOnly: (Boolean) -> Unit,
    onSetCookies: (Boolean) -> Unit,
    onSetThirdPartyCookies: (Boolean) -> Unit,
    onSetDoNotTrack: (Boolean) -> Unit,
    onSetSafeBrowsing: (Boolean) -> Unit,
    onSetAdBlockStrictness: (AdBlockStrictness) -> Unit,
    onSetCosmeticFiltering: (Boolean) -> Unit,
    onSetBlockPopups: (Boolean) -> Unit,
    onRemoveWhitelistedDomain: (String) -> Unit,
    onSetJavascript: (Boolean) -> Unit,
    onSetRemoteNavMode: (RemoteNavMode) -> Unit,
    onSetCursorSpeed: (Float) -> Unit,
    onSetChannelKeysScroll: (Boolean) -> Unit,
    onSetMediaKeysTabSwitch: (Boolean) -> Unit,
    onSetMaxConcurrentDownloads: (Int) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onClearBrowsingData: (history: Boolean, cache: Boolean, cookies: Boolean, formData: Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var showClearDataDialog by remember { mutableStateOf(false) }
    var homepageDraft by remember(preferences.homepageUrl) { mutableStateOf(preferences.homepageUrl) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Filled.Settings, contentDescription = null, tint = AmberGold, modifier = Modifier.size(30.dp))
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = CrispPearl
                )
            }
        }

        // 1. EXTERNAL USB PENDRIVE & DOWNLOAD LOCATION
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.5.dp, EmeraldUsb.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(EmeraldUsbContainer, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Usb, contentDescription = null, tint = EmeraldUsb)
                            }
                            Column {
                                Text(
                                    text = strings.storageSectionTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = CrispPearl
                                )
                                Text(
                                    text = strings.storageSectionDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SoftSilver
                                )
                            }
                        }

                        TvActionPill(
                            label = strings.refreshDrives,
                            icon = Icons.Filled.Refresh,
                            onClick = onRefreshDrives,
                            modifier = Modifier.testTag("settings_refresh_drives_btn")
                        )
                    }

                    // Active destination card + Test Write Access
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CharcoalGlass,
                        border = BorderStroke(1.dp, if (isUsbConnected) EmeraldUsb else AmberGold)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.activeSaveLocation,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedSlate
                                    )
                                    Text(
                                        text = preferences.activeStorageLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isUsbConnected) EmeraldUsb else AmberGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (preferences.activeStorageUri.isNotBlank()) {
                                        Text(
                                            text = preferences.activeStorageUri,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MutedSlate,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        val firstUsb = storageVolumes.firstOrNull { it.isRemovable && it.isMounted }
                                        onPickSafFolder(firstUsb)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AmberGold,
                                        contentColor = ObsidianBg
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.testTag("settings_pick_saf_folder_btn")
                                ) {
                                    Icon(Icons.Filled.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text(strings.pickSafFolderButton, fontWeight = FontWeight.Bold)
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TvActionPill(
                                    label = strings.testUsbWriteButton,
                                    icon = Icons.Filled.Speed,
                                    accentColor = CyanWeb,
                                    onClick = onRunUsbWriteTest,
                                    modifier = Modifier.testTag("settings_test_usb_write_btn")
                                )
                                if (isTestingUsb) {
                                    CircularProgressIndicator(
                                        color = AmberGold,
                                        modifier = Modifier.size(26.dp),
                                        strokeWidth = 2.5.dp
                                    )
                                } else if (usbWriteTestResult != null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (usbWriteTestResult.success) EmeraldUsbContainer else CoralAlertContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (usbWriteTestResult.success) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                                contentDescription = null,
                                                tint = if (usbWriteTestResult.success) EmeraldUsb else CoralAlert,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = if (usbWriteTestResult.success) {
                                                    String.format(strings.usbWriteSuccessFormat, usbWriteTestResult.latencyMs)
                                                } else {
                                                    String.format(
                                                        strings.usbWriteFailFormat,
                                                        usbWriteTestResult.errorReason ?: "Error"
                                                    )
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (usbWriteTestResult.success) EmeraldUsb else CoralAlert
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = strings.detectedDrivesTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = CrispPearl
                    )

                    storageVolumes.forEach { volume ->
                        DetectedDriveCard(
                            volume = volume,
                            isActive = (preferences.activeStorageUri.isNotBlank() &&
                                (preferences.activeStorageUri == volume.appExternalDirPath ||
                                    (volume.uuid != null && preferences.activeStorageUri.contains(volume.uuid, true)))) ||
                                (!volume.isRemovable && preferences.activeStorageType == StorageDestinationType.INTERNAL),
                            strings = strings,
                            onPickFolderOnDrive = { onPickSafFolder(volume) },
                            onUseDirectDrive = {
                                if (volume.isRemovable) onSelectAppUsbVolume(volume)
                                else onSelectInternalStorage()
                            }
                        )
                    }

                    SettingsToggleRow(
                        title = strings.autoSortSubfoldersTitle,
                        description = strings.autoSortSubfoldersDesc,
                        checked = preferences.autoSortUsbSubfolders,
                        onCheckedChange = onSetAutoSortSubfolders
                    )

                    SettingsToggleRow(
                        title = strings.fallbackToggleTitle,
                        description = strings.fallbackToggleDesc,
                        checked = preferences.fallbackToInternalIfUsbMissing,
                        onCheckedChange = onSetFallbackToInternal
                    )
                }
            }
        }

        // 2. CHROME-STYLE BROWSER & APPEARANCE
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = strings.browserSectionTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = CrispPearl
                    )

                    Text(text = strings.searchEngineTitle, style = MaterialTheme.typography.titleSmall, color = SoftSilver)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SearchEngine.entries.forEach { engine ->
                            TvActionPill(
                                label = engine.label,
                                selected = preferences.searchEngine == engine,
                                onClick = { onSetSearchEngine(engine) }
                            )
                        }
                    }

                    Text(text = strings.userAgentTitle, style = MaterialTheme.typography.titleSmall, color = SoftSilver)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TvActionPill(
                            label = strings.desktopUa,
                            selected = preferences.userAgentMode == UserAgentMode.TV_DESKTOP,
                            onClick = { onSetUserAgent(UserAgentMode.TV_DESKTOP) }
                        )
                        TvActionPill(
                            label = strings.tvUa,
                            selected = preferences.userAgentMode == UserAgentMode.ANDROID_TV,
                            onClick = { onSetUserAgent(UserAgentMode.ANDROID_TV) }
                        )
                        TvActionPill(
                            label = strings.mobileUa,
                            selected = preferences.userAgentMode == UserAgentMode.MOBILE,
                            onClick = { onSetUserAgent(UserAgentMode.MOBILE) }
                        )
                    }

                    Text(text = strings.homepageTitle, style = MaterialTheme.typography.titleSmall, color = SoftSilver)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = homepageDraft,
                            onValueChange = { homepageDraft = it },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AmberGold,
                                unfocusedBorderColor = HairlineBorder,
                                focusedContainerColor = CharcoalGlass,
                                unfocusedContainerColor = CharcoalGlass,
                                focusedTextColor = CrispPearl,
                                unfocusedTextColor = CrispPearl
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        TvActionPill(
                            label = strings.saveAction,
                            icon = Icons.Filled.Save,
                            selected = true,
                            onClick = { onSetHomepageUrl(homepageDraft) }
                        )
                    }

                    Text(text = strings.pageZoomTitle, style = MaterialTheme.typography.titleSmall, color = SoftSilver)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(75, 100, 115, 130, 150).forEach { zoom ->
                            TvActionPill(
                                label = "$zoom%",
                                selected = preferences.defaultPageZoom == zoom,
                                accentColor = CyanWeb,
                                onClick = { onSetDefaultPageZoom(zoom) }
                            )
                        }
                    }

                    SettingsToggleRow(
                        title = strings.forceDarkWebTitle,
                        description = strings.forceDarkWebDesc,
                        checked = preferences.forceDarkWeb,
                        onCheckedChange = onSetForceDarkWeb
                    )

                    SettingsToggleRow(
                        title = strings.jsTitle,
                        description = strings.jsDesc,
                        checked = preferences.javascriptEnabled,
                        onCheckedChange = onSetJavascript
                    )
                }
            }
        }

        // 3. CHROME PRIVACY & SECURITY
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, CyanWeb.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = CyanWeb)
                        Text(
                            text = strings.privacySectionTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = CrispPearl
                        )
                    }

                    SettingsToggleRow(
                        title = strings.httpsOnlyTitle,
                        description = strings.httpsOnlyDesc,
                        checked = preferences.httpsOnlyMode,
                        onCheckedChange = onSetHttpsOnly
                    )
                    SettingsToggleRow(
                        title = strings.cookiesTitle,
                        description = strings.cookiesDesc,
                        checked = preferences.cookiesEnabled,
                        onCheckedChange = onSetCookies
                    )
                    SettingsToggleRow(
                        title = strings.thirdPartyCookiesTitle,
                        description = "",
                        checked = preferences.thirdPartyCookiesEnabled,
                        onCheckedChange = onSetThirdPartyCookies
                    )
                    SettingsToggleRow(
                        title = strings.doNotTrackTitle,
                        description = "",
                        checked = preferences.doNotTrackEnabled,
                        onCheckedChange = onSetDoNotTrack
                    )
                    SettingsToggleRow(
                        title = strings.safeBrowsingTitle,
                        description = "",
                        checked = preferences.safeBrowsingEnabled,
                        onCheckedChange = onSetSafeBrowsing
                    )

                    TvActionPill(
                        label = strings.clearBrowserDataButton,
                        icon = Icons.Filled.DeleteSweep,
                        accentColor = CoralAlert,
                        onClick = { showClearDataDialog = true },
                        modifier = Modifier.testTag("settings_clear_data_btn")
                    )
                }
            }
        }

        // 4. ADVANCED 3-LAYER AD-BLOCK SHIELD
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = AmberGold)
                        Text(
                            text = strings.adBlockSectionTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = CrispPearl
                        )
                    }

                    Text(text = strings.adBlockStrictnessTitle, style = MaterialTheme.typography.titleSmall, color = SoftSilver)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TvActionPill(
                            label = strings.strictnessOff,
                            selected = preferences.adBlockStrictness == AdBlockStrictness.OFF,
                            accentColor = CoralAlert,
                            onClick = { onSetAdBlockStrictness(AdBlockStrictness.OFF) }
                        )
                        TvActionPill(
                            label = strings.strictnessStandard,
                            selected = preferences.adBlockStrictness == AdBlockStrictness.STANDARD,
                            accentColor = EmeraldUsb,
                            onClick = { onSetAdBlockStrictness(AdBlockStrictness.STANDARD) }
                        )
                        TvActionPill(
                            label = strings.strictnessAggressive,
                            selected = preferences.adBlockStrictness == AdBlockStrictness.AGGRESSIVE,
                            accentColor = AmberGold,
                            onClick = { onSetAdBlockStrictness(AdBlockStrictness.AGGRESSIVE) }
                        )
                    }

                    SettingsToggleRow(
                        title = strings.cosmeticFilterTitle,
                        description = strings.cosmeticFilterDesc,
                        checked = preferences.cosmeticFilteringEnabled,
                        onCheckedChange = onSetCosmeticFiltering
                    )
                    SettingsToggleRow(
                        title = strings.popupBlockerTitle,
                        description = strings.popupBlockerDesc,
                        checked = preferences.blockPopupsEnabled,
                        onCheckedChange = onSetBlockPopups
                    )

                    if (preferences.whitelistedDomains.isNotEmpty()) {
                        Text(
                            text = strings.whitelistedSitesTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = SoftSilver
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            preferences.whitelistedDomains.forEach { domain ->
                                TvActionPill(
                                    label = domain,
                                    icon = Icons.Filled.Close,
                                    accentColor = AmberGold,
                                    onClick = { onRemoveWhitelistedDomain(domain) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. PRO TV REMOTE, DOWNLOAD ENGINE & LANGUAGE
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = strings.remoteSectionTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = CrispPearl
                    )

                    Text(text = strings.defaultRemoteModeTitle, style = MaterialTheme.typography.titleSmall, color = SoftSilver)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TvActionPill(
                            label = strings.remoteModeCursor,
                            icon = Icons.Filled.Mouse,
                            selected = preferences.remoteNavMode == RemoteNavMode.CURSOR,
                            onClick = { onSetRemoteNavMode(RemoteNavMode.CURSOR) }
                        )
                        TvActionPill(
                            label = strings.remoteModeScroll,
                            selected = preferences.remoteNavMode == RemoteNavMode.FAST_SCROLL,
                            accentColor = CyanWeb,
                            onClick = { onSetRemoteNavMode(RemoteNavMode.FAST_SCROLL) }
                        )
                        TvActionPill(
                            label = strings.remoteModeDpad,
                            selected = preferences.remoteNavMode == RemoteNavMode.DPAD_FOCUS,
                            onClick = { onSetRemoteNavMode(RemoteNavMode.DPAD_FOCUS) }
                        )
                    }

                    Text(text = strings.cursorSpeedTitle, style = MaterialTheme.typography.titleSmall, color = SoftSilver)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TvActionPill(
                            label = strings.speedSlow,
                            icon = Icons.Filled.Mouse,
                            selected = preferences.cursorSpeed < 0.9f,
                            onClick = { onSetCursorSpeed(0.75f) }
                        )
                        TvActionPill(
                            label = strings.speedNormal,
                            icon = Icons.Filled.Mouse,
                            selected = preferences.cursorSpeed in 0.9f..1.4f,
                            onClick = { onSetCursorSpeed(1.2f) }
                        )
                        TvActionPill(
                            label = strings.speedFast,
                            icon = Icons.Filled.Mouse,
                            selected = preferences.cursorSpeed > 1.4f,
                            onClick = { onSetCursorSpeed(1.85f) }
                        )
                    }

                    SettingsToggleRow(
                        title = strings.channelScrollTitle,
                        description = strings.channelScrollDesc,
                        checked = preferences.channelKeysScrollEnabled,
                        onCheckedChange = onSetChannelKeysScroll
                    )
                    SettingsToggleRow(
                        title = strings.mediaTabSwitchTitle,
                        description = strings.mediaTabSwitchDesc,
                        checked = preferences.mediaKeysSwitchTabsEnabled,
                        onCheckedChange = onSetMediaKeysTabSwitch
                    )

                    Text(text = strings.concurrentDownloadsTitle, style = MaterialTheme.typography.titleSmall, color = SoftSilver)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(1, 2, 3).forEach { count ->
                            TvActionPill(
                                label = "$count",
                                selected = preferences.maxConcurrentDownloads == count,
                                accentColor = CyanWeb,
                                onClick = { onSetMaxConcurrentDownloads(count) }
                            )
                        }
                    }

                    Text(text = strings.languageTitle, style = MaterialTheme.typography.titleSmall, color = SoftSilver)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            TvActionPill(
                                label = lang.displayName,
                                icon = Icons.Filled.Translate,
                                selected = preferences.appLanguage == lang,
                                accentColor = AmberGold,
                                onClick = { onSetLanguage(lang) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearDataDialog) {
        ClearBrowsingDataDialog(
            strings = strings,
            onClear = onClearBrowsingData,
            onDismiss = { showClearDataDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetectedDriveCard(
    volume: UsbStorageVolume,
    isActive: Boolean,
    strings: AppStrings,
    onPickFolderOnDrive: () -> Unit,
    onUseDirectDrive: () -> Unit
) {
    val accent = if (volume.isRemovable) EmeraldUsb else CyanWeb
    val usedRatio = if (volume.totalBytes > 0) {
        ((volume.totalBytes - volume.freeBytes).toFloat() / volume.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    TvFocusCard(
        onClick = {
            if (volume.isRemovable) onPickFolderOnDrive() else onUseDirectDrive()
        },
        modifier = Modifier.fillMaxWidth(),
        focusBorderColor = accent,
        unfocusedBorderColor = if (isActive) accent else HairlineBorder,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(accent.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (volume.isRemovable) Icons.Filled.Usb else Icons.Filled.SdStorage,
                    contentDescription = null,
                    tint = accent
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = volume.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = CrispPearl
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accent.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = if (volume.isRemovable) strings.usbDriveBadge else strings.internalBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    if (isActive) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = AmberGoldContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = AmberGold, modifier = Modifier.size(12.dp))
                                Text(
                                    text = strings.activeBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberGold
                                )
                            }
                        }
                    }
                }

                if (volume.totalBytes > 0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = String.format(
                            strings.freeSpaceFormat,
                            UsbStorageManager.formatBytes(volume.freeBytes),
                            UsbStorageManager.formatBytes(volume.totalBytes)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = SoftSilver
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { usedRatio },
                        color = accent,
                        trackColor = ObsidianSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (volume.isRemovable) {
                TvActionPill(
                    label = strings.pickSafFolderButton,
                    icon = Icons.Filled.FolderSpecial,
                    accentColor = AmberGold,
                    onClick = onPickFolderOnDrive
                )
                if (volume.appExternalDirPath != null) {
                    TvActionPill(
                        label = strings.useAppUsbFolderButton,
                        icon = Icons.Filled.Usb,
                        selected = isActive,
                        accentColor = EmeraldUsb,
                        onClick = onUseDirectDrive
                    )
                }
            } else {
                TvActionPill(
                    label = strings.useInternalFallbackButton,
                    icon = Icons.Filled.SdStorage,
                    selected = isActive,
                    accentColor = CyanWeb,
                    onClick = onUseDirectDrive
                )
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = CrispPearl)
            if (description.isNotBlank()) {
                Text(text = description, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBg,
                checkedTrackColor = AmberGold
            )
        )
    }
}
