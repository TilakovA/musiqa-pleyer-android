package com.anvarbek.musiqapleyer.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anvarbek.musiqapleyer.data.AlbumArtLoader
import com.anvarbek.musiqapleyer.data.LibraryState
import com.anvarbek.musiqapleyer.data.MusicLibrary
import com.anvarbek.musiqapleyer.data.PlaylistStore
import com.anvarbek.musiqapleyer.data.Song
import com.anvarbek.musiqapleyer.playback.PlayerController
import com.anvarbek.musiqapleyer.playback.RepeatMode as PlayerRepeatMode
import com.anvarbek.musiqapleyer.ui.components.AddToPlaylistDialog
import com.anvarbek.musiqapleyer.ui.components.clickableNoRipple
import com.anvarbek.musiqapleyer.ui.components.rememberAlbumArt
import com.anvarbek.musiqapleyer.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.sin
import kotlin.random.Random
import java.util.Locale

/**
 * Full-screen pleyer: fon musiqaning "nafasiga" moslab sekin pulsatsiya qiladi,
 * albom rasmi atrofida kengayib ketuvchi halqalar va pastda audio-vizualayzer
 * chiziqlari (ekvalayzer) ko'rsatiladi.
 *
 * Hozircha animatsiya o'z-o'zidan davom etadigan (sikl) tarzda ishlaydi — bu
 * dizayn maketi. Haqiqiy ilovada har bir chiziqning balandligini
 * android.media.audiofx.Visualizer orqali olingan jonli audio amplitudasidan
 * hisoblash kerak bo'ladi (pastdagi izohga qarang).
 */
@Composable
fun NowPlayingScreen(onBack: () -> Unit, onOpenSettings: () -> Unit = {}) {
    val context = LocalContext.current
    val playerState by PlayerController.state.collectAsState()
    val playlists by PlaylistStore.playlists
    val song = playerState.currentSong
    val isFavorite = song?.let { PlaylistStore.isFavorite(it.id) } ?: false
    // playlists o'zgarishini kuzatish uchun ishlatiladi (yoqtirish holatini yangilash)
    @Suppress("UNUSED_EXPRESSION") playlists

    // Navbatdagi oldingi/keyingi qo'shiqlarning albom rasmini OLDINDAN
    // (foydalanuvchi hali sudramasdan turib) fon oqimida keshlab qo'yamiz —
    // shunda sudrab o'tganda rasm darhol tayyor bo'ladi, orada bo'sh/fon
    // rangli lahza umuman ko'rinmaydi.
    LaunchedEffect(playerState.queue, playerState.currentIndex) {
        val queue = playerState.queue
        val idx = playerState.currentIndex
        if (queue.isNotEmpty() && idx in queue.indices) {
            val neighbours = listOfNotNull(
                queue.getOrNull(idx + 1),
                queue.getOrNull(idx - 1)
            )
            withContext(Dispatchers.IO) {
                neighbours.forEach { AlbumArtLoader.load(context, it) }
            }
        }
    }

    var showMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showDetailsDialog by remember { mutableStateOf(false) }
    var showQueueDialog by remember { mutableStateOf(false) }
    var showAddToPlaylistDialog by remember { mutableStateOf(false) }

    fun shareSong(targetSong: com.anvarbek.musiqapleyer.data.Song) {
        runCatching {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "audio/*"
                putExtra(Intent.EXTRA_STREAM, targetSong.uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Qo'shiqni ulashish"))
        }.onFailure {
            Toast.makeText(context, "Ulashib bo'lmadi", Toast.LENGTH_SHORT).show()
        }
    }

    fun deleteCurrentSong(targetSong: com.anvarbek.musiqapleyer.data.Song) {
        MusicLibrary.deleteSong(context, targetSong) { success ->
            if (success) {
                PlaylistStore.removeSongFromAllPlaylists(context, targetSong.id)
                PlayerController.removeFromQueue(context, targetSong.id)
                LibraryState.refresh(context)
                Toast.makeText(context, "Qo'shiq o'chirildi", Toast.LENGTH_SHORT).show()
                if (PlayerController.state.value.currentSong == null) onBack()
            } else {
                Toast.makeText(context, "Qo'shiqni o'chirib bo'lmadi", Toast.LENGTH_SHORT).show()
            }
        }
    }

    if (showDeleteDialog && song != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = BgElevated,
            title = { Text("Qo'shiqni o'chirish?", color = TextPrimary) },
            text = { Text("\"${song.title}\" telefoningizdan butunlay o'chiriladi. Bu amalni ortga qaytarib bo'lmaydi.", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    deleteCurrentSong(song)
                }) { Text("O'chirish", color = AccentOrange) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Bekor qilish", color = TextSecondary) }
            }
        )
    }

    if (showDetailsDialog && song != null) {
        AlertDialog(
            onDismissRequest = { showDetailsDialog = false },
            containerColor = BgElevated,
            title = { Text("Qo'shiq haqida", color = TextPrimary) },
            text = {
                Column {
                    DetailRow("Nomi", song.title)
                    DetailRow("Ijrochi", song.artist)
                    DetailRow("Davomiyligi", formatTime(song.durationMs))
                }
            },
            confirmButton = {
                TextButton(onClick = { showDetailsDialog = false }) { Text("Yopish", color = AccentOrange) }
            }
        )
    }

    if (showQueueDialog) {
        QueueDialog(
            queue = playerState.queue,
            currentIndex = playerState.currentIndex,
            onSelect = { index ->
                showQueueDialog = false
                PlayerController.playQueue(context, playerState.queue, index)
            },
            onDismiss = { showQueueDialog = false }
        )
    }

    if (showAddToPlaylistDialog && song != null) {
        AddToPlaylistDialog(song = song, onDismiss = { showAddToPlaylistDialog = false })
    }

    val accent = AccentOrange
    val infinite = rememberInfiniteTransition(label = "now-playing")

    // Fon "bulutlari" — musiqa davomida sekin suzib yuradi
    val blobShift by infinite.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "blob"
    )

    // Albom rasmi puls urishi
    val pulse by infinite.animateFloat(
        initialValue = 1f, targetValue = 1.045f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgBase)
    ) {
        AnimatedVisualizerBackground(accent = accent, shift = blobShift)

        Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {

            // Tepa panel
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Orqaga", tint = TextPrimary)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("IJRO ETILMOQDA", color = TextSecondary, fontSize = 11.sp)
                    Text(song?.title ?: "Hech narsa tanlanmagan", color = TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Ko'proq", tint = TextPrimary)
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        containerColor = BgElevated
                    ) {
                        DropdownMenuItem(
                            text = { Text("O'chirish", color = TextPrimary) },
                            leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = TextPrimary) },
                            enabled = song != null,
                            onClick = {
                                showMenu = false
                                showDeleteDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Ulashish", color = TextPrimary) },
                            leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null, tint = TextPrimary) },
                            enabled = song != null,
                            onClick = {
                                showMenu = false
                                song?.let { shareSong(it) }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Qo'shiq haqida", color = TextPrimary) },
                            leadingIcon = { Icon(Icons.Filled.Info, contentDescription = null, tint = TextPrimary) },
                            enabled = song != null,
                            onClick = {
                                showMenu = false
                                showDetailsDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Sozlamalar", color = TextPrimary) },
                            leadingIcon = { Icon(Icons.Filled.Settings, contentDescription = null, tint = TextPrimary) },
                            onClick = {
                                showMenu = false
                                onOpenSettings()
                            }
                        )
                    }
                }
            }

            // Markaziy qism: albom rasmi + halqalar + ekvalayzer
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(260.dp)) {
                    ExpandingRing(accent = accent, delayMillis = 0)
                    ExpandingRing(accent = accent, delayMillis = 1200)

                    val density = LocalDensity.current
                    val squareSizeDp = 220.dp
                    val offscreenPx = remember(density) { with(density) { squareSizeDp.toPx() * 1.3f } }
                    val offsetX = remember { Animatable(0f) }
                    val dragScope = rememberCoroutineScope()
                    val albumArt = rememberAlbumArt(song)

                    // Albom rasmi to'rtburchagini qo'l bilan chapga/o'ngga
                    // sudrab, keyingi/oldingi qo'shiqqa surilib o'tish.
                    Box(
                        modifier = Modifier
                            .size(squareSizeDp)
                            .scale(pulse)
                            .graphicsLayer { translationX = offsetX.value }
                            .clip(RoundedCornerShape(22.dp))
                            // DIQQAT: fon rangi atayin accent (qizil/to'q sariq)
                            // emas, balki neytral BgElevated qilib qo'yilgan —
                            // aks holda qo'shiq almashganda yangi albom rasmi
                            // fayldan o'qilib ulgurmagan bir lahzada (ayniqsa
                            // birinchi marta ochilayotgan qo'shiqda) turtburchak
                            // to'liq qizil rangda "miltillab" ko'rinar edi.
                            .background(BgElevated, RoundedCornerShape(22.dp))
                            .pointerInput(song?.id) {
                                detectHorizontalDragGestures(
                                    onDragStart = {},
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        dragScope.launch { offsetX.snapTo(offsetX.value + dragAmount) }
                                    },
                                    onDragEnd = {
                                        dragScope.launch {
                                            val threshold = 90f
                                            when {
                                                offsetX.value <= -threshold -> {
                                                    // Eski rasm chapga chiqib ketadi, qo'shiq almashadi,
                                                    // yangi rasm esa darhol o'ng chetga "ko'rinmas"
                                                    // joylashtirilib, keyin o'sha yerdan markazga
                                                    // sirg'alib kiradi — shunda to'satdan "miltillab"
                                                    // o'rniga qaytib qolmaydi, balki uzluksiz suriladi.
                                                    offsetX.animateTo(-offscreenPx, tween(220))
                                                    PlayerController.next(context)
                                                    offsetX.snapTo(offscreenPx)
                                                    offsetX.animateTo(0f, tween(260))
                                                }
                                                offsetX.value >= threshold -> {
                                                    offsetX.animateTo(offscreenPx, tween(220))
                                                    PlayerController.previous(context)
                                                    offsetX.snapTo(-offscreenPx)
                                                    offsetX.animateTo(0f, tween(260))
                                                }
                                                else -> offsetX.animateTo(0f, spring())
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        dragScope.launch { offsetX.animateTo(0f, spring()) }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Crossfade(targetState = albumArt, label = "album-art") { bmp ->
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(Icons.Outlined.LibraryMusic, contentDescription = null, tint = accent, modifier = Modifier.size(72.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
                EqualizerBars(accent = accent, isPlaying = playerState.isPlaying)
            }

            // Qo'shimcha amallar: navbat, yoqtirish, pleylistga qo'shish
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.QueueMusic, contentDescription = "Navbat",
                    tint = TextSecondary,
                    modifier = Modifier.size(22.dp).clickableNoRipple { showQueueDialog = true }
                )
                Icon(
                    if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Yoqtirish",
                    tint = if (isFavorite) accent else TextSecondary,
                    modifier = Modifier.size(22.dp).clickableNoRipple {
                        song?.let { PlaylistStore.toggleFavorite(context, it.id) }
                    }
                )
                Icon(
                    Icons.Filled.Add, contentDescription = "Pleylistga qo'shish",
                    tint = TextSecondary,
                    modifier = Modifier.size(22.dp).clickableNoRipple {
                        if (song != null) showAddToPlaylistDialog = true
                    }
                )
            }

            // Qo'shiq nomi
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        song?.title ?: "Hech narsa tanlanmagan",
                        color = TextPrimary,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.basicMarquee()
                    )
                    Text(song?.artist ?: "Bosh sahifadan bir qo'shiq tanlang", color = TextSecondary, fontSize = 13.5.sp, maxLines = 1)
                }
            }

            // Progress chizig'i (sirg'anib qidirish mumkin)
            Column {
                var isDragging by remember { mutableStateOf(false) }
                var dragValue by remember { mutableStateOf(0f) }
                val durationMs = playerState.durationMs.coerceAtLeast(1L)
                val sliderValue = if (isDragging) dragValue else playerState.positionMs.toFloat().coerceIn(0f, durationMs.toFloat())

                Slider(
                    value = sliderValue,
                    onValueChange = {
                        isDragging = true
                        dragValue = it
                    },
                    onValueChangeFinished = {
                        PlayerController.seekTo(context, dragValue.toLong())
                        isDragging = false
                    },
                    valueRange = 0f..durationMs.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent,
                        inactiveTrackColor = Divider
                    ),
                    modifier = Modifier.fillMaxWidth().height(20.dp)
                )
                Row(modifier = Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatTime(if (isDragging) dragValue.toLong() else playerState.positionMs), color = TextSecondary, fontSize = 11.5.sp)
                    Text(formatTime(playerState.durationMs), color = TextSecondary, fontSize = 11.5.sp)
                }
            }

            // Boshqaruv tugmalari
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.Shuffle, contentDescription = "Aralash",
                    tint = if (playerState.isShuffle) accent else TextMuted,
                    modifier = Modifier.size(19.dp).clickableNoRipple { PlayerController.toggleShuffle(context) }
                )
                IconButton(onClick = { PlayerController.previous(context) }) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Oldingi qo'shiq", tint = TextPrimary, modifier = Modifier.size(28.dp))
                }
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .background(accent, CircleShape)
                        .clickableNoRipple { PlayerController.togglePlayPause(context) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (playerState.isPlaying) "To'xtatish" else "Ijro etish",
                        tint = Color(0xFF15171C),
                        modifier = Modifier.size(28.dp)
                    )
                }
                IconButton(onClick = { PlayerController.next(context) }) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Keyingi qo'shiq", tint = TextPrimary, modifier = Modifier.size(28.dp))
                }
                Icon(
                    if (playerState.repeatMode == PlayerRepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                    contentDescription = "Takrorlash",
                    tint = if (playerState.repeatMode == PlayerRepeatMode.OFF) TextMuted else accent,
                    modifier = Modifier.size(19.dp).clickableNoRipple { PlayerController.cycleRepeatMode(context) }
                )
            }
        }
    }
}

/** Hozirgi ijro navbatini ko'rsatadigan va boshqa qo'shiqqa sakrab o'tish imkonini beruvchi oyna. */
@Composable
private fun QueueDialog(
    queue: List<Song>,
    currentIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val listState = rememberLazyListState()
    LaunchedEffect(Unit) {
        if (currentIndex in queue.indices) {
            listState.scrollToItem(currentIndex)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgElevated,
        title = { Text("Navbat", color = TextPrimary) },
        text = {
            if (queue.isEmpty()) {
                Text("Navbat bo'sh.", color = TextSecondary, fontSize = 13.sp)
            } else {
                LazyColumn(state = listState, modifier = Modifier.heightIn(max = 360.dp)) {
                    itemsIndexed(queue) { index, s ->
                        val isCurrent = index == currentIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickableNoRipple { onSelect(index) }
                                .padding(vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isCurrent) {
                                Icon(Icons.Filled.GraphicEq, contentDescription = "Hozir ijro etilmoqda", tint = AccentOrange, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(10.dp))
                            } else {
                                Spacer(Modifier.width(26.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(s.title, color = if (isCurrent) AccentOrange else TextPrimary, fontSize = 14.sp, maxLines = 1)
                                Text(s.artist, color = TextSecondary, fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Yopish", color = AccentOrange) }
        }
    )
}

/** "Qo'shiq haqida" oynasidagi bitta ma'lumot qatori. */
@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, color = TextSecondary, fontSize = 13.sp, modifier = Modifier.width(110.dp))
        Text(value, color = TextPrimary, fontSize = 13.sp)
    }
}

/** Millisekundni "1:12" ko'rinishidagi matnga aylantiradi. */
private fun formatTime(ms: Long): String {
    if (ms <= 0) return "0:00"
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
}

/** Fon: musiqaga moslab sekin suzib yuruvchi, xiralashgan rangli dog'lar. */
@Composable
private fun AnimatedVisualizerBackground(accent: Color, shift: Float) {
    val angle = shift * 360f
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .size(260.dp)
                .offset(x = (-60 + 40 * sin(Math.toRadians(angle.toDouble())).toFloat()).dp, y = (-80).dp)
                .blur(80.dp)
                .background(accent.copy(alpha = 0.55f), CircleShape)
        )
        Box(
            modifier = Modifier
                .size(240.dp)
                .align(Alignment.BottomEnd)
                .offset(x = (40 * sin(Math.toRadians((angle + 120).toDouble())).toFloat()).dp, y = (60).dp)
                .blur(80.dp)
                .background(AccentPurple.copy(alpha = 0.45f), CircleShape)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to BgBase.copy(alpha = 0.35f),
                        0.55f to BgBase.copy(alpha = 0.78f),
                        1f to BgBase
                    )
                )
        )
    }
}

/** Albom rasmi atrofida kengayib, so'nib ketuvchi halqa. */
@Composable
private fun ExpandingRing(accent: Color, delayMillis: Int) {
    val infinite = rememberInfiniteTransition(label = "ring")
    val scale by infinite.animateFloat(
        initialValue = 0.92f, targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            tween(2400, delayMillis = delayMillis, easing = LinearOutSlowInEasing)
        ),
        label = "ring-scale"
    )
    val alpha by infinite.animateFloat(
        initialValue = 0.6f, targetValue = 0f,
        animationSpec = infiniteRepeatable(
            tween(2400, delayMillis = delayMillis, easing = LinearEasing)
        ),
        label = "ring-alpha"
    )
    Canvas(modifier = Modifier.size(220.dp).scale(scale)) {
        drawCircle(color = accent.copy(alpha = alpha), style = Stroke(width = 3f))
    }
}

/**
 * Ekvalayzer chiziqlari. Har bir chiziq o'z tezligi va kechikishi bilan
 * sakraydi — natijada "jonli" tuyuladigan, lekin aslida davriy animatsiya
 * hosil bo'ladi.
 *
 * REAL AUDIODAN OLISH: `android.media.audiofx.Visualizer` klassidan
 * foydalanib, uning `setDataCaptureListener`'idan kelgan FFT/amplituda
 * massividan har bir chiziq balandligini hisoblash kerak bo'ladi — shunda
 * animatsiya har bir qo'shiqning o'ziga xos ritmiga moslashadi.
 */
@Composable
private fun EqualizerBars(accent: Color, isPlaying: Boolean) {
    val barCount = 9
    val infinite = rememberInfiniteTransition(label = "bars")
    val heights = remember {
        List(barCount) { i -> 14 + Random(i * 17).nextInt(20) }
    }
    val delays = remember { List(barCount) { i -> i * 90 } }

    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.height(34.dp)) {
        heights.forEachIndexed { index, h ->
            val targetScale = if (isPlaying) 1f else 0.25f
            val scaleY by infinite.animateFloat(
                initialValue = 0.25f, targetValue = targetScale,
                animationSpec = infiniteRepeatable(
                    tween(1100, delayMillis = delays[index], easing = FastOutSlowInEasing),
                    RepeatMode.Reverse
                ),
                label = "bar-$index"
            )
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(h.dp)
                    .graphicsLayer {
                        this.scaleY = scaleY
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
                    .background(accent, RoundedCornerShape(3.dp))
            )
        }
    }
}
