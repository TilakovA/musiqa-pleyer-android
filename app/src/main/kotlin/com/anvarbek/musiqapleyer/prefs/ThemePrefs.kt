package com.anvarbek.musiqapleyer.prefs

import android.content.Context
import androidx.compose.runtime.mutableStateOf

/** Ilova mavzusi: har doim yorug', har doim qorong'u yoki telefon tizimiga mos. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/**
 * Foydalanuvchi tanlagan mavzu (kunduzgi/qorong'u/tizim) — SharedPreferences
 * orqali doimiy saqlanadi, Sozlamalar bo'limidan o'zgartiriladi.
 */
object ThemePrefs {
    private const val PREFS_NAME = "musiqa_pleyer_prefs"
    private const val KEY_THEME_MODE = "theme_mode"

    var mode = mutableStateOf(ThemeMode.SYSTEM)
        private set

    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stored = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        mode.value = runCatching { ThemeMode.valueOf(stored ?: ThemeMode.SYSTEM.name) }.getOrDefault(ThemeMode.SYSTEM)
        loaded = true
    }

    fun setMode(context: Context, newMode: ThemeMode) {
        mode.value = newMode
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_THEME_MODE, newMode.name).apply()
    }
}
