package com.codexo.notes.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.codexo.notes.data.ThemeMode

// Terracotta is the margin rule beside every note since version 1.
private val LightColors = lightColorScheme(
    primary = Color(0xFFA5482C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDBCF),
    onPrimaryContainer = Color(0xFF5B1C07),
    secondary = Color(0xFF55539B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3E3FF),
    onSecondaryContainer = Color(0xFF2A2860),
    background = Color(0xFFF7F7F8),
    onBackground = Color(0xFF1D1D1F),
    surface = Color(0xFFF7F7F8),
    onSurface = Color(0xFF1D1D1F),
    surfaceVariant = Color(0xFFE6E6E9),
    onSurfaceVariant = Color(0xFF55555B),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFF0F0F2),
    surfaceContainerHigh = Color(0xFFEAEAED),
    surfaceContainerHighest = Color(0xFFE4E4E8),
    outline = Color(0xFF7C7C83),
    outlineVariant = Color(0xFFD5D5DA),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF9E80),
    onPrimary = Color(0xFF4F1602),
    primaryContainer = Color(0xFF73331D),
    onPrimaryContainer = Color(0xFFFFDBCF),
    secondary = Color(0xFFC3C1FF),
    onSecondary = Color(0xFF2A2860),
    secondaryContainer = Color(0xFF3F3D78),
    onSecondaryContainer = Color(0xFFE3E3FF),
    background = Color(0xFF121213),
    onBackground = Color(0xFFE7E7EA),
    surface = Color(0xFF121213),
    onSurface = Color(0xFFE7E7EA),
    surfaceVariant = Color(0xFF38383C),
    onSurfaceVariant = Color(0xFFB4B4BB),
    surfaceContainerLowest = Color(0xFF0D0D0E),
    surfaceContainerLow = Color(0xFF1C1C1E),
    surfaceContainer = Color(0xFF202023),
    surfaceContainerHigh = Color(0xFF2A2A2D),
    surfaceContainerHighest = Color(0xFF343438),
    outline = Color(0xFF8D8D95),
    outlineVariant = Color(0xFF414147),
)

val LocalDarkTheme = staticCompositionLocalOf { false }

@Composable
fun isDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
}

fun backgroundColor(dark: Boolean): Color = (if (dark) DarkColors else LightColors).background

@Composable
fun JottyTheme(dark: Boolean, content: @Composable () -> Unit) {
    val colors: ColorScheme = if (dark) DarkColors else LightColors
    CompositionLocalProvider(LocalDarkTheme provides dark) {
        MaterialTheme(colorScheme = colors, content = content)
    }
}
