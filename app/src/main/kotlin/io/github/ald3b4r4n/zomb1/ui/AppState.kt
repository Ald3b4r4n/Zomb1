package io.github.ald3b4r4n.zomb1.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.ald3b4r4n.zomb1.game.CheatBridge
import io.github.ald3b4r4n.zomb1.game.GameItem
import io.github.ald3b4r4n.zomb1.game.PrefsStore
import io.github.ald3b4r4n.zomb1.update.Updater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class Screen(val label: String, val icon: ImageVector) {
    HOME("Início", Icons.Rounded.Home),
    CHEATS("Cheats", Icons.Rounded.Science),
    SETTINGS("Ajustes", Icons.Rounded.Tune),
    ABOUT("Sobre", Icons.Rounded.Info),
}

/** Situação da instalação no aparelho. */
data class Install(
    val runtimeReady: Boolean = false,
    val containerReady: Boolean = false,
    val gameReady: Boolean = false,
    val gameSize: Long = 0,
    val freeSpace: Long = 0,
)

/** O que a interface pede ao sistema (implementado pela MainActivity). */
interface Actions {
    fun importFolder()
    fun importZip()
    fun prepareOnly()
    fun cancelSetup()
    fun play()
    fun removeGame()
    fun refresh()
    fun openUrl(url: String)
    fun bridge(): CheatBridge?
    fun items(): List<GameItem>
    val deviceInfo: String
}

class AppState(val actions: Actions, val prefs: PrefsStore, val updater: Updater) {
    private val _screen = MutableStateFlow(Screen.HOME)
    val screen: StateFlow<Screen> = _screen.asStateFlow()
    fun go(s: Screen) { _screen.value = s }

    val install = MutableStateFlow(Install())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()
    fun toast(text: String) { _message.value = text }
    fun messageShown() { _message.value = null }
}
