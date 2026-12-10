package com.anvarbek.musiqapleyer

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.anvarbek.musiqapleyer.data.PlaylistStore
import com.anvarbek.musiqapleyer.permissions.PermissionsState
import com.anvarbek.musiqapleyer.playback.MediaDeleteCoordinator
import com.anvarbek.musiqapleyer.playback.PlaybackService
import com.anvarbek.musiqapleyer.playback.PlayerController
import com.anvarbek.musiqapleyer.prefs.ThemePrefs
import com.anvarbek.musiqapleyer.prefs.UserPrefs
import com.anvarbek.musiqapleyer.ui.MusiqaPleyerApp
import com.anvarbek.musiqapleyer.ui.NavEvents
import com.anvarbek.musiqapleyer.ui.theme.MusiqaPleyerTheme

class MainActivity : ComponentActivity() {

    // Fayllarga va bildirishnomaga ruxsat so'rash uchun tizim dialogini ochadi.
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        // Foydalanuvchi qanday javob bergan bo'lishidan qat'i nazar,
        // haqiqiy holatni tizimdan qayta o'qib olamiz.
        PermissionsState.refresh(this)
    }

    // Qo'shiqni o'chirish uchun tizim so'ragan maxsus ruxsat dialogi natijasi.
    private val deleteIntentLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        MediaDeleteCoordinator.onPermissionResult(result.resultCode == Activity.RESULT_OK)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        PermissionsState.refresh(this)
        UserPrefs.load(this)
        ThemePrefs.load(this)
        PlaylistStore.load(this)
        MediaDeleteCoordinator.registerLauncher { intentSender ->
            deleteIntentLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
        }
        if (!PermissionsState.audioGranted.value || !PermissionsState.notificationGranted.value) {
            permissionLauncher.launch(PermissionsState.permissionsToRequest())
        }

        hideSystemNavigationBar()
        handleIntent(intent)

        setContent {
            MusiqaPleyerTheme {
                MusiqaPleyerApp(onRequestPermissions = {
                    permissionLauncher.launch(PermissionsState.permissionsToRequest())
                })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    // Bildirishnoma yoki bloklash ekranidagi boshqaruv panelidan kelgan
    // bo'lsa, bosh ekran o'rniga to'g'ridan-to'g'ri "Musiqa yangramoqda"
    // sahifasini ochish uchun belgi beramiz (NavHost shuni tinglab turadi).
    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(PlaybackService.EXTRA_OPEN_NOW_PLAYING, false) == true) {
            NavEvents.requestOpenNowPlaying()
        }
    }

    override fun onResume() {
        super.onResume()
        // Foydalanuvchi Sozlamalardan qaytib kelgan bo'lishi mumkin — yangilaymiz.
        PermissionsState.refresh(this)
    }

    override fun onPause() {
        super.onPause()
        // Ilova foydalanuvchi ko'zidan yashirilganda (boshqa ilovaga o'tilganda,
        // ekran o'chirilganda yoki ilova butunlay yopilganda) hozirgi qo'shiq va
        // uning pozitsiyasini saqlab qo'yamiz — keyingi safar o'sha joydan davom etish uchun.
        PlayerController.persistState(this)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // Ba'zi qurilmalarda tizim navigatsiya paneli pastki bo'limlar ustiga
        // chiqib, teginishlarni "o'g'irlab" ketadi. Uni yashirib qo'yamiz —
        // kerak bo'lsa, foydalanuvchi pastdan tepaga sursa vaqtincha chiqib turadi.
        if (hasFocus) hideSystemNavigationBar()
    }

    private fun hideSystemNavigationBar() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.navigationBars())
    }
}
