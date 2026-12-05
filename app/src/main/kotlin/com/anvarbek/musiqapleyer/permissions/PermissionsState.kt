package com.anvarbek.musiqapleyer.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat

/**
 * Ilova davomida ikki joydan (MainActivity va Compose ekranlari) kirish
 * mumkin bo'lgan, hozirgi ruxsat holatini saqlovchi oddiy singleton.
 */
object PermissionsState {
    var audioGranted = mutableStateOf(false)
        private set

    var notificationGranted = mutableStateOf(false)
        private set

    /** Musiqa fayllarini o'qish uchun kerakli ruxsat nomi (SDK versiyasiga qarab). */
    fun audioPermissionName(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    /** So'ralishi kerak bo'lgan barcha ruxsatlar ro'yxati. */
    fun permissionsToRequest(): Array<String> {
        val list = mutableListOf(audioPermissionName())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            list.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        return list.toTypedArray()
    }

    /** Joriy holatni tizimdan qayta o'qib, state'larni yangilaydi. */
    fun refresh(context: Context) {
        audioGranted.value = ContextCompat.checkSelfPermission(
            context, audioPermissionName()
        ) == PackageManager.PERMISSION_GRANTED

        notificationGranted.value = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true // 33-dan pastda alohida ruxsat talab qilinmaydi
        }
    }
}
