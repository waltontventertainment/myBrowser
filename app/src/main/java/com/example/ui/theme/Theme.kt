package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CineDriveColorScheme = darkColorScheme(
    primary = AmberGold,
    onPrimary = ObsidianBg,
    primaryContainer = AmberGoldContainer,
    onPrimaryContainer = AmberGoldBright,
    secondary = CyanWeb,
    onSecondary = ObsidianBg,
    secondaryContainer = CyanWebContainer,
    onSecondaryContainer = CrispPearl,
    tertiary = EmeraldUsb,
    onTertiary = ObsidianBg,
    tertiaryContainer = EmeraldUsbContainer,
    onTertiaryContainer = CrispPearl,
    background = ObsidianBg,
    onBackground = CrispPearl,
    surface = ObsidianSurface,
    onSurface = CrispPearl,
    surfaceVariant = CharcoalGlass,
    onSurfaceVariant = SoftSilver,
    outline = HairlineBorder,
    outlineVariant = MutedSlate,
    error = CoralAlert,
    onError = CrispPearl,
    errorContainer = CoralAlertContainer,
    onErrorContainer = CrispPearl
)

private val CineDriveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CineDriveTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CineDriveColorScheme,
        typography = CineDriveTypography,
        shapes = CineDriveShapes,
        content = content
    )
}
