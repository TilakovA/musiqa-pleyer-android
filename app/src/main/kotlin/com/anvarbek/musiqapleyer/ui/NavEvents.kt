package com.anvarbek.musiqapleyer.ui

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Bildirishnoma yoki bloklash ekranidagi boshqaruv panelini bosganda
 * ilovani bosh ekran o'rniga to'g'ridan-to'g'ri "Musiqa yangramoqda"
 * sahifasiga o'tkazish uchun ishlatiladigan voqea (event) oqimi.
 *
 * `replay = 1` — agar MainActivity ilovani (yangi jarayon sifatida)
 * ochib, hodisani NavHost hali composable bo'lib ulanmasdan oldin
 * yuborib ulgursa ham, keyinroq ulangan tinglovchi shu hodisani
 * baribir qabul qilib oladi.
 */
object NavEvents {
    private val _openNowPlaying = MutableSharedFlow<Unit>(replay = 1, extraBufferCapacity = 1)
    val openNowPlaying = _openNowPlaying.asSharedFlow()

    fun requestOpenNowPlaying() {
        _openNowPlaying.tryEmit(Unit)
    }

    fun consumeOpenNowPlaying() {
        _openNowPlaying.resetReplayCache()
    }
}
