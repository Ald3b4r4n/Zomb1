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
    fun configureEngine(context: Context, detailed: Boolean, directTouch: Boolean) {
        PreferenceManager.getDefaultSharedPreferences(context).edit()
            .putBoolean("move_cursor_to_touchpoint", directTouch)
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

    /**
     * Retrato do momento, para quando o jogo não abre: onde cada thread do Winlator está,
     * quais processos (Box64/Wine) existem, se o Box64 executa e o logcat do próprio app.
     */
    fun dumpState(context: Context, label: String) {
        val sb = StringBuilder()
        sb.appendLine("===== estado ($label)")
        Thread.getAllStackTraces().forEach { (t, stack) ->
            val interesting = stack.any { it.className.startsWith("com.winlator") || it.className.startsWith("io.github") }
            if (!interesting) return@forEach
            sb.appendLine("thread \"${t.name}\" ${t.state}")
            stack.take(25).forEach { sb.appendLine("    at $it") }
        }
        sb.appendLine("-- processos filhos")
        runCatching { com.winlator.core.ProcessHelper.getChildProcesses() }.getOrDefault(emptyList())
            .forEach { sb.appendLine("  pid ${it.pid} ${it.name} ${it.state} guest=${it.guestProcess}") }
        sb.appendLine("-- teste do box64")
        runCatching {
            val root = GameEnv.rootFS(context)
            val box64 = File(root.rootDir, "usr/local/bin/box64")
            sb.appendLine("  ${box64.path}: existe=${box64.exists()} exec=${box64.canExecute()} tamanho=${box64.length()}")
            val pb = ProcessBuilder(box64.path, "--version").directory(root.rootDir).redirectErrorStream(true)
            pb.environment()["LD_LIBRARY_PATH"] = root.libDir.path
            val proc = pb.start()
            val out = proc.inputStream.bufferedReader().readText().take(2000)
            val done = proc.waitFor(10, java.util.concurrent.TimeUnit.SECONDS)
            sb.appendLine("  saída=${out.trim()} terminou=$done código=${if (done) proc.exitValue() else "?"}")
        }.onFailure { sb.appendLine("  falhou: $it") }
        sb.appendLine("-- logcat do app")
        runCatching {
            // Só o processo do jogo, e só avisos/erros: o resto é ruído do sistema.
            val proc = ProcessBuilder("logcat", "-d", "-t", "400", "-v", "time", "--pid=${android.os.Process.myPid()}", "*:W")
                .redirectErrorStream(true).start()
            sb.append(proc.inputStream.bufferedReader().readText().takeLast(30_000))
        }.onFailure { sb.appendLine("  falhou: $it") }
        runCatching { gameLog(context).appendText(sb.toString() + "\n") }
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
            section("Registro da última partida (últimas 8000 linhas)", gameLog(context), 8000)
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
