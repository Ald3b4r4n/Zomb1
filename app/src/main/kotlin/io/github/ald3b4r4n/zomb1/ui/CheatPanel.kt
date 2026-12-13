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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.ald3b4r4n.zomb1.game.CheatAction
import io.github.ald3b4r4n.zomb1.game.CheatBridge
import io.github.ald3b4r4n.zomb1.game.CheatStatus
import io.github.ald3b4r4n.zomb1.game.GameItem
import io.github.ald3b4r4n.zomb1.game.ItemCatalog
import io.github.ald3b4r4n.zomb1.game.Toggle
import io.github.ald3b4r4n.zomb1.ui.theme.Brand
import io.github.ald3b4r4n.zomb1.ui.theme.LocalZomb1Colors
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

fun Toggle.icon() = when (this) {
    Toggle.GOD -> Icons.Rounded.Favorite
    Toggle.AMMO -> Icons.Rounded.Whatshot
    Toggle.ITEMS -> Icons.Rounded.AllInclusive
    Toggle.MONEY -> Icons.Rounded.AttachMoney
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

@Composable
fun TogglesBlock(bridge: CheatBridge, compact: Boolean = false) {
    val on by bridge.toggles.collectAsState()
    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)) {
        Toggle.entries.forEach { t ->
            ToggleRow(t.icon(), t.title, t.subtitle, t in on, accent = if (t == Toggle.GOD) Brand.Blood else Brand.Toxic) { bridge.set(t, it) }
        }
        LazyRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(CheatAction.entries) { a ->
                AssistChip(onClick = { bridge.action(a.key) }, label = { Text(a.title) })
            }
        }
    }
}

/** Catálogo de itens com busca, categorias e quantidade. */
@Composable
fun ItemsBlock(bridge: CheatBridge, extra: List<GameItem>, modifier: Modifier = Modifier, onAdded: (String) -> Unit) {
    val context = LocalContext.current
    val catalog = remember { ItemCatalog.load(context) }
    val all = remember(catalog, extra) { (catalog + extra.filter { e -> catalog.none { it.id == e.id } }) }
    val categories = remember(all) { listOf("Todos") + all.map { it.category }.distinct() }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Todos") }
    var amount by remember { mutableIntStateOf(1) }
    val shown = all.filter {
        (category == "Todos" || it.category == category) &&
            (query.isBlank() || it.name.contains(query, true) || it.id.contains(query, true))
    }
    Column(modifier) {
        OutlinedTextField(
            query, { query = it }, Modifier.fillMaxWidth(),
            placeholder = { Text("Buscar entre ${all.size} itens") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            singleLine = true, shape = RoundedCornerShape(14.dp),
        )
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(categories) { c ->
                FilterChip(c == category, { category = c }, { Text(c) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Brand.Toxic.copy(alpha = 0.2f)))
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Quantidade", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.width(10.dp))
            listOf(1, 5, 10, 50, 99).forEach { n ->
                FilterChip(n == amount, { amount = n }, { Text("$n") }, Modifier.padding(end = 4.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        if (all.isEmpty()) {
            Text("A lista de itens aparece aqui quando o jogo estiver aberto.", style = MaterialTheme.typography.bodySmall, color = LocalZomb1Colors.current.muted)
        }
        LazyColumn(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(shown, key = { it.id }) { item ->
                val shape = RoundedCornerShape(14.dp)
                Row(
                    Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable { bridge.addItem(item, amount); onAdded("+$amount ${item.name}") }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(Brand.Toxic.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Inventory2, null, tint = Brand.Toxic, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(item.category, style = MaterialTheme.typography.labelSmall, color = LocalZomb1Colors.current.muted)
                    }
                    Icon(Icons.Rounded.Add, "Adicionar", tint = Brand.Toxic)
                }
            }
        }
    }
}

/**
 * Por cima do jogo: um botão flutuante arrastável e, ao tocar, o painel lateral de cheats.
 * Toques fora dos dois chegam normalmente ao jogo.
 */
@Composable
fun InGameCheats(bridge: CheatBridge, open: Boolean, onOpenChange: (Boolean) -> Unit) {
    val status = rememberCheatStatus(bridge)
    var toast by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(toast) { if (toast != null) { delay(1600); toast = null } }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        var pos by remember { mutableStateOf(IntOffset(24, 140)) }
        val maxX = constraints.maxWidth - 150
        val maxY = constraints.maxHeight - 150
        if (!open) {
            Box(
                Modifier.offset { pos }.size(52.dp).shadow(8.dp, CircleShape).clip(CircleShape)
                    .background(Color(0xCC101114)).border(2.dp, if (status.attached) Brand.Toxic else Brand.Steel, CircleShape)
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
            Box(Modifier.fillMaxSize().background(Color(0x88000000)).clickable(remember { MutableInteractionSource() }, null) { onOpenChange(false) })
        }
        AnimatedVisibility(open, Modifier.align(Alignment.CenterEnd), enter = slideInHorizontally { it }, exit = slideOutHorizontally { it }) {
            val wide = maxWidth > 700.dp
            Column(
                Modifier.fillMaxHeight().width(if (wide) 640.dp else maxWidth.coerceAtMost(420.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable(remember { MutableInteractionSource() }, null) {}
                    .padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Emblem(36.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Cheats", style = MaterialTheme.typography.titleLarge)
                        Text(
                            when {
                                status.inGame -> "Conectado ao jogo"
                                status.attached -> status.message.ifEmpty { "Aguardando a partida começar" }
                                else -> "Aguardando o jogo carregar…"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (status.attached) Brand.Toxic else LocalZomb1Colors.current.muted,
                        )
                    }
                    IconButton(onClick = { onOpenChange(false) }) { Icon(Icons.Rounded.Close, "Fechar") }
                }
                Spacer(Modifier.height(10.dp))
                if (wide) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column(Modifier.weight(1f)) { TogglesBlock(bridge, compact = true) }
                        ItemsBlock(bridge, status.runtimeItems, Modifier.weight(1.2f)) { toast = it }
                    }
                } else {
                    TogglesBlock(bridge, compact = true)
                    Spacer(Modifier.height(10.dp))
                    ItemsBlock(bridge, status.runtimeItems, Modifier.weight(1f)) { toast = it }
                }
            }
        }
        toast?.let {
            Box(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 32.dp).clip(CircleShape)
                    .background(Color(0xEE15161A)).border(1.dp, Brand.Toxic, CircleShape).padding(horizontal = 18.dp, vertical = 10.dp),
            ) { Text(it, color = Brand.ToxicLight, style = MaterialTheme.typography.labelLarge) }
        }
    }
}
