package com.krishnalatwal.parkease.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Deep green + warm off-white + amber accent (carried from Krishna's MenuQR palette family).
private val Green = Color(0xFF14532D)
private val GreenDark = Color(0xFF0B3D20)
private val Amber = Color(0xFFF59E0B)
private val Paper = Color(0xFFF7F9F7)
private val Ink = Color(0xFF1A2420)

private val LightColors = lightColorScheme(
    primary = Green,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9EBDD),
    onPrimaryContainer = GreenDark,
    secondary = Amber,
    onSecondary = Ink,
    background = Paper,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE7EEE8),
    onSurfaceVariant = Color(0xFF43534A)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7FC98F),
    onPrimary = GreenDark,
    primaryContainer = GreenDark,
    onPrimaryContainer = Color(0xFFD9EBDD),
    secondary = Amber,
    onSecondary = Ink,
    background = Color(0xFF101613),
    onBackground = Color(0xFFE4EDE6),
    surface = Color(0xFF18201B),
    onSurface = Color(0xFFE4EDE6),
    surfaceVariant = Color(0xFF232E27),
    onSurfaceVariant = Color(0xFFB9C8BE)
)

@Composable
fun ParkEaseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}
