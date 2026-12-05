package com.anvarbek.musiqapleyer.data

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore

/**
 * Telefon xotirasidagi musiqa fayllarini MediaStore orqali topadi.
 *
 * Chaqirishdan oldin READ_MEDIA_AUDIO (yoki eski qurilmalarda
 * READ_EXTERNAL_STORAGE) ruxsati berilgan bo'lishi kerak — aks holda
 * so'rov bo'sh ro'yxat qaytaradi.
 */
object MusicLibrary {

    fun loadSongs(context: Context): List<Song> {
        val songs = mutableListOf<Song>()

        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DURATION
        )
        // Faqat haqiqiy musiqa fayllarini olish (ringtone/notification ovozlarsiz).
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        runCatching {
            context.contentResolver.query(
                collection, projection, selection, null, sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol) ?: "Noma'lum qo'shiq"
                    val artist = cursor.getString(artistCol) ?: "Noma'lum ijrochi"
                    val duration = cursor.getLong(durationCol)
                    val uri = ContentUris.withAppendedId(collection, id)

                    songs += Song(id, title, artist, duration, uri)
                }
            }
        }

        return songs
    }
}
