package io.github.ald3b4r4n.zomb1.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ald3b4r4n.zomb1.game.Setup
import io.github.ald3b4r4n.zomb1.game.SetupState
import io.github.ald3b4r4n.zomb1.game.Toggle
import io.github.ald3b4r4n.zomb1.ui.AppState
import io.github.ald3b4r4n.zomb1.ui.Card
import io.github.ald3b4r4n.zomb1.ui.Emblem
import io.github.ald3b4r4n.zomb1.ui.Format
import io.github.ald3b4r4n.zomb1.ui.Pill
import io.github.ald3b4r4n.zomb1.ui.Progress
import io.github.ald3b4r4n.zomb1.ui.Screen
import io.github.ald3b4r4n.zomb1.ui.SectionTitle
import io.github.ald3b4r4n.zomb1.ui.Steps
import io.github.ald3b4r4n.zomb1.ui.theme.Brand
import io.github.ald3b4r4n.zomb1.ui.theme.LocalZomb1Colors
import io.github.ald3b4r4n.zomb1.update.Updater

@Composable
fun HomeScreen(state: AppState, wide: Boolean) {
    val install by state.install.collectAsState()
    val setup by Setup.state.collectAsState()
    val update by state.updater.state.collectAsState()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(if (wide) 24.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Hero(state, install.gameReady, setup)
        if (update is Updater.State.Available) UpdateBanner(state, update as Updater.State.Available)
        if (wide) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1.3f), verticalArrangement = Arrangement.spacedBy(16.dp)) { MainCard(state, setup) }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    CheatsSummary(state)
                    Tips(state)
                }
            }
        } else {
            MainCard(state, setup)
            CheatsSummary(state)
            Tips(state)
        }
    }
}

@Composable
private fun Hero(state: AppState, ready: Boolean, setup: SetupState) {
    val working = setup is SetupState.Working
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Brand.hero)
            .border(1.dp, Brand.Toxic.copy(alpha = 0.25f), RoundedCornerShape(28.dp))
            .padding(22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ZOMB1", style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 6.sp), color = Brand.Toxic)
                Spacer(Modifier.height(4.dp))
                Text("SHRED DEAD", style = MaterialTheme.typography.displaySmall, color = Brand.Bone)
                Text("no seu Android, com Wine + Box64", style = MaterialTheme.typography.bodyMedium, color = Brand.Bone.copy(alpha = 0.75f))
                Spacer(Modifier.height(14.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when {
                        working -> Pill("Preparando…", Brand.Rust)
                        ready -> Pill("Pronto para jogar", Brand.Toxic)
                        else -> Pill("Importe o jogo", Brand.Blood)
                    }
                    Pill("v${state.updater.currentVersion}", Brand.Steel)
                }
            }
            Emblem(112.dp, spinning = working)
        }
    }
}

@Composable
private fun MainCard(state: AppState, setup: SetupState) {
    val install by state.install.collectAsState()
    when (setup) {
        is SetupState.Working -> Card {
            SectionTitle(Icons.Rounded.Memory, setup.title, setup.detail)
            Spacer(Modifier.height(16.dp))
            Steps(setup.step, (1 until setup.step).toSet(), listOf("Sistema", "Ambiente", "Jogo"))
            Spacer(Modifier.height(16.dp))
            Progress(setup.progress)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(setup.progress?.let { Format.percent(it) } ?: "Aguarde…", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { state.actions.cancelSetup() }) { Text("Cancelar") }
            }
            Text("Pode sair do app: o preparo continua em segundo plano.", style = MaterialTheme.typography.bodySmall, color = LocalZomb1Colors.current.muted)
        }
        is SetupState.Failed -> Card {
            SectionTitle(Icons.Rounded.ErrorOutline, "O preparo falhou", setup.message)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { Setup.reset(); state.actions.refresh() }) { Text("Voltar") }
                if (install.gameReady.not()) OutlinedButton(onClick = { state.actions.importFolder() }) { Text("Escolher outra pasta") }
            }
        }
        else -> if (install.gameReady) PlayCard(state) else ImportCard(state)
    }
}

@Composable
private fun PlayCard(state: AppState) {
    val install by state.install.collectAsState()
    var confirmRemove by remember { mutableStateOf(false) }
    Card {
        SectionTitle(Icons.Rounded.CheckCircle, "Tudo pronto", "Jogo instalado · ${Format.bytes(install.gameSize)}")
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = { state.actions.play() },
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Brand.Toxic, contentColor = Color(0xFF0E2000)),
        ) {
            Icon(Icons.Rounded.PlayArrow, null, Modifier.size(30.dp))
            Spacer(Modifier.width(10.dp))
            Text("JOGAR", style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 4.sp, fontWeight = FontWeight.Black))
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = { state.go(Screen.CHEATS) }) {
                Icon(Icons.Rounded.Science, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Cheats")
            }
            OutlinedButton(onClick = { state.actions.importFolder() }) { Text("Reimportar") }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { confirmRemove = true }) {
                Icon(Icons.Rounded.DeleteOutline, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Na partida: botão voltar abre o menu do Winlator (teclado, controles na tela, sair). O botão verde flutuante abre os cheats.",
            style = MaterialTheme.typography.bodySmall, color = LocalZomb1Colors.current.muted,
        )
    }
    if (confirmRemove) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            title = { Text("Remover o jogo?") },
            text = { Text("A cópia do jogo dentro do app (${Format.bytes(install.gameSize)}) será apagada. Os saves ficam no contêiner e o jogo pode ser importado de novo.") },
            confirmButton = { TextButton(onClick = { confirmRemove = false; state.actions.removeGame() }) { Text("Remover", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun ImportCard(state: AppState) {
    val install by state.install.collectAsState()
    Card {
        SectionTitle(Icons.Rounded.SportsEsports, "Traga o seu jogo", "Use a sua cópia do Shred Dead para Windows")
        Spacer(Modifier.height(14.dp))
        Steps(0, buildSet { if (install.runtimeReady) add(1); if (install.containerReady) add(2) }, listOf("Sistema", "Ambiente", "Jogo"))
        Spacer(Modifier.height(16.dp))
        Text(
            "Copie a pasta do jogo (a que tem o ShredDead.exe) para o celular ou compacte-a em .zip e escolha abaixo. " +
                "O Zomb1 instala o Wine e o Box64, cria o ambiente Windows e copia o jogo para a memória do app, tudo no aparelho.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { state.actions.importFolder() },
            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            Icon(Icons.Rounded.FolderOpen, null); Spacer(Modifier.width(10.dp)); Text("Escolher a pasta do jogo")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { state.actions.importZip() }, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp), shape = RoundedCornerShape(16.dp)) {
            Icon(Icons.Rounded.Archive, null); Spacer(Modifier.width(10.dp)); Text("Escolher um .zip")
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Espaço livre: ${Format.bytes(install.freeSpace)} · necessário ≈ 1,5 GB",
            style = MaterialTheme.typography.bodySmall,
            color = if (install.freeSpace in 1 until 1_600_000_000L) MaterialTheme.colorScheme.error else LocalZomb1Colors.current.muted,
        )
    }
}

@Composable
private fun CheatsSummary(state: AppState) {
    val prefs by state.prefs.state.collectAsState()
    val bridge = remember { state.actions.bridge() }
    val on = bridge?.toggles?.collectAsState()?.value.orEmpty()
    Card {
        SectionTitle(Icons.Rounded.Science, "Cheats", if (prefs.cheatsEnabled) "${on.size} de ${Toggle.entries.size} ligados · ${state.actions.items().size} itens" else "Desligados nos ajustes")
        Spacer(Modifier.height(12.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Toggle.entries.forEach { t -> Pill(t.title, if (t in on) Brand.Toxic else LocalZomb1Colors.current.muted) }
        }
        Spacer(Modifier.height(12.dp))
        FilledTonalButton(onClick = { state.go(Screen.CHEATS) }) { Text("Abrir painel") }
    }
}

@Composable
private fun Tips(state: AppState) {
    Card {
        SectionTitle(Icons.Rounded.Lightbulb, "Dicas", state.actions.deviceInfo)
        Spacer(Modifier.height(10.dp))
        listOf(
            "Snapdragon (Adreno) roda melhor com o driver Turnip; os demais usam o Vortek (automático).",
            "Travou na abertura? Em Ajustes, use o Box64 em \"Estabilidade\" e a resolução 1280x720.",
            "Controle Bluetooth funciona como um controle de Xbox: o jogo reconhece direto.",
            "A primeira abertura demora mais: o Wine prepara o C: e os shaders são compilados.",
        ).forEach {
            Row(Modifier.padding(vertical = 4.dp)) {
                Text("•", color = Brand.Toxic, modifier = Modifier.width(16.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun UpdateBanner(state: AppState, s: Updater.State.Available) {
    Card {
        SectionTitle(Icons.Rounded.NewReleases, "Nova versão ${s.release.version} disponível", "Instalada: ${state.updater.currentVersion}")
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { state.go(Screen.ABOUT); state.updater.download(s.release) }) { Text("Atualizar") }
            TextButton(onClick = { state.go(Screen.ABOUT) }) { Text("Detalhes") }
        }
    }
}
