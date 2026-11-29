package com.sonicresq.app.ui.theme

import androidx.compose.ui.graphics.Color

// SonicResQ dark palette: deep navy, cyan for "listening / safe", red for "SOS".
val Navy = Color(0xFF0A0F1C)
val NavySurface = Color(0xFF111827)
val NavyRaised = Color(0xFF172033)
val NavyOutline = Color(0xFF26324A)

val Cyan = Color(0xFF22D3EE)
val CyanDeep = Color(0xFF0E3A47)

val SosRed = Color(0xFFFF2D55)
val SosRedDeep = Color(0xFF3A1220)

val SafeGreen = Color(0xFF22C55E)
val SafeGreenDeep = Color(0xFF0F2E1E)

val Amber = Color(0xFFF59E0B)

val TextPrimary = Color(0xFFF1F5F9)
val TextMuted = Color(0xFF94A3B8)

/** Urgency 1..5 */
fun severityColor(level: Int): Color = when (level) {
    1 -> Color(0xFF22C55E)
    2 -> Color(0xFFA3E635)
    3 -> Color(0xFFFACC15)
    4 -> Color(0xFFFB923C)
    else -> SosRed
}

fun severityLabel(level: Int): String = when (level) {
    1 -> "LOW"
    2 -> "MODERATE"
    3 -> "SERIOUS"
    4 -> "HIGH"
    else -> "CRITICAL"
}
