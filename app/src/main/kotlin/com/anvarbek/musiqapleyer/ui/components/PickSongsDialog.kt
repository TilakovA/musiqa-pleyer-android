package com.anvarbek.musiqapleyer.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anvarbek.musiqapleyer.data.LibraryState
import com.anvarbek.musiqapleyer.data.PlaylistStore
import com.anvarbek.musiqapleyer.ui.theme.AccentOrange
import com.anvarbek.musiqapleyer.ui.theme.BgElevated
import com.anvarbek.musiqapleyer.ui.theme.TextMuted
import com.anvarbek.musiqapleyer.ui.theme.TextPrimary
import com.anvarbek.musiqapleyer.ui.theme.TextSecondary

/**
 * Berilgan pleylistga qo'shiq(lar) qo'shish/olib tashlash uchun to'liq
 * kutubxona ro'yxatini ko'rsatadigan dialog — har bir qatorga bosilsa,
 * qo'shiq o'sha pleylistga qo'shiladi yoki undan olib tashlanadi.
 */
@Composable
fun PickSongsDialog(playlistId: String, playlistTitle: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val allSongs by LibraryState.songs
    val playlists by PlaylistStore.playlists
    val currentIds = playlists.firstOrNull { it.id == playlistId }?.songIds ?: emptyList()

    var query by remember { mutableStateOf("") }
    val visibleSongs = remember(query, allSongs) {
        if (query.isBlank()) allSongs
        else allSongs.filter {
            it.title.contains(query, ignoreCase = true) || it.artist.contains(query, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgElevated,
        title = { Text("\"$playlistTitle\"ga qo'shiq qo'shish", color = TextPrimary) },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text("Qo'shiqlar ichidan qidirish") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AccentOrange
                    )
                )
                Spacer(Modifier.height(10.dp))

                if (visibleSongs.isEmpty()) {
                    Text(
                        if (allSongs.isEmpty()) "Qurilmada qo'shiq topilmadi" else "Hech narsa topilmadi",
                        color = TextMuted, fontSize = 13.sp
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                        items(visibleSongs) { song ->
                            val checked = currentIds.contains(song.id)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickableNoRipple { PlaylistStore.toggleSong(context, playlistId, song.id) }
                                    .padding(vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(song.title, color = TextPrimary, fontSize = 14.sp, maxLines = 1)
                                    Text(song.artist, color = TextSecondary, fontSize = 12.sp, maxLines = 1)
                                }
                                if (checked) {
                                    Icon(Icons.Filled.Check, contentDescription = "Qo'shilgan", tint = AccentOrange)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tayyor", color = AccentOrange) }
        }
    )
}
