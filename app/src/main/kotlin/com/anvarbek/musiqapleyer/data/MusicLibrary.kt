package com.anvarbek.musiqapleyer.data

import android.app.RecoverableSecurityException
import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import com.anvarbek.musiqapleyer.playback.MediaDeleteCoordinator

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
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_ADDED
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
                val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol) ?: "Noma'lum qo'shiq"
                    val artist = cursor.getString(artistCol) ?: "Noma'lum ijrochi"
                    val duration = cursor.getLong(durationCol)
                    val dateAdded = cursor.getLong(dateAddedCol)
                    val uri = ContentUris.withAppendedId(collection, id)

                    songs += Song(id, title, artist, duration, uri, dateAdded)
                }
            }
        }

        return songs
    }

    /**
     * Har bir qo'shiq ID'siga uning haqiqiy janrini (ID3 teg orqali
     * MediaStore'ga yozilgan) bog'laydi. Fayllarda janr belgilanmagan
     * bo'lsa, natija bo'sh bo'lishi mumkin — bu normal holat.
     */
    fun loadGenreMap(context: Context): Map<Long, String> {
        val songIdToGenre = mutableMapOf<Long, String>()

        runCatching {
            val genresUri = MediaStore.Audio.Genres.EXTERNAL_CONTENT_URI
            context.contentResolver.query(
                genresUri,
                arrayOf(MediaStore.Audio.Genres._ID, MediaStore.Audio.Genres.NAME),
                null, null, null
            )?.use { genreCursor ->
                val idCol = genreCursor.getColumnIndexOrThrow(MediaStore.Audio.Genres._ID)
                val nameCol = genreCursor.getColumnIndexOrThrow(MediaStore.Audio.Genres.NAME)

                while (genreCursor.moveToNext()) {
                    val genreId = genreCursor.getLong(idCol)
                    val genreName = genreCursor.getString(nameCol)?.trim()
                    if (genreName.isNullOrBlank()) continue

                    val membersUri = MediaStore.Audio.Genres.Members.getContentUri("external", genreId)
                    context.contentResolver.query(
                        membersUri,
                        arrayOf(MediaStore.Audio.Genres.Members.AUDIO_ID),
                        null, null, null
                    )?.use { memberCursor ->
                        val audioIdCol = memberCursor.getColumnIndexOrThrow(MediaStore.Audio.Genres.Members.AUDIO_ID)
                        while (memberCursor.moveToNext()) {
                            val songId = memberCursor.getLong(audioIdCol)
                            songIdToGenre.putIfAbsent(songId, genreName)
                        }
                    }
                }
            }
        }

        return songIdToGenre
    }

    /**
     * Qo'shiqni qurilmadan butunlay o'chiradi (MediaStore orqali).
     * Android 10+ da tizim ba'zan ruxsat so'rash uchun dialog chiqarishi
     * mumkin — bu holatda [MediaDeleteCoordinator] orqali so'raladi va
     * natija kelgach qayta urinib ko'riladi.
     */
    fun deleteSong(context: Context, song: Song, onResult: (Boolean) -> Unit) {
        try {
            val rows = context.contentResolver.delete(song.uri, null, null)
            onResult(rows > 0)
        } catch (e: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && e is RecoverableSecurityException) {
                MediaDeleteCoordinator.requestDelete(
                    intentSender = e.userAction.actionIntent.intentSender,
                    onGranted = {
                        val rows = runCatching { context.contentResolver.delete(song.uri, null, null) }.getOrDefault(0)
                        onResult(rows > 0)
                    },
                    onDenied = { onResult(false) }
                )
            } else {
                onResult(false)
            }
        } catch (e: Exception) {
            onResult(false)
        }
    }
}
