package com.anvarbek.musiqapleyer.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.anvarbek.musiqapleyer.MainActivity
import com.anvarbek.musiqapleyer.R
import com.anvarbek.musiqapleyer.data.AlbumArtLoader
import com.anvarbek.musiqapleyer.data.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
        // DIQQAT: kanal ID atayin o'zgartirildi ("_v2"). Android'da kanal
        // BIR MARTA yaratilgach, uning ovoz/tebranish sozlamalarini ilova
        // qayta o'zgartira olmaydi (faqat foydalanuvchi tizim sozlamalaridan
        // o'zgartira oladi) — eski kanal IMPORTANCE_DEFAULT va standart ovoz
        // bilan yaratilgan edi, shu sabab ilovada qo'shiq qo'yilganda har
        // safar bildirishnoma ovozi (signal) chalinar edi. Yangi kanal ID
        // bilan ovozsiz, tebranishsiz kanal yaratamiz.
        const val CHANNEL_ID = "musiqa_pleyer_playback_v2"
        const val NOTIFICATION_ID = 1001

        const val ACTION_PLAY_PAUSE = "com.anvarbek.musiqapleyer.action.PLAY_PAUSE"
        const val ACTION_NEXT = "com.anvarbek.musiqapleyer.action.NEXT"
        const val ACTION_PREV = "com.anvarbek.musiqapleyer.action.PREV"
        const val ACTION_STOP = "com.anvarbek.musiqapleyer.action.STOP"
        const val ACTION_SHUFFLE = "com.anvarbek.musiqapleyer.action.SHUFFLE"
        const val ACTION_REPEAT = "com.anvarbek.musiqapleyer.action.REPEAT"

        // MainActivity'ga shu qo'shimcha (extra) bilan yuborilsa, ilova
        // bosh ekran o'rniga to'g'ridan-to'g'ri "Musiqa yangramoqda"
        // sahifasini ochadi — bildirishnoma yoki bloklash ekranidagi
        // boshqaruv panelini bosganda shu kerak.
        const val EXTRA_OPEN_NOW_PLAYING = "open_now_playing"
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var observeJob: Job? = null
    private lateinit var mediaSession: MediaSessionCompat
    private var noisyReceiverRegistered = false

    // Hozirgi qo'shiqning albom rasmi (fayl ichidan o'qilgan) — bildirishnoma
    // va bloklash ekranidagi boshqaruv panelida ko'rsatish uchun keshlanadi,
    // shunda har holat yangilanishida (masalan, har 500ms pozitsiya) qayta
    // fayldan o'qilmaydi.
    private var currentArtSongId: Long? = null
    private var currentArtBitmap: Bitmap? = null
    private var artLoadJob: Job? = null

    // Simli yoki Bluetooth quloqchin uzilganda (yoki quloqchindan
    // dinamikka avtomatik almashganda) tizim shu broadcast'ni yuboradi —
    // musiqani darhol pauza qilamiz, aks holda u hammaga eshitiladigan
    // tovush balandligida telefon dinamigidan chiqib ketadi.
    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                PlayerController.pause(this@PlaybackService)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannelIfNeeded()
        setupMediaSession()
        registerNoisyReceiver()

        observeJob = serviceScope.launch {
            PlayerController.state.collectLatest { state ->
                ensureAlbumArtLoaded(state.currentSong)
                updateMediaSession(state)
                if (state.currentSong == null) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                } else {
                    startForeground(NOTIFICATION_ID, buildNotification())
                }
            }
        }
    }

    /**
     * Qo'shiq almashganda albom rasmini fon oqimida (IO) bir marta o'qiydi
     * va keshlaydi. Rasm tayyor bo'lgach, MediaSession/bildirishnomani
     * o'sha rasm bilan qayta yangilaydi (buncha vaqtgacha rasmsiz —
     * standart ikonka bilan — ko'rsatiladi).
     */
    private fun ensureAlbumArtLoaded(song: Song?) {
        if (song == null) {
            artLoadJob?.cancel()
            currentArtSongId = null
            currentArtBitmap = null
            return
        }
        if (currentArtSongId == song.id) return

        currentArtSongId = song.id
        currentArtBitmap = null
        artLoadJob?.cancel()
        artLoadJob = serviceScope.launch {
            val bitmap = withContext(Dispatchers.IO) { AlbumArtLoader.load(applicationContext, song) }
            if (currentArtSongId == song.id) {
                currentArtBitmap = bitmap
                val state = PlayerController.state.value
                updateMediaSession(state)
                if (state.currentSong != null) {
                    startForeground(NOTIFICATION_ID, buildNotification())
                }
            }
        }
    }

    private fun registerNoisyReceiver() {
        if (noisyReceiverRegistered) return
        runCatching {
            ContextCompat.registerReceiver(
                this,
                noisyReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            noisyReceiverRegistered = true
        }
    }

    private fun setupMediaSession() {
        mediaSession = MediaSessionCompat(this, "MusiqaPleyerSession").apply {
            setSessionActivity(
                PendingIntent.getActivity(
                    this@PlaybackService, 0,
                    Intent(this@PlaybackService, MainActivity::class.java)
                        .putExtra(EXTRA_OPEN_NOW_PLAYING, true),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
            // Bu bayroqlar (flag) bo'lmasa, ba'zi qurilmalar/tizim versiyalari
            // bloklash ekrani/quloqchin tugmalari orqali kelgan buyruqlarni
            // sessiyaga to'liq uzatmasligi yoki boshqaruv panelini kutilgandan
            // kamroq (tugmalarsiz) ko'rsatishi mumkin.
            setFlags(
                MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS or
                    MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS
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

                // Android 11+ bildirishnoma/bloklash ekrani media boshqaruvida
                // tizim o'zi chizadigan aralash/takrorlash tugmalari.
                override fun onSetShuffleMode(shuffleMode: Int) {
                    val enabled = shuffleMode != PlaybackStateCompat.SHUFFLE_MODE_NONE
                    PlayerController.setShuffle(this@PlaybackService, enabled)
                }

                override fun onSetRepeatMode(repeatMode: Int) {
                    val mapped = when (repeatMode) {
                        PlaybackStateCompat.REPEAT_MODE_ONE -> RepeatMode.ONE
                        PlaybackStateCompat.REPEAT_MODE_ALL, PlaybackStateCompat.REPEAT_MODE_GROUP -> RepeatMode.ALL
                        else -> RepeatMode.OFF
                    }
                    PlayerController.setRepeatMode(this@PlaybackService, mapped)
                }

                // Ba'zi tizim media panellari (va ayrim qurilmalarning
                // bloklash ekrani) aralash/takrorlash tugmalarini
                // onSetShuffleMode/onSetRepeatMode orqali emas, balki
                // PlaybackState'ga qo'shilgan "custom action" sifatida
                // chizadi va bosilganda shu orqali xabar beradi — shuning
                // uchun buni ham qo'shimcha yo'l sifatida ushlaymiz.
                override fun onCustomAction(action: String?, extras: Bundle?) {
                    when (action) {
                        ACTION_SHUFFLE -> PlayerController.toggleShuffle(this@PlaybackService)
                        ACTION_REPEAT -> PlayerController.cycleRepeatMode(this@PlaybackService)
                    }
                }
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
                .apply {
                    // Albom rasmi — bildirishnoma/bloklash ekranidagi boshqaruv
                    // panelida qo'shiq nomi yonida ko'rsatiladi.
                    currentArtBitmap?.let { putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, it) }
                }
                .build()
        )

        mediaSession.setShuffleMode(
            if (state.isShuffle) PlaybackStateCompat.SHUFFLE_MODE_ALL else PlaybackStateCompat.SHUFFLE_MODE_NONE
        )
        mediaSession.setRepeatMode(
            when (state.repeatMode) {
                RepeatMode.OFF -> PlaybackStateCompat.REPEAT_MODE_NONE
                RepeatMode.ALL -> PlaybackStateCompat.REPEAT_MODE_ALL
                RepeatMode.ONE -> PlaybackStateCompat.REPEAT_MODE_ONE
            }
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
                        PlaybackStateCompat.ACTION_SEEK_TO or
                        PlaybackStateCompat.ACTION_SET_SHUFFLE_MODE or
                        PlaybackStateCompat.ACTION_SET_REPEAT_MODE
                )
                // Yana bir yo'l bilan ham aralash/takrorlashni e'lon
                // qilamiz — PlaybackState'ning "custom action"lari sifatida.
                // Ba'zi tizim media panellari aynan shu ro'yxatdan o'z
                // tugmalarini chizadi (yuqoridagi setActions bayroqlari
                // bilan bir qatorda, ortiqcha zarar keltirmaydi).
                .addCustomAction(
                    PlaybackStateCompat.CustomAction.Builder(
                        ACTION_SHUFFLE,
                        if (state.isShuffle) "Aralash: yoqilgan" else "Aralash: o'chirilgan",
                        if (state.isShuffle) R.drawable.ic_shuffle_on else R.drawable.ic_shuffle
                    ).build()
                )
                .addCustomAction(
                    PlaybackStateCompat.CustomAction.Builder(
                        ACTION_REPEAT,
                        when (state.repeatMode) {
                            RepeatMode.OFF -> "Takrorlash: o'chirilgan"
                            RepeatMode.ALL -> "Takrorlash: barchasi"
                            RepeatMode.ONE -> "Takrorlash: bitta qo'shiq"
                        },
                        when (state.repeatMode) {
                            RepeatMode.ONE -> R.drawable.ic_repeat_one_on
                            RepeatMode.ALL -> R.drawable.ic_repeat_on
                            RepeatMode.OFF -> R.drawable.ic_repeat
                        }
                    ).build()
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
            ACTION_SHUFFLE -> PlayerController.toggleShuffle(this)
            ACTION_REPEAT -> PlayerController.cycleRepeatMode(this)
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
        artLoadJob?.cancel()
        if (noisyReceiverRegistered) {
            runCatching { unregisterReceiver(noisyReceiver) }
            noisyReceiverRegistered = false
        }
        mediaSession.isActive = false
        mediaSession.release()
    }

    private fun buildNotification(): Notification {
        val state = PlayerController.state.value
        val song = state.currentSong

        val contentIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java)
                .putExtra(EXTRA_OPEN_NOW_PLAYING, true),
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

        // Aralash/Takrorlash YOQILGAN bo'lsa — qizil (accent) rangdagi
        // ikonka, O'CHIRILGAN bo'lsa — oddiy oq ikonka, shunda
        // foydalanuvchi bosganda holat o'zgarganini darhol ko'radi.
        val shuffleIcon = if (state.isShuffle) R.drawable.ic_shuffle_on else R.drawable.ic_shuffle
        val repeatIcon = when (state.repeatMode) {
            RepeatMode.ONE -> R.drawable.ic_repeat_one_on
            RepeatMode.ALL -> R.drawable.ic_repeat_on
            RepeatMode.OFF -> R.drawable.ic_repeat
        }
        val shuffleLabel = if (state.isShuffle) "Aralash: yoqilgan" else "Aralash: o'chirilgan"
        val repeatLabel = when (state.repeatMode) {
            RepeatMode.OFF -> "Takrorlash: o'chirilgan"
            RepeatMode.ALL -> "Takrorlash: barchasi"
            RepeatMode.ONE -> "Takrorlash: bitta qo'shiq"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(song?.title ?: "Musiqa Pleyer")
            .setContentText(song?.artist ?: "")
            // Qo'shiqning albom rasmi — topilgan bo'lsa, bildirishnoma va
            // bloklash ekranidagi boshqaruv panelida katta rasm sifatida.
            .apply { currentArtBitmap?.let { setLargeIcon(it) } }
            .setContentIntent(contentIntent)
            .setOngoing(state.isPlaying)
            .setOnlyAlertOnce(true)
            // Telefon qulflangan bo'lsa ham to'liq ko'rinishi va boshqarilishi uchun.
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            // Bu bildirishnoma aynan MUSIQA IJROSI ekanini tizimga aniq
            // bildiradi. Buning sabab: ba'zi qurilmalar (masalan, Samsung
            // One UI) CATEGORY_TRANSPORT deb belgilanmagan bildirishnomalarni
            // o'zining to'liq "media karta" ko'rinishi bilan emas, oddiy
            // bildirishnoma sifatida ko'rsatib, faqat qattiq kodlangan
            // Oldingi/Play/Keyingi tugmalarini chiqarishi mumkin edi —
            // shuffle/repeat umuman chiqmasligining asosiy sababi shu
            // bo'lishi mumkin.
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setColorized(true)
            .setColor(0xFFFF5F4D.toInt())
            // DIQQAT: tartib muhim! Ba'zi qurilmalar (Samsung One UI)
            // setShowActionsInCompactView'dagi indekslarni e'tiborsiz
            // qoldirib, doim action'larning 1-2-3 (o'rtadagi uch) joyini
            // qisqa/bloklash ko'rinishida ko'rsatadi, deb taxmin qilinadi.
            // Shuning uchun Aralash/Ijro-To'xtatish/Takrorlashni aynan shu
            // o'rta uchta joyga joylashtiramiz, Oldingi/Keyingi esa ikki
            // chetga — shunda indekslarni e'tiborsiz qoldiradigan
            // qurilmalarda ham Aralash/Takrorlash albatta ko'rinadi.
            .addAction(android.R.drawable.ic_media_previous, "Oldingi", actionPendingIntent(ACTION_PREV))
            .addAction(shuffleIcon, shuffleLabel, actionPendingIntent(ACTION_SHUFFLE))
            .addAction(playPauseIcon, "Ijro/To'xtatish", actionPendingIntent(ACTION_PLAY_PAUSE))
            .addAction(repeatIcon, repeatLabel, actionPendingIntent(ACTION_REPEAT))
            .addAction(android.R.drawable.ic_media_next, "Keyingi", actionPendingIntent(ACTION_NEXT))
            .setStyle(
                androidx.media.app.NotificationCompat.MediaStyle()
                    .setMediaSession(mediaSession.sessionToken)
                    // O'rtadagi uchta joy: Aralash, Ijro/To'xtatish, Takrorlash.
                    // Oldingi/Keyingi bildirishnomani kengaytirganda ko'rinadi.
                    .setShowActionsInCompactView(1, 2, 3)
            )
            // IMPORTANCE_LOW o'rniga DEFAULT — ba'zi qurilmalarda (masalan,
            // Samsung One UI) bloklash ekrani media boshqaruvi "past"
            // ahamiyatli bildirishnomalarni qisqartirib (tugmalarsiz)
            // ko'rsatadi. setOnlyAlertOnce(true) tufayli bu baribir har
            // yangilanishda ovoz/tebranish bermaydi.
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
    }

    private fun createNotificationChannelIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            // Eski ("_v1") kanal ovozli bo'lib qolgan qurilmalarda o'rnatib
            // qo'yilgan — endi undan foydalanilmaydi, shuning uchun o'chirib
            // tashlaymiz (bildirishnoma sozlamalarida ikkita yozuv chiqib
            // qolmasligi uchun).
            runCatching { manager?.deleteNotificationChannel("musiqa_pleyer_playback") }
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Musiqa ijrosi",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Hozir chalinayotgan qo'shiq haqida bildirishnoma"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                // Qo'shiq qo'yilganda/almashganda telefon "signal" chalib
                // yubormasligi uchun — bu shunchaki doimiy pleyer paneli,
                // ovozli ogohlantirish emas.
                setSound(null, null)
                enableVibration(false)
            }
            manager?.createNotificationChannel(channel)
        }
    }
}
