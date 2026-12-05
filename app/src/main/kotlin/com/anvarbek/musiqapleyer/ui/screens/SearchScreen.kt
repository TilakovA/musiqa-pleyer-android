package com.anvarbek.musiqapleyer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anvarbek.musiqapleyer.ui.components.BottomNavBar
import com.anvarbek.musiqapleyer.ui.components.NavTab
import com.anvarbek.musiqapleyer.ui.components.clickableNoRipple
import com.anvarbek.musiqapleyer.ui.theme.*

private data class Genre(val title: String, val color: Color)

private val genres = listOf(
    Genre("Pop", AccentPurple),
    Genre("Rok", AccentTeal),
    Genre("Hip-Hop", AccentOrange),
    Genre("Jazz", AccentYellow),
    Genre("Elektron", Color(0xFF4C6FFF)),
    Genre("Milliy", Color(0xFFE0607E))
)

private val recentSearches = listOf("Sevara Nazarova", "Milliy jarangli qo'shiqlar", "Jahongir Fozil")

@Composable
fun SearchScreen(
    onCancel: () -> Unit,
    onOpenHome: () -> Unit,
    onOpenPlaylists: () -> Unit
) {
    var query by remember { mutableStateOf("lofi") }

    Column(modifier = Modifier.fillMaxSize().background(BgBase)) {

        Column(modifier = Modifier.padding(20.dp, 28.dp, 20.dp, 10.dp)) {
            Text("Qidiruv", color = TextPrimary, fontSize = 26.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .border(1.5.dp, AccentOrange, RoundedCornerShape(999.dp))
                        .background(BgElevated, RoundedCornerShape(999.dp))
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = AccentOrange, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = TextPrimary, fontSize = 14.sp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text("Bekor qilish", color = TextSecondary, fontSize = 13.5.sp, modifier = Modifier.clickableNoRipple { onCancel() })
            }
        }

        Column(modifier = Modifier.weight(1f).padding(horizontal = 20.dp)) {
            Text(
                "Janrlar bo'yicha ko'rish",
                color = TextPrimary, fontSize = 16.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // 2 ustunli janr katakchalari (oddiy FlowRow o'rniga ikki qatorli Row)
            genres.chunked(2).forEach { rowGenres ->
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                    rowGenres.forEach { g ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = if (rowGenres.indexOf(g) == 0) 10.dp else 0.dp)
                                .height(64.dp)
                                .background(g.color, RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            contentAlignment = Alignment.BottomStart
                        ) {
                            Text(g.title, color = Color(0xFF15171C), fontSize = 13.5.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                "So'nggi qidiruvlar",
                color = TextPrimary, fontSize = 16.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            recentSearches.forEach { term ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.History, contentDescription = null, tint = TextMuted, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(term, color = Color(0xFFD7D8DE), fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = { /* o'chirish */ }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "O'chirish", tint = TextMuted, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }

        BottomNavBar(current = NavTab.SEARCH, accent = AccentOrange) { tab ->
            when (tab) {
                NavTab.HOME -> onOpenHome()
                NavTab.SEARCH -> {}
                NavTab.LIBRARY -> onOpenPlaylists()
                NavTab.PROFILE -> {}
            }
        }
    }
}
