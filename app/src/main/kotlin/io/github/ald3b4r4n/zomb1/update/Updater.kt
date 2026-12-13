package io.github.ald3b4r4n.zomb1.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.winlator.BuildConfig
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val GITHUB_REPO = "Ald3b4r4n/Zomb1"
const val REPO_URL = "https://github.com/$GITHUB_REPO"

/**
 * Atualização automática pelo GitHub Releases: consulta a última release, baixa o APK,
 * confere o SHA-256 publicado, o pacote e a assinatura, e abre o instalador do Android.
 */
class Updater(private val context: Context, private val scope: CoroutineScope) {

    sealed interface State {
        data object Idle : State
        data object Checking : State
        data class UpToDate(val latest: String) : State
        data class Available(val release: ReleaseInfo, val asset: ReleaseAsset?) : State
        data class Downloading(val release: ReleaseInfo, val progress: Float?) : State
        data class Ready(val release: ReleaseInfo, val file: File) : State
        data class Failed(val message: String, val release: ReleaseInfo? = null) : State
    }

    val currentVersion: String = BuildConfig.VERSION_NAME
    private val client = ReleaseClient(GITHUB_REPO, "Zomb1/$currentVersion (android)")
    private var job: Job? = null
    private val _state = MutableStateFlow<State>(State.Idle)
    val state: StateFlow<State> = _state.asStateFlow()

    private val updateDir: File get() = File(context.cacheDir, "updates").apply { mkdirs() }

    private fun pickAsset(release: ReleaseInfo) = release.asset { it.endsWith(".apk") }

    fun check(silent: Boolean = false) {
        val s = _state.value
        if (s is State.Checking || s is State.Downloading || s is State.Ready) return
        job = scope.launch {
            if (!silent) _state.value = State.Checking
            val result = withContext(Dispatchers.IO) { runCatching { client.latest() } }
            val release = result.getOrNull()
            val current = SemVer.parse(currentVersion)
            _state.value = when {
                release == null -> if (silent) State.Idle else State.Failed(
                    if (result.isFailure) "Sem conexão com o GitHub" else "Nenhuma release publicada ainda",
                )
                current != null && release.version > current -> State.Available(release, pickAsset(release))
                else -> if (silent) State.Idle else State.UpToDate(release.version.toString())
            }
        }
    }

    fun download(release: ReleaseInfo) {
        val asset = pickAsset(release) ?: run {
            _state.value = State.Failed("A release não tem APK", release)
            return
        }
        job?.cancel()
        job = scope.launch {
            _state.value = State.Downloading(release, null)
            try {
                val file = withContext(Dispatchers.IO) {
                    cleanup()
                    val target = File(updateDir, asset.name)
                    val ctx = coroutineContext
                    client.download(asset, target, isCancelled = { !ctx.isActive }) { p ->
                        _state.value = State.Downloading(release, p)
                    }
                    client.verifySha256(release, asset, target)
                    verifyApk(target)
                    target
                }
                _state.value = State.Ready(release, file)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.value = State.Failed(e.message ?: "Falha no download", release)
            }
        }
    }

    fun cancel() {
        job?.cancel()
        cleanup()
        _state.value = State.Idle
    }

    fun canInstall(): Boolean = Build.VERSION.SDK_INT < 26 || context.packageManager.canRequestPackageInstalls()

    fun requestInstallPermission() {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    fun install(file: File) {
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.FileProvider", file)
            context.startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }.onFailure {
            _state.value = State.Failed(it.message ?: "Não foi possível abrir o instalador")
        }
    }

    fun cleanup() {
        runCatching { updateDir.listFiles()?.forEach { it.delete() } }
    }

    /** O APK baixado precisa ser deste app e ter a mesma assinatura do instalado. */
    private fun verifyApk(apk: File) {
        val pm = context.packageManager
        @Suppress("DEPRECATION")
        val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        val archive = pm.getPackageArchiveInfo(apk.path, flags)
            ?: run { apk.delete(); throw IOException("O arquivo baixado não é um APK válido") }
        if (archive.packageName != context.packageName) {
            apk.delete()
            throw IOException("O APK é de outro aplicativo")
        }
        val a = signatures(archive)
        val b = signatures(pm.getPackageInfo(context.packageName, flags))
        if (a.isNotEmpty() && b.isNotEmpty() && a != b) {
            apk.delete()
            throw IOException("Assinatura diferente da instalada: atualização recusada")
        }
    }

    @Suppress("DEPRECATION")
    private fun signatures(info: PackageInfo): Set<String> {
        val sigs = if (Build.VERSION.SDK_INT >= 28) {
            val signing = info.signingInfo ?: return emptySet()
            if (signing.hasMultipleSigners()) signing.apkContentsSigners else signing.signingCertificateHistory
        } else {
            info.signatures
        }
        return sigs.orEmpty().map { s ->
            MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
        }.toSet()
    }
}
