package io.github.ald3b4r4n.zomb1.game

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.winlator.R
import com.winlator.container.Container
import com.winlator.container.ContainerManager
import com.winlator.core.TarCompressorUtils
import com.winlator.xenvironment.RootFSInstaller
import io.github.ald3b4r4n.zomb1.MainActivity
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipInputStream
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Andamento do preparo, observado pela interface. */
sealed interface SetupState {
    data object Idle : SetupState
    data class Working(val step: Int, val title: String, val detail: String, val progress: Float?) : SetupState
    data class Failed(val message: String) : SetupState
    data object Done : SetupState
}

object Setup {
    const val STEPS = 3
    private val _state = MutableStateFlow<SetupState>(SetupState.Idle)
    val state: StateFlow<SetupState> = _state.asStateFlow()
    internal fun set(s: SetupState) { _state.value = s }
    fun reset() { if (_state.value !is SetupState.Working) _state.value = SetupState.Idle }

    /** Prepara tudo: sistema Wine/Box64, contêiner e (se [source] vier) a cópia do jogo. */
    fun start(context: Context, source: Uri?, isZip: Boolean) {
        if (_state.value is SetupState.Working) return
        _state.value = SetupState.Working(0, "Preparando", "Iniciando…", null)
        val intent = Intent(context, SetupService::class.java).setData(source).putExtra("zip", isZip)
        val started = runCatching {
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(intent) else context.startService(intent)
        }
        if (started.getOrNull() == null) {
            _state.value = SetupState.Failed("Não foi possível iniciar o preparo: ${started.exceptionOrNull()?.message ?: "serviço não encontrado"}")
        }
    }

    fun cancel(context: Context) {
        context.stopService(Intent(context, SetupService::class.java))
        _state.value = SetupState.Idle
    }
}

class SetupService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundCompat(notification("Preparando o Zomb1…"))
        if (job?.isActive == true) return START_NOT_STICKY
        val source = intent?.data
        val isZip = intent?.getBooleanExtra("zip", false) ?: false
        wakeLock = (getSystemService(POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "zomb1:setup").apply { acquire(60 * 60 * 1000L) }
        job = scope.launch {
            try {
                run(source, isZip)
                Setup.set(SetupState.Done)
                notifyEnd("Tudo pronto para jogar")
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                Setup.set(SetupState.Failed(e.message ?: e.javaClass.simpleName))
                notifyEnd("O preparo falhou")
            } finally {
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        runCatching { wakeLock?.release() }
        super.onDestroy()
    }

    private fun progress(step: Int, title: String, detail: String, p: Float?) {
        Setup.set(SetupState.Working(step, title, detail, p))
    }

    private suspend fun run(source: Uri?, isZip: Boolean) {
        // 1. Sistema: Linux + Wine + Box64 + drivers (rootfs do Winlator, dentro do APK)
        if (!GameEnv.runtimeReady(this)) installRuntime()

        // 2. Contêiner Wine do Zomb1
        val container = GameEnv.container(this) ?: createContainer()

        // 3. O jogo, a partir da cópia do próprio jogador
        if (source != null) {
            val dest = GameEnv.gameDir(container)
            val tmp = File(dest.parentFile, "ShredDead.importando")
            tmp.deleteRecursively()
            tmp.mkdirs()
            if (isZip) importZip(source, tmp) else importTree(source, tmp)
            progress(3, "Finalizando", "Organizando os arquivos…", null)
            dest.deleteRecursively()
            if (!tmp.renameTo(dest)) throw IOException("Não foi possível mover o jogo para a pasta final")
        }
        if (!GameEnv.gameInstalled(container)) throw IOException("Os arquivos do jogo não estão completos")
        GameEnv.applySettings(this, container, PrefsStore(this).value)
    }

    private fun installRuntime() {
        val fs = GameEnv.rootFS(this)
        val root = fs.rootDir
        progress(1, "Instalando o sistema", "Wine, Box64 e drivers de vídeo…", null)
        // Mantém contêineres (home) e Wines extras (opt/installed-wine), como o Winlator.
        root.listFiles()?.forEach { f ->
            if (f.name != "home") f.deleteRecursively()
        } ?: root.mkdirs()
        val total = TarCompressorUtils.getContentLength(TarCompressorUtils.Type.ZSTD, this, RootFSInstaller.FILENAME, root)
        var done = 0L
        var last = 0L
        val ok = TarCompressorUtils.extract(TarCompressorUtils.Type.ZSTD, this, RootFSInstaller.FILENAME, root) { file, size ->
            if (size > 0) {
                done += size
                val now = System.nanoTime()
                if (now - last > 150_000_000L) {
                    last = now
                    progress(1, "Instalando o sistema", file.name, if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else null)
                }
            }
            file
        }
        if (!ok) throw IOException("Não foi possível instalar o sistema (espaço livre insuficiente?)")
        fs.createRFSVersionFile(RootFSInstaller.LATEST_VERSION.toInt())
        progress(1, "Instalando o sistema", "Ajustando caminhos do sistema…", null)
        Relocator.ensure(this)
    }

    private suspend fun createContainer(): Container {
        progress(2, "Criando o ambiente Windows", "Contêiner Wine do Zomb1…", null)
        val prefs = PrefsStore(this).value
        val data = JSONObject()
            .put("name", GameEnv.CONTAINER_NAME)
            .put("screenSize", prefs.resolution)
            .put("drives", "")
            .put("box64Preset", "STABILITY")
            .put("dxwrapper", "dxvk")
            .put("graphicsDriver", com.winlator.container.GraphicsDrivers.getDefaultDriver(this))
        val manager = ContainerManager(this)
        val container = withContext(Dispatchers.Main) {
            suspendCancellableCoroutine<Container?> { cont -> manager.createContainerAsync(data) { cont.resume(it) } }
        }
        return container ?: throw IOException("Não foi possível criar o contêiner (espaço livre insuficiente?)")
    }

    // ---- Importação a partir de uma pasta (Storage Access Framework)

    private data class Doc(val id: String, val name: String, val dir: Boolean, val size: Long)

    private fun children(tree: Uri, parentId: String): List<Doc> {
        val uri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentId)
        val cols = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
        )
        val out = mutableListOf<Doc>()
        contentResolver.query(uri, cols, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                out += Doc(c.getString(0), c.getString(1) ?: "?", c.getString(2) == DocumentsContract.Document.MIME_TYPE_DIR, if (c.isNull(3)) 0 else c.getLong(3))
            }
        }
        return out
    }

    private suspend fun importTree(tree: Uri, target: File) {
        progress(3, "Procurando o jogo", "Lendo a pasta escolhida…", null)
        val rootId = DocumentsContract.getTreeDocumentId(tree)
        fun hasGame(id: String) = children(tree, id).any { !it.dir && it.name.equals(GameEnv.GAME_EXE, true) }
        // A pasta do jogo ou uma pasta que a contenha (até dois níveis).
        val gameId = when {
            hasGame(rootId) -> rootId
            else -> children(tree, rootId).filter { it.dir }.firstNotNullOfOrNull { d ->
                if (hasGame(d.id)) d.id else children(tree, d.id).filter { it.dir }.firstOrNull { hasGame(it.id) }?.id
            }
        } ?: throw IOException("${GameEnv.GAME_EXE} não foi encontrado na pasta escolhida")

        // Lista tudo para saber o tamanho total.
        val files = mutableListOf<Pair<Doc, String>>()
        fun walk(id: String, rel: String) {
            for (d in children(tree, id)) {
                val path = if (rel.isEmpty()) d.name else "$rel/${d.name}"
                if (d.dir) walk(d.id, path) else files += d to path
            }
        }
        walk(gameId, "")
        val total = files.sumOf { it.first.size }.coerceAtLeast(1)
        var done = 0L
        val ctx = kotlin.coroutines.coroutineContext
        for ((doc, rel) in files) {
            ctx.ensureActive()
            val out = File(target, rel).also { it.parentFile?.mkdirs() }
            val uri = DocumentsContract.buildDocumentUriUsingTree(tree, doc.id)
            contentResolver.openInputStream(uri)?.use { input ->
                out.outputStream().use { output ->
                    copy(input, output) { n ->
                        done += n
                        progress(3, "Copiando o jogo", rel, done.toFloat() / total)
                    }
                }
            } ?: throw IOException("Não foi possível ler $rel")
        }
    }

    // ---- Importação a partir de um .zip

    private suspend fun importZip(zip: Uri, target: File) {
        val size = contentResolver.query(zip, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else 0L
        } ?: 0L
        val ctx = kotlin.coroutines.coroutineContext
        val raw = contentResolver.openInputStream(zip) ?: throw IOException("Não foi possível abrir o arquivo")
        val counting = CountingStream(raw)
        val extracted = File(target, "_zip")
        ZipInputStream(counting).use { zin ->
            while (true) {
                val entry = zin.nextEntry ?: break
                ctx.ensureActive()
                val name = entry.name.replace('\\', '/').trimStart('/')
                if (name.split('/').any { it == ".." }) continue // proteção contra zip slip
                val out = File(extracted, name)
                if (entry.isDirectory) { out.mkdirs(); continue }
                out.parentFile?.mkdirs()
                out.outputStream().use { o ->
                    copy(zin, o) {
                        progress(3, "Extraindo o jogo", name.substringAfterLast('/'), if (size > 0) (counting.count.toFloat() / size).coerceIn(0f, 1f) else null)
                    }
                }
            }
        }
        // Move para a raiz a pasta que contém o ShredDead.exe.
        val exe = extracted.walkTopDown().maxDepth(4).firstOrNull { it.isFile && it.name.equals(GameEnv.GAME_EXE, true) }
            ?: throw IOException("${GameEnv.GAME_EXE} não foi encontrado no .zip")
        exe.parentFile!!.listFiles()?.forEach { it.renameTo(File(target, it.name)) }
        extracted.deleteRecursively()
    }

    private class CountingStream(input: InputStream) : FilterInputStream(input) {
        var count = 0L
        override fun read(): Int = super.read().also { if (it >= 0) count++ }
        override fun read(b: ByteArray, off: Int, len: Int): Int = super.read(b, off, len).also { if (it > 0) count += it }
    }

    private var lastTick = 0L
    private fun copy(input: InputStream, output: java.io.OutputStream, onBytes: (Long) -> Unit) {
        val buf = ByteArray(256 * 1024)
        var pending = 0L
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            output.write(buf, 0, n)
            pending += n
            val now = System.nanoTime()
            if (now - lastTick > 120_000_000L) {
                lastTick = now
                onBytes(pending)
                pending = 0
            }
        }
        if (pending > 0) onBytes(pending)
    }

    // ---- Notificação de primeiro plano

    private fun channel(): String {
        val id = "zomb1_setup"
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(NotificationChannel(id, "Preparo do jogo", NotificationManager.IMPORTANCE_LOW))
        }
        return id
    }

    private fun notification(text: String): Notification {
        val open = android.app.PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT,
        )
        @Suppress("DEPRECATION")
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, channel()) else Notification.Builder(this)
        return b.setSmallIcon(R.drawable.icon_notification)
            .setContentTitle("Zomb1")
            .setContentText(text)
            .setContentIntent(open)
            .setOngoing(true)
            .build()
    }

    private fun startForegroundCompat(n: Notification) {
        if (Build.VERSION.SDK_INT >= 29) startForeground(7, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        else startForeground(7, n)
    }

    private fun notifyEnd(text: String) {
        stopForeground(STOP_FOREGROUND_REMOVE)
        getSystemService(NotificationManager::class.java).notify(8, notification(text).apply { flags = 0 })
    }
}
