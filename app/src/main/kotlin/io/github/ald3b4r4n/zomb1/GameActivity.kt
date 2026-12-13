package io.github.ald3b4r4n.zomb1

import android.os.Bundle
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.winlator.XServerDisplayActivity
import io.github.ald3b4r4n.zomb1.game.CheatBridge
import io.github.ald3b4r4n.zomb1.game.GameEnv
import io.github.ald3b4r4n.zomb1.game.PrefsStore
import io.github.ald3b4r4n.zomb1.ui.InGameCheats
import io.github.ald3b4r4n.zomb1.ui.theme.Zomb1Theme

/**
 * A partida: a tela X11 do Winlator (Wine + Box64 rodando o jogo) com o botão
 * flutuante e o painel de cheats do Zomb1 por cima.
 */
class GameActivity : XServerDisplayActivity() {
    private var panelOpen by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = PrefsStore(this).value
        if (!prefs.cheatsEnabled || !prefs.cheatButton) return
        val container = GameEnv.container(this) ?: return
        val bridge = CheatBridge(GameEnv.bridgeDir(container))
        val overlay = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                Zomb1Theme(dark = true) {
                    InGameCheats(bridge, open = panelOpen, onOpenChange = { panelOpen = it })
                }
            }
        }
        addContentView(overlay, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (panelOpen) panelOpen = false else super.onBackPressed()
    }
}
