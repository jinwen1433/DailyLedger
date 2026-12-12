package com.jw.dailyledger.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = LedgerBlueDark,
    onPrimary = LedgerDark,
    primaryContainer = LedgerBlueContainerDark,
    onPrimaryContainer = LedgerDarkInk,
    secondary = LedgerBlueDark,
    onSecondary = LedgerDark,
    background = LedgerDark,
    onBackground = LedgerDarkInk,
    surface = LedgerDarkSurface,
    onSurface = LedgerDarkInk,
    surfaceVariant = LedgerDarkSurfaceVariant,
    onSurfaceVariant = LedgerDarkMuted,
    surfaceContainer = LedgerDarkSurfaceVariant,
    surfaceContainerLow = LedgerDarkSurface,
    outline = LedgerDarkOutline,
    outlineVariant = LedgerDarkOutline,
    error = LedgerDarkError,
    errorContainer = LedgerBlueContainerDark,
)

private val LightColorScheme = lightColorScheme(
    primary = LedgerBlue,
    onPrimary = Color.White,
    primaryContainer = LedgerBlueContainer,
    onPrimaryContainer = LedgerInk,
    secondary = LedgerBluePressed,
    onSecondary = Color.White,
    background = LedgerCanvas,
    onBackground = LedgerInk,
    surface = LedgerSurface,
    onSurface = LedgerInk,
    surfaceVariant = LedgerSurfaceMuted,
    onSurfaceVariant = LedgerMuted,
    surfaceContainer = LedgerSurfaceMuted,
    surfaceContainerLow = LedgerSurface,
    outline = LedgerOutline,
    outlineVariant = LedgerOutline,
    error = LedgerError,
    errorContainer = LedgerErrorContainer,
)

@Composable
fun DailyLedgerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
