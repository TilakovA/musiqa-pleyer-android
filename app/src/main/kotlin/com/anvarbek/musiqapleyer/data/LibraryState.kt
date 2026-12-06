package com.anvarbek.musiqapleyer.data

import android.content.Context
import androidx.compose.runtime.mutableStateOf

/**
 * Qurilmadan skanerlangan qo'shiqlarning umumiy keshi — Bosh sahifa,
 * Qidiruv va Pleylistlar bir xil ro'yxatdan foydalanishi uchun.
 */
object LibraryState {
    var songs = mutableStateOf<List<Song>>(emptyList())
        private set

    /** Qo'shiq ID -> haqiqiy janr nomi (fayl teglaridan). */
    var genreMap = mutableStateOf<Map<Long, String>>(emptyMap())
        private set

    /** Qurilmada topilgan, alifbo bo'yicha tartiblangan janrlar ro'yxati. */
    var genres = mutableStateOf<List<String>>(emptyList())
        private set

    fun refresh(context: Context) {
        songs.value = MusicLibrary.loadSongs(context)
        val map = MusicLibrary.loadGenreMap(context)
        genreMap.value = map
        genres.value = map.values.toSortedSet(String.CASE_INSENSITIVE_ORDER).toList()
    }

    fun findById(id: Long): Song? = songs.value.firstOrNull { it.id == id }
}
