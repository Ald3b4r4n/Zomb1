package io.github.ald3b4r4n.zomb1.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.app.Activity
import io.github.ald3b4r4n.zomb1.game.Diagnostics
import io.github.ald3b4r4n.zomb1.game.PrefsStore
import io.github.ald3b4r4n.zomb1.ui.AppState
import io.github.ald3b4r4n.zomb1.ui.Card
import io.github.ald3b4r4n.zomb1.ui.SectionTitle
import io.github.ald3b4r4n.zomb1.ui.ToggleRow
import io.github.ald3b4r4n.zomb1.ui.theme.Brand
import io.github.ald3b4r4n.zomb1.ui.theme.LocalZomb1Colors

@Composable
fun SettingsScreen(state: AppState) {
    val p by state.prefs.state.collectAsState()
    val set = state.prefs::update
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val w = Modifier.widthIn(max = 760.dp)
        Card(w) {
            SectionTitle(Icons.Rounded.Monitor, "Imagem e toque", "Tamanho da tela, qualidade e controle")
            Spacer(Modifier.height(10.dp))
            Text("Tamanho da tela", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Choices(listOf("fit" to "Tela cheia", "bars" to "Original 16:9", "stretch" to "Esticar 16:9"), p.screenMode) { v -> set { it.copy(screenMode = v) } }
            Spacer(Modifier.height(4.dp))
            val context = LocalContext.current
            val (gw, gh) = remember(p.resolution, p.screenMode) { PrefsStore.gameResolution(context, p) }
            Text(
                when (p.screenMode) {
                    "fit" -> "O jogo usa a proporção do seu celular, sem faixas pretas ($gw × $gh), numa janela sem bordas. Se o jogo fechar com ela, o app volta sozinho para 16:9."
                    "stretch" -> "O jogo roda em 16:9 ($gw × $gh) e a imagem é esticada até as bordas."
                    else -> "O jogo roda em 16:9 ($gw × $gh), com faixas pretas nas laterais."
                },
                style = MaterialTheme.typography.bodySmall, color = LocalZomb1Colors.current.muted,
            )
            Spacer(Modifier.height(12.dp))
            Text("Qualidade (altura da imagem)", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Choices(PrefsStore.RESOLUTIONS.map { it to it.substringAfter('x') + "p" }, p.resolution) { v -> set { it.copy(resolution = v) } }
            Spacer(Modifier.height(4.dp))
            Text("Menor = mais rápido. 720p é o equilíbrio para a maioria dos aparelhos.", style = MaterialTheme.typography.bodySmall, color = LocalZomb1Colors.current.muted)
            Spacer(Modifier.height(10.dp))
            ToggleRow(Icons.Rounded.TouchApp, "Toque direto", "Toque onde quer clicar, como num celular. Desligado: o dedo move o cursor como um touchpad", p.directTouch) { v -> set { it.copy(directTouch = v) } }
            ToggleRow(Icons.Rounded.ViewInAr, "Direct3D 12 (VKD3D)", "Desligado = Direct3D 11 pelo DXVK, mais estável na maioria dos aparelhos", p.direct3d12) { v -> set { it.copy(direct3d12 = v) } }
            ToggleRow(Icons.Rounded.Insights, "Mostrar FPS", "Contador de quadros no canto da tela", p.showFps) { v -> set { it.copy(showFps = v) } }
            ToggleRow(Icons.Rounded.Speed, "Modo de compatibilidade gráfica", "Passa -force-gfx-direct ao Unity (ajuda em travamentos de alguns GPUs)", p.lowQuality) { v -> set { it.copy(lowQuality = v) } }
        }
        Card(w) {
            SectionTitle(Icons.Rounded.Memory, "Desempenho", "Driver de vídeo e tradução x86-64 → ARM64")
            Spacer(Modifier.height(10.dp))
            Text("Driver Vulkan", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Choices(listOf("auto" to "Automático", "turnip" to "Turnip (Adreno)", "vortek" to "Vortek (Mali e outros)"), p.gpuDriver) { v -> set { it.copy(gpuDriver = v) } }
            Spacer(Modifier.height(12.dp))
            Text("Box64", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Choices(listOf("stability" to "Estabilidade", "intermediate" to "Equilibrado", "performance" to "Desempenho"), p.box64Preset) { v -> set { it.copy(box64Preset = v) } }
            Spacer(Modifier.height(6.dp))
            Text("\"Equilibrado\" abre mais rápido. Se o jogo travar ou fechar, tente \"Estabilidade\" (mais lento).", style = MaterialTheme.typography.bodySmall, color = LocalZomb1Colors.current.muted)
        }
        Card(w) {
            SectionTitle(Icons.Rounded.Science, "Cheats", "Carregados no jogo pela DLL do Zomb1")
            Spacer(Modifier.height(10.dp))
            ToggleRow(Icons.Rounded.Science, "Ativar cheats", "Desligado, o jogo abre sem nenhuma modificação", p.cheatsEnabled) { v -> set { it.copy(cheatsEnabled = v) } }
            ToggleRow(Icons.Rounded.TouchApp, "Botão flutuante na partida", "Abre o painel de cheats por cima do jogo", p.cheatButton, enabled = p.cheatsEnabled) { v -> set { it.copy(cheatButton = v) } }
        }
        Card(w) {
            SectionTitle(Icons.Rounded.Palette, "Aparência", null)
            Spacer(Modifier.height(10.dp))
            Choices(listOf("dark" to "Escuro", "light" to "Claro", "system" to "Do sistema"), p.theme) { v -> set { it.copy(theme = v) } }
        }
        Card(w) {
            SectionTitle(Icons.Rounded.BugReport, "Diagnóstico", "Para descobrir por que o jogo não abre")
            Spacer(Modifier.height(10.dp))
            ToggleRow(Icons.Rounded.BugReport, "Registro detalhado", "Guarda o que o Wine e o Box64 fazem na partida (deixa o jogo um pouco mais lento)", p.detailedLog) { v -> set { it.copy(detailedLog = v) } }
            Spacer(Modifier.height(8.dp))
            val context = LocalContext.current
            Button(onClick = { (context as? Activity)?.let { runCatching { Diagnostics.share(it) } } }) {
                Icon(Icons.Rounded.Share, null)
                Spacer(Modifier.width(8.dp))
                Text("Enviar registro")
            }
            Spacer(Modifier.height(6.dp))
            Text("Junta o modelo do aparelho, os ajustes e o registro da última partida num arquivo de texto.", style = MaterialTheme.typography.bodySmall, color = LocalZomb1Colors.current.muted)
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun Choices(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEach { (value, label) ->
            FilterChip(
                selected = value == selected, onClick = { onSelect(value) }, label = { Text(label) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Brand.Toxic.copy(alpha = 0.2f), selectedLabelColor = MaterialTheme.colorScheme.primary),
            )
        }
    }
}
