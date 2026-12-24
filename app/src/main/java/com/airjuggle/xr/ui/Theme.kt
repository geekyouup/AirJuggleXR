package com.airjuggle.xr.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object XrPalette {
    val Background = Color(0xFF06090F)
    val PanelSurface = Color(0xD90E1522)
    val PanelSurfaceElevated = Color(0xE6172235)
    val PanelBorder = Color(0x4438BDF8)
    val CyanLeft = Color(0xFF00E5FF)
    val AmberRight = Color(0xFFFFAD29)
    val CoralAccent = Color(0xFFFF5E5B)
    val GoldHighlight = Color(0xFFFFCA28)
    val VioletAccent = Color(0xFFC084FC)
    val MintBeginner = Color(0xFF34D399)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
}

private val AirJuggleColorScheme = darkColorScheme(
    primary = XrPalette.CyanLeft,
    onPrimary = Color(0xFF03151B),
    secondary = XrPalette.AmberRight,
    onSecondary = Color(0xFF1F1300),
    tertiary = XrPalette.CoralAccent,
    background = XrPalette.Background,
    onBackground = XrPalette.TextPrimary,
    surface = XrPalette.PanelSurface,
    onSurface = XrPalette.TextPrimary,
    surfaceVariant = XrPalette.PanelSurfaceElevated,
    onSurfaceVariant = XrPalette.TextSecondary,
    outline = XrPalette.PanelBorder
)

@Composable
fun AirJuggleTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AirJuggleColorScheme,
        content = content
    )
}
