package com.anvarbek.musiqapleyer.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anvarbek.musiqapleyer.ui.theme.BgNav
import com.anvarbek.musiqapleyer.ui.theme.TextMuted

enum class NavTab(val label: String) {
    HOME("Bosh sahifa"),
    SEARCH("Qidiruv"),
    LIBRARY("Kutubxona"),
    PROFILE("Profil")
}

/**
 * Pastki navigatsiya paneli — 4 ta bo'lim: Bosh sahifa, Qidiruv, Kutubxona, Profil.
 */
@Composable
fun BottomNavBar(
    current: NavTab,
    accent: Color,
    onSelect: (NavTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BgNav)
            .navigationBarsPadding()
            .padding(top = 10.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        NavItem(NavTab.HOME, Icons.Filled.Home, current, accent, onSelect)
        NavItem(NavTab.SEARCH, Icons.Filled.Search, current, accent, onSelect)
        NavItem(NavTab.LIBRARY, Icons.Filled.LibraryMusic, current, accent, onSelect)
        NavItem(NavTab.PROFILE, Icons.Filled.Person, current, accent, onSelect)
    }
}

@Composable
private fun NavItem(
    tab: NavTab,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    current: NavTab,
    accent: Color,
    onSelect: (NavTab) -> Unit
) {
    val selected = tab == current
    val color = if (selected) accent else TextMuted
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.85f else 1f,
        animationSpec = tween(120),
        label = "nav-item-press"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .scale(pressScale)
            .clickable(interactionSource = interactionSource, indication = null) { onSelect(tab) }
    ) {
        Icon(icon, contentDescription = tab.label, tint = color, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(3.dp))
        Text(tab.label, color = color, fontSize = 10.5.sp)
    }
}
