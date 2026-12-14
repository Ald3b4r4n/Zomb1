package io.github.ald3b4r4n.zomb1.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.ald3b4r4n.zomb1.ui.AppState
import io.github.ald3b4r4n.zomb1.ui.Card
import io.github.ald3b4r4n.zomb1.ui.ItemsBlock
import io.github.ald3b4r4n.zomb1.ui.Screen
import io.github.ald3b4r4n.zomb1.ui.SectionTitle
import io.github.ald3b4r4n.zomb1.ui.StatusBanner
import io.github.ald3b4r4n.zomb1.ui.TogglesBlock
import io.github.ald3b4r4n.zomb1.ui.rememberCheatStatus
import io.github.ald3b4r4n.zomb1.ui.theme.LocalZomb1Colors

@Composable
fun CheatsScreen(state: AppState, wide: Boolean) {
    val prefs by state.prefs.state.collectAsState()
    val install by state.install.collectAsState()
    val bridge = remember(install.containerReady) { state.actions.bridge() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(if (wide) 24.dp else 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (bridge == null || !prefs.cheatsEnabled) {
            Card {
                SectionTitle(
                    Icons.Rounded.Science, "Cheats",
                    if (!prefs.cheatsEnabled) "Os cheats estão desligados nos ajustes" else "Importe o jogo primeiro: os cheats ficam no ambiente Windows dele",
                )
                Spacer(Modifier.height(12.dp))
                Button(onClick = { state.go(if (!prefs.cheatsEnabled) Screen.SETTINGS else Screen.HOME) }) {
                    Text(if (!prefs.cheatsEnabled) "Abrir ajustes" else "Ir para o início")
                }
            }
            return@Column
        }
        val status = rememberCheatStatus(bridge)
        StatusBanner(status)
        val toggles: @Composable () -> Unit = {
            Card {
                SectionTitle(Icons.Rounded.Science, "Ligar e desligar", "Valem para a próxima partida e também durante o jogo")
                Spacer(Modifier.height(10.dp))
                TogglesBlock(bridge)
            }
        }
        val items: @Composable (Modifier) -> Unit = { m ->
            Card(m) {
                SectionTitle(Icons.Rounded.Inventory2, "Adicionar ao jogo", "Toque com o jogo aberto: o pedido chega na hora")
                Spacer(Modifier.height(10.dp))
                ItemsBlock(bridge, status.runtimeItems) { state.toast("Pedido enviado: $it") }
            }
        }
        if (wide) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f)) {
                    toggles()
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Durante a partida, o botão flutuante com a serra abre este mesmo painel por cima do jogo.",
                        style = MaterialTheme.typography.bodySmall, color = LocalZomb1Colors.current.muted,
                    )
                }
                items(Modifier.weight(1.2f))
            }
        } else {
            toggles()
            items(Modifier)
        }
    }
}
