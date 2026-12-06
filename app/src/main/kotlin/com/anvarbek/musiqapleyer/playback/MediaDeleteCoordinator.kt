package com.anvarbek.musiqapleyer.playback

import android.content.IntentSender

/**
 * Android 10+ da bir qo'shiqni o'chirish uchun tizim ba'zan foydalanuvchidan
 * alohida ruxsat so'raydigan dialog ko'rsatishi kerak bo'ladi
 * (RecoverableSecurityException). Buning uchun Activity'da
 * ActivityResultLauncher kerak — bu obyekt MainActivity'dagi launcher'ni
 * va MusicLibrary'dan kelgan so'rovni bir-biriga bog'lab turadi.
 */
object MediaDeleteCoordinator {
    private var launcher: ((IntentSender) -> Unit)? = null
    private var onGranted: (() -> Unit)? = null
    private var onDenied: (() -> Unit)? = null

    fun registerLauncher(launcher: (IntentSender) -> Unit) {
        this.launcher = launcher
    }

    fun requestDelete(intentSender: IntentSender, onGranted: () -> Unit, onDenied: () -> Unit) {
        val currentLauncher = launcher
        if (currentLauncher == null) {
            onDenied()
            return
        }
        this.onGranted = onGranted
        this.onDenied = onDenied
        currentLauncher(intentSender)
    }

    fun onPermissionResult(granted: Boolean) {
        if (granted) onGranted?.invoke() else onDenied?.invoke()
        onGranted = null
        onDenied = null
    }
}
