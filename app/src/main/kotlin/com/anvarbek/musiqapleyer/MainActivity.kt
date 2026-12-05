package com.anvarbek.musiqapleyer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.anvarbek.musiqapleyer.ui.MusiqaPleyerApp
import com.anvarbek.musiqapleyer.ui.theme.MusiqaPleyerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MusiqaPleyerTheme {
                MusiqaPleyerApp()
            }
        }
    }
}
