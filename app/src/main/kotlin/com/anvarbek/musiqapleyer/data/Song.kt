package com.anvarbek.musiqapleyer.data

import android.net.Uri

/** Telefon xotirasidan topilgan bitta musiqa fayli haqida ma'lumot. */
data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val uri: Uri,
    /** Qurilmaga qo'shilgan vaqti (Unix epoch, sekundlarda) — saralash uchun. */
    val dateAddedSec: Long = 0L
)
