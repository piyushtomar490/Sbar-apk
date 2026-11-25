package com.jukebar.remote.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object JukeColors {
    val Bg = Color(0xFF0A0C10)
    val Surface = Color(0xFF12161D)
    val SurfaceHigh = Color(0xFF1A202A)
    val Outline = Color(0xFF283140)
    val Accent = Color(0xFF4DD6E8)
    val AccentPressed = Color(0xFF2FA9BA)
    val OnAccent = Color(0xFF031316)
    val TextPrimary = Color(0xFFEAF0F7)
    val TextMuted = Color(0xFF8A97A8)
    val Good = Color(0xFF3DDC97)
    val Warn = Color(0xFFF2B84B)
    val Bad = Color(0xFFFF6B6B)
}

private val DarkScheme = darkColorScheme(
    primary = JukeColors.Accent,
    onPrimary = JukeColors.OnAccent,
    background = JukeColors.Bg,
    onBackground = JukeColors.TextPrimary,
    surface = JukeColors.Surface,
    onSurface = JukeColors.TextPrimary,
    surfaceVariant = JukeColors.SurfaceHigh,
    onSurfaceVariant = JukeColors.TextMuted,
    outline = JukeColors.Outline,
    secondaryContainer = JukeColors.SurfaceHigh,
    onSecondaryContainer = JukeColors.TextPrimary,
)

@Composable
fun JukeBarTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkScheme, content = content)
}
