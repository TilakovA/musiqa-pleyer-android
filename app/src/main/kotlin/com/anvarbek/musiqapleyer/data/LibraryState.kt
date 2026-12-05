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

    fun refresh(context: Context) {
        songs.value = MusicLibrary.loadSongs(context)
    }

    fun findById(id: Long): Song? = songs.value.firstOrNull { it.id == id }
}
