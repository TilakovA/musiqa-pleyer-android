package com.anvarbek.musiqapleyer.ui.components

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.anvarbek.musiqapleyer.data.AlbumArtLoader
import com.anvarbek.musiqapleyer.data.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Qo'shiqning albom muqova rasmini (agar fayl ichida bo'lsa) o'qib beradi.
 * Ijro ekrani, mini-pleyer va bosh ekrandagi qo'shiqlar ro'yxati — barchasi
 * shu birgina joydan foydalanadi, shunda rasm bir marta o'qilib (va
 * [AlbumArtLoader] ichida keshlanib) hamma joyda bir xil ko'rinadi.
 * Rasm topilmasa yoki hali yuklanmagan bo'lsa, null qaytaradi — chaqiruvchi
 * tomon shu vaqt ichida standart ikonkani ko'rsatadi.
 */
@Composable
fun rememberAlbumArt(song: Song?): Bitmap? {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(song?.id) {
        bitmap = if (song == null) {
            null
        } else {
            withContext(Dispatchers.IO) { AlbumArtLoader.load(context, song) }
        }
    }
    return bitmap
}
