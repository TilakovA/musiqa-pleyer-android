package com.anvarbek.musiqapleyer.prefs

import android.content.Context
import androidx.compose.runtime.mutableStateOf

/** Bosh sahifadagi qo'shiqlar ro'yxatini saralash variantlari. */
enum class SongSortOption(val label: String) {
    DATE_ADDED("Qo'shilgan sana"),
    NAME("Nomi (A-Z)"),
    ARTIST("Ijrochi (A-Z)")
}

/**
 * Foydalanuvchi ismi, so'nggi qidiruvlar va saralash tanlovi kabi oddiy,
 * doimiy saqlanadigan ma'lumotlar — SharedPreferences orqali.
 */
object UserPrefs {
    private const val PREFS_NAME = "musiqa_pleyer_prefs"
    private const val KEY_USER_NAME = "user_name"
    private const val KEY_RECENT_SEARCHES = "recent_searches"
    private const val KEY_SORT_OPTION = "home_sort_option"
    private const val DEFAULT_NAME = "Musiqasevar"
    private const val MAX_RECENT_SEARCHES = 8

    var userName = mutableStateOf(DEFAULT_NAME)
        private set

    var recentSearches = mutableStateOf<List<String>>(emptyList())
        private set

    // Bosh sahifadagi saralash tanlovi — doimiy saqlanadi, shunda ekranlar
    // orasida o'tilganda yoki ilova butunlay yopib qayta ochilganda ham
    // foydalanuvchi tanlagan tartib (masalan, "Qo'shilgan sana") saqlanib
    // qoladi, har safar "Nomi (A-Z)"ga qaytib ketmaydi.
    var sortOption = mutableStateOf(SongSortOption.NAME)
        private set

    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        userName.value = prefs.getString(KEY_USER_NAME, DEFAULT_NAME) ?: DEFAULT_NAME
        val stored = prefs.getString(KEY_RECENT_SEARCHES, "") ?: ""
        recentSearches.value = stored.split("\u0001").filter { it.isNotBlank() }
        sortOption.value = runCatching {
            SongSortOption.valueOf(prefs.getString(KEY_SORT_OPTION, SongSortOption.NAME.name) ?: SongSortOption.NAME.name)
        }.getOrDefault(SongSortOption.NAME)
        loaded = true
    }

    fun setSortOption(context: Context, option: SongSortOption) {
        sortOption.value = option
        prefs(context).edit().putString(KEY_SORT_OPTION, option.name).apply()
    }

    fun setUserName(context: Context, name: String) {
        val trimmed = name.trim().ifBlank { DEFAULT_NAME }
        userName.value = trimmed
        prefs(context).edit().putString(KEY_USER_NAME, trimmed).apply()
    }

    fun addSearch(context: Context, query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        val updated = listOf(trimmed) + recentSearches.value.filter { !it.equals(trimmed, ignoreCase = true) }
        recentSearches.value = updated.take(MAX_RECENT_SEARCHES)
        persistSearches(context)
    }

    fun removeSearch(context: Context, query: String) {
        recentSearches.value = recentSearches.value.filterNot { it == query }
        persistSearches(context)
    }

    private fun persistSearches(context: Context) {
        prefs(context).edit()
            .putString(KEY_RECENT_SEARCHES, recentSearches.value.joinToString("\u0001"))
            .apply()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
