package io.github.ald3b4r4n.zomb1.game

import android.content.Context
import com.winlator.box64.Box64Preset
import com.winlator.container.Container
import com.winlator.container.ContainerManager
import com.winlator.container.DXWrappers
import com.winlator.container.GraphicsDrivers
import com.winlator.xenvironment.RootFS
import com.winlator.xenvironment.RootFSInstaller
import java.io.File

/**
 * Onde cada coisa fica: o sistema Linux com Wine/Box64 (rootfs do Winlator), o contêiner
 * Wine do Zomb1, a cópia do jogo dentro do C: e a pasta de troca com a DLL de cheats.
 */
object GameEnv {
    const val CONTAINER_NAME = "Zomb1"
    const val GAME_EXE = "ShredDead.exe"
    const val LOADER_EXE = "zomb1.exe"
    const val CHEATS_DLL = "zomb1_cheats.dll"

    fun rootFS(context: Context): RootFS = RootFS.find(context)

    fun runtimeReady(context: Context): Boolean {
        val fs = rootFS(context)
        return fs.isValid && fs.version >= RootFSInstaller.LATEST_VERSION
    }

    fun container(context: Context): Container? =
        if (!rootFS(context).rootDir.isDirectory) null
        else ContainerManager(context).containers.firstOrNull { it.name == CONTAINER_NAME }

    fun driveC(container: Container) = File(container.rootDir, ".wine/drive_c")
    fun gameDir(container: Container) = File(driveC(container), "Games/ShredDead")
    fun bridgeDir(container: Container) = File(driveC(container), "zomb1")

    fun gameInstalled(container: Container?): Boolean {
        val dir = container?.let(::gameDir) ?: return false
        return File(dir, GAME_EXE).isFile && File(dir, "GameAssembly.dll").isFile && File(dir, "ShredDead_Data").isDirectory
    }

    /** Aplica as opções do launcher ao contêiner antes de cada partida. */
    fun applySettings(context: Context, container: Container, prefs: Prefs) {
        val (gw, gh) = PrefsStore.gameResolution(context, prefs)
        container.screenSize = "${gw}x$gh"
        container.graphicsDriver = when (prefs.gpuDriver) {
            "turnip" -> GraphicsDrivers.TURNIP + "," + GraphicsDrivers.DEFAULT_OPENGL_DRIVER
            "vortek" -> GraphicsDrivers.VORTEK + "," + GraphicsDrivers.DEFAULT_OPENGL_DRIVER
            else -> GraphicsDrivers.getDefaultDriver(context)
        }
        container.dxWrapper = if (prefs.direct3d12) DXWrappers.VKD3D else DXWrappers.DXVK
        container.box64Preset = when (prefs.box64Preset) {
            "performance" -> Box64Preset.PERFORMANCE
            "intermediate" -> Box64Preset.INTERMEDIATE
            else -> Box64Preset.STABILITY
        }
        container.hudMode = (if (prefs.showFps) 1 else 0).toByte()
        container.saveData()

        val game = gameDir(container)
        // Argumentos do Unity, lidos pelo zomb1.exe ao iniciar o jogo.
        val args = buildList {
            add(if (prefs.direct3d12) "-force-d3d12" else "-force-d3d11")
            add("-screen-fullscreen"); add("1")
            add("-screen-width"); add(gw.toString())
            add("-screen-height"); add(gh.toString())
            if (prefs.lowQuality) { add("-force-gfx-direct") }
        }
        File(game, "zomb1.args").writeText(args.joinToString(" "))

        // Cheats desligados = sem a DLL na pasta (o loader só injeta se ela existir).
        val dll = File(game, CHEATS_DLL)
        if (prefs.cheatsEnabled) Assets.copy(context, "zomb1/$CHEATS_DLL", dll) else dll.delete()
        Assets.copy(context, "zomb1/$LOADER_EXE", File(game, LOADER_EXE))
        bridgeDir(container).mkdirs()
    }
}

object Assets {
    fun copy(context: Context, asset: String, target: File) {
        target.parentFile?.mkdirs()
        context.assets.open(asset).use { input -> target.outputStream().use { input.copyTo(it) } }
    }
}
