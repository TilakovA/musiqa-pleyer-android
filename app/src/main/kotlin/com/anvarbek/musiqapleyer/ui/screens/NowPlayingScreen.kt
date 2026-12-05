package com.anvarbek.musiqapleyer.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anvarbek.musiqapleyer.playback.PlayerController
import com.anvarbek.musiqapleyer.ui.components.clickableNoRipple
import com.anvarbek.musiqapleyer.ui.theme.*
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
fun NowPlayingScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val playerState by PlayerController.state.collectAsState()
    val song = playerState.currentSong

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
            .background(Color(0xFF0E1013))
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
                IconButton(onClick = { /* ko'proq */ }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Ko'proq", tint = TextPrimary)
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
                    Box(
                        modifier = Modifier
                            .size(220.dp)
                            .scale(pulse)
                            .background(accent, RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.LibraryMusic, contentDescription = null, tint = Color(0xFF15171C), modifier = Modifier.size(72.dp))
                    }
                }
                Spacer(Modifier.height(22.dp))
                EqualizerBars(accent = accent, isPlaying = playerState.isPlaying)
            }

            // Qo'shiq nomi + yoqtirish
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(song?.title ?: "Hech narsa tanlanmagan", color = TextPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text(song?.artist ?: "Bosh sahifadan bir qo'shiq tanlang", color = TextSecondary, fontSize = 13.5.sp)
                }
                Icon(Icons.Filled.Favorite, contentDescription = "Yoqtirish", tint = accent, modifier = Modifier.size(23.dp))
            }

            // Progress chizig'i
            Column {
                val progress = if (playerState.durationMs > 0) {
                    (playerState.positionMs.toFloat() / playerState.durationMs).coerceIn(0f, 1f)
                } else 0f
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .background(Divider, RoundedCornerShape(999.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress)
                            .background(accent, RoundedCornerShape(999.dp))
                    )
                }
                Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatTime(playerState.positionMs), color = TextSecondary, fontSize = 11.5.sp)
                    Text(formatTime(playerState.durationMs), color = TextSecondary, fontSize = 11.5.sp)
                }
            }

            // Boshqaruv tugmalari
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Shuffle, contentDescription = "Aralash", tint = TextMuted, modifier = Modifier.size(19.dp))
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
                Icon(Icons.Filled.Repeat, contentDescription = "Takrorlash", tint = TextMuted, modifier = Modifier.size(19.dp))
            }
        }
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
                        0f to Color(0xFF0E1013).copy(alpha = 0.35f),
                        0.55f to Color(0xFF0E1013).copy(alpha = 0.78f),
                        1f to Color(0xFF0E1013)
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
