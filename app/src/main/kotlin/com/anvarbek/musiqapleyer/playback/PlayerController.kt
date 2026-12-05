package com.anvarbek.musiqapleyer.playback

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.Build
import androidx.core.content.ContextCompat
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

/** Pleyerning joriy holati — UI shu holatni kuzatib turadi. */
data class PlayerState(
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
) {
    val currentSong: Song? get() = queue.getOrNull(currentIndex)
}

/**
 * Ilovaning yagona musiqa pleyeri — Compose ekranlari ham, background
 * xizmat (PlaybackService) ham shu obyekt orqali ishlaydi, shunda qaysi
 * ekranda bo'lishidan qat'i nazar bitta qo'shiq chalinadi.
 */
object PlayerController {

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    /** Yangi ro'yxatni (masalan, "Kutubxona"ni) navbatga qo'yib, tanlangan qo'shiqdan boshlaydi. */
    fun playQueue(context: Context, songs: List<Song>, startIndex: Int) {
        _state.value = _state.value.copy(queue = songs, currentIndex = startIndex)
        playCurrent(context)
    }

    fun togglePlayPause(context: Context) {
        val player = mediaPlayer ?: return
        if (player.isPlaying) {
            player.pause()
            _state.value = _state.value.copy(isPlaying = false)
            stopProgressUpdates()
        } else {
            player.start()
            _state.value = _state.value.copy(isPlaying = true)
            startProgressUpdates()
        }
        updateService(context)
    }

    fun next(context: Context) {
        val s = _state.value
        if (s.queue.isEmpty()) return
        val nextIndex = (s.currentIndex + 1).let { if (it >= s.queue.size) 0 else it }
        _state.value = s.copy(currentIndex = nextIndex)
        playCurrent(context)
    }

    fun previous(context: Context) {
        val s = _state.value
        if (s.queue.isEmpty()) return
        val prevIndex = (s.currentIndex - 1).let { if (it < 0) s.queue.size - 1 else it }
        _state.value = s.copy(currentIndex = prevIndex)
        playCurrent(context)
    }

    fun seekTo(context: Context, positionMs: Long) {
        mediaPlayer?.seekTo(positionMs.toInt())
        _state.value = _state.value.copy(positionMs = positionMs)
        updateService(context)
    }

    private fun playCurrent(context: Context) {
        val song = _state.value.currentSong ?: return
        val appContext = context.applicationContext

        releasePlayer()
        mediaPlayer = MediaPlayer().apply {
            setDataSource(appContext, song.uri)
            setOnPreparedListener {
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
                next(appContext)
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
