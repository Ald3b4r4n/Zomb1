package io.github.ald3b4r4n.zomb1.game

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.util.DisplayMetrics
import android.view.WindowManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Opções do launcher (imagem, desempenho, cheats e aparência). */
data class Prefs(
    val resolution: String = "1280x720",
    /** fit = ocupa a tela toda na proporção do celular; bars = 16:9 com faixas pretas; stretch = 16:9 esticado. */
    val screenMode: String = "bars",
    /** Toque vai direto ao ponto tocado (em vez de mover o cursor como touchpad). */
    val directTouch: Boolean = true,
    val gpuDriver: String = "auto", // auto | turnip | vortek
    val direct3d12: Boolean = false,
    val box64Preset: String = "intermediate", // stability | intermediate | performance
    val showFps: Boolean = false,
    val lowQuality: Boolean = false,
    val cheatsEnabled: Boolean = true,
    val cheatButton: Boolean = true,
    val theme: String = "dark", // dark | light | system
    val detailedLog: Boolean = true,
)

class PrefsStore(context: Context) {
    private val sp: SharedPreferences = context.getSharedPreferences("zomb1", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<Prefs> = _state.asStateFlow()
    val value: Prefs get() = _state.value

    private fun load() = Prefs().let { d ->
        Prefs(
            resolution = sp.getString("resolution", d.resolution)!!,
            screenMode = sp.getString("screenMode", d.screenMode)!!,
            directTouch = sp.getBoolean("directTouch", d.directTouch),
            gpuDriver = sp.getString("gpuDriver", d.gpuDriver)!!,
            direct3d12 = sp.getBoolean("direct3d12", d.direct3d12),
            box64Preset = sp.getString("box64Preset", d.box64Preset)!!,
            showFps = sp.getBoolean("showFps", d.showFps),
            lowQuality = sp.getBoolean("lowQuality", d.lowQuality),
            cheatsEnabled = sp.getBoolean("cheatsEnabled", d.cheatsEnabled),
            cheatButton = sp.getBoolean("cheatButton", d.cheatButton),
            theme = sp.getString("theme", d.theme)!!,
            detailedLog = sp.getBoolean("detailedLog", d.detailedLog),
        )
    }

    fun update(change: (Prefs) -> Prefs) {
        val p = change(_state.value)
        sp.edit()
            .putString("resolution", p.resolution)
            .putString("screenMode", p.screenMode)
            .putBoolean("directTouch", p.directTouch)
            .putString("gpuDriver", p.gpuDriver)
            .putBoolean("direct3d12", p.direct3d12)
            .putString("box64Preset", p.box64Preset)
            .putBoolean("showFps", p.showFps)
            .putBoolean("lowQuality", p.lowQuality)
            .putBoolean("cheatsEnabled", p.cheatsEnabled)
            .putBoolean("cheatButton", p.cheatButton)
            .putString("theme", p.theme)
            .putBoolean("detailedLog", p.detailedLog)
            .apply()
        _state.value = p
    }

    companion object {
        val RESOLUTIONS = listOf("854x480", "960x540", "1280x720", "1600x900", "1920x1080")

        /** Lados da tela do aparelho em paisagem (maior, menor), incluindo a área do recorte da câmera. */
        fun displaySize(context: Context): Pair<Int, Int> {
            val wm = context.getSystemService(WindowManager::class.java)
            val (w, h) = if (Build.VERSION.SDK_INT >= 30) {
                wm.maximumWindowMetrics.bounds.let { it.width() to it.height() }
            } else {
                val m = DisplayMetrics()
                @Suppress("DEPRECATION") wm.defaultDisplay.getRealMetrics(m)
                m.widthPixels to m.heightPixels
            }
            return maxOf(w, h) to minOf(w, h)
        }

        /**
         * Resolução em que o jogo roda. A opção escolhida define a altura; em "fit" a largura
         * acompanha a proporção do celular (ex.: 1568 × 720 num 20:9), sem faixas pretas.
         */
        fun gameResolution(context: Context, p: Prefs): Pair<Int, Int> {
            val (bw, bh) = p.resolution.split('x').map { it.trim().toInt() }
            if (p.screenMode != "fit") return bw to bh
            val (long, short) = displaySize(context)
            if (short <= 0) return bw to bh
            val w = ((bh.toLong() * long / short + 4) / 8 * 8).toInt().coerceAtLeast(bw)
            return w to bh
        }
    }
}
