package com.anvarbek.musiqapleyer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.anvarbek.musiqapleyer.data.PlaylistStore
import com.anvarbek.musiqapleyer.permissions.PermissionsState
import com.anvarbek.musiqapleyer.prefs.UserPrefs
import com.anvarbek.musiqapleyer.ui.MusiqaPleyerApp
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        PermissionsState.refresh(this)
        UserPrefs.load(this)
        PlaylistStore.load(this)
        if (!PermissionsState.audioGranted.value || !PermissionsState.notificationGranted.value) {
            permissionLauncher.launch(PermissionsState.permissionsToRequest())
        }

        setContent {
            MusiqaPleyerTheme {
                MusiqaPleyerApp(onRequestPermissions = {
                    permissionLauncher.launch(PermissionsState.permissionsToRequest())
                })
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Foydalanuvchi Sozlamalardan qaytib kelgan bo'lishi mumkin — yangilaymiz.
        PermissionsState.refresh(this)
    }
}
