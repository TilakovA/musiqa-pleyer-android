package com.anvarbek.musiqapleyer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anvarbek.musiqapleyer.data.LibraryState
import com.anvarbek.musiqapleyer.data.PlaylistStore
import com.anvarbek.musiqapleyer.playback.PlayerController
import com.anvarbek.musiqapleyer.ui.components.PickSongsDialog
import com.anvarbek.musiqapleyer.ui.components.clickableNoRipple
import com.anvarbek.musiqapleyer.ui.theme.*

@Composable
fun PlaylistDetailScreen(
    playlistId: String,
    onBack: () -> Unit,
    onOpenNowPlaying: () -> Unit
) {
    val context = LocalContext.current
    val playlists by PlaylistStore.playlists
    val playlist = playlists.firstOrNull { it.id == playlistId }
    val allSongs by LibraryState.songs
    val playerState by PlayerController.state.collectAsState()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showAddSongsDialog by remember { mutableStateOf(false) }

    val songsInPlaylist = remember(playlist, allSongs) {
        val ids = playlist?.songIds ?: emptyList()
        ids.mapNotNull { id -> allSongs.firstOrNull { it.id == id } }
    }

    if (showDeleteDialog && playlist != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = BgElevated,
            title = { Text("Pleylistni o'chirish?", color = TextPrimary) },
            text = { Text("\"${playlist.title}\" o'chiriladi. Qo'shiqlarning o'zi telefoningizda qoladi.", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    PlaylistStore.delete(context, playlist.id)
                    showDeleteDialog = false
                    onBack()
                }) { Text("O'chirish", color = AccentOrange) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Bekor qilish", color = TextSecondary) }
            }
        )
    }

    if (showAddSongsDialog && playlist != null) {
        PickSongsDialog(
            playlistId = playlist.id,
            playlistTitle = playlist.title,
            onDismiss = { showAddSongsDialog = false }
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(BgBase)) {

        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp, 24.dp, 16.dp, 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Orqaga", tint = TextPrimary)
            }
            Text(
                playlist?.title ?: "Pleylist",
                color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            if (playlist != null) {
                IconButton(onClick = { showAddSongsDialog = true }) {
                    Icon(Icons.Filled.Add, contentDescription = "Qo'shiq qo'shish", tint = AccentOrange)
                }
                IconButton(onClick = { showDeleteDialog = true }) {
                    Icon(Icons.Filled.Delete, contentDescription = "O'chirish", tint = TextMuted)
                }
            }
        }

        if (playlist == null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Pleylist topilmadi", color = TextSecondary)
            }
            return@Column
        }

        if (songsInPlaylist.isEmpty()) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Outlined.LibraryMusic, contentDescription = null, tint = TextMuted, modifier = Modifier.size(42.dp))
                Spacer(Modifier.height(14.dp))
                Text(
                    "Bu yerda hali qo'shiq yo'q.",
                    color = TextSecondary, fontSize = 13.5.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .background(AccentOrange, RoundedCornerShape(999.dp))
                        .clickableNoRipple { showAddSongsDialog = true }
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Text("Qo'shiq qo'shish", color = BgBase, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f).padding(horizontal = 20.dp)) {
                itemsIndexed(songsInPlaylist) { index, song ->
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
                                    PlayerController.playQueue(context, songsInPlaylist, index)
                                }
                                onOpenNowPlaying()
                            }
                            .padding(vertical = 8.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp).background(if (isCurrent) AccentOrange else BgElevated, RoundedCornerShape(10.dp)),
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
                            Text(song.title, color = if (isCurrent) AccentOrange else TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Text(song.artist, color = TextSecondary, fontSize = 12.sp, maxLines = 1)
                        }
                        Icon(
                            Icons.Filled.Close, contentDescription = "Pleylistdan olib tashlash", tint = TextMuted,
                            modifier = Modifier.size(18.dp).clickableNoRipple {
                                PlaylistStore.removeSong(context, playlist.id, song.id)
                            }
                        )
                    }
                }
            }
        }
    }
}
