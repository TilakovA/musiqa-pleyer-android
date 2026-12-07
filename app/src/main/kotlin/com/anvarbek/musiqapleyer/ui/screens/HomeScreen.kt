package com.anvarbek.musiqapleyer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anvarbek.musiqapleyer.data.LibraryState
import com.anvarbek.musiqapleyer.data.Song
import com.anvarbek.musiqapleyer.permissions.PermissionsState
import com.anvarbek.musiqapleyer.playback.PlayerController
import com.anvarbek.musiqapleyer.prefs.UserPrefs
import com.anvarbek.musiqapleyer.ui.components.AddToPlaylistDialog
import com.anvarbek.musiqapleyer.ui.components.BottomNavBar
import com.anvarbek.musiqapleyer.ui.components.NavTab
import com.anvarbek.musiqapleyer.ui.components.clickableNoRipple
import com.anvarbek.musiqapleyer.ui.theme.*

@Composable
fun HomeScreen(
    onOpenNowPlaying: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenProfile: () -> Unit,
    onRequestPermissions: () -> Unit
) {
    val context = LocalContext.current
    val audioGranted by PermissionsState.audioGranted
    val playerState by PlayerController.state.collectAsState()
    val userName by UserPrefs.userName
    val songs by LibraryState.songs

    var songForPlaylistDialog by remember { mutableStateOf<Song?>(null) }

    // Ruxsat berilgan paytda (yoki ekran birinchi ochilganda, agar allaqachon
    // berilgan bo'lsa) qurilmadan qo'shiqlarni skanerlaymiz, so'ngra oxirgi
    // marta chalingan qo'shiq va uning pozitsiyasini tiklaymiz (avtomatik
    // ijro qilinmaydi — foydalanuvchi "Play" bossagina davom etadi).
    LaunchedEffect(audioGranted) {
        if (audioGranted) {
            LibraryState.refresh(context)
            PlayerController.restoreIfNeeded(context)
        }
    }

    songForPlaylistDialog?.let { song ->
        AddToPlaylistDialog(song = song, onDismiss = { songForPlaylistDialog = null })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgBase)
    ) {
        // Sarlavha — foydalanuvchi Profil ekranida o'zgartirgan ismi shu yerda chiqadi
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Xayrli kun,", color = TextSecondary, fontSize = 13.sp)
                Text(
                    userName,
                    color = TextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(
                onClick = { onOpenProfile() },
                modifier = Modifier
                    .size(40.dp)
                    .background(BgElevated, CircleShape)
            ) {
                Icon(Icons.Filled.MoreVert, contentDescription = "Profil", tint = TextPrimary)
            }
        }

        // Qidiruv maydoni (bosilsa Qidiruv ekraniga o'tadi)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .height(46.dp)
                .background(BgElevated, RoundedCornerShape(999.dp))
                .clickableNoRipple { onOpenSearch() }
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Search, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text("Qo'shiq, ijrochi qidirish", color = TextSecondary, fontSize = 14.sp)
        }

        if (!audioGranted) {
            // Ruxsat hali berilmagan — qo'shiqlar o'rniga tushuntirish kartasi.
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Filled.FolderOff, contentDescription = null, tint = TextMuted, modifier = Modifier.size(42.dp))
                Spacer(Modifier.height(14.dp))
                Text(
                    "Qo'shiqlaringizni ko'rsatish uchun fayllarga kirish ruxsati kerak",
                    color = TextSecondary,
                    fontSize = 14.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .background(AccentOrange, RoundedCornerShape(999.dp))
                        .clickableNoRipple { onRequestPermissions() }
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Text("Ruxsat berish", color = BgBase, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        } else if (songs.isEmpty()) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Outlined.LibraryMusic, contentDescription = null, tint = TextMuted, modifier = Modifier.size(42.dp))
                Spacer(Modifier.height(14.dp))
                Text("Telefoningizda musiqa fayli topilmadi", color = TextSecondary, fontSize = 14.sp)
            }
        } else {
            // Haqiqiy qo'shiqlar ro'yxati
            Text(
                "Qurilmangizdagi qo'shiqlar",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 8.dp)
            )
            LazyColumn(modifier = Modifier.weight(1f).padding(horizontal = 20.dp)) {
                itemsIndexed(songs) { index, song ->
                    val isCurrent = playerState.currentSong?.id == song.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isCurrent) AccentOrange.copy(alpha = 0.12f) else Color.Transparent,
                                RoundedCornerShape(10.dp)
                            )
                            .clickableNoRipple {
                                if (isCurrent) {
                                    PlayerController.togglePlayPause(context)
                                } else {
                                    PlayerController.playQueue(context, songs, index)
                                }
                                onOpenNowPlaying()
                            }
                            .padding(vertical = 8.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(if (isCurrent) AccentOrange else BgElevated, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCurrent) {
                                Icon(Icons.Filled.GraphicEq, contentDescription = "Hozir ijro etilmoqda", tint = BgBase, modifier = Modifier.size(20.dp))
                            } else {
                                Icon(Icons.Outlined.LibraryMusic, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                song.title,
                                color = if (isCurrent) AccentOrange else TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(song.artist, color = TextSecondary, fontSize = 12.sp, maxLines = 1)
                        }
                        Icon(
                            Icons.Filled.MoreVert, contentDescription = "Ko'proq", tint = TextMuted,
                            modifier = Modifier.clickableNoRipple { songForPlaylistDialog = song }
                        )
                    }
                }
            }
        }

        // Mini-pleyer paneli — faqat biror qo'shiq tanlangan bo'lsa ko'rinadi
        playerState.currentSong?.let { song ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .background(BgElevated)
                    .clickableNoRipple { onOpenNowPlaying() }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(AccentOrange, RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = BgBase, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(song.title, color = TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(
                        if (playerState.isPlaying) "Ijro etilmoqda — ${song.artist}" else "To'xtatilgan — ${song.artist}",
                        color = TextSecondary, fontSize = 11.5.sp, maxLines = 1
                    )
                }
                Icon(
                    if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (playerState.isPlaying) "To'xtatish" else "Ijro etish",
                    tint = TextPrimary,
                    modifier = Modifier.size(26.dp).clickableNoRipple { PlayerController.togglePlayPause(context) }
                )
            }
        }

        BottomNavBar(current = NavTab.HOME, accent = AccentOrange) { tab ->
            when (tab) {
                NavTab.HOME -> {}
                NavTab.SEARCH -> onOpenSearch()
                NavTab.LIBRARY -> onOpenPlaylists()
                NavTab.PROFILE -> onOpenProfile()
            }
        }
    }
}
