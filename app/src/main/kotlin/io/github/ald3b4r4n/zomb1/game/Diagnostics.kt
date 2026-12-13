package io.github.ald3b4r4n.zomb1.game

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.FileProvider
import androidx.preference.PreferenceManager
import com.winlator.core.Callback
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Registro da partida: a saída do Wine e do Box64 vai para files/zomb1-jogo.log, e o
 * launcher junta isso com a situação do aparelho num arquivo que o jogador pode compartilhar.
 */
object Diagnostics {
    private const val MAX_LOG = 8L * 1024 * 1024

    fun gameLog(context: Context) = File(context.filesDir, "zomb1-jogo.log")

    /** Liga ou desliga os registros do Wine e do Box64 (preferências do Winlator). */
    fun configureEngine(context: Context, detailed: Boolean) {
        PreferenceManager.getDefaultSharedPreferences(context).edit()
            .putBoolean("enable_wine_debug", detailed)
            .putString("wine_debug_channels", "loaddll")
            .putInt("box64_logs", if (detailed) 1 else 0)
            .commit()
    }

    /** Começa um registro novo e devolve o receptor das linhas do Wine/Box64. */
    fun startCapture(context: Context, header: String): Callback<String> {
        val file = gameLog(context)
        val writer = FileWriter(file, false)
        writer.write("Zomb1 — partida iniciada em ${now()}\n$header\n\n")
        writer.flush()
        var size = file.length()
        return Callback { line ->
            synchronized(this) {
                if (size > MAX_LOG) return@Callback
                runCatching {
                    writer.write(line)
                    writer.write("\n")
                    writer.flush()
                    size += line.length + 1
                    if (size > MAX_LOG) { writer.write("… registro cortado em 8 MB\n"); writer.flush() }
                }
            }
        }
    }

    fun note(context: Context, text: String) {
        runCatching { gameLog(context).appendText("[zomb1 ${now()}] $text\n") }
    }

    /** Junta aparelho, ajustes, arquivos do jogo e registros num arquivo só. */
    fun buildReport(context: Context): File {
        val out = File(context.filesDir, "zomb1-diagnostico.txt")
        val prefs = PrefsStore(context).value
        val container = runCatching { GameEnv.container(context) }.getOrNull()
        val text = buildString {
            appendLine("Zomb1 ${com.winlator.BuildConfig.VERSION_NAME} — diagnóstico gerado em ${now()}")
            appendLine("Aparelho: ${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · ${Build.SUPPORTED_ABIS.joinToString()}")
            appendLine("SoC: ${if (Build.VERSION.SDK_INT >= 31) Build.SOC_MANUFACTURER + " " + Build.SOC_MODEL else Build.HARDWARE}")
            appendLine("Ajustes: $prefs")
            appendLine("Sistema pronto: ${GameEnv.runtimeReady(context)}")
            if (container == null) appendLine("Contêiner: não encontrado")
            else {
                appendLine("Contêiner #${container.id}: tela ${container.screenSize}, vídeo ${container.graphicsDriver}, dx ${container.dxWrapper}, box64 ${container.box64Preset}, wine ${container.wineVersion}")
                val game = GameEnv.gameDir(container)
                appendLine("Jogo instalado: ${GameEnv.gameInstalled(container)} em $game")
                game.listFiles()?.sortedBy { it.name }?.forEach {
                    appendLine("  ${if (it.isDirectory) "[pasta]" else "${it.length()} B"}  ${it.name}")
                }
                File(game, "zomb1.args").takeIf { it.isFile }?.let { appendLine("Argumentos: ${it.readText()}") }
                section("loader.log", File(GameEnv.bridgeDir(container), "loader.log"))
                section("cheats.log", File(GameEnv.bridgeDir(container), "cheats.log"))
                // Registro do próprio Unity: C:\users\<usuário>\AppData\LocalLow\<empresa>\<jogo>\Player.log
                File(GameEnv.driveC(container), "users").walkTopDown().maxDepth(6)
                    .filter { it.isFile && (it.name == "Player.log" || it.name == "Player-prev.log") }
                    .forEach { section("Unity ${it.name}", it, 600) }
                section("status.txt", File(GameEnv.bridgeDir(container), "status.txt"))
            }
            section("Registro da última partida (últimas 4000 linhas)", gameLog(context), 4000)
        }
        out.writeText(text)
        return out
    }

    private fun StringBuilder.section(title: String, file: File, lastLines: Int = 400) {
        appendLine()
        appendLine("===== $title")
        if (!file.isFile) { appendLine("(não existe)"); return }
        val lines = runCatching { file.readLines() }.getOrDefault(emptyList())
        if (lines.size > lastLines) appendLine("… ${lines.size - lastLines} linhas antes omitidas")
        lines.takeLast(lastLines).forEach(::appendLine)
    }

    fun share(activity: Activity) {
        val file = buildReport(activity)
        val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.FileProvider", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_SUBJECT, "Zomb1 — diagnóstico")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        activity.startActivity(Intent.createChooser(send, "Enviar diagnóstico"))
    }

    private fun now() = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale("pt", "BR")).format(Date())
}
