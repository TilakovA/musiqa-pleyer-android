package com.anvarbek.musiqapleyer.data

/** Foydalanuvchi yaratgan pleylist — qo'shiqlar faqat ID orqali saqlanadi. */
data class Playlist(
    val id: String,
    val title: String,
    val songIds: List<Long> = emptyList()
)
