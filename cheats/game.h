// Mapeamento do Shred Dead 1.0.1 (Unity 6000.3, IL2CPP), a partir das classes do
// Assembly-CSharp. O jogo é um "idle" de defesa: não há vida nem munição do jogador.
// Os cheats equivalentes agem sobre moedas, DNA (xp), zumbis, drops e o atirador principal.
//
// Duas threads trabalham:
// - a thread da DLL grava os cheats contínuos (campos simples) a cada 100 ms;
// - a thread principal da Unity faz o que exige a API da Unity: achar os gerenciadores
//   (Object.FindFirstObjectByType) e chamar métodos (addItem, writeSave...).
// Para entrar na thread principal, o início do código nativo de GameManager.Update recebe
// um salto para o nosso gancho. O gancho é "de uma vez só": ao disparar, desfaz o salto,
// chama o Update original e faz o trabalho pendente. A thread da DLL arma de novo quando
// há trabalho (pedido do painel ou gerenciadores a procurar).
#pragma once

static void on_main_thread(void);

// ---- Classes e membros
static Il2CppClass *kGameManager, *kScoreManager, *kInventoryManager, *kZombieManager, *kClickManager,
    *kPrestigeManager, *kDebugManager, *kZombieConfig, *kUnityObject;
static const MethodInfo *mFindFirst, *mFindObjectOfType;

// ---- Instâncias (achadas na thread principal, presas com gchandle)
typedef struct { void *obj; unsigned handle; } Inst;
static Inst gGame, gScore, gInventory, gZombies, gClick, gPrestige, gDebug;
static DWORD lastRefresh;

// ---- Gancho inline
typedef void (*UpdateFn)(void *self, const MethodInfo *m);
static unsigned char *hookTarget;
static unsigned char hookOrig[14], hookJump[14];
static volatile LONG hookArmed, hookFires;
static CRITICAL_SECTION hookLock;

static void write_code(unsigned char *dst, const unsigned char *src, int n) {
    DWORD old;
    if (!VirtualProtect(dst, (SIZE_T)n, PAGE_EXECUTE_READWRITE, &old)) return;
    for (int i = 0; i < n; i++) dst[i] = src[i];
    VirtualProtect(dst, (SIZE_T)n, old, &old);
    FlushInstructionCache(GetCurrentProcess(), dst, (SIZE_T)n);
}

static void hook_inline(void *self, const MethodInfo *m) {
    EnterCriticalSection(&hookLock);
    if (hookArmed) { write_code(hookTarget, hookOrig, 14); hookArmed = 0; }
    LeaveCriticalSection(&hookLock);
    ((UpdateFn)hookTarget)(self, m);
    gGame.obj = self;
    if (InterlockedIncrement(&hookFires) == 1) log_line("gancho disparou na thread principal");
    on_main_thread();
}

/**
 * Escreve o salto com a thread principal parada fora dos 14 bytes: o Update roda a cada
 * quadro, e trocar o código enquanto ela passa por ele derrubaria o jogo.
 */
static void hook_arm(void) {
    if (!hookTarget || hookArmed) return;
    static __declspec(align(16)) CONTEXT ctx;
    EnterCriticalSection(&hookLock);
    if (!hookArmed) {
        HANDLE th = mainThreadId ? OpenThread(THREAD_SUSPEND_RESUME | THREAD_GET_CONTEXT, FALSE, mainThreadId) : NULL;
        if (th && SuspendThread(th) != (DWORD)-1) {
            ctx.ContextFlags = CONTEXT_CONTROL;
            unsigned long long rip = GetThreadContext(th, &ctx) ? ctx.Rip : 0;
            if (!(rip >= (unsigned long long)hookTarget && rip < (unsigned long long)hookTarget + 14)) {
                write_code(hookTarget, hookJump, 14);
                hookArmed = 1;
            }
            ResumeThread(th);
        } else if (!mainThreadId) {
            write_code(hookTarget, hookJump, 14);
            hookArmed = 1;
        }
        if (th) CloseHandle(th);
    }
    LeaveCriticalSection(&hookLock);
}

/** 0 = sem gancho, 1 = preparado, 2 = já disparou na thread principal. */
static int game_hooked(void) { return hookTarget ? (hookFires ? 2 : 1) : 0; }

static int game_classes_ready(void) {
    kGameManager = find_class("", "GameManager");
    kScoreManager = find_class("", "ScoreManager");
    return kGameManager && kScoreManager;
}

static void game_init(void) {
    InitializeCriticalSection(&hookLock);
    kInventoryManager = find_class("", "InventoryManager");
    kZombieManager = find_class("", "ZombieManager");
    kClickManager = find_class("", "ClickManager");
    kPrestigeManager = find_class("", "PrestigeManager");
    kDebugManager = find_class("", "DebugManager");
    kZombieConfig = find_class("", "ZombieConfig");
    kUnityObject = find_class("UnityEngine", "Object");
    if (kUnityObject) {
        mFindFirst = il2cpp_class_get_method_from_name(kUnityObject, "FindFirstObjectByType", 2);
        mFindObjectOfType = il2cpp_class_get_method_from_name(kUnityObject, "FindObjectOfType", 2);
    }
    log_line(mFindFirst ? "FindFirstObjectByType ok" : (mFindObjectOfType ? "FindObjectOfType ok" : "sem Find*"));

    const MethodInfo *update = il2cpp_class_get_method_from_name(kGameManager, "Update", 0);
    if (!update || !update->methodPointer) { log_line("GameManager.Update não encontrado"); set_msg("Versão do jogo não suportada"); return; }
    hookTarget = (unsigned char *)update->methodPointer;
    for (int i = 0; i < 14; i++) hookOrig[i] = hookTarget[i];
    // jmp qword ptr [rip+0] ; dq hook_inline
    hookJump[0] = 0xFF; hookJump[1] = 0x25; hookJump[2] = hookJump[3] = hookJump[4] = hookJump[5] = 0;
    unsigned long long addr = (unsigned long long)(void *)hook_inline;
    for (int i = 0; i < 8; i++) hookJump[6 + i] = (unsigned char)(addr >> (8 * i));
    log_line("gancho inline preparado em GameManager.Update");
}

/** Objeto Unity ainda vivo? (m_CachedPtr do UnityEngine.Object, em 0x10) */
static int alive(const Inst *i) { return i->obj && *(void **)((char *)i->obj + 0x10) != NULL; }

/** Primeira instância (inclusive inativa) de [k]. Só na thread principal. */
static void *find_instance(Il2CppClass *k) {
    if (!k) return NULL;
    Il2CppObject *type = il2cpp_type_get_object(il2cpp_class_get_type(k));
    Il2CppObject *exc = NULL;
    void *result = NULL;
    if (mFindFirst) {
        int inactive = 1; // FindObjectsInactive.Include
        void *args[2] = { type, &inactive };
        result = il2cpp_runtime_invoke(mFindFirst, NULL, args, &exc);
    } else if (mFindObjectOfType) {
        char inactive = 1;
        void *args[2] = { type, &inactive };
        result = il2cpp_runtime_invoke(mFindObjectOfType, NULL, args, &exc);
    }
    return exc ? NULL : result;
}

static void set_inst(Inst *i, void *obj) {
    if (i->obj == obj) return;
    if (i->handle) il2cpp_gchandle_free(i->handle);
    i->obj = obj;
    i->handle = obj ? il2cpp_gchandle_new(obj, 0) : 0;
}

static void refresh_instances(void) {
    set_inst(&gScore, find_instance(kScoreManager));
    set_inst(&gInventory, find_instance(kInventoryManager));
    set_inst(&gZombies, find_instance(kZombieManager));
    set_inst(&gClick, find_instance(kClickManager));
    set_inst(&gPrestige, find_instance(kPrestigeManager));
    set_inst(&gDebug, find_instance(kDebugManager));
    lastRefresh = GetTickCount();
    static int logged = -1;
    int found = !!gScore.obj + !!gInventory.obj + !!gZombies.obj + !!gClick.obj + !!gPrestige.obj + !!gDebug.obj;
    if (found != logged) {
        logged = found;
        static char line[96];
        char *p = append(line, "gerenciadores encontrados: ");
        p = append_int(p, found);
        append(p, " de 6");
        log_line(line);
    }
}

/** A thread da DLL pergunta: precisa entrar na thread principal agora? */
static int need_main_thread(int pendingRequests) {
    DWORD now = GetTickCount();
    if (pendingRequests) return 1;
    if (!alive(&gScore)) return now - lastRefresh > 1500;
    return now - lastRefresh > 5000;
}

static void *field_ptr(const Inst *i, Il2CppClass *k, const char *name) {
    if (!alive(i) || !k) return NULL;
    FieldInfo *f = find_field(k, name);
    return f ? (char *)i->obj + il2cpp_field_get_offset(f) : NULL;
}

/** Chama obj.name(args) pegando exceções gerenciadas; devolve 1 se deu certo. Só na thread principal. */
static int call(const Inst *i, Il2CppClass *k, const char *name, int argc, void **args) {
    if (!alive(i) || !k) return 0;
    const MethodInfo *m = find_method(k, name, argc);
    if (!m) { log_line(name); return 0; }
    Il2CppObject *exc = NULL;
    il2cpp_runtime_invoke(m, i->obj, args, &exc);
    if (exc) {
        static char line[128];
        char *p = append(line, "exceção em ");
        append(p, name);
        log_line(line);
    }
    return exc == NULL;
}

// ---- Cheats contínuos (thread da DLL)

#define MONEY_FULL 1000000000.0f
#define XP_FULL 100000000.0f

static void apply_money(void) {
    void **list = (void **)field_ptr(&gScore, kScoreManager, "moneyList");
    if (!list || !*list) return;
    // List<float>: klass, monitor, _items (0x10), _size (0x18)
    void *items = *(void **)((char *)*list + 0x10);
    int size = *(int *)((char *)*list + 0x18);
    for (int i = 0; i < size && i < ARRAY_LEN(items); i++) {
        float *v = &ARRAY_AT(items, i, float);
        if (*v < MONEY_FULL) *v = MONEY_FULL;
    }
}

static void apply_xp(void) {
    float *xp = (float *)field_ptr(&gScore, kScoreManager, "xp");
    if (xp && *xp < XP_FULL) *xp = XP_FULL;
}

// Vida cheia original de cada configuração de zumbi (para restaurar ao desligar).
#define MAX_ZCFG 64
static float zombieHealth[MAX_ZCFG];
static int zombieOneHit;

static void apply_one_hit(int on) {
    if (!on && !zombieOneHit) return;
    void **arr = (void **)field_ptr(&gZombies, kZombieManager, "zombieConfigs");
    if (!arr || !*arr) return;
    static size_t hpOffset;
    if (!hpOffset) {
        FieldInfo *f = find_field(kZombieConfig, "fullHealth");
        if (!f) return;
        hpOffset = il2cpp_field_get_offset(f);
    }
    int n = ARRAY_LEN(*arr);
    for (int i = 0; i < n && i < MAX_ZCFG; i++) {
        void *cfg = ARRAY_AT(*arr, i, void *);
        if (!cfg) continue;
        float *hp = (float *)((char *)cfg + hpOffset);
        if (on) {
            if (*hp != 1.0f) { zombieHealth[i] = *hp; *hp = 1.0f; }
        } else if (zombieHealth[i] > 0) {
            *hp = zombieHealth[i];
            zombieHealth[i] = 0;
        }
    }
    zombieOneHit = on;
}

static float dropOriginal = -1;
static void apply_drops(int on) {
    if (!on && dropOriginal < 0) return;
    float *mul = (float *)field_ptr(&gInventory, kInventoryManager, "itemDropMultiplier");
    if (!mul) return;
    if (on) {
        if (*mul < 20.0f) { dropOriginal = *mul; *mul = 25.0f; }
    } else {
        *mul = dropOriginal;
        dropOriginal = -1;
    }
}

static int autoOriginal[2] = { -1, -1 };
static void apply_autofire(int on) {
    if (!on && autoOriginal[0] < 0) return;
    char *fire = (char *)field_ptr(&gClick, kClickManager, "autoFireAvailable");
    char *gren = (char *)field_ptr(&gClick, kClickManager, "autoGrenadesAvailable");
    if (!fire || !gren) return;
    if (on) {
        if (autoOriginal[0] < 0) { autoOriginal[0] = *fire; autoOriginal[1] = *gren; }
        *fire = 1; *gren = 1;
    } else {
        *fire = (char)autoOriginal[0]; *gren = (char)autoOriginal[1];
        autoOriginal[0] = autoOriginal[1] = -1;
    }
}

static void game_tick(const Cmd *c) {
    if (!alive(&gScore)) return;
    if (c->money) apply_money();
    if (c->xp) apply_xp();
    apply_one_hit(c->god);
    apply_autofire(c->ammo);
    apply_drops(c->items);
}

static int game_player_found(void) { return alive(&gScore); }

// ---- Pedidos únicos (thread principal)

static void game_add_item(const char *id, int count) {
    if (str_starts(id, "item:")) {
        int quality = to_int(id + 5);
        float point[2] = { 0, 0 }; // Vector2 particlePoint
        int added = 0;
        for (int i = 0; i < count && i < 200; i++) {
            void *args[2] = { &quality, point };
            if (!call(&gInventory, kInventoryManager, "addItem", 2, args)) break;
            added++;
        }
        set_msg(added ? "Itens adicionados ao inventário" : "Não deu para adicionar itens agora");
    } else if (str_starts(id, "money:")) {
        int type = to_int(id + 6);
        float amount = 1000000.0f * (float)count;
        void *args[2] = { &type, &amount };
        set_msg(call(&gScore, kScoreManager, "addMoney", 2, args) ? "Moedas adicionadas" : "Não deu para adicionar moedas agora");
    } else if (str_eq(id, "xp")) {
        float *xp = (float *)field_ptr(&gScore, kScoreManager, "xp");
        if (xp) { *xp += 1000.0f * (float)count; set_msg("DNA adicionado"); }
        else set_msg("Não deu para adicionar DNA agora");
    } else if (str_eq(id, "prestige")) {
        int *pts = (int *)field_ptr(&gPrestige, kPrestigeManager, "prestigePoints");
        if (pts) {
            int value = *pts + count;
            char force = 1;
            void *args[2] = { &value, &force };
            if (!call(&gPrestige, kPrestigeManager, "updatePrestigePoints", 2, args)) *pts = value;
            call(&gPrestige, kPrestigeManager, "refreshEntitiesState", 0, NULL);
            set_msg("Pontos de prestígio adicionados");
        } else set_msg("Prestígio indisponível agora");
    }
}

static void game_action(const char *name) {
    if (str_eq(name, "unlock_skills")) {
        set_msg(call(&gDebug, kDebugManager, "unlockAllSkills", 0, NULL) ? "Habilidades liberadas" : "Não deu para liberar as habilidades");
    } else if (str_eq(name, "reveal_skills")) {
        set_msg(call(&gDebug, kDebugManager, "revealAllSkills", 0, NULL) ? "Árvore de habilidades revelada" : "Não deu para revelar a árvore");
    } else if (str_eq(name, "save")) {
        set_msg(call(&gGame, kGameManager, "writeSave", 0, NULL) ? "Jogo salvo" : "Não deu para salvar");
    }
}

static char *game_write_items(char *p, char *limit) { (void)limit; return p; }
