package com.sonicresq.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

// Always dark: easier on the eyes at night and saves battery in an emergency.
private val SonicResQColors = darkColorScheme(
    primary = Cyan,
    onPrimary = Navy,
    primaryContainer = CyanDeep,
    onPrimaryContainer = Cyan,
    secondary = SosRed,
    onSecondary = TextPrimary,
    secondaryContainer = SosRedDeep,
    onSecondaryContainer = TextPrimary,
    error = SosRed,
    background = Navy,
    onBackground = TextPrimary,
    surface = NavySurface,
    onSurface = TextPrimary,
    surfaceVariant = NavyRaised,
    onSurfaceVariant = TextMuted,
    outline = NavyOutline
)

@Composable
fun SonicResQTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SonicResQColors,
        typography = Typography,
        content = content
    )
}
