package io.github.ald3b4r4n.zomb1.game

import android.content.Context
import android.system.Os
import android.system.OsConstants
import java.io.File
import java.io.RandomAccessFile

/**
 * O rootfs do Winlator (glibc, Box64, Wine, drivers) foi compilado para morar em
 * `/data/data/com.winlator/files/rootfs`: esse caminho está gravado no carregador ELF do
 * box64 e em ~170 arquivos (sockets do wineserver, X11 e Vortek, ICDs do Vulkan, RUNPATHs).
 * Com outro pacote, o kernel não acha o carregador e o box64 nem chega a rodar (ENOENT).
 *
 * `/data/data/io.github.ald3b4r4n.zomb1` tem exatamente o mesmo tamanho (36 bytes), então a
 * troca é byte a byte, sem mexer na estrutura dos binários. Na pasta do app ficam links
 * (`usr`, `etc`, `tmp`, `opt`…) para o rootfs real. A pasta `lib` do rootfs vira `ulb`,
 * porque o Android pode ter um `lib` próprio ali.
 *
 * Roda antes de cada execução do box64; só lê os arquivos alterados desde a última passada
 * (o Winlator extrai box64 e drivers de vídeo na hora de abrir o jogo).
 */
object Relocator {
    private const val OLD = "/data/data/com.winlator/files/rootfs"
    private const val LIB_ALIAS = "ulb"
    private const val VERSION = 1
    private val appDirs = setOf("files", "cache", "code_cache", "shared_prefs", "databases", "no_backup")

    @JvmStatic
    @Synchronized
    fun ensure(context: Context): String {
        val started = System.currentTimeMillis()
        val pkg = context.packageName
        val newPrefix = "/data/data/$pkg"
        if (newPrefix.length != OLD.length) return "realocação impossível: \"$newPrefix\" tem ${newPrefix.length} bytes".also { Diagnostics.note(context, it) }

        val rootfs = GameEnv.rootFS(context).rootDir
        val dataDir = File(newPrefix)
        val log = StringBuilder()

        // 1. Links na pasta do app: /data/data/<pacote>/<x> -> files/rootfs/<x>
        rootfs.list()?.forEach { name ->
            if (name !in appDirs && name != "lib") link(File(dataDir, name), File(rootfs, name), log)
        }
        link(File(dataDir, LIB_ALIAS), File(rootfs, "usr/lib"), log)

        // 2. Troca do caminho nos arquivos alterados desde a última passada
        val stamp = File(context.filesDir, ".zomb1-reloc")
        val since = runCatching {
            val (v, t) = stamp.readText().trim().split(';')
            if (v.toInt() == VERSION) t.toLong() else 0L
        }.getOrDefault(0L)
        val scanStart = System.currentTimeMillis() - 2000
        val old = OLD.toByteArray()
        val new = newPrefix.toByteArray()
        var scanned = 0
        var patchedFiles = 0
        var patchedHits = 0
        var failures = 0
        walk(rootfs, rootfs.path, log) { f ->
            if (f.length() < old.size || f.lastModified() < since) return@walk
            scanned++
            runCatching {
                val n = patchFile(f, old, new)
                if (n > 0) { patchedFiles++; patchedHits += n }
            }.onFailure { failures++; if (failures <= 10) log.append("  falha em ${f.path}: $it\n") }
        }
        if (failures == 0) stamp.writeText("$VERSION;$scanStart")

        val summary = "realocação: ${scanned} arquivos lidos, ${patchedFiles} corrigidos (${patchedHits} trocas), " +
            "${failures} falhas, ${System.currentTimeMillis() - started} ms" + (if (log.isNotEmpty()) "\n$log" else "")
        Diagnostics.note(context, summary.trimEnd())
        return summary
    }

    /** Cria ou conserta o link [at] -> [target]; não toca em nada que não seja um link. */
    private fun link(at: File, target: File, log: StringBuilder) {
        val current = runCatching { Os.readlink(at.path) }.getOrNull()
        if (current == target.path) return
        try {
            if (current != null) Os.remove(at.path)
            else if (exists(at)) { log.append("  ${at.path} existe e não é um link; ignorado\n"); return }
            Os.symlink(target.path, at.path)
        } catch (e: Exception) {
            log.append("  link ${at.path} -> ${target.path} falhou: $e\n")
        }
    }

    private fun exists(f: File) = runCatching { Os.lstat(f.path); true }.getOrDefault(false)

    private fun isLink(f: File) = runCatching { OsConstants.S_ISLNK(Os.lstat(f.path).st_mode) }.getOrDefault(false)

    /** Percorre sem seguir links; links que apontam para o caminho antigo são refeitos. */
    private fun walk(dir: File, rootfsPath: String, log: StringBuilder, onFile: (File) -> Unit) {
        val entries = dir.listFiles() ?: return
        for (f in entries) {
            if (isLink(f)) {
                val target = runCatching { Os.readlink(f.path) }.getOrNull() ?: continue
                if (target.startsWith(OLD)) {
                    val fixed = rootfsPath + target.removePrefix(OLD)
                    runCatching { Os.remove(f.path); Os.symlink(fixed, f.path) }
                        .onFailure { log.append("  link ${f.path} falhou: $it\n") }
                }
                continue
            }
            if (f.isDirectory) {
                if (f.name == "drive_c") continue // arquivos do Windows: não têm caminhos Linux
                walk(f, rootfsPath, log, onFile)
            } else if (f.isFile) onFile(f)
        }
    }

    /** Troca todas as ocorrências de [old] por [new] (mesmo tamanho) e devolve quantas foram. */
    private fun patchFile(f: File, old: ByteArray, new: ByteArray): Int {
        val hits = ArrayList<Long>()
        RandomAccessFile(f, "r").use { raf ->
            val buf = ByteArray(1 shl 20)
            var base = 0L
            var keep = 0
            while (true) {
                val n = raf.read(buf, keep, buf.size - keep)
                if (n <= 0) break
                val len = keep + n
                val last = len - old.size
                var i = 0
                while (i <= last) {
                    if (buf[i] == old[0] && matches(buf, i, old)) { hits += base + i; i += old.size } else i++
                }
                val carryStart = maxOf(i, 0).coerceAtMost(len)
                System.arraycopy(buf, carryStart, buf, 0, len - carryStart)
                keep = len - carryStart
                base += carryStart
            }
        }
        if (hits.isEmpty()) return 0
        if (!f.canWrite()) f.setWritable(true, true)
        val libOld = "/lib".toByteArray()
        val libNew = "/$LIB_ALIAS".toByteArray()
        RandomAccessFile(f, "rw").use { raf ->
            val tail = ByteArray(5)
            for (off in hits) {
                raf.seek(off)
                raf.write(new)
                // "<rootfs>/lib..." -> "<app>/ulb...", se for exatamente a pasta lib
                raf.seek(off + old.size)
                val got = raf.read(tail)
                if (got >= 4 && matches(tail, 0, libOld) && (got == 4 || !tail[4].isNameChar())) {
                    raf.seek(off + old.size)
                    raf.write(libNew)
                }
            }
        }
        return hits.size
    }

    private fun Byte.isNameChar(): Boolean {
        val c = toInt().toChar()
        return c.isLetterOrDigit() || c == '_' || c == '-' || c == '.'
    }

    private fun matches(buf: ByteArray, at: Int, pat: ByteArray): Boolean {
        if (at + pat.size > buf.size) return false
        for (k in pat.indices) if (buf[at + k] != pat[k]) return false
        return true
    }
}
