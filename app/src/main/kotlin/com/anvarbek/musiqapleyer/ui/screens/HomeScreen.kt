package com.anvarbek.musiqapleyer.ui.screens

import android.content.Intent
import android.media.RingtoneManager
import android.media.audiofx.AudioEffect
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.anvarbek.musiqapleyer.data.LibraryState
import com.anvarbek.musiqapleyer.data.MusicLibrary
import com.anvarbek.musiqapleyer.data.PlaylistStore
import com.anvarbek.musiqapleyer.data.Song
import com.anvarbek.musiqapleyer.permissions.PermissionsState
import com.anvarbek.musiqapleyer.playback.PlayerController
import com.anvarbek.musiqapleyer.prefs.SongSortOption
import com.anvarbek.musiqapleyer.prefs.UserPrefs
import com.anvarbek.musiqapleyer.ui.components.AddToPlaylistDialog
import com.anvarbek.musiqapleyer.ui.components.BottomNavBar
import com.anvarbek.musiqapleyer.ui.components.NavTab
import com.anvarbek.musiqapleyer.ui.components.clickableNoRipple
import com.anvarbek.musiqapleyer.ui.components.rememberAlbumArt
import com.anvarbek.musiqapleyer.ui.theme.*
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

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
    var menuSong by remember { mutableStateOf<Song?>(null) }
    var songPendingDelete by remember { mutableStateOf<Song?>(null) }
    var songForDetails by remember { mutableStateOf<Song?>(null) }
    var showMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    // Saralash tanlovi endi UserPrefs orqali doimiy saqlanadi — ekranlar
    // orasida o'tilganda yoki ilova yopib qayta ochilganda ham o'chmaydi.
    val sortOption by UserPrefs.sortOption
    var editMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val sortedSongs = remember(songs, sortOption) {
        when (sortOption) {
            SongSortOption.DATE_ADDED -> songs.sortedByDescending { it.dateAddedSec }
            SongSortOption.NAME -> songs.sortedBy { it.title.lowercase() }
            SongSortOption.ARTIST -> songs.sortedBy { it.artist.lowercase() }
        }
    }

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

    fun openEqualizer() {
        runCatching {
            val intent = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
                putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
                putExtra(AudioEffect.EXTRA_AUDIO_SESSION, PlayerController.audioSessionId())
                putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
            }
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, "Qurilmangizda ekvalayzer topilmadi", Toast.LENGTH_SHORT).show()
        }
    }

    fun deleteSelected() {
        val idsToDelete = selectedIds.toList()
        if (idsToDelete.isEmpty()) {
            editMode = false
            return
        }
        var remaining = idsToDelete.size
        idsToDelete.forEach { id ->
            val target = songs.firstOrNull { it.id == id }
            if (target == null) {
                remaining--
                return@forEach
            }
            MusicLibrary.deleteSong(context, target) { success ->
                remaining--
                if (success) {
                    PlaylistStore.removeSongFromAllPlaylists(context, id)
                    PlayerController.removeFromQueue(context, id)
                }
                if (remaining <= 0) {
                    LibraryState.refresh(context)
                    selectedIds = emptySet()
                    editMode = false
                    Toast.makeText(context, "Tanlangan qo'shiqlar o'chirildi", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun shareSong(target: Song) {
        runCatching {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "audio/*"
                putExtra(Intent.EXTRA_STREAM, target.uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Qo'shiqni ulashish"))
        }.onFailure {
            Toast.makeText(context, "Ulashib bo'lmadi", Toast.LENGTH_SHORT).show()
        }
    }

    fun deleteSingleSong(target: Song) {
        MusicLibrary.deleteSong(context, target) { success ->
            if (success) {
                PlaylistStore.removeSongFromAllPlaylists(context, target.id)
                PlayerController.removeFromQueue(context, target.id)
                LibraryState.refresh(context)
                Toast.makeText(context, "Qo'shiq o'chirildi", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Qo'shiqni o'chirib bo'lmadi", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun setAsRingtone(target: Song) {
        // Ringtonni dasturiy o'rnatish uchun tizimdan maxsus "sozlamalarni
        // yozish" ruxsati kerak — bu oddiy runtime-dialog emas, foydalanuvchi
        // tizim sozlamalaridan o'zi yoqishi kerak bo'lgan maxsus ruxsat.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.System.canWrite(context)) {
            Toast.makeText(
                context,
                "Ringtonga o'rnatish uchun \"Sozlamalarni o'zgartirish\" ruxsatini yoqing",
                Toast.LENGTH_LONG
            ).show()
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}"))
                )
            }
            return
        }
        runCatching {
            RingtoneManager.setActualDefaultRingtoneUri(context, RingtoneManager.TYPE_RINGTONE, target.uri)
            Toast.makeText(context, "\"${target.title}\" ringtone qilib o'rnatildi", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "Ringtonga o'rnatib bo'lmadi", Toast.LENGTH_SHORT).show()
        }
    }

    songForPlaylistDialog?.let { song ->
        AddToPlaylistDialog(song = song, onDismiss = { songForPlaylistDialog = null })
    }

    songPendingDelete?.let { song ->
        AlertDialog(
            onDismissRequest = { songPendingDelete = null },
            containerColor = BgElevated,
            title = { Text("Qo'shiqni o'chirish?", color = TextPrimary) },
            text = { Text("\"${song.title}\" telefoningizdan butunlay o'chiriladi. Bu amalni ortga qaytarib bo'lmaydi.", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    songPendingDelete = null
                    deleteSingleSong(song)
                }) { Text("O'chirish", color = AccentOrange) }
            },
            dismissButton = {
                TextButton(onClick = { songPendingDelete = null }) { Text("Bekor qilish", color = TextSecondary) }
            }
        )
    }

    songForDetails?.let { song ->
        AlertDialog(
            onDismissRequest = { songForDetails = null },
            containerColor = BgElevated,
            title = { Text("Qo'shiq haqida", color = TextPrimary) },
            text = {
                Column {
                    Text("Nomi: ${song.title}", color = TextSecondary, fontSize = 13.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("Ijrochi: ${song.artist}", color = TextSecondary, fontSize = 13.sp)
                    Spacer(Modifier.height(4.dp))
                    val totalSec = song.durationMs / 1000
                    Text("Davomiyligi: ${totalSec / 60}:${(totalSec % 60).toString().padStart(2, '0')}", color = TextSecondary, fontSize = 13.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { songForDetails = null }) { Text("Yopish", color = AccentOrange) }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = BgElevated,
            title = { Text("Qo'shiqlarni o'chirish?", color = TextPrimary) },
            text = {
                Text(
                    "${selectedIds.size} ta qo'shiq telefoningizdan butunlay o'chiriladi. Bu amalni ortga qaytarib bo'lmaydi.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    deleteSelected()
                }) { Text("O'chirish", color = AccentOrange) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Bekor qilish", color = TextSecondary) }
            }
        )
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onOpenSearch() },
                    modifier = Modifier
                        .size(40.dp)
                        .background(BgElevated, CircleShape)
                ) {
                    Icon(Icons.Filled.Search, contentDescription = "Qidiruv", tint = TextPrimary)
                }
                Spacer(Modifier.width(10.dp))
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier
                            .size(40.dp)
                            .background(BgElevated, CircleShape)
                    ) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Ko'proq", tint = TextPrimary)
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        containerColor = BgElevated
                    ) {
                        DropdownMenuItem(
                            text = { Text("Tahrirlash", color = TextPrimary) },
                            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null, tint = TextPrimary) },
                            onClick = {
                                showMenu = false
                                editMode = true
                                selectedIds = emptySet()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Ovoz balandligi va effektlar", color = TextPrimary) },
                            leadingIcon = { Icon(Icons.Filled.Equalizer, contentDescription = null, tint = TextPrimary) },
                            onClick = {
                                showMenu = false
                                openEqualizer()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Sozlamalar", color = TextPrimary) },
                            leadingIcon = { Icon(Icons.Filled.Settings, contentDescription = null, tint = TextPrimary) },
                            onClick = {
                                showMenu = false
                                onOpenProfile()
                            }
                        )
                    }
                }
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

        if (editMode) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${selectedIds.size} ta tanlandi", color = TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Har bir qo'shiqni birma-bir bosib o'tirmaslik uchun —
                    // bitta bosish bilan ro'yxatdagi hammasini tanlaydi yoki
                    // barchasini bekor qiladi.
                    val allSelected = sortedSongs.isNotEmpty() && selectedIds.size == sortedSongs.size
                    Text(
                        if (allSelected) "Hech birini tanlamaslik" else "Hammasini tanlash",
                        color = AccentOrange,
                        fontSize = 13.sp,
                        modifier = Modifier.clickableNoRipple {
                            selectedIds = if (allSelected) emptySet() else sortedSongs.map { it.id }.toSet()
                        }
                    )
                    Spacer(Modifier.width(18.dp))
                    Text(
                        "Bekor qilish",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.clickableNoRipple {
                            editMode = false
                            selectedIds = emptySet()
                        }
                    )
                    Spacer(Modifier.width(18.dp))
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Tanlanganlarni o'chirish",
                        tint = if (selectedIds.isEmpty()) TextMuted else AccentOrange,
                        modifier = Modifier.size(22.dp).clickableNoRipple {
                            if (selectedIds.isNotEmpty()) showDeleteConfirm = true
                        }
                    )
                }
            }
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
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Qurilmangizdagi qo'shiqlar",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Box {
                    Row(
                        modifier = Modifier.clickableNoRipple { showSortMenu = true },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Sort, contentDescription = "Saralash", tint = TextSecondary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(sortOption.label, color = TextSecondary, fontSize = 12.sp)
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false },
                        containerColor = BgElevated
                    ) {
                        SongSortOption.values().forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        option.label,
                                        color = if (option == sortOption) AccentOrange else TextPrimary
                                    )
                                },
                                onClick = {
                                    UserPrefs.setSortOption(context, option)
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
            }
            Box(modifier = Modifier.weight(1f)) {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                itemsIndexed(sortedSongs, key = { _, song -> song.id }) { index, song ->
                    val isCurrent = playerState.currentSong?.id == song.id
                    val isSelected = song.id in selectedIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                when {
                                    isSelected -> AccentOrange.copy(alpha = 0.18f)
                                    isCurrent -> AccentOrange.copy(alpha = 0.12f)
                                    else -> Color.Transparent
                                },
                                RoundedCornerShape(10.dp)
                            )
                            .clickableNoRipple {
                                if (editMode) {
                                    selectedIds = if (isSelected) selectedIds - song.id else selectedIds + song.id
                                } else {
                                    if (isCurrent) {
                                        PlayerController.togglePlayPause(context)
                                    } else {
                                        PlayerController.playQueue(context, sortedSongs, index)
                                    }
                                    onOpenNowPlaying()
                                }
                            }
                            .padding(vertical = 8.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (editMode) {
                            Icon(
                                if (isSelected) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                                contentDescription = null,
                                tint = if (isSelected) AccentOrange else TextMuted,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        val rowArt = rememberAlbumArt(song)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isCurrent) AccentOrange else BgElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                isCurrent -> Icon(Icons.Filled.GraphicEq, contentDescription = "Hozir ijro etilmoqda", tint = BgBase, modifier = Modifier.size(20.dp))
                                rowArt != null -> Image(
                                    bitmap = rowArt.asImageBitmap(),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                                else -> Icon(Icons.Outlined.LibraryMusic, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(20.dp))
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
                        if (!editMode) {
                            Box {
                                Icon(
                                    Icons.Filled.MoreVert, contentDescription = "Ko'proq", tint = TextMuted,
                                    modifier = Modifier.clickableNoRipple { menuSong = song }
                                )
                                DropdownMenu(
                                    expanded = menuSong?.id == song.id,
                                    onDismissRequest = { menuSong = null },
                                    containerColor = BgElevated
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Pleylistga qo'shish", color = TextPrimary) },
                                        leadingIcon = { Icon(Icons.Filled.PlaylistAdd, contentDescription = null, tint = TextPrimary) },
                                        onClick = {
                                            menuSong = null
                                            songForPlaylistDialog = song
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Ulashish", color = TextPrimary) },
                                        leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null, tint = TextPrimary) },
                                        onClick = {
                                            menuSong = null
                                            shareSong(song)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Trek tafsilotlari", color = TextPrimary) },
                                        leadingIcon = { Icon(Icons.Filled.Info, contentDescription = null, tint = TextPrimary) },
                                        onClick = {
                                            menuSong = null
                                            songForDetails = song
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Ringtonga o'rnatish", color = TextPrimary) },
                                        leadingIcon = { Icon(Icons.Filled.MusicNote, contentDescription = null, tint = TextPrimary) },
                                        onClick = {
                                            menuSong = null
                                            setAsRingtone(song)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("O'chirish", color = AccentOrange) },
                                        leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = AccentOrange) },
                                        onClick = {
                                            menuSong = null
                                            songPendingDelete = song
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Qo'shiqlar ro'yxati uzun bo'lsa, o'ng chetda Samsung Music'dagi
            // kabi ingichka, uzun vertikal chiziqcha (scrollbar) chiqadi —
            // uni qo'l bilan yuqoriga/pastga sudrab butun ro'yxatni tez
            // aylantirish mumkin.
            val canScrollDown by remember { derivedStateOf { listState.canScrollForward } }
            val canScrollUp by remember { derivedStateOf { listState.canScrollBackward } }
            if ((canScrollDown || canScrollUp) && sortedSongs.isNotEmpty()) {
                val maxIndex = (sortedSongs.size - 1).coerceAtLeast(1)
                val thumbSizeDp = 64.dp
                val density = LocalDensity.current
                val thumbSizePx = with(density) { thumbSizeDp.toPx() }
                var dragOffsetPx by remember { mutableStateOf<Float?>(null) }

                BoxWithConstraints(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .width(28.dp)
                        .padding(vertical = 4.dp)
                ) {
                    val trackHeightPx = with(density) { maxHeight.toPx() }
                    val maxOffsetPx = (trackHeightPx - thumbSizePx).coerceAtLeast(0f)
                    val scrollFraction by remember {
                        derivedStateOf { (listState.firstVisibleItemIndex.toFloat() / maxIndex).coerceIn(0f, 1f) }
                    }
                    val thumbOffsetPx = dragOffsetPx ?: (scrollFraction * maxOffsetPx)

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset { IntOffset(0, thumbOffsetPx.roundToInt()) }
                            .width(28.dp)
                            .height(thumbSizeDp)
                            .pointerInput(maxIndex, maxOffsetPx) {
                                detectDragGestures(
                                    onDragStart = { dragOffsetPx = thumbOffsetPx },
                                    onDragEnd = { dragOffsetPx = null },
                                    onDragCancel = { dragOffsetPx = null }
                                ) { change, dragAmount ->
                                    change.consume()
                                    val updated = (dragOffsetPx ?: thumbOffsetPx).plus(dragAmount.y).coerceIn(0f, maxOffsetPx)
                                    dragOffsetPx = updated
                                    val targetIndex = if (maxOffsetPx > 0f) {
                                        ((updated / maxOffsetPx) * maxIndex).roundToInt().coerceIn(0, maxIndex)
                                    } else 0
                                    coroutineScope.launch { listState.scrollToItem(targetIndex) }
                                }
                            },
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(44.dp)
                                .background(TextMuted.copy(alpha = 0.6f), RoundedCornerShape(50))
                        )
                    }
                }
            }
            }
        }

        // Mini-pleyer paneli — faqat biror qo'shiq tanlangan bo'lsa ko'rinadi.
        // Premium ko'rinish uchun: yumaloq yuqori burchaklar, soya, albom
        // rasmi va pastida qo'shiqning qancha joyi o'tilganini ko'rsatadigan
        // ingichka progress chiziq.
        playerState.currentSong?.let { song ->
            val miniArt = rememberAlbumArt(song)
            val progressFraction = if (playerState.durationMs > 0) {
                (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
            } else 0f
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(10.dp, RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                    .background(BgElevated, RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                    // Oddiy bosish HAM, Samsung Music'dagi kabi tepaga surish
                    // HAM "Musiqa yangramoqda" sahifasini ochadi. Ikkala
                    // gesture'ni (bosish va surish) BITTA pointerInput ichida,
                    // alohida coroutine'larda tinglaymiz — shunda Compose'ning
                    // bosish (clickable) detektori tepaga surish harakatini
                    // "yutib qolmaydi" (ikkisi alohida Modifier bo'lsa, ba'zan
                    // bir-biriga xalaqit berib, surish umuman ishlamay qolgan).
                    .pointerInput(Unit) {
                        coroutineScope {
                            launch {
                                detectTapGestures(onTap = { onOpenNowPlaying() })
                            }
                            launch {
                                var totalDrag = 0f
                                detectVerticalDragGestures(
                                    onDragStart = { totalDrag = 0f },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        totalDrag += dragAmount
                                    },
                                    onDragEnd = {
                                        if (totalDrag < -40f) onOpenNowPlaying()
                                        totalDrag = 0f
                                    },
                                    onDragCancel = { totalDrag = 0f }
                                )
                            }
                        }
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(AccentOrange),
                        contentAlignment = Alignment.Center
                    ) {
                        if (miniArt != null) {
                            Image(
                                bitmap = miniArt.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = BgBase, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(song.title, color = TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text(
                            if (playerState.isPlaying) "Ijro etilmoqda — ${song.artist}" else "To'xtatilgan — ${song.artist}",
                            color = TextSecondary, fontSize = 11.5.sp, maxLines = 1
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(AccentOrange.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playerState.isPlaying) "To'xtatish" else "Ijro etish",
                            tint = AccentOrange,
                            modifier = Modifier.size(20.dp).clickableNoRipple { PlayerController.togglePlayPause(context) }
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(TextMuted.copy(alpha = 0.25f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progressFraction)
                            .background(AccentOrange)
                    )
                }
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
