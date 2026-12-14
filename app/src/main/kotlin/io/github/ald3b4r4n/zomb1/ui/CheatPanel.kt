package io.github.ald3b4r4n.zomb1.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dangerous
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ald3b4r4n.zomb1.game.CheatAction
import io.github.ald3b4r4n.zomb1.game.CheatBridge
import io.github.ald3b4r4n.zomb1.game.CheatStatus
import io.github.ald3b4r4n.zomb1.game.GameItem
import io.github.ald3b4r4n.zomb1.game.ItemCatalog
import io.github.ald3b4r4n.zomb1.game.Toggle
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Cores fixas do painel: alto contraste por cima do jogo, independente do tema do app. */
private object P {
    val Sheet = Color(0xF2121418)
    val Card = Color(0xFF1E2128)
    val CardOn = Color(0xFF1F2E1A)
    val Line = Color(0xFF2E323B)
    val Text = Color(0xFFF3EFE7)
    val Muted = Color(0xFFA9AFB8)
    val Green = Color(0xFF8BDD56)
    val Amber = Color(0xFFF2B33D)
    val Red = Color(0xFFEF5350)
    val OnGreen = Color(0xFF10200A)
}

fun Toggle.icon(): ImageVector = when (this) {
    Toggle.MONEY -> Icons.Rounded.AttachMoney
    Toggle.XP -> Icons.Rounded.Biotech
    Toggle.GOD -> Icons.Rounded.Dangerous
    Toggle.AMMO -> Icons.Rounded.Whatshot
    Toggle.ITEMS -> Icons.Rounded.AllInclusive
}

private fun CheatAction.icon(): ImageVector = when (this) {
    CheatAction.UNLOCK_SKILLS -> Icons.Rounded.LockOpen
    CheatAction.REVEAL_SKILLS -> Icons.Rounded.Visibility
    CheatAction.SAVE -> Icons.Rounded.Save
}

/** Cor de cada item: raridades como no jogo, moedas pela própria cor. */
private fun GameItem.color(): Color = when (id) {
    "item:0" -> Color(0xFFB8BDC4)
    "item:1" -> Color(0xFF6BD16B)
    "item:2" -> Color(0xFF4FA3FF)
    "item:3" -> Color(0xFFB57BFF)
    "item:4" -> Color(0xFFFF9A3C)
    "money:0" -> Color(0xFF4FA3FF)
    "money:1" -> Color(0xFFF5D547)
    "money:2" -> Color(0xFFFF7AC6)
    "money:3" -> Color(0xFF6BD16B)
    "money:4" -> Color(0xFFF3EFE7)
    "xp" -> Color(0xFF4DD9C7)
    else -> P.Amber
}

/** Status da DLL, atualizado a cada segundo. */
@Composable
fun rememberCheatStatus(bridge: CheatBridge): CheatStatus {
    var status by remember { mutableStateOf(CheatStatus(false, false, "", emptyList())) }
    LaunchedEffect(bridge) {
        while (true) {
            status = withContext(Dispatchers.IO) { bridge.readStatus() }
            delay(1000)
        }
    }
    return status
}

/** Faixa que diz, em uma frase, se os cheats estão funcionando. */
@Composable
fun StatusBanner(status: CheatStatus, modifier: Modifier = Modifier) {
    val (color, title, detail) = when {
        status.inGame -> Triple(P.Green, "Cheats ativos no jogo", status.message.takeIf { it.isNotBlank() && !it.startsWith("Conectado") })
        status.attached -> Triple(P.Amber, "Conectado. Comece ou continue uma partida", "Os cheats agem assim que a partida carregar")
        else -> Triple(P.Red, "Jogo não conectado", "Os cheats só agem com o jogo aberto pelo botão Jogar")
    }
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, color = P.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            detail?.let { Text(it, color = P.Muted, fontSize = 12.sp, lineHeight = 15.sp) }
        }
    }
}

/** Lista dos cheats de ligar/desligar. */
@Composable
fun TogglesBlock(bridge: CheatBridge, compact: Boolean = false) {
    val on by bridge.toggles.collectAsState()
    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)) {
        Toggle.entries.forEach { t -> CheatSwitch(t, t in on) { bridge.set(t, it) } }
    }
}

@Composable
private fun CheatSwitch(t: Toggle, checked: Boolean, onChange: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(if (checked) P.CardOn else P.Card)
            .border(1.dp, if (checked) P.Green.copy(alpha = 0.7f) else P.Line, shape)
            .clickable { onChange(!checked) }.padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(t.icon(), null, tint = if (checked) P.Green else P.Muted, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(t.title, color = P.Text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(t.subtitle, color = P.Muted, fontSize = 12.sp, lineHeight = 15.sp)
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Switch(
                checked, onChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = P.OnGreen, checkedTrackColor = P.Green,
                    uncheckedThumbColor = P.Muted, uncheckedTrackColor = Color(0xFF2A2D34), uncheckedBorderColor = P.Line,
                ),
            )
            Text(if (checked) "LIGADO" else "DESLIGADO", color = if (checked) P.Green else P.Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** Blocos para adicionar itens, moedas, DNA e prestígio, com a quantidade escolhida. */
@Composable
fun ItemsBlock(bridge: CheatBridge, extra: List<GameItem>, modifier: Modifier = Modifier, onAdded: (String) -> Unit) {
    val context = LocalContext.current
    val catalog = remember { ItemCatalog.load(context) }
    val all = remember(catalog, extra) { catalog + extra.filter { e -> catalog.none { it.id == e.id } } }
    var amount by remember { mutableIntStateOf(1) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Quantas vezes", color = P.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Spacer(Modifier.width(10.dp))
            listOf(1, 5, 10, 50).forEach { n ->
                val sel = n == amount
                Box(
                    Modifier.padding(end = 6.dp).clip(RoundedCornerShape(10.dp))
                        .background(if (sel) P.Green else P.Card).border(1.dp, if (sel) P.Green else P.Line, RoundedCornerShape(10.dp))
                        .clickable { amount = n }.padding(horizontal = 12.dp, vertical = 6.dp),
                ) { Text("×$n", color = if (sel) P.OnGreen else P.Text, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
            }
        }
        all.groupBy { it.category }.forEach { (category, items) ->
            Text(category.uppercase(), color = P.Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { item ->
                    val c = item.color()
                    Row(
                        Modifier.widthIn(min = 150.dp).clip(RoundedCornerShape(12.dp)).background(P.Card)
                            .border(1.dp, c.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                            .clickable { bridge.addItem(item, amount); onAdded("+$amount × ${item.name}") }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(14.dp).clip(CircleShape).background(c))
                        Spacer(Modifier.width(8.dp))
                        Text(item.name, color = P.Text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
        Text("Itens vão para o Inventário (tecla C). Cada moeda adiciona 1 milhão; DNA, mil por vez.", color = P.Muted, fontSize = 12.sp)
    }
}

@Composable
private fun ActionsBlock(bridge: CheatBridge, onDone: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CheatAction.entries.forEach { a ->
            BigButton(a.icon(), a.title, a.subtitle) { bridge.action(a.key); onDone("Pedido enviado: ${a.title}") }
        }
    }
}

@Composable
private fun BigButton(icon: ImageVector, title: String, subtitle: String, color: Color = P.Green, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(P.Card).border(1.dp, P.Line, shape).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(color.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, color = P.Text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(subtitle, color = P.Muted, fontSize = 12.sp)
        }
    }
}

/** Um atalho de teclado do jogo, enviado pelo painel. */
data class GameShortcut(val label: String, val detail: String, val send: () -> Unit)

private enum class Tab(val title: String) { TOGGLES("Ligar/desligar"), ADD("Adicionar"), ACTIONS("Ações"), KEYS("Atalhos") }

/**
 * Por cima do jogo: um botão flutuante arrastável e, ao tocar, o painel lateral de cheats.
 * Toques fora dos dois chegam normalmente ao jogo.
 */
@Composable
fun InGameCheats(bridge: CheatBridge, open: Boolean, onOpenChange: (Boolean) -> Unit, shortcuts: List<GameShortcut> = emptyList()) {
    val status = rememberCheatStatus(bridge)
    var toast by remember { mutableStateOf<String?>(null) }
    var tab by remember { mutableStateOf(Tab.TOGGLES) }
    LaunchedEffect(toast) { if (toast != null) { delay(1800); toast = null } }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        var pos by remember { mutableStateOf(IntOffset(24, 140)) }
        val maxX = constraints.maxWidth - 150
        val maxY = constraints.maxHeight - 150
        if (!open) {
            val ring = when { status.inGame -> P.Green; status.attached -> P.Amber; else -> P.Red }
            Box(
                Modifier.offset { pos }.size(52.dp).shadow(8.dp, CircleShape).clip(CircleShape)
                    .background(Color(0xCC101114)).border(2.dp, ring, CircleShape)
                    .pointerInput(Unit) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            pos = IntOffset((pos.x + drag.x).roundToInt().coerceIn(0, maxX), (pos.y + drag.y).roundToInt().coerceIn(0, maxY))
                        }
                    }
                    .clickable { onOpenChange(true) },
                contentAlignment = Alignment.Center,
            ) { Emblem(40.dp) }
        }
        AnimatedVisibility(open, enter = fadeIn(), exit = fadeOut()) {
            Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable(remember { MutableInteractionSource() }, null) { onOpenChange(false) })
        }
        AnimatedVisibility(open, Modifier.align(Alignment.CenterEnd), enter = slideInHorizontally { it }, exit = slideOutHorizontally { it }) {
            Column(
                Modifier.fillMaxHeight().width(minOf(maxWidth * 0.62f, 600.dp).coerceAtLeast(minOf(maxWidth, 360.dp)))
                    .background(P.Sheet)
                    .clickable(remember { MutableInteractionSource() }, null) {}
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Emblem(30.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Cheats do Zomb1", color = P.Text, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = { onOpenChange(false) }) { Icon(Icons.Rounded.Close, "Fechar", tint = P.Text) }
                }
                StatusBanner(status)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Tab.entries.filter { it != Tab.KEYS || shortcuts.isNotEmpty() }.forEach { t ->
                        val sel = t == tab
                        Text(
                            t.title, textAlign = TextAlign.Center,
                            color = if (sel) P.OnGreen else P.Text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(if (sel) P.Green else P.Card)
                                .clickable { tab = t }.padding(vertical = 8.dp),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    when (tab) {
                        Tab.TOGGLES -> TogglesBlock(bridge, compact = true)
                        Tab.ADD -> ItemsBlock(bridge, status.runtimeItems) { toast = it }
                        Tab.ACTIONS -> ActionsBlock(bridge) { toast = it }
                        Tab.KEYS -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Envia a tecla ao jogo e fecha o painel. Útil se um botão do jogo não responder ao toque.", color = P.Muted, fontSize = 12.sp)
                            shortcuts.forEach { s ->
                                BigButton(Icons.Rounded.Keyboard, s.label, s.detail, P.Amber) { onOpenChange(false); s.send() }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
        toast?.let {
            Box(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp).clip(CircleShape)
                    .background(Color(0xF015161A)).border(1.dp, P.Green, CircleShape).padding(horizontal = 18.dp, vertical = 10.dp),
            ) { Text(it, color = P.Text, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
        }
    }
}
