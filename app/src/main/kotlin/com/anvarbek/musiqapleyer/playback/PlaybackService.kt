package com.anvarbek.musiqapleyer.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.anvarbek.musiqapleyer.MainActivity
import com.anvarbek.musiqapleyer.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Musiqa background'da (ilova ekrani yopiq bo'lsa ham) chalinishda davom
 * etishi va foydalanuvchiga "hozir nima chalinyapti" bildirishnomasini
 * ko'rsatish uchun foreground xizmat.
 *
 * Haqiqiy audio ijrosi [PlayerController] ichida ketadi — bu xizmat faqat
 * uning holatini kuzatib, bildirishnomani yangilab turadi va
 * bildirishnomadagi tugmalar bosilganda buyruqni [PlayerController]'ga
 * uzatadi.
 */
class PlaybackService : Service() {

    companion object {
        const val CHANNEL_ID = "musiqa_pleyer_playback"
        const val NOTIFICATION_ID = 1001

        const val ACTION_PLAY_PAUSE = "com.anvarbek.musiqapleyer.action.PLAY_PAUSE"
        const val ACTION_NEXT = "com.anvarbek.musiqapleyer.action.NEXT"
        const val ACTION_PREV = "com.anvarbek.musiqapleyer.action.PREV"
        const val ACTION_STOP = "com.anvarbek.musiqapleyer.action.STOP"
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var observeJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannelIfNeeded()
        observeJob = serviceScope.launch {
            PlayerController.state.collectLatest { state ->
                if (state.currentSong == null) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                } else {
                    startForeground(NOTIFICATION_ID, buildNotification())
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> PlayerController.togglePlayPause(this)
            ACTION_NEXT -> PlayerController.next(this)
            ACTION_PREV -> PlayerController.previous(this)
            ACTION_STOP -> {
                PlayerController.togglePlayPause(this)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            else -> {
                // Oddiy "holatni yangilash" chaqiruvi — bildirishnoma
                // collectLatest orqali avtomatik yangilanadi.
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        observeJob?.cancel()
    }

    private fun buildNotification(): Notification {
        val state = PlayerController.state.value
        val song = state.currentSong

        val contentIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        fun actionPendingIntent(action: String): PendingIntent {
            val intent = Intent(this, PlaybackService::class.java).setAction(action)
            return PendingIntent.getService(
                this, action.hashCode(), intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }

        val playPauseIcon = if (state.isPlaying) {
            android.R.drawable.ic_media_pause
        } else {
            android.R.drawable.ic_media_play
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(song?.title ?: "Musiqa Pleyer")
            .setContentText(song?.artist ?: "")
            .setContentIntent(contentIntent)
            .setOngoing(state.isPlaying)
            .setOnlyAlertOnce(true)
            .addAction(android.R.drawable.ic_media_previous, "Oldingi", actionPendingIntent(ACTION_PREV))
            .addAction(playPauseIcon, "Ijro/To'xtatish", actionPendingIntent(ACTION_PLAY_PAUSE))
            .addAction(android.R.drawable.ic_media_next, "Keyingi", actionPendingIntent(ACTION_NEXT))
            .setStyle(
                androidx.media.app.NotificationCompat.MediaStyle()
                    .setShowActionsInCompactView(0, 1, 2)
            )
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createNotificationChannelIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Musiqa ijrosi",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Hozir chalinayotgan qo'shiq haqida bildirishnoma"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }
}
