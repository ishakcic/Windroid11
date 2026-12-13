package com.personal.windroid11.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Win11Blue = Color(0xFF0078D4)
val Win11Accent = Color(0xFF60CDFF)
val Win11TaskbarDark = Color(0xEB1C1C1E)
val Win11MicaDark = Color(0xF5202022)
val Win11CardDark = Color(0xFF2B2B2E)
val Win11TileDark = Color(0xFF2D2D31)
val Win11Border = Color(0x2AFFFFFF)
val Win11SubtleBorder = Color(0x1EFFFFFF)

private val WinDroidDarkColors = darkColorScheme(
    primary = Win11Accent,
    onPrimary = Color.Black,
    secondary = Win11Blue,
    onSecondary = Color.White,
    background = Color(0xFF121212),
    surface = Color(0xFF202022),
    onBackground = Color.White,
    onSurface = Color.White
)

@Composable
fun WinDroid11Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WinDroidDarkColors,
        content = content
    )
}
