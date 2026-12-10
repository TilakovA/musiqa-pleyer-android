package com.anvarbek.musiqapleyer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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

private val genreColors = listOf(AccentPurple, AccentTeal, AccentOrange, AccentYellow, Color(0xFF4C6FFF), Color(0xFFE0607E))

// Qo'shiqlarning haqiqiy janr metama'lumoti ko'pincha ishonchsiz (fayl nomi,
// telefon raqami va hokazo bo'lib chiqadi), shuning uchun "Janrlar bo'yicha
// ko'rish" bo'limida faqat shu 4 ta mashhur/trenddagi qidiruv ko'rsatiladi —
// bosilganda nomi yoki ijrochisi shu so'zni o'z ichiga olgan qo'shiqlar
// qidiriladi (haqiqiy janr tegiga bog'liq emas).
private val trendingSearches = listOf("Rock", "Pop", "Hip-Hop", "Jazz", "Electronic", "Klassika")

@Composable
fun SearchScreen(
    onCancel: () -> Unit,
    onOpenHome: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenNowPlaying: () -> Unit
) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val audioGranted by PermissionsState.audioGranted
    val playerState by PlayerController.state.collectAsState()
    val allSongs by LibraryState.songs
    val recentSearches by UserPrefs.recentSearches

    var query by remember { mutableStateOf("") }
    var songForPlaylistDialog by remember { mutableStateOf<Song?>(null) }
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(audioGranted) {
        if (audioGranted && allSongs.isEmpty()) LibraryState.refresh(context)
    }

    // Qidiruv ekrani ochilishi bilan avtomatik fokus olib, klaviaturani chiqaradi.
    LaunchedEffect(Unit) {
        searchFocusRequester.requestFocus()
        keyboard?.show()
    }

    val isFiltering = query.isNotBlank()

    val results = remember(query, allSongs) {
        if (query.isBlank()) {
            emptyList()
        } else {
            allSongs.filter {
                it.title.contains(query, ignoreCase = true) || it.artist.contains(query, ignoreCase = true)
            }
        }
    }

    fun commitSearch() {
        if (query.isNotBlank()) {
            UserPrefs.addSearch(context, query)
            keyboard?.hide()
        }
    }

    songForPlaylistDialog?.let { song ->
        AddToPlaylistDialog(song = song, onDismiss = { songForPlaylistDialog = null })
    }

    Column(modifier = Modifier.fillMaxSize().background(BgBase)) {

        Column(modifier = Modifier.padding(20.dp, 28.dp, 20.dp, 10.dp)) {
            Text("Qidiruv", color = TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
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
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text("Qo'shiq, ijrochi qidirish", color = TextSecondary, fontSize = 14.sp)
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(color = TextPrimary, fontSize = 14.sp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { commitSearch() }),
                            modifier = Modifier.fillMaxWidth().focusRequester(searchFocusRequester)
                        )
                    }
                    if (query.isNotEmpty()) {
                        Icon(
                            Icons.Filled.Close, contentDescription = "Tozalash", tint = TextMuted,
                            modifier = Modifier.size(16.dp).clickableNoRipple { query = "" }
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text("Bekor qilish", color = TextSecondary, fontSize = 13.5.sp, modifier = Modifier.clickableNoRipple { onCancel() })
            }
        }

        Box(modifier = Modifier.weight(1f).padding(horizontal = 20.dp)) {
            when {
                !audioGranted -> {
                    Column(Modifier.fillMaxSize()) {
                        Spacer(Modifier.height(40.dp))
                        Text(
                            "Qo'shiqlarni qidirish uchun fayllarga kirish ruxsati kerak (Bosh sahifadan bering).",
                            color = TextSecondary, fontSize = 13.5.sp
                        )
                    }
                }

                isFiltering -> {
                    Column(Modifier.fillMaxSize()) {
                    Text(
                        if (results.isEmpty()) "Hech narsa topilmadi" else "${results.size} ta natija",
                        color = TextSecondary, fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                    LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        items(results) { song ->
                            val isCurrent = playerState.currentSong?.id == song.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (isCurrent) AccentOrange.copy(alpha = 0.12f) else Color.Transparent,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickableNoRipple {
                                        commitSearch()
                                        if (isCurrent) {
                                            PlayerController.togglePlayPause(context)
                                        } else {
                                            PlayerController.playQueue(context, results, results.indexOf(song))
                                        }
                                        onOpenNowPlaying()
                                    }
                                    .padding(vertical = 8.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(44.dp).background(if (isCurrent) AccentOrange else BgElevated, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isCurrent) {
                                        Icon(Icons.Filled.GraphicEq, contentDescription = "Hozir ijro etilmoqda", tint = BgBase, modifier = Modifier.size(18.dp))
                                    } else {
                                        Icon(Icons.Outlined.LibraryMusic, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(song.title, color = if (isCurrent) AccentOrange else TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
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
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            "Janrlar bo'yicha ko'rish",
                            color = TextPrimary, fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        trendingSearches.chunked(2).forEach { rowTerms ->
                            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                                rowTerms.forEachIndexed { i, term ->
                                    val color = genreColors[trendingSearches.indexOf(term) % genreColors.size]
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = if (i == 0) 10.dp else 0.dp)
                                            .height(64.dp)
                                            .background(color, RoundedCornerShape(12.dp))
                                            .clickableNoRipple { query = term }
                                            .padding(10.dp),
                                        contentAlignment = Alignment.BottomStart
                                    ) {
                                        Text(term, color = Color(0xFF15171C), fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                }
                            }
                        }

                        if (recentSearches.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "So'nggi qidiruvlar",
                                color = TextPrimary, fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                            recentSearches.forEach { term ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickableNoRipple { query = term }
                                        .padding(vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.History, contentDescription = null, tint = TextMuted, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Text(term, color = Color(0xFFD7D8DE), fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { UserPrefs.removeSearch(context, term) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Filled.Close, contentDescription = "O'chirish", tint = TextMuted, modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        BottomNavBar(current = NavTab.SEARCH, accent = AccentOrange) { tab ->
            when (tab) {
                NavTab.HOME -> onOpenHome()
                NavTab.SEARCH -> {}
                NavTab.LIBRARY -> onOpenPlaylists()
                NavTab.PROFILE -> onOpenProfile()
            }
        }
    }
}
