package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val NeonDriftColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = DeepSpaceBg,
    primaryContainer = SpaceSurfaceVariant,
    onPrimaryContainer = NeonCyan,
    secondary = NeonMagenta,
    onSecondary = TextPrimary,
    secondaryContainer = SpaceSurfaceVariant,
    onSecondaryContainer = NeonMagenta,
    tertiary = CyberGold,
    onTertiary = DeepSpaceBg,
    background = DeepSpaceBg,
    onBackground = TextPrimary,
    surface = SpaceSurface,
    onSurface = TextPrimary,
    surfaceVariant = SpaceSurfaceVariant,
    onSurfaceVariant = TextMuted,
    error = DangerCoral,
    onError = TextPrimary
)

@Composable
fun NeonDriftTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NeonDriftColorScheme,
        typography = Typography,
        content = content
    )
}
