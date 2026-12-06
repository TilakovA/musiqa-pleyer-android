package com.anvarbek.musiqapleyer.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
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
 * etishi, foydalanuvchiga "hozir nima chalinyapti" bildirishnomasini
 * ko'rsatishi va — MediaSessionCompat orqali — bildirishnoma hamda
 * TELEFON BLOKLASH EKRANIDA ham play/pause/keyingi/oldingi tugmalarini
 * boshqarib bo'lishi uchun foreground xizmat.
 *
 * Haqiqiy audio ijrosi [PlayerController] ichida ketadi — bu xizmat uning
 * holatini kuzatib, MediaSession va bildirishnomani yangilab turadi hamda
 * tizimdan (bildirishnoma, bloklash ekrani, quloqchin tugmasi) kelgan
 * buyruqlarni [PlayerController]'ga uzatadi.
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
    private lateinit var mediaSession: MediaSessionCompat

    override fun onCreate() {
        super.onCreate()
        createNotificationChannelIfNeeded()
        setupMediaSession()

        observeJob = serviceScope.launch {
            PlayerController.state.collectLatest { state ->
                updateMediaSession(state)
                if (state.currentSong == null) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                } else {
                    startForeground(NOTIFICATION_ID, buildNotification())
                }
            }
        }
    }

    private fun setupMediaSession() {
        mediaSession = MediaSessionCompat(this, "MusiqaPleyerSession").apply {
            setSessionActivity(
                PendingIntent.getActivity(
                    this@PlaybackService, 0,
                    Intent(this@PlaybackService, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
            setCallback(object : MediaSessionCompat.Callback() {
                // Bu callback'lar bildirishnoma, TELEFON BLOKLASH EKRANI va
                // quloqchin/Bluetooth tugmalaridan kelgan buyruqlarni ushlaydi.
                override fun onPlay() = PlayerController.play(this@PlaybackService)
                override fun onPause() = PlayerController.pause(this@PlaybackService)
                override fun onSkipToNext() = PlayerController.next(this@PlaybackService)
                override fun onSkipToPrevious() = PlayerController.previous(this@PlaybackService)
                override fun onSeekTo(pos: Long) = PlayerController.seekTo(this@PlaybackService, pos)
                override fun onStop() = PlayerController.pause(this@PlaybackService)
            })
            isActive = true
        }
    }

    private fun updateMediaSession(state: PlayerState) {
        val song = state.currentSong

        mediaSession.setMetadata(
            MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, song?.title ?: "")
                .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, song?.artist ?: "")
                .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, state.durationMs)
                .build()
        )

        val playbackState = if (state.isPlaying) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED
        mediaSession.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(
                    PlaybackStateCompat.ACTION_PLAY or
                        PlaybackStateCompat.ACTION_PAUSE or
                        PlaybackStateCompat.ACTION_PLAY_PAUSE or
                        PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                        PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                        PlaybackStateCompat.ACTION_SEEK_TO
                )
                .setState(playbackState, state.positionMs, 1f)
                .build()
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> PlayerController.togglePlayPause(this)
            ACTION_NEXT -> PlayerController.next(this)
            ACTION_PREV -> PlayerController.previous(this)
            ACTION_STOP -> {
                PlayerController.pause(this)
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
        mediaSession.isActive = false
        mediaSession.release()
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
            // Telefon qulflangan bo'lsa ham to'liq ko'rinishi va boshqarilishi uchun.
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(android.R.drawable.ic_media_previous, "Oldingi", actionPendingIntent(ACTION_PREV))
            .addAction(playPauseIcon, "Ijro/To'xtatish", actionPendingIntent(ACTION_PLAY_PAUSE))
            .addAction(android.R.drawable.ic_media_next, "Keyingi", actionPendingIntent(ACTION_NEXT))
            .setStyle(
                androidx.media.app.NotificationCompat.MediaStyle()
                    .setMediaSession(mediaSession.sessionToken)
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
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }
}
