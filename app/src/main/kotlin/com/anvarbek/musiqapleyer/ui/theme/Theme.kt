package com.anvarbek.musiqapleyer.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Maket bilan bir xil rang palitrasi (dark-mode birinchi o'rinda).
val BgBase = Color(0xFF15171C)
val BgElevated = Color(0xFF1D2026)
val BgNav = Color(0xFF1A1C22)
val TextPrimary = Color(0xFFF2F2F5)
val TextSecondary = Color(0xFF9A9BA5)
val TextMuted = Color(0xFF6B6D78)
val Divider = Color(0xFF2A2D35)

val AccentOrange = Color(0xFFFF5F4D)
val AccentPurple = Color(0xFF7C5CFC)
val AccentTeal = Color(0xFF2EC4B6)
val AccentYellow = Color(0xFFFFD166)

private val MusiqaDarkColors = darkColorScheme(
    primary = AccentOrange,
    background = BgBase,
    surface = BgElevated,
    onPrimary = BgBase,
    onBackground = TextPrimary,
    onSurface = TextPrimary
)

@Composable
fun MusiqaPleyerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Ilova hozircha doim qorong'i (dark) mavzuda ishlaydi — maketga mos.
    MaterialTheme(
        colorScheme = MusiqaDarkColors,
        typography = MusiqaTypography,
        content = content
    )
}
