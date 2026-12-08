package com.anvarbek.musiqapleyer.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever

/**
 * Qo'shiq fayli ichiga ko'milgan (embedded) albom muqova rasmini o'qiydi.
 * Ijro ekrani (NowPlayingScreen) va bildirishnoma/bloklash ekrani
 * (PlaybackService) albom rasmini bir xil joydan, bir xil tarzda olishi
 * uchun umumiy yordamchi. Rasm topilmasa yoki o'qib bo'lmasa, null
 * qaytaradi — chaqiruvchi tomon standart ikonkani ko'rsatadi.
 *
 * Diqqat: bu funksiya fayl o'qiydi, shuning uchun uni doim fon oqimida
 * (Dispatchers.IO) chaqirish kerak, hech qachon UI/asosiy oqimda emas.
 */
object AlbumArtLoader {
    fun load(context: Context, song: Song): Bitmap? {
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
