package io.github.ald3b4r4n.zomb1

import android.app.ActivityManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.StatFs
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.remember
import androidx.lifecycle.lifecycleScope
import com.winlator.core.GPUHelper
import io.github.ald3b4r4n.zomb1.game.CheatBridge
import io.github.ald3b4r4n.zomb1.game.GameEnv
import io.github.ald3b4r4n.zomb1.game.GameItem
import io.github.ald3b4r4n.zomb1.game.ItemCatalog
import io.github.ald3b4r4n.zomb1.game.PrefsStore
import io.github.ald3b4r4n.zomb1.game.Setup
import io.github.ald3b4r4n.zomb1.game.SetupState
import io.github.ald3b4r4n.zomb1.ui.Actions
import io.github.ald3b4r4n.zomb1.ui.AppState
import io.github.ald3b4r4n.zomb1.ui.Install
import io.github.ald3b4r4n.zomb1.ui.Zomb1App
import io.github.ald3b4r4n.zomb1.update.Updater
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val prefs by lazy { PrefsStore(this) }
    private val updater by lazy { Updater(applicationContext, lifecycleScope) }
    private lateinit var state: AppState

    private val pickFolder = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) startSetup(uri, zip = false)
    }
    private val pickZip = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) startSetup(uri, zip = true)
    }

    private val actions = object : Actions {
        override fun importFolder() = pickFolder.launch(null)
        override fun importZip() = pickZip.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"))
        override fun prepareOnly() = Setup.start(this@MainActivity, null, false)
        override fun cancelSetup() { Setup.cancel(this@MainActivity); refresh() }

        override fun play() {
            lifecycleScope.launch {
                var fellBack = false
                val container = withContext(Dispatchers.IO) {
                    GameEnv.container(this@MainActivity)?.also {
                        fellBack = GameEnv.fallbackIfFitCrashed(it, prefs)
                        GameEnv.applySettings(this@MainActivity, it, prefs.value)
                    }
                }
                if (fellBack) state.toast("A tela cheia fechou o jogo neste aparelho: voltamos para 16:9")
                if (container == null || !GameEnv.gameInstalled(container)) {
                    state.toast("Importe o jogo primeiro")
                    refresh()
                    return@launch
                }
                startActivity(
                    Intent(this@MainActivity, GameActivity::class.java)
                        .putExtra("container_id", container.id)
                        .putExtra("exec_path", File(GameEnv.gameDir(container), GameEnv.LOADER_EXE).path),
                )
            }
        }

        override fun removeGame() {
            lifecycleScope.launch(Dispatchers.IO) {
                GameEnv.container(this@MainActivity)?.let { GameEnv.gameDir(it).deleteRecursively() }
                refresh()
                state.toast("Jogo removido")
            }
        }

        override fun refresh() = this@MainActivity.refresh()

        override fun openUrl(url: String) {
            runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        }

        override fun bridge(): CheatBridge? = GameEnv.container(this@MainActivity)?.let { CheatBridge(GameEnv.bridgeDir(it)) }

        override fun items(): List<GameItem> = ItemCatalog.load(this@MainActivity)

        override val deviceInfo: String by lazy {
            val gpu = runCatching { GPUHelper.glGetRenderer(this@MainActivity) }.getOrNull()?.takeIf { it.isNotBlank() }
            val adreno = runCatching { GPUHelper.getAdrenoModelId(this@MainActivity).toInt() }.getOrDefault(0)
            val ram = ActivityManager.MemoryInfo().also { (getSystemService(ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(it) }.totalMem
            buildString {
                append(Build.MANUFACTURER.replaceFirstChar { it.uppercase() }).append(' ').append(Build.MODEL)
                append(" · ").append(gpu ?: if (adreno > 0) "Adreno $adreno" else "GPU")
                append(" · ").append(ram / (1L shl 30) + 1).append(" GB")
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        state = AppState(actions, prefs, updater)
        refresh()
        updater.check(silent = true)
        lifecycleScope.launch {
            Setup.state.collect { if (it is SetupState.Done || it is SetupState.Failed) refresh() }
        }
        setContent {
            val s = remember { state }
            Zomb1App(s)
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun startSetup(uri: Uri, zip: Boolean) {
        if (!zip) runCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        Setup.start(this, uri, zip)
    }

    private fun refresh() {
        lifecycleScope.launch(Dispatchers.IO) {
            val runtime = GameEnv.runtimeReady(this@MainActivity)
            val container = if (runtime) GameEnv.container(this@MainActivity) else null
            val game = GameEnv.gameInstalled(container)
            val size = if (game) GameEnv.gameDir(container!!).walkTopDown().filter { it.isFile }.sumOf { it.length() } else 0L
            val free = runCatching { StatFs(filesDir.path).availableBytes }.getOrDefault(0L)
            state.install.value = Install(runtime, container != null, game, size, free)
        }
    }
}
