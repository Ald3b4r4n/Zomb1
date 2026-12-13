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
import com.google.android.material.navigation.NavigationView
import com.winlator.R
import com.winlator.XServerDisplayActivity
import com.winlator.core.ProcessHelper
import com.winlator.xserver.Window
import com.winlator.xserver.WindowManager
import io.github.ald3b4r4n.zomb1.game.CheatBridge
import io.github.ald3b4r4n.zomb1.game.Diagnostics
import io.github.ald3b4r4n.zomb1.game.GameEnv
import io.github.ald3b4r4n.zomb1.game.PrefsStore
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
    private var hintDismissed by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        val prefs = PrefsStore(this).value
        // Antes do Winlator ler as preferências: liga a saída do Wine e do Box64.
        Diagnostics.configureEngine(this, prefs.detailedLog)
        super.onCreate(savedInstanceState)
        if (isFinishing) return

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

        val container = GameEnv.container(this)
        val bridge = container?.takeIf { prefs.cheatsEnabled && prefs.cheatButton }?.let { CheatBridge(GameEnv.bridgeDir(it)) }
        val overlay = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                Zomb1Theme(dark = true) {
                    if (bridge != null) InGameCheats(bridge, open = panelOpen, onOpenChange = { panelOpen = it })
                    if (!started && !hintDismissed) StartupHint(onExit = ::exitGame, onWait = { hintDismissed = true })
                }
            }
        }
        addContentView(overlay, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    /** Sai pelo mesmo caminho do menu do Winlator: encerra o Wine e volta ao launcher. */
    private fun exitGame() {
        Diagnostics.note(this, "saída pelo aviso de inicialização")
        val item = findViewById<NavigationView>(R.id.NavigationView)?.menu?.findItem(R.id.menu_item_exit)
        if (item != null) onNavigationItemSelected(item) else finishAndRemoveTask()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (panelOpen) panelOpen = false else super.onBackPressed()
    }
}

/** Aviso que aparece se o jogo demora a abrir a primeira janela. */
@Composable
private fun StartupHint(onExit: () -> Unit, onWait: () -> Unit) {
    var seconds by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) { delay(1000); seconds++ }
    }
    if (seconds < 45) return
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier.widthIn(max = 520.dp)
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
