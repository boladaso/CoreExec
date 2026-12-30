package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val TerminalDarkColorScheme = darkColorScheme(
    primary = TerminalGreen,
    onPrimary = Color(0xFF003822),
    primaryContainer = TerminalGreenDark,
    onPrimaryContainer = Color(0xFFA7F3D0),

    secondary = TerminalCyan,
    onSecondary = Color(0xFF082F49),
    secondaryContainer = TerminalCyanDark,
    onSecondaryContainer = Color(0xFFBAE6FD),

    tertiary = TerminalAmber,
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = Color(0xFFFDE68A),

    error = TerminalRed,
    onError = Color(0xFF450A0A),
    errorContainer = TerminalRedDark,
    onErrorContainer = Color(0xFFFECACA),

    background = TerminalBackground,
    onBackground = TerminalTextPrimary,

    surface = TerminalSurface,
    onSurface = TerminalTextPrimary,
    surfaceVariant = TerminalSurfaceVariant,
    onSurfaceVariant = TerminalTextSecondary,

    outline = TerminalBorder,
    outlineVariant = Color(0xFF1E293B)
)

@Composable
fun CoreExecTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TerminalDarkColorScheme,
        typography = Typography,
        content = content
    )
}
