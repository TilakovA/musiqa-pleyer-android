package com.anvarbek.musiqapleyer.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.anvarbek.musiqapleyer.prefs.ThemeMode
import com.anvarbek.musiqapleyer.prefs.ThemePrefs

// Qorong'u (dark) palitra — maketning asosiy ko'rinishi.
private val DarkBgBase = Color(0xFF15171C)
private val DarkBgElevated = Color(0xFF1D2026)
private val DarkBgNav = Color(0xFF1A1C22)
private val DarkTextPrimary = Color(0xFFF2F2F5)
private val DarkTextSecondary = Color(0xFF9A9BA5)
private val DarkTextMuted = Color(0xFF6B6D78)
private val DarkDivider = Color(0xFF2A2D35)

// Yorug' (light) palitra — kunduzgi rejim uchun.
private val LightBgBase = Color(0xFFF4F4F7)
private val LightBgElevated = Color(0xFFFFFFFF)
private val LightBgNav = Color(0xFFFFFFFF)
private val LightTextPrimary = Color(0xFF191A1F)
private val LightTextSecondary = Color(0xFF55565F)
private val LightTextMuted = Color(0xFF8D8E96)
private val LightDivider = Color(0xFFE3E4E9)

// Accent ranglar — brend rangi, mavzudan qat'i nazar bir xil qoladi.
val AccentOrange = Color(0xFFFF5F4D)
val AccentPurple = Color(0xFF7C5CFC)
val AccentTeal = Color(0xFF2EC4B6)
val AccentYellow = Color(0xFFFFD166)

/**
 * Hozirgi mavzuga qarab o'zgaradigan ranglar. Butun ilovadagi ekranlar
 * shu o'zgaruvchilarni to'g'ridan-to'g'ri ishlatadi (masalan `color =
 * TextPrimary`), shuning uchun foydalanuvchi Sozlamalardan mavzuni
 * almashtirganda — har bir ekranni alohida o'zgartirmasdan — butun
 * ilova avtomatik ravishda qayta chiziladi.
 */
var BgBase by mutableStateOf(DarkBgBase)
    private set
var BgElevated by mutableStateOf(DarkBgElevated)
    private set
var BgNav by mutableStateOf(DarkBgNav)
    private set
var TextPrimary by mutableStateOf(DarkTextPrimary)
    private set
var TextSecondary by mutableStateOf(DarkTextSecondary)
    private set
var TextMuted by mutableStateOf(DarkTextMuted)
    private set
var Divider by mutableStateOf(DarkDivider)
    private set

private fun applyPalette(isDark: Boolean) {
    if (isDark) {
        BgBase = DarkBgBase
        BgElevated = DarkBgElevated
        BgNav = DarkBgNav
        TextPrimary = DarkTextPrimary
        TextSecondary = DarkTextSecondary
        TextMuted = DarkTextMuted
        Divider = DarkDivider
    } else {
        BgBase = LightBgBase
        BgElevated = LightBgElevated
        BgNav = LightBgNav
        TextPrimary = LightTextPrimary
        TextSecondary = LightTextSecondary
        TextMuted = LightTextMuted
        Divider = LightDivider
    }
}

private val MusiqaDarkColors = darkColorScheme(
    primary = AccentOrange,
    background = DarkBgBase,
    surface = DarkBgElevated,
    onPrimary = DarkBgBase,
    onBackground = DarkTextPrimary,
    onSurface = DarkTextPrimary
)

private val MusiqaLightColors = lightColorScheme(
    primary = AccentOrange,
    background = LightBgBase,
    surface = LightBgElevated,
    onPrimary = Color.White,
    onBackground = LightTextPrimary,
    onSurface = LightTextPrimary
)

@Composable
fun MusiqaPleyerTheme(
    content: @Composable () -> Unit
) {
    val mode by ThemePrefs.mode
    val systemDark = isSystemInDarkTheme()
    val isDark = when (mode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    // Mavzu (yoki tizim mavzusi) o'zgarganda barcha ranglarni yangilaymiz.
    // LaunchedEffect ishlatilsa, rang o'zgarishi bir freym kech qo'llanadi —
    // bu ilova ochilganda avval eski (odatiy qorong'u) mavzu ko'rinib, keyin
    // tezda to'g'ri mavzuga almashib ketish effektini beradi. Shuning uchun
    // palitra to'g'ridan-to'g'ri composition vaqtida, birinchi freym
    // chizilishidan oldin qo'llaniladi.
    remember(isDark) { applyPalette(isDark); isDark }

    MaterialTheme(
        colorScheme = if (isDark) MusiqaDarkColors else MusiqaLightColors,
        typography = MusiqaTypography,
        content = content
    )
}
