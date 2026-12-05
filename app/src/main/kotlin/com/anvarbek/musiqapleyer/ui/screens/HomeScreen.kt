package com.anvarbek.musiqapleyer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anvarbek.musiqapleyer.ui.components.BottomNavBar
import com.anvarbek.musiqapleyer.ui.components.NavTab
import com.anvarbek.musiqapleyer.ui.components.clickableNoRipple
import com.anvarbek.musiqapleyer.ui.theme.*

private data class RecentItem(val title: String, val artist: String, val color: Color)
private data class PlaylistItem(val title: String, val count: Int, val color: Color)

private val recentItems = listOf(
    RecentItem("Yurak yo'llari", "Sevara Nazarova", AccentOrange),
    RecentItem("Tungi sayr", "Jahongir Fozil", AccentTeal),
    RecentItem("Dam olish", "Turli ijrochilar", AccentPurple)
)

private val playlistItems = listOf(
    PlaylistItem("Sevimlilar", 48, BgElevated),
    PlaylistItem("Sport uchun", 21, BgElevated)
)

@Composable
fun HomeScreen(
    onOpenNowPlaying: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenSearch: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgBase)
    ) {
        // Sarlavha
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Xayrli kun, Anvarbek", color = TextSecondary, fontSize = 13.sp)
                Text(
                    "Musiqangiz",
                    color = TextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(
                onClick = { /* sozlamalar */ },
                modifier = Modifier
                    .size(40.dp)
                    .background(BgElevated, CircleShape)
            ) {
                Icon(Icons.Filled.MoreVert, contentDescription = "Sozlamalar", tint = TextPrimary)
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

        // So'nggi tinglangan
        Text(
            "So'nggi tinglangan",
            color = TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 12.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(recentItems) { item ->
                Column(
                    modifier = Modifier
                        .width(104.dp)
                        .clickableNoRipple { onOpenNowPlaying() }
                ) {
                    Box(
                        modifier = Modifier
                            .size(104.dp)
                            .background(item.color, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.LibraryMusic, contentDescription = null, tint = BgBase, modifier = Modifier.size(32.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(item.title, color = TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(item.artist, color = TextSecondary, fontSize = 11.5.sp, maxLines = 1)
                }
            }
        }

        // Pleylistlar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Pleylistlaringiz", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "Barchasi",
                color = TextSecondary,
                fontSize = 12.5.sp,
                modifier = Modifier.clickableNoRipple { onOpenPlaylists() }
            )
        }
        Column(modifier = Modifier.weight(1f).padding(horizontal = 20.dp)) {
            playlistItems.forEach { pl ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .clickableNoRipple { onOpenPlaylists() },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .background(BgElevated, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.LibraryMusic, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(pl.title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("${pl.count} ta qo'shiq", color = TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }

        // Mini-pleyer paneli (pastda doim ko'rinadi)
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
                Icon(Icons.Outlined.LibraryMusic, contentDescription = null, tint = BgBase, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Yurak yo'llari", color = TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text("Sevara Nazarova", color = TextSecondary, fontSize = 11.5.sp, maxLines = 1)
            }
            Icon(Icons.Filled.PlayArrow, contentDescription = "Ijro etish", tint = TextPrimary)
        }

        BottomNavBar(current = NavTab.HOME, accent = AccentOrange) { tab ->
            when (tab) {
                NavTab.HOME -> {}
                NavTab.SEARCH -> onOpenSearch()
                NavTab.LIBRARY -> onOpenPlaylists()
                NavTab.PROFILE -> {}
            }
        }
    }
}
