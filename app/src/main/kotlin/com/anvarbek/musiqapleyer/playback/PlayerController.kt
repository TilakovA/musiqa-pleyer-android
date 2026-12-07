package com.anvarbek.musiqapleyer.playback

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.media.MediaPlayer
import android.os.Build
import androidx.core.content.ContextCompat
import com.anvarbek.musiqapleyer.data.LibraryState
import com.anvarbek.musiqapleyer.data.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class RepeatMode { OFF, ALL, ONE }

/** Pleyerning joriy holati — UI shu holatni kuzatib turadi. */
data class PlayerState(
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isShuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF
) {
    val currentSong: Song? get() = queue.getOrNull(currentIndex)
}

/**
 * Ilovaning yagona musiqa pleyeri — Compose ekranlari ham, background
 * xizmat (PlaybackService, shu jumladan MediaSession orqali bildirishnoma
 * va bloklash ekrani tugmalari) ham shu obyekt orqali ishlaydi, shunda
 * qaysi ekranda bo'lishidan qat'i nazar bitta qo'shiq chalinadi.
 */
object PlayerController {

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    // MediaPlayer.prepareAsync() tugashidan oldin start() chaqirilsa, ilova
    // qulab tushadi (IllegalStateException). Shuning uchun tayyor bo'lish
    // holatini kuzatib boramiz: agar foydalanuvchi hali tayyor bo'lmagan
    // paytda "Play" bossa, tayyor bo'lgach avtomatik ijro boshlanadi.
    private var isPrepared = false
    private var pendingPlayOnReady = false

    private const val PREFS_NAME = "musiqa_pleyer_prefs"
    private const val KEY_QUEUE_IDS = "playback_queue_ids"
    private const val KEY_CURRENT_INDEX = "playback_current_index"
    private const val KEY_POSITION_MS = "playback_position_ms"
    private const val KEY_SHUFFLE = "playback_shuffle"
    private const val KEY_REPEAT = "playback_repeat"
    private var restored = false

    /** Yangi ro'yxatni (masalan, "Kutubxona"ni) navbatga qo'yib, tanlangan qo'shiqdan boshlaydi. */
    fun playQueue(context: Context, songs: List<Song>, startIndex: Int) {
        _state.value = _state.value.copy(queue = songs, currentIndex = startIndex)
        playCurrent(context)
    }

    fun play(context: Context) {
        val player = mediaPlayer ?: return
        if (!isPrepared) {
            // Hali MediaPlayer tayyor bo'lmagan (masalan, ilova ochilgandan
            // keyin tiklangan qo'shiq hali yuklanyapti) — tayyor bo'lgach
            // o'zi ijro boshlaydi.
            pendingPlayOnReady = true
            return
        }
        if (!player.isPlaying) {
            runCatching { player.start() }.onFailure { return }
            _state.value = _state.value.copy(isPlaying = true)
            startProgressUpdates()
        }
        updateService(context)
    }

    fun pause(context: Context) {
        val player = mediaPlayer ?: return
        if (player.isPlaying) {
            player.pause()
            _state.value = _state.value.copy(isPlaying = false)
            stopProgressUpdates()
        }
        updateService(context)
    }

    fun togglePlayPause(context: Context) {
        if (_state.value.isPlaying) pause(context) else play(context)
    }

    fun toggleShuffle(context: Context) {
        _state.value = _state.value.copy(isShuffle = !_state.value.isShuffle)
        updateService(context)
    }

    fun cycleRepeatMode(context: Context) {
        val next = when (_state.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _state.value = _state.value.copy(repeatMode = next)
        updateService(context)
    }

    /** Aniq takrorlash rejimini o'rnatadi — bildirishnoma/bloklash ekranidan kelgan buyruqlar uchun. */
    fun setRepeatMode(context: Context, mode: RepeatMode) {
        _state.value = _state.value.copy(repeatMode = mode)
        updateService(context)
    }

    /** Aniq aralash (shuffle) holatini o'rnatadi — bildirishnoma/bloklash ekranidan kelgan buyruqlar uchun. */
    fun setShuffle(context: Context, enabled: Boolean) {
        _state.value = _state.value.copy(isShuffle = enabled)
        updateService(context)
    }

    fun next(context: Context) {
        val s = _state.value
        if (s.queue.isEmpty()) return
        val nextIndex = pickNextIndex(s)
        _state.value = s.copy(currentIndex = nextIndex)
        playCurrent(context)
    }

    fun previous(context: Context) {
        val s = _state.value
        if (s.queue.isEmpty()) return
        val prevIndex = if (s.isShuffle) {
            randomIndexExcluding(s.queue.size, s.currentIndex)
        } else {
            (s.currentIndex - 1).let { if (it < 0) s.queue.size - 1 else it }
        }
        _state.value = s.copy(currentIndex = prevIndex)
        playCurrent(context)
    }

    fun seekTo(context: Context, positionMs: Long) {
        mediaPlayer?.seekTo(positionMs.toInt())
        _state.value = _state.value.copy(positionMs = positionMs)
        updateService(context)
    }

    /** Ijroni to'xtatib, pleyerni butunlay tozalaydi (masalan, qo'shiq o'chirilganda). */
    fun stop(context: Context) {
        releasePlayer()
        _state.value = PlayerState()
        context.startService(Intent(context, PlaybackService::class.java).setAction(PlaybackService.ACTION_STOP))
    }

    /**
     * Qo'shiq telefondan o'chirilganda navbatdan ham olib tashlaydi.
     * Agar bu hozir chalinayotgan qo'shiq bo'lsa, navbatdagi keyingisiga
     * o'tadi; navbat butunlay bo'shab qolsa, pleyer to'liq to'xtaydi.
     */
    fun removeFromQueue(context: Context, songId: Long) {
        val s = _state.value
        val removedIndex = s.queue.indexOfFirst { it.id == songId }
        if (removedIndex == -1) return

        val newQueue = s.queue.filterNot { it.id == songId }
        if (newQueue.isEmpty()) {
            stop(context)
            return
        }

        val wasCurrent = removedIndex == s.currentIndex
        val newIndex = when {
            removedIndex < s.currentIndex -> s.currentIndex - 1
            else -> s.currentIndex.coerceAtMost(newQueue.size - 1)
        }
        _state.value = s.copy(queue = newQueue, currentIndex = newIndex)
        if (wasCurrent) {
            playCurrent(context)
        }
    }

    /**
     * Ijro holatini (navbat, joriy qo'shiq, pozitsiya, aralash/takror) diskka
     * saqlaydi. Ilovadan butunlay chiqib ketilganda ham (Activity to'xtaganda)
     * chaqiriladi, shunda keyingi safar ochilganda xuddi shu joydan davom
     * etish mumkin bo'ladi.
     */
    fun persistState(context: Context) {
        val s = _state.value
        val editor = prefs(context).edit()
        if (s.queue.isEmpty()) {
            editor.remove(KEY_QUEUE_IDS)
        } else {
            editor.putString(KEY_QUEUE_IDS, s.queue.joinToString(",") { it.id.toString() })
                .putInt(KEY_CURRENT_INDEX, s.currentIndex)
                .putLong(KEY_POSITION_MS, s.positionMs)
                .putBoolean(KEY_SHUFFLE, s.isShuffle)
                .putString(KEY_REPEAT, s.repeatMode.name)
        }
        editor.apply()
    }

    /**
     * Ilova (qayta) ochilganda, qurilmadagi qo'shiqlar ro'yxati tayyor
     * bo'lgach bir marta chaqiriladi — oxirgi marta chalingan qo'shiqni va
     * uning pozitsiyasini tiklaydi. Avtomatik ijro QILMAYDI — foydalanuvchi
     * "Play" bossagina o'sha joydan davom etadi.
     */
    fun restoreIfNeeded(context: Context) {
        if (restored) return
        restored = true
        if (_state.value.queue.isNotEmpty()) return

        val p = prefs(context)
        val idsRaw = p.getString(KEY_QUEUE_IDS, null) ?: return
        val ids = idsRaw.split(",").mapNotNull { it.toLongOrNull() }
        if (ids.isEmpty()) return

        val songs = ids.mapNotNull { LibraryState.findById(it) }
        if (songs.isEmpty()) return

        val savedIndex = p.getInt(KEY_CURRENT_INDEX, 0).coerceIn(0, songs.size - 1)
        val savedPosition = p.getLong(KEY_POSITION_MS, 0L)
        val savedShuffle = p.getBoolean(KEY_SHUFFLE, false)
        val savedRepeat = runCatching {
            RepeatMode.valueOf(p.getString(KEY_REPEAT, RepeatMode.OFF.name) ?: RepeatMode.OFF.name)
        }.getOrDefault(RepeatMode.OFF)

        val song = songs[savedIndex]
        _state.value = PlayerState(
            queue = songs,
            currentIndex = savedIndex,
            isPlaying = false,
            positionMs = savedPosition,
            durationMs = song.durationMs,
            isShuffle = savedShuffle,
            repeatMode = savedRepeat
        )
        preparePausedAt(context, song, savedPosition)
    }

    /** MediaPlayer'ni berilgan qo'shiq va pozitsiyaga tayyorlaydi, lekin ijro qilmaydi. */
    private fun preparePausedAt(context: Context, song: Song, positionMs: Long) {
        val appContext = context.applicationContext
        releasePlayer()
        mediaPlayer = MediaPlayer().apply {
            setDataSource(appContext, song.uri)
            setOnPreparedListener {
                isPrepared = true
                seekTo(positionMs.toInt())
                _state.value = _state.value.copy(durationMs = duration.toLong(), positionMs = positionMs)
                if (pendingPlayOnReady) {
                    pendingPlayOnReady = false
                    start()
                    _state.value = _state.value.copy(isPlaying = true)
                    startProgressUpdates()
                    updateService(appContext)
                }
            }
            setOnCompletionListener {
                when (_state.value.repeatMode) {
                    RepeatMode.ONE -> {
                        seekTo(0)
                        start()
                        _state.value = _state.value.copy(isPlaying = true, positionMs = 0L)
                        updateService(appContext)
                    }
                    else -> next(appContext)
                }
            }
            prepareAsync()
        }
    }

    /** Tizim ekvalayzerini joriy ijro bilan bog'lash uchun audio sessiya ID'si. */
    fun audioSessionId(): Int = mediaPlayer?.audioSessionId ?: 0

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun pickNextIndex(s: PlayerState): Int {
        if (s.isShuffle) return randomIndexExcluding(s.queue.size, s.currentIndex)
        return (s.currentIndex + 1).let { if (it >= s.queue.size) 0 else it }
    }

    private fun randomIndexExcluding(size: Int, exclude: Int): Int {
        if (size <= 1) return 0
        var idx: Int
        do {
            idx = (0 until size).random()
        } while (idx == exclude)
        return idx
    }

    private fun playCurrent(context: Context) {
        val song = _state.value.currentSong ?: return
        val appContext = context.applicationContext

        releasePlayer()
        mediaPlayer = MediaPlayer().apply {
            setDataSource(appContext, song.uri)
            setOnPreparedListener {
                isPrepared = true
                pendingPlayOnReady = false
                start()
                _state.value = _state.value.copy(
                    isPlaying = true,
                    positionMs = 0L,
                    durationMs = duration.toLong()
                )
                startProgressUpdates()
                updateService(appContext)
            }
            setOnCompletionListener {
                when (_state.value.repeatMode) {
                    RepeatMode.ONE -> {
                        seekTo(0)
                        start()
                        _state.value = _state.value.copy(isPlaying = true, positionMs = 0L)
                        updateService(appContext)
                    }
                    else -> next(appContext)
                }
            }
            prepareAsync()
        }
        ensureServiceStarted(appContext)
    }

    private fun startProgressUpdates() {
        stopProgressUpdates()
        progressJob = scope.launch {
            while (true) {
                val player = mediaPlayer
                if (player != null && player.isPlaying) {
                    _state.value = _state.value.copy(positionMs = player.currentPosition.toLong())
                }
                delay(500)
            }
        }
    }

    private fun stopProgressUpdates() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun releasePlayer() {
        stopProgressUpdates()
        mediaPlayer?.release()
        mediaPlayer = null
        isPrepared = false
        pendingPlayOnReady = false
    }

    private fun ensureServiceStarted(context: Context) {
        val intent = Intent(context, PlaybackService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ContextCompat.startForegroundService(context, intent)
        } else {
            context.startService(intent)
        }
    }

    private fun updateService(context: Context) {
        context.startService(Intent(context, PlaybackService::class.java))
    }
}
