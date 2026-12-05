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
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anvarbek.musiqapleyer.ui.components.BottomNavBar
import com.anvarbek.musiqapleyer.ui.components.NavTab
import com.anvarbek.musiqapleyer.ui.components.clickableNoRipple
import com.anvarbek.musiqapleyer.ui.theme.*

private data class Playlist(val title: String, val count: Int, val color: Color)

private val playlists = listOf(
    Playlist("Sevimlilar", 48, AccentOrange),
    Playlist("Sport uchun", 21, AccentTeal),
    Playlist("Tungi sayr", 15, AccentPurple),
    Playlist("Yo'l-yo'lakay", 33, AccentYellow)
)

@Composable
fun PlaylistsScreen(
    onOpenNowPlaying: () -> Unit,
    onOpenHome: () -> Unit,
    onOpenSearch: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(BgBase)) {

        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp, 28.dp, 20.dp, 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Pleylistlar", color = TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            IconButton(
                onClick = { /* yangi pleylist */ },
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
                .border(1.5.dp, Color(0xFF343740), RoundedCornerShape(14.dp))
                .clickableNoRipple { /* yangi pleylist yaratish */ }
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
            Text("Yangi pleylist yaratish", color = Color(0xFFD7D8DE), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }

        LazyColumn(modifier = Modifier.weight(1f).padding(horizontal = 20.dp)) {
            items(playlists) { pl ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                        .clickableNoRipple { onOpenNowPlaying() },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(52.dp).background(pl.color, RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.LibraryMusic, contentDescription = null, tint = BgBase, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(pl.title, color = TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                        Text("${pl.count} ta qo'shiq", color = TextSecondary, fontSize = 12.sp)
                    }
                    Icon(Icons.Filled.MoreVert, contentDescription = "Ko'proq", tint = TextMuted)
                }
            }
        }

        BottomNavBar(current = NavTab.LIBRARY, accent = AccentOrange) { tab ->
            when (tab) {
                NavTab.HOME -> onOpenHome()
                NavTab.SEARCH -> onOpenSearch()
                NavTab.LIBRARY -> {}
                NavTab.PROFILE -> {}
            }
        }
    }
}
