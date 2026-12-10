package com.anvarbek.musiqapleyer.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Description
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anvarbek.musiqapleyer.BuildConfig
import com.anvarbek.musiqapleyer.data.LibraryState
import com.anvarbek.musiqapleyer.data.PlaylistStore
import com.anvarbek.musiqapleyer.prefs.ThemeMode
import com.anvarbek.musiqapleyer.prefs.ThemePrefs
import com.anvarbek.musiqapleyer.prefs.UserPrefs
import com.anvarbek.musiqapleyer.ui.components.BottomNavBar
import com.anvarbek.musiqapleyer.ui.components.NavTab
import com.anvarbek.musiqapleyer.ui.components.clickableNoRipple
import com.anvarbek.musiqapleyer.ui.theme.*

@Composable
fun ProfileScreen(
    onOpenHome: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenPlaylists: () -> Unit
) {
    val context = LocalContext.current
    val savedName by UserPrefs.userName
    val songs by LibraryState.songs
    val playlists by PlaylistStore.playlists
    val themeMode by ThemePrefs.mode

    var nameInput by remember(savedName) { mutableStateOf(savedName) }
    var isEditing by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = BgElevated,
            title = { Text("Ilova haqida", color = TextPrimary) },
            text = {
                Column {
                    Text("Musiqa Pleyer", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Versiya: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        color = TextSecondary, fontSize = 13.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Qurilmangizdagi musiqalarni oflayn tinglash uchun Kotlin va Jetpack Compose asosida yaratilgan ilova.",
                        color = TextSecondary, fontSize = 13.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("Muallif: Anvarbek Tilakov", color = TextSecondary, fontSize = 13.sp)
                    Text("Yaratilgan joyi: O'zbekiston", color = TextSecondary, fontSize = 13.sp)
                    Text("Yil: 2026", color = TextSecondary, fontSize = 13.sp)
                    Spacer(Modifier.height(14.dp))
                    Text("Bog'lanish uchun:", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickableNoRipple {
                                try {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/Nebulix_Development"))
                                    )
                                } catch (e: ActivityNotFoundException) {
                                    Toast.makeText(context, "Telegram ochilmadi", Toast.LENGTH_SHORT).show()
                                }
                            }
                            .padding(vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.Send, contentDescription = null, tint = AccentOrange, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Telegram: @Nebulix_Development", color = AccentOrange, fontSize = 13.sp)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickableNoRipple {
                                try {
                                    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:space.nebulix@gmail.com"))
                                    context.startActivity(intent)
                                } catch (e: ActivityNotFoundException) {
                                    Toast.makeText(context, "Pochta ilovasi topilmadi", Toast.LENGTH_SHORT).show()
                                }
                            }
                            .padding(vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.Email, contentDescription = null, tint = AccentOrange, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Email: space.nebulix@gmail.com", color = AccentOrange, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Yopish", color = AccentOrange) }
            }
        )
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            containerColor = BgElevated,
            title = { Text("Foydalanish shartlari (Oferta)", color = TextPrimary) },
            text = {
                Column(modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                    Text(
                        "1. Ushbu ilova (\"Musiqa Pleyer\") shaxsiy, notijorat maqsadlarda foydalanish uchun mo'ljallangan.\n\n" +
                            "2. Ilova qurilmangizdagi audio fayllarni o'qish va ijro etish uchun ishlatiladi, lekin hech qanday audio kontent taqdim etmaydi.\n\n" +
                            "3. Qurilmangizga yuklangan musiqa fayllarining mualliflik huquqlariga rioya qilish foydalanuvchining o'z zimmasida.\n\n" +
                            "4. Ilova \"qanday bo'lsa, shunday\" (as-is) tamoyilida taqdim etiladi, hech qanday kafolat berilmaydi.\n\n" +
                            "5. Muallif ilovadan foydalanish natijasida yuzaga kelishi mumkin bo'lgan har qanday zarar uchun javobgar emas.\n\n" +
                            "6. Ushbu shartlar vaqti-vaqti bilan yangilanishi mumkin.\n\n" +
                            "Amal qilish yili: 2026",
                        color = TextSecondary, fontSize = 13.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showTermsDialog = false }) { Text("Yopish", color = AccentOrange) }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = BgElevated,
            title = { Text("Maxfiylik va xavfsizlik siyosati", color = TextPrimary) },
            text = {
                Column(modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                    Text(
                        "• Ilova internetga ulanishni talab qilmaydi — barcha musiqalar qurilmangizda oflayn ijro etiladi.\n\n" +
                            "• Faqat ishlashi uchun zarur bo'lgan minimal ruxsatlar so'raladi (audio fayllarga kirish va bildirishnoma).\n\n" +
                            "• Ilovada reklama, analitika yoki uchinchi tomon xizmatlari ishlatilmaydi.\n\n" +
                            "• Barcha sozlamalar va pleylistlar faqat qurilmangizning o'zida mahalliy saqlanadi, hech qayerga yuborilmaydi.\n\n" +
                            "• Shaxsiy ma'lumotlaringiz yig'ilmaydi va uchinchi shaxslarga uzatilmaydi.\n\n" +
                            "Amal qilish yili: 2026",
                        color = TextSecondary, fontSize = 13.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Yopish", color = AccentOrange) }
            }
        )
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            containerColor = BgElevated,
            title = { Text("Mavzuni tanlang", color = TextPrimary) },
            text = {
                Column {
                    ThemeOptionRow(
                        label = "Kunduzgi",
                        selected = themeMode == ThemeMode.LIGHT,
                        onClick = { ThemePrefs.setMode(context, ThemeMode.LIGHT) }
                    )
                    ThemeOptionRow(
                        label = "Qorong'u",
                        selected = themeMode == ThemeMode.DARK,
                        onClick = { ThemePrefs.setMode(context, ThemeMode.DARK) }
                    )
                    ThemeOptionRow(
                        label = "Tizim sozlamasiga mos",
                        selected = themeMode == ThemeMode.SYSTEM,
                        onClick = { ThemePrefs.setMode(context, ThemeMode.SYSTEM) }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) { Text("Yopish", color = AccentOrange) }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(BgBase)) {

        Text(
            "Profil",
            color = TextPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(20.dp, 28.dp, 20.dp, 20.dp)
        )

        Column(
            modifier = Modifier.weight(1f).padding(horizontal = 20.dp),
        ) {
            // Avatar + ism
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier.size(88.dp).background(AccentOrange, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Person, contentDescription = null, tint = BgBase, modifier = Modifier.size(42.dp))
                }
                Spacer(Modifier.height(16.dp))

                if (isEditing) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        singleLine = true,
                        label = { Text("Ismingiz") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = AccentOrange
                        )
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .background(AccentOrange, RoundedCornerShape(999.dp))
                            .clickableNoRipple {
                                UserPrefs.setUserName(context, nameInput)
                                isEditing = false
                            }
                            .padding(horizontal = 28.dp, vertical = 10.dp)
                    ) {
                        Text("Saqlash", color = BgBase, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Text(savedName, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Ismni o'zgartirish",
                        color = AccentOrange,
                        fontSize = 13.sp,
                        modifier = Modifier.clickableNoRipple {
                            nameInput = savedName
                            isEditing = true
                        }
                    )
                }
            }

            Spacer(Modifier.height(32.dp))

            // Oddiy statistika
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.LibraryMusic,
                    value = songs.size.toString(),
                    label = "Qo'shiq"
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.PlaylistPlay,
                    value = playlists.size.toString(),
                    label = "Pleylist"
                )
            }

            Spacer(Modifier.height(32.dp))

            Text(
                "Sozlamalar",
                color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 10.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BgElevated, RoundedCornerShape(14.dp))
                    .clickableNoRipple { showThemeDialog = true }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.DarkMode, contentDescription = null, tint = AccentOrange, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Mavzu", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        when (themeMode) {
                            ThemeMode.LIGHT -> "Kunduzgi"
                            ThemeMode.DARK -> "Qorong'u"
                            ThemeMode.SYSTEM -> "Tizim sozlamasiga mos"
                        },
                        color = TextSecondary, fontSize = 12.5.sp
                    )
                }
                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = TextMuted)
            }

            Spacer(Modifier.height(10.dp))

            SettingsRow(
                icon = Icons.Filled.Info,
                title = "Ilova haqida",
                subtitle = "Versiya, muallif",
                onClick = { showAboutDialog = true }
            )
            Spacer(Modifier.height(10.dp))
            SettingsRow(
                icon = Icons.Filled.Description,
                title = "Foydalanish shartlari (Oferta)",
                subtitle = "2026",
                onClick = { showTermsDialog = true }
            )
            Spacer(Modifier.height(10.dp))
            SettingsRow(
                icon = Icons.Filled.Security,
                title = "Maxfiylik va xavfsizlik siyosati",
                subtitle = "2026",
                onClick = { showPrivacyDialog = true }
            )
        }

        BottomNavBar(current = NavTab.PROFILE, accent = AccentOrange) { tab ->
            when (tab) {
                NavTab.HOME -> onOpenHome()
                NavTab.SEARCH -> onOpenSearch()
                NavTab.LIBRARY -> onOpenPlaylists()
                NavTab.PROFILE -> {}
            }
        }
    }
}

@Composable
private fun ThemeOptionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickableNoRipple(onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = TextPrimary, fontSize = 14.5.sp, modifier = Modifier.weight(1f))
        if (selected) {
            Icon(Icons.Filled.Check, contentDescription = "Tanlangan", tint = AccentOrange, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun SettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BgElevated, RoundedCornerShape(14.dp))
            .clickableNoRipple(onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = AccentOrange, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = TextSecondary, fontSize = 12.5.sp)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = TextMuted)
    }
}

@Composable
private fun StatCard(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String
) {
    Column(
        modifier = modifier
            .background(BgElevated, RoundedCornerShape(14.dp))
            .padding(16.dp)
    ) {
        Icon(icon, contentDescription = null, tint = AccentOrange, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(10.dp))
        Text(value, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(label, color = TextSecondary, fontSize = 12.sp)
    }
}
