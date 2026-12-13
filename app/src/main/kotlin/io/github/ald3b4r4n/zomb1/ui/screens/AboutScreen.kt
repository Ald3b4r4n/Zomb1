package io.github.ald3b4r4n.zomb1.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ald3b4r4n.zomb1.ui.AppState
import io.github.ald3b4r4n.zomb1.ui.Card
import io.github.ald3b4r4n.zomb1.ui.Emblem
import io.github.ald3b4r4n.zomb1.ui.Format
import io.github.ald3b4r4n.zomb1.ui.Pill
import io.github.ald3b4r4n.zomb1.ui.Progress
import io.github.ald3b4r4n.zomb1.ui.SectionTitle
import io.github.ald3b4r4n.zomb1.ui.theme.Brand
import io.github.ald3b4r4n.zomb1.ui.theme.LocalZomb1Colors
import io.github.ald3b4r4n.zomb1.update.REPO_URL
import io.github.ald3b4r4n.zomb1.update.Updater

private const val SITE = "https://antoniorafael.com.br"
private const val GITHUB = "https://github.com/Ald3b4r4n"
private const val LINKEDIN = "https://www.linkedin.com/in/antonio-rafael-souza-cruz-de-noronha-249539111/"

@Composable
fun AboutScreen(state: AppState) {
    val open = state.actions::openUrl
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val w = Modifier.widthIn(max = 760.dp)
        UpdateCard(state, w)
        DeveloperCard(w, open)
        Card(w) {
            SectionTitle(Icons.Rounded.Code, "Links", null)
            Spacer(Modifier.height(6.dp))
            LinkRow(Icons.Rounded.Language, "Site e portfólio", "antoniorafael.com.br") { open(SITE) }
            LinkRow(Icons.Rounded.Code, "Repositório do Zomb1", REPO_URL.removePrefix("https://")) { open(REPO_URL) }
            LinkRow(Icons.Rounded.Code, "GitHub", "github.com/Ald3b4r4n") { open(GITHUB) }
            LinkRow(Icons.Rounded.Work, "LinkedIn", "Antônio Rafael Souza Cruz de Noronha") { open(LINKEDIN) }
        }
        Card(w) {
            SectionTitle(Icons.Rounded.Gavel, "Licenças", "Código aberto usado no app")
            Spacer(Modifier.height(8.dp))
            listOf(
                "Winlator" to "Servidor X11, ambiente e integração Android · LGPL-2.1 · © brunodev85",
                "Wine" to "Camada de compatibilidade Windows · LGPL-2.1 · winehq.org",
                "Box64" to "Tradução x86-64 → ARM64 · MIT · © ptitSeb",
                "Mesa (Turnip, Zink, VirGL)" to "Drivers de vídeo · MIT",
                "DXVK e VKD3D-Proton" to "Direct3D 11/12 sobre Vulkan · zlib / LGPL-2.1",
                "GLIBC (Termux Pacman)" to "Bibliotecas do sistema · LGPL-2.1",
                "zstd-jni, XZ, Commons Compress" to "Descompactação · BSD / domínio público / Apache 2.0",
                "Kotlin, Jetpack Compose" to "Launcher · Apache 2.0",
            ).forEach { (name, desc) ->
                Column(Modifier.padding(vertical = 5.dp)) {
                    Text(name, style = MaterialTheme.typography.titleSmall)
                    Text(desc, style = MaterialTheme.typography.bodySmall, color = LocalZomb1Colors.current.muted)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Shred Dead é marca da Weird Penguin Games. Este projeto não tem vínculo com a Weird Penguin Games e não " +
                    "inclui nenhum arquivo do jogo: cada jogador usa a própria cópia, que fica só no aparelho dele.",
                style = MaterialTheme.typography.bodySmall, color = LocalZomb1Colors.current.muted,
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Emblem(56.dp)
            Spacer(Modifier.height(6.dp))
            Text("Zomb1 ${state.updater.currentVersion}", style = MaterialTheme.typography.titleSmall)
            Text("Kotlin + Compose · Wine + Box64", style = MaterialTheme.typography.bodySmall, color = LocalZomb1Colors.current.muted)
            Text("Feito no Brasil por Antônio Rafael", style = MaterialTheme.typography.bodySmall, color = LocalZomb1Colors.current.muted)
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun DeveloperCard(modifier: Modifier, open: (String) -> Unit) {
    val context = LocalContext.current
    val photo = remember { runCatching { context.assets.open("about_photo.jpg").use { BitmapFactory.decodeStream(it).asImageBitmap() } }.getOrNull() }
    val shape = RoundedCornerShape(24.dp)
    Column(modifier.fillMaxWidth().clip(shape).background(Brand.hero).border(1.dp, Brand.Toxic.copy(alpha = 0.25f), shape).padding(22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val pm = Modifier.size(92.dp).clip(CircleShape).border(3.dp, Brand.toxic, CircleShape)
            if (photo != null) Image(photo, "Antônio Rafael", pm, contentScale = ContentScale.Crop)
            else Box(pm.background(Brand.Ash), contentAlignment = Alignment.Center) { Text("AR", color = Brand.Toxic) }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Text("Antônio Rafael", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text("Desenvolvedor Android e Desktop", style = MaterialTheme.typography.titleSmall, color = Brand.ToxicLight)
                Text("CEO — A&R Software Development", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.75f))
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "Projeto e desenvolvo aplicativos Android, nativos em Kotlin e multiplataforma em Flutter, e softwares para desktop " +
                "em C++, C# e Python. Arquitetura sólida, desempenho e qualidade, do protótipo à entrega.",
            style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.88f),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Engenheiro de Software, policial militar, casado e pai. Fundei a A&R Software Development para construir " +
                "produtos digitais que resolvem problemas reais do dia a dia.",
            style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f),
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StackCard(Modifier.weight(1f), Icons.Rounded.PhoneAndroid, "Android", listOf("Kotlin", "Jetpack Compose", "Flutter", "Dart", "Room"), Color(0xFFE3707A))
            StackCard(Modifier.weight(1f), Icons.Rounded.Computer, "Desktop", listOf("C++", "C#", "Python", "Kotlin", "CMake"), Brand.Toxic)
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { open(SITE) }) { Text("Portfólio", color = Color.White) }
            OutlinedButton(onClick = { open(GITHUB) }) { Text("GitHub", color = Color.White) }
        }
    }
}

@Composable
private fun StackCard(modifier: Modifier, icon: ImageVector, title: String, tags: List<String>, color: Color) {
    val shape = RoundedCornerShape(16.dp)
    Column(modifier.clip(shape).background(Color(0x33000000)).border(1.dp, color.copy(alpha = 0.4f), shape).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White)
        }
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            tags.forEach { Text(it, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp), color = color) }
        }
    }
}

@Composable
private fun LinkRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = LocalZomb1Colors.current.muted)
        }
        Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = LocalZomb1Colors.current.muted, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun UpdateCard(state: AppState, modifier: Modifier) {
    val updater = state.updater
    val s by updater.state.collectAsState()
    LaunchedEffect(Unit) { if (s is Updater.State.Idle) updater.check(silent = true) }
    Card(modifier) {
        when (val st = s) {
            Updater.State.Idle -> {
                SectionTitle(Icons.Rounded.SystemUpdate, "Versão ${updater.currentVersion}", "Atualizações pelo GitHub Releases")
                Spacer(Modifier.height(12.dp))
                Button(onClick = { updater.check() }) { Text("Verificar atualização") }
            }
            Updater.State.Checking -> {
                SectionTitle(Icons.Rounded.SystemUpdate, "Versão ${updater.currentVersion}", "Consultando o GitHub…")
                Spacer(Modifier.height(12.dp))
                Progress(null)
            }
            is Updater.State.UpToDate -> {
                SectionTitle(Icons.Rounded.CheckCircle, "Você está na versão mais recente", "Instalada: ${updater.currentVersion} · Última: ${st.latest}")
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = { updater.check() }) { Text("Verificar de novo") }
            }
            is Updater.State.Available -> {
                val size = st.asset?.size?.takeIf { it > 0 }?.let { " · ${Format.bytes(it)}" } ?: ""
                SectionTitle(Icons.Rounded.NewReleases, "Nova versão ${st.release.version}", "Instalada: ${updater.currentVersion}$size")
                val notes = st.release.notes.lines().filterNot { it.startsWith("|") || it.startsWith("---") }.joinToString("\n").trim()
                if (notes.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 12)
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { updater.download(st.release) }) {
                        Icon(Icons.Rounded.CloudDownload, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Baixar e instalar")
                    }
                    TextButton(onClick = { state.actions.openUrl(st.release.pageUrl) }) { Text("Ver no GitHub") }
                }
            }
            is Updater.State.Downloading -> {
                SectionTitle(Icons.Rounded.CloudDownload, "Baixando ${st.release.version}…", st.progress?.let { Format.percent(it) } ?: "Iniciando…")
                Spacer(Modifier.height(12.dp))
                Progress(st.progress)
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = { updater.cancel() }) { Text("Cancelar") }
            }
            is Updater.State.Ready -> {
                SectionTitle(Icons.Rounded.CheckCircle, "Pronto para instalar ${st.release.version}", "APK verificado (assinatura e integridade)")
                Spacer(Modifier.height(12.dp))
                if (!updater.canInstall()) {
                    Text("Permita que o Zomb1 instale apps para concluir a atualização.", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { updater.requestInstallPermission() }) { Text("Permitir") }
                        OutlinedButton(onClick = { updater.install(st.file) }) { Text("Instalar") }
                    }
                } else {
                    Button(onClick = { updater.install(st.file) }) { Text("Instalar agora") }
                }
            }
            is Updater.State.Failed -> {
                SectionTitle(Icons.Rounded.ErrorOutline, "Não foi possível atualizar", st.message)
                Spacer(Modifier.height(12.dp))
                Button(onClick = { st.release?.let { updater.download(it) } ?: updater.check() }) { Text("Tentar de novo") }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Pill("SHA-256", Brand.Toxic)
            Pill("Assinatura conferida", Brand.Toxic)
        }
    }
}
