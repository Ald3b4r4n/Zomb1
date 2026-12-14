package io.github.ald3b4r4n.zomb1

import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.android.material.navigation.NavigationView
import com.winlator.R
import com.winlator.XServerDisplayActivity
import com.winlator.core.ProcessHelper
import com.winlator.xserver.Window
import com.winlator.xserver.XKeycode
import com.winlator.xserver.WindowManager
import io.github.ald3b4r4n.zomb1.game.CheatBridge
import io.github.ald3b4r4n.zomb1.game.Diagnostics
import io.github.ald3b4r4n.zomb1.game.GameEnv
import io.github.ald3b4r4n.zomb1.game.PrefsStore
import io.github.ald3b4r4n.zomb1.ui.GameShortcut
import io.github.ald3b4r4n.zomb1.ui.InGameCheats
import io.github.ald3b4r4n.zomb1.ui.theme.Brand
import io.github.ald3b4r4n.zomb1.ui.theme.Zomb1Theme
import kotlinx.coroutines.delay

/**
 * A partida: a tela X11 do Winlator (Wine + Box64 rodando o jogo) com o botão
 * flutuante e o painel de cheats do Zomb1 por cima.
 */
class GameActivity : XServerDisplayActivity() {
    private var panelOpen by mutableStateOf(false)
    private var started by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        val prefs = PrefsStore(this).value
        // Antes do Winlator ler as preferências: liga a saída do Wine e do Box64.
        Diagnostics.configureEngine(this, prefs.detailedLog, prefs.directTouch)
        super.onCreate(savedInstanceState)
        if (isFinishing) return
        // "Esticar": o 16:9 do jogo ocupa a tela toda (o toque acompanha a mesma escala).
        if (prefs.screenMode == "stretch") runCatching { xServer.renderer.toggleFullscreen() }

        val header = "Aparelho: ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}\nAjustes: $prefs"
        ProcessHelper.addDebugCallback(Diagnostics.startCapture(this, header))

        runCatching {
            xServer.windowManager.addOnWindowModificationListener(object : WindowManager.OnWindowModificationListener {
                override fun onMapWindow(window: Window) {
                    if (!started && window.isRenderable && window.className.isNotEmpty()) {
                        Diagnostics.note(this@GameActivity, "primeira janela: ${window.className} (${window.name})")
                        runOnUiThread { started = true }
                    }
                }
            })
        }

        // Se o jogo não abrir, guarda onde o Winlator parou (aos 40 s e aos 2 min).
        Thread {
            for (at in listOf(40_000L, 120_000L)) {
                Thread.sleep(if (at == 40_000L) at else at - 40_000L)
                if (started || isFinishing) return@Thread
                Diagnostics.dumpState(this, "${at / 1000} s sem janela do jogo")
            }
        }.apply { isDaemon = true; name = "zomb1-watchdog" }.start()

        val container = GameEnv.container(this)
        val bridge = container?.takeIf { prefs.cheatsEnabled && prefs.cheatButton }?.let { CheatBridge(GameEnv.bridgeDir(it)) }
        val overlay = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                Zomb1Theme(dark = true) {
                    if (bridge != null) InGameCheats(bridge, open = panelOpen, onOpenChange = { panelOpen = it }, shortcuts = shortcuts())
                    if (!started) StartupHint(onExit = ::exitGame)
                }
            }
        }
        addContentView(overlay, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    /** Teclas do HUD do jogo, para quando o toque no botão não bastar. */
    private fun shortcuts() = listOf(
        GameShortcut("Melhorar (V)", "Abre a árvore de habilidades") { pressKey(XKeycode.KEY_V) },
        GameShortcut("Inventário (C)", "Abre o inventário de itens") { pressKey(XKeycode.KEY_C) },
        GameShortcut("Voltar / Menu (Esc)", "Fecha janelas do jogo ou abre o menu") { pressKey(XKeycode.KEY_ESC) },
    )

    private fun pressKey(key: XKeycode) {
        val server = runCatching { xServer }.getOrNull() ?: return
        Thread {
            server.injectKeyPress(key)
            Thread.sleep(120)
            server.injectKeyRelease(key)
        }.start()
    }

    /** Sai pelo mesmo caminho do menu do Winlator (encerra o Wine e volta ao launcher). */
    private fun exitGame() {
        Diagnostics.note(this, "saída pelo aviso de inicialização")
        val item = findViewById<NavigationView>(R.id.NavigationView)?.menu?.findItem(R.id.menu_item_exit)
        val ok = item != null && runCatching { onNavigationItemSelected(item) }.isSuccess
        if (!ok) {
            // O ambiente nem chegou a subir: volta ao launcher e encerra o processo da partida.
            runCatching { com.winlator.core.ProcessHelper.getChildProcesses().forEach { android.os.Process.killProcess(it.pid) } }
            startActivity(android.content.Intent(this, MainActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            finishAndRemoveTask()
            Runtime.getRuntime().exit(0)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (panelOpen) panelOpen = false else super.onBackPressed()
    }
}

/** Aviso que aparece se o jogo demora a abrir a primeira janela. */
@Composable
private fun StartupHint(onExit: () -> Unit) {
    var seconds by remember { mutableIntStateOf(0) }
    var showAt by remember { mutableIntStateOf(45) }
    val onWait = { showAt = seconds + 60 }
    LaunchedEffect(Unit) {
        while (true) { delay(1000); seconds++ }
    }
    if (seconds < showAt) return
    // Janela própria (Dialog): fica por cima do aviso "Iniciando…" do Winlator, que é outra janela.
    Dialog(onDismissRequest = onWait, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)) {
        Column(
            Modifier.padding(24.dp).widthIn(max = 560.dp)
                .background(Color(0xEE15171A), RoundedCornerShape(18.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Ainda abrindo… ${seconds / 60}:${"%02d".format(seconds % 60)}", style = MaterialTheme.typography.titleMedium, color = Brand.ToxicLight)
            Text(
                "A primeira abertura prepara o Windows e traduz o jogo para ARM, e pode levar alguns minutos. " +
                    "Se passar de 5 minutos, saia e toque em Ajustes › Diagnóstico › Enviar registro.",
                style = MaterialTheme.typography.bodyMedium, color = Color(0xFFE6E1D8),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onWait) { Text("Continuar esperando") }
                Button(onClick = onExit) { Text("Sair") }
            }
        }
    }
}
