package io.github.ald3b4r4n.zomb1.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ald3b4r4n.zomb1.ui.screens.AboutScreen
import io.github.ald3b4r4n.zomb1.ui.screens.CheatsScreen
import io.github.ald3b4r4n.zomb1.ui.screens.HomeScreen
import io.github.ald3b4r4n.zomb1.ui.screens.SettingsScreen
import io.github.ald3b4r4n.zomb1.ui.theme.Brand
import io.github.ald3b4r4n.zomb1.ui.theme.Zomb1Theme

/**
 * Raiz da interface. Responsiva: barra inferior no celular em pé, trilho lateral
 * compacto em telas médias e barra lateral completa em tablets e celulares deitados largos.
 */
@Composable
fun Zomb1App(state: AppState) {
    val prefs by state.prefs.state.collectAsState()
    val dark = when (prefs.theme) {
        "light" -> false
        "system" -> isSystemInDarkTheme()
        else -> true
    }
    Zomb1Theme(dark) {
        val screen by state.screen.collectAsState()
        val message by state.message.collectAsState()
        val snackbar = remember { SnackbarHostState() }
        LaunchedEffect(message) {
            message?.let {
                snackbar.showSnackbar(it)
                state.messageShown()
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            val wide = maxWidth >= 600.dp
            val fullSideBar = maxWidth >= 900.dp
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0),
                snackbarHost = { SnackbarHost(snackbar) },
                bottomBar = {
                    if (!wide) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                            Screen.entries.forEach { s ->
                                NavigationBarItem(
                                    selected = s == screen,
                                    onClick = { state.go(s) },
                                    icon = { Icon(s.icon, s.label) },
                                    label = { Text(s.label) },
                                    colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer),
                                )
                            }
                        }
                    }
                },
            ) { padding ->
                Row(Modifier.fillMaxSize().padding(padding).windowInsetsPadding(WindowInsets.safeDrawing)) {
                    if (wide) SideBar(state, screen, full = fullSideBar)
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        AnimatedContent(screen, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "screen") { s ->
                            when (s) {
                                Screen.HOME -> HomeScreen(state, wide)
                                Screen.CHEATS -> CheatsScreen(state, wide)
                                Screen.SETTINGS -> SettingsScreen(state)
                                Screen.ABOUT -> AboutScreen(state)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SideBar(state: AppState, screen: Screen, full: Boolean) {
    Column(
        Modifier.fillMaxHeight().width(if (full) 220.dp else 96.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFF15190F), Color(0xFF0B0B0D))))
            .drawBehind {
                drawLine(Brand.Toxic.copy(alpha = 0.3f), Offset(size.width - 1f, 0f), Offset(size.width - 1f, size.height), 1.5f)
            }
            .padding(horizontal = if (full) 14.dp else 8.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Emblem(if (full) 112.dp else 60.dp, spinning = false)
        if (full) {
            Spacer(Modifier.height(8.dp))
            Text("ZOMB1", style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 6.sp), color = Brand.Toxic)
            Text("Shred Dead no Android", style = MaterialTheme.typography.labelSmall, color = Color(0xFF8F8C83))
        }
        Spacer(Modifier.height(20.dp))
        Screen.entries.forEach { s ->
            val selected = s == screen
            val shape = RoundedCornerShape(14.dp)
            val item = Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(shape)
                .then(if (selected) Modifier.background(Brand.Toxic.copy(alpha = 0.12f)).border(1.5.dp, Brand.toxic, shape) else Modifier)
                .clickable { state.go(s) }
            val tint = if (selected) Brand.ToxicLight else Color(0xFFB4B1A8)
            if (full) {
                Row(item.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(s.icon, null, tint = if (selected) Brand.Toxic else tint)
                    Spacer(Modifier.width(14.dp))
                    Text(s.label, style = MaterialTheme.typography.titleSmall, color = tint)
                }
            } else {
                Column(item.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(s.icon, s.label, tint = if (selected) Brand.Toxic else tint)
                    Text(s.label, style = MaterialTheme.typography.labelSmall, color = tint)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        if (full) Text("v${state.updater.currentVersion}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6E6C63))
    }
}
