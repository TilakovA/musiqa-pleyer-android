package com.anvarbek.musiqapleyer.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever

/**
 * Qo'shiq fayli ichiga ko'milgan (embedded) albom muqova rasmini o'qiydi.
 * Ijro ekrani, mini-pleyer, bildirishnoma/bloklash ekrani va bosh ekrandagi
 * qo'shiqlar ro'yxati — barchasi albom rasmini bir xil joydan, bir xil
 * tarzda olishi uchun umumiy yordamchi. Rasm topilmasa yoki o'qib
 * bo'lmasa, null qaytaradi — chaqiruvchi tomon standart ikonkani
 * ko'rsatadi.
 *
 * Natijalar kichik xotira keshida saqlanadi — bosh ekrandagi uzun
 * ro'yxatni aylantirganda har safar qayta fayl o'qilmasligi uchun.
 *
 * Diqqat: bu funksiya fayl o'qiydi, shuning uchun uni doim fon oqimida
 * (Dispatchers.IO) chaqirish kerak, hech qachon UI/asosiy oqimda emas.
 */
object AlbumArtLoader {
    private const val MAX_CACHE_SIZE = 120

    // LinkedHashMap accessOrder=true bilan — eng kam ishlatilgan yozuvlar
    // avtomatik chiqarib tashlanadi, xotira cheksiz o'smaydi.
    private val cache = object : LinkedHashMap<Long, Bitmap?>(MAX_CACHE_SIZE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, Bitmap?>): Boolean =
            size > MAX_CACHE_SIZE
    }

    @Synchronized
    fun load(context: Context, song: Song): Bitmap? {
        if (cache.containsKey(song.id)) return cache[song.id]
        val bitmap = decode(context, song)
        cache[song.id] = bitmap
        return bitmap
    }

    private fun decode(context: Context, song: Song): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, song.uri)
            val art = retriever.embeddedPicture
            if (art != null) BitmapFactory.decodeByteArray(art, 0, art.size) else null
        } catch (e: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }
}
