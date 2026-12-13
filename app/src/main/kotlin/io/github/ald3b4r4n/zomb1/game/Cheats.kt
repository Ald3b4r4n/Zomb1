package io.github.ald3b4r4n.zomb1.game

import android.content.Context
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Um item do jogo que o painel pode adicionar ao inventário. */
data class GameItem(val id: String, val name: String, val category: String)

/** Cheats de ligar/desligar, aplicados continuamente pela DLL dentro do jogo. */
enum class Toggle(val key: String, val title: String, val subtitle: String) {
    GOD("god", "Zumbis de um golpe", "Todo zumbi e chefe cai com um tiro"),
    AMMO("ammo", "Fogo e granadas automáticos", "O atirador principal dispara sozinho, sem parar"),
    ITEMS("items", "Chuva de itens", "Os zumbis largam itens 25 vezes mais"),
    MONEY("money", "Moedas infinitas", "As 5 moedas ficam sempre no máximo"),
}

/** Ações únicas que a DLL executa dentro do jogo. */
enum class CheatAction(val key: String, val title: String) {
    UNLOCK_SKILLS("unlock_skills", "Liberar habilidades"),
    REVEAL_SKILLS("reveal_skills", "Revelar árvore"),
    SAVE("save", "Salvar agora"),
}

/** Lista de itens do jogo (assets/zomb1/items.txt: id|nome|categoria por linha). */
object ItemCatalog {
    @Volatile private var cache: List<GameItem>? = null

    fun load(context: Context): List<GameItem> = cache ?: runCatching {
        context.assets.open("zomb1/items.txt").bufferedReader().useLines { lines ->
            lines.map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.mapNotNull { line ->
                val p = line.split('|')
                if (p.size < 2) null else GameItem(p[0], p[1], p.getOrElse(2) { "Itens" })
            }.toList()
        }
    }.getOrDefault(emptyList()).also { cache = it }
}

/** Situação informada pela DLL (C:\zomb1\status.txt). */
data class CheatStatus(val attached: Boolean, val inGame: Boolean, val message: String, val runtimeItems: List<GameItem>)

/**
 * Canal com a DLL de cheats: o painel escreve C:\zomb1\cmd.txt e a DLL, dentro do jogo,
 * lê o arquivo algumas vezes por segundo e devolve a situação em C:\zomb1\status.txt.
 */
class CheatBridge(private val dir: File) {
    private val cmd = File(dir, "cmd.txt")
    private val status = File(dir, "status.txt")
    private val _toggles = MutableStateFlow(readToggles())
    val toggles: StateFlow<Set<Toggle>> = _toggles.asStateFlow()
    private var seq = System.currentTimeMillis() % 1_000_000
    private val pending = mutableListOf<String>()

    private fun readToggles(): Set<Toggle> = runCatching {
        val on = cmd.readLines().mapNotNull { l -> l.split('=', limit = 2).takeIf { it.size == 2 && it[1].trim() == "1" }?.get(0) }.toSet()
        Toggle.entries.filter { it.key in on }.toSet()
    }.getOrDefault(emptySet())

    fun set(toggle: Toggle, on: Boolean) {
        _toggles.value = if (on) _toggles.value + toggle else _toggles.value - toggle
        write()
    }

    /** Pede à DLL que adicione [count] unidades do item. */
    fun addItem(item: GameItem, count: Int) {
        synchronized(pending) { pending += "add=${item.id}|$count" }
        write()
    }

    /** Ação única (curar, encher munição...). */
    fun action(name: String) {
        synchronized(pending) { pending += "do=$name" }
        write()
    }

    @Synchronized
    private fun write() {
        dir.mkdirs()
        seq++
        val lines = buildList {
            add("seq=$seq")
            Toggle.entries.forEach { add("${it.key}=${if (it in _toggles.value) 1 else 0}") }
            synchronized(pending) {
                addAll(pending)
                pending.clear()
            }
        }
        val tmp = File(dir, "cmd.tmp")
        tmp.writeText(lines.joinToString("\r\n", postfix = "\r\n"))
        if (!tmp.renameTo(cmd)) { cmd.delete(); tmp.renameTo(cmd) }
    }

    fun readStatus(): CheatStatus {
        val lines = runCatching { status.readLines() }.getOrDefault(emptyList())
        val map = lines.mapNotNull { l -> l.split('=', limit = 2).takeIf { it.size == 2 } }
        val kv = map.associate { it[0] to it[1] }
        val items = map.filter { it[0] == "item" }.mapNotNull { (_, v) ->
            val p = v.split('|')
            if (p.size < 2) null else GameItem(p[0], p[1], p.getOrElse(2) { "Itens" })
        }
        val fresh = status.isFile && System.currentTimeMillis() - status.lastModified() < 10_000
        return CheatStatus(
            attached = fresh && kv["attached"] == "1",
            inGame = fresh && kv["player"] == "1",
            message = kv["msg"].orEmpty(),
            runtimeItems = items,
        )
    }

    fun reset() {
        _toggles.value = emptySet()
        status.delete()
        write()
    }
}
