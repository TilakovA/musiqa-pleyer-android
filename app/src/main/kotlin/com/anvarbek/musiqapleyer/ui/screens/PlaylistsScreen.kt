package com.anvarbek.musiqapleyer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anvarbek.musiqapleyer.data.Playlist
import com.anvarbek.musiqapleyer.data.PlaylistStore
import com.anvarbek.musiqapleyer.ui.components.BottomNavBar
import com.anvarbek.musiqapleyer.ui.components.NavTab
import com.anvarbek.musiqapleyer.ui.components.clickableNoRipple
import com.anvarbek.musiqapleyer.ui.theme.*

private val playlistColors = listOf(AccentOrange, AccentTeal, AccentPurple, AccentYellow)

@Composable
fun PlaylistsScreen(
    onOpenPlaylist: (String) -> Unit,
    onOpenHome: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val context = LocalContext.current
    val playlists by PlaylistStore.playlists
    var showCreateDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = BgElevated,
            title = { Text("Yangi pleylist", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    placeholder = { Text("Masalan: Sport uchun") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AccentOrange
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) {
                        PlaylistStore.create(context, newName)
                        newName = ""
                        showCreateDialog = false
                    }
                }) { Text("Yaratish", color = AccentOrange) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Bekor qilish", color = TextSecondary) }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(BgBase)) {

        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp, 28.dp, 20.dp, 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Pleylistlar", color = TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            IconButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.size(40.dp).background(AccentOrange, CircleShape)
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Yangi pleylist", tint = BgBase)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp)
                .border(1.5.dp, androidx.compose.ui.graphics.Color(0xFF343740), RoundedCornerShape(14.dp))
                .clickableNoRipple { showCreateDialog = true }
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(46.dp).background(BgElevated, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = AccentOrange)
            }
            Spacer(Modifier.width(14.dp))
            Text("Yangi pleylist yaratish", color = androidx.compose.ui.graphics.Color(0xFFD7D8DE), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }

        if (playlists.isEmpty()) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Outlined.LibraryMusic, contentDescription = null, tint = TextMuted, modifier = Modifier.size(42.dp))
                Spacer(Modifier.height(14.dp))
                Text("Hali pleylist yaratilmagan", color = TextSecondary, fontSize = 14.sp)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f).padding(horizontal = 20.dp)) {
                items(playlists) { pl: Playlist ->
                    val color = playlistColors[kotlin.math.abs(pl.id.hashCode()) % playlistColors.size]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp)
                            .clickableNoRipple { onOpenPlaylist(pl.id) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(52.dp).background(color, RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.LibraryMusic, contentDescription = null, tint = BgBase, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(pl.title, color = TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                            Text("${pl.songIds.size} ta qo'shiq", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        BottomNavBar(current = NavTab.LIBRARY, accent = AccentOrange) { tab ->
            when (tab) {
                NavTab.HOME -> onOpenHome()
                NavTab.SEARCH -> onOpenSearch()
                NavTab.LIBRARY -> {}
                NavTab.PROFILE -> onOpenProfile()
            }
        }
    }
}
