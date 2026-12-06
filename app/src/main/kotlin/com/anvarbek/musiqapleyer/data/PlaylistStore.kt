package com.anvarbek.musiqapleyer.data

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Foydalanuvchi pleylistlarini telefonda (SharedPreferences ichida JSON
 * ko'rinishida) saqlaydi — qo'shimcha kutubxona kerak emas, Android'ning
 * o'zidagi org.json ishlatiladi.
 */
object PlaylistStore {
    private const val PREFS_NAME = "musiqa_pleyer_prefs"
    private const val KEY_PLAYLISTS = "playlists_json"
    const val FAVORITES_TITLE = "Sevimlilar"

    var playlists = mutableStateOf<List<Playlist>>(emptyList())
        private set

    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        val raw = prefs(context).getString(KEY_PLAYLISTS, null)
        playlists.value = if (raw.isNullOrBlank()) emptyList() else parse(raw)
        loaded = true
    }

    fun create(context: Context, title: String): Playlist {
        val trimmed = title.trim().ifBlank { "Nomsiz pleylist" }
        val playlist = Playlist(id = UUID.randomUUID().toString(), title = trimmed)
        playlists.value = playlists.value + playlist
        persist(context)
        return playlist
    }

    fun delete(context: Context, playlistId: String) {
        playlists.value = playlists.value.filterNot { it.id == playlistId }
        persist(context)
    }

    fun findById(playlistId: String): Playlist? = playlists.value.firstOrNull { it.id == playlistId }

    /** Qo'shiqni "Sevimlilar" pleylistiga qo'shadi/olib tashlaydi (yo'q bo'lsa avtomatik yaratadi). */
    fun toggleFavorite(context: Context, songId: Long) {
        val favorites = playlists.value.firstOrNull { it.title.equals(FAVORITES_TITLE, ignoreCase = true) }
            ?: create(context, FAVORITES_TITLE)
        toggleSong(context, favorites.id, songId)
    }

    fun isFavorite(songId: Long): Boolean {
        val favorites = playlists.value.firstOrNull { it.title.equals(FAVORITES_TITLE, ignoreCase = true) }
        return favorites?.songIds?.contains(songId) == true
    }

    fun toggleSong(context: Context, playlistId: String, songId: Long) {
        playlists.value = playlists.value.map { pl ->
            if (pl.id != playlistId) return@map pl
            val ids = if (pl.songIds.contains(songId)) {
                pl.songIds - songId
            } else {
                pl.songIds + songId
            }
            pl.copy(songIds = ids)
        }
        persist(context)
    }

    fun removeSong(context: Context, playlistId: String, songId: Long) {
        playlists.value = playlists.value.map { pl ->
            if (pl.id == playlistId) pl.copy(songIds = pl.songIds - songId) else pl
        }
        persist(context)
    }

    /** Qo'shiq telefondan o'chirilganda uni BARCHA pleylistlardan ham olib tashlaydi. */
    fun removeSongFromAllPlaylists(context: Context, songId: Long) {
        playlists.value = playlists.value.map { pl -> pl.copy(songIds = pl.songIds - songId) }
        persist(context)
    }

    private fun persist(context: Context) {
        val array = JSONArray()
        playlists.value.forEach { pl ->
            val obj = JSONObject()
            obj.put("id", pl.id)
            obj.put("title", pl.title)
            val idsArray = JSONArray()
            pl.songIds.forEach { idsArray.put(it) }
            obj.put("songIds", idsArray)
            array.put(obj)
        }
        prefs(context).edit().putString(KEY_PLAYLISTS, array.toString()).apply()
    }

    private fun parse(raw: String): List<Playlist> {
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).map { i ->
                val obj = array.getJSONObject(i)
                val idsArray = obj.optJSONArray("songIds") ?: JSONArray()
                val ids = (0 until idsArray.length()).map { idsArray.getLong(it) }
                Playlist(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    songIds = ids
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
