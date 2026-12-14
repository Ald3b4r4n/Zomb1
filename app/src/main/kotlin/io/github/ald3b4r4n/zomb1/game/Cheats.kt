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
    MONEY("money", "Moedas no máximo", "As 5 moedas do jogo ficam sempre em 1 bilhão: compre o que quiser"),
    XP("xp", "DNA infinito", "O contador de DNA (canto de cima) fica sempre cheio para usar em Melhorar"),
    GOD("god", "Zumbis morrem com um tiro", "Vale para os zumbis que surgirem depois de ligar"),
    AMMO("ammo", "Tiro e granada automáticos", "Libera o disparo e as granadas automáticas sem precisar comprar"),
    ITEMS("items", "Chuva de itens", "Os zumbis deixam cair 25 vezes mais itens"),
}

/** Ações únicas que a DLL executa dentro do jogo. */
enum class CheatAction(val key: String, val title: String, val subtitle: String) {
    UNLOCK_SKILLS("unlock_skills", "Liberar todas as habilidades", "Desbloqueia a árvore inteira de Melhorar"),
    REVEAL_SKILLS("reveal_skills", "Mostrar a árvore inteira", "Revela as habilidades escondidas, sem liberar"),
    SAVE("save", "Salvar o jogo agora", "Grava o progresso na hora"),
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
data class CheatStatus(
    val attached: Boolean,
    val inGame: Boolean,
    val message: String,
    val runtimeItems: List<GameItem>,
    /** 0 = sem gancho, 1 = preparado, 2 = ativo na thread principal do jogo. */
    val hook: Int = 0,
)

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

    /** Ação única (liberar habilidades, salvar...). */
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
            hook = kv["hook"]?.toIntOrNull() ?: 0,
        )
    }

    fun reset() {
        _toggles.value = emptySet()
        status.delete()
        write()
    }
}
