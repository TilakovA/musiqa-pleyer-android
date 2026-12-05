package com.anvarbek.musiqapleyer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import com.anvarbek.musiqapleyer.data.PlaylistStore
import com.anvarbek.musiqapleyer.data.Song
import com.anvarbek.musiqapleyer.ui.theme.AccentOrange
import com.anvarbek.musiqapleyer.ui.theme.BgElevated
import com.anvarbek.musiqapleyer.ui.theme.TextMuted
import com.anvarbek.musiqapleyer.ui.theme.TextPrimary

/**
 * Qo'shiqni bitta yoki bir nechta pleylistga qo'shish/olib tashlash uchun
 * dialog. Shu yerdan yangi pleylist ham yaratish mumkin.
 */
@Composable
fun AddToPlaylistDialog(song: Song, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val playlists by PlaylistStore.playlists
    var newPlaylistName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgElevated,
        title = { Text("Pleylistga qo'shish", color = TextPrimary) },
        text = {
            Column {
                if (playlists.isEmpty()) {
                    Text("Hali pleylist yo'q — birinchisini pastda yarating.", color = TextMuted, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
                        items(playlists) { pl ->
                            val checked = pl.songIds.contains(song.id)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickableNoRipple { PlaylistStore.toggleSong(context, pl.id, song.id) }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(pl.title, color = TextPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
                                if (checked) {
                                    Icon(Icons.Filled.Check, contentDescription = "Qo'shilgan", tint = AccentOrange)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        placeholder = { Text("Yangi pleylist nomi") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButtonNoRipple(
                        enabled = newPlaylistName.isNotBlank(),
                        onClick = {
                            val created = PlaylistStore.create(context, newPlaylistName)
                            PlaylistStore.toggleSong(context, created.id, song.id)
                            newPlaylistName = ""
                        }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tayyor", color = AccentOrange) }
        }
    )
}

@Composable
private fun IconButtonNoRipple(enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .background(if (enabled) AccentOrange else TextMuted, RoundedCornerShape(10.dp))
            .then(if (enabled) Modifier.clickableNoRipple(onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Filled.Add, contentDescription = "Yangi pleylist yaratish", tint = androidx.compose.ui.graphics.Color(0xFF15171C))
    }
}
