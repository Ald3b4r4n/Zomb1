// Mapeamento do Shred Dead 1.0.1 (Unity 6000.3, IL2CPP), a partir das classes do
// Assembly-CSharp. O jogo é um "idle" de defesa: não há vida nem munição do jogador.
// Os cheats equivalentes agem sobre moedas, zumbis, drops e o atirador principal.
//
// Thread principal: o MethodInfo de GameManager.Update tem o methodPointer trocado pelo
// nosso gancho. A Unity chama o Update pelo MethodInfo, então o gancho roda a cada quadro
// na thread principal, com o "this" do GameManager. Ali os outros gerenciadores são achados
// com Object.FindFirstObjectByType e os cheats são aplicados.
#pragma once

static void on_frame(void);

// ---- Classes e membros
static Il2CppClass *kGameManager, *kScoreManager, *kInventoryManager, *kZombieManager, *kClickManager,
    *kPrestigeManager, *kDebugManager, *kHordeManager, *kZombieConfig, *kUnityObject;
static const MethodInfo *mFindFirst, *mFindObjectOfType;

// ---- Instâncias (achadas na thread principal)
static void *gGame, *gScore, *gInventory, *gZombies, *gClick, *gPrestige, *gDebug;

// ---- Gancho
typedef void (*UpdateFn)(void *self, const MethodInfo *m);
static UpdateFn origGameUpdate;
static volatile LONG hookFired;

static void hook_game_update(void *self, const MethodInfo *m) {
    origGameUpdate(self, m);
    gGame = self;
    hookFired = 1;
    on_frame();
}

static int game_hooked(void) { return hookFired; }

static int game_classes_ready(void) {
    kGameManager = find_class("", "GameManager");
    kScoreManager = find_class("", "ScoreManager");
    return kGameManager && kScoreManager;
}

static void game_init(void) {
    kInventoryManager = find_class("", "InventoryManager");
    kZombieManager = find_class("", "ZombieManager");
    kClickManager = find_class("", "ClickManager");
    kPrestigeManager = find_class("", "PrestigeManager");
    kDebugManager = find_class("", "DebugManager");
    kHordeManager = find_class("", "HordeManager");
    kZombieConfig = find_class("", "ZombieConfig");
    kUnityObject = find_class("UnityEngine", "Object");
    if (kUnityObject) {
        mFindFirst = il2cpp_class_get_method_from_name(kUnityObject, "FindFirstObjectByType", 2);
        mFindObjectOfType = il2cpp_class_get_method_from_name(kUnityObject, "FindObjectOfType", 2);
    }
    log_line(mFindFirst ? "FindFirstObjectByType ok" : (mFindObjectOfType ? "FindObjectOfType ok" : "sem Find*"));

    MethodInfo *update = (MethodInfo *)il2cpp_class_get_method_from_name(kGameManager, "Update", 0);
    if (!update) { log_line("GameManager.Update não encontrado"); set_msg("Versão do jogo não suportada"); return; }
    DWORD old;
    VirtualProtect(update, sizeof(MethodInfo), PAGE_READWRITE, &old);
    origGameUpdate = (UpdateFn)update->methodPointer;
    if (update->virtualMethodPointer == update->methodPointer) update->virtualMethodPointer = (void *)hook_game_update;
    update->methodPointer = (void *)hook_game_update;
    log_line("gancho em GameManager.Update instalado");
}

/** Primeira instância (inclusive inativa) de [k], na thread principal. */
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

static void refresh_instances(void) {
    gScore = find_instance(kScoreManager);
    gInventory = find_instance(kInventoryManager);
    gZombies = find_instance(kZombieManager);
    gClick = find_instance(kClickManager);
    gPrestige = find_instance(kPrestigeManager);
    gDebug = find_instance(kDebugManager);
}

static void *field_ptr(void *obj, Il2CppClass *k, const char *name) {
    if (!obj || !k) return NULL;
    FieldInfo *f = find_field(k, name);
    return f ? (char *)obj + il2cpp_field_get_offset(f) : NULL;
}

/** Chama obj.name(args) pegando exceções gerenciadas; devolve 1 se deu certo. */
static int call(void *obj, Il2CppClass *k, const char *name, int argc, void **args) {
    if (!obj || !k) return 0;
    const MethodInfo *m = find_method(k, name, argc);
    if (!m) { log_line(name); return 0; }
    Il2CppObject *exc = NULL;
    il2cpp_runtime_invoke(m, obj, args, &exc);
    return exc == NULL;
}

// ---- Cheats contínuos

#define MONEY_FULL 1000000000.0f

static void apply_money(void) {
    void **list = (void **)field_ptr(gScore, kScoreManager, "moneyList");
    if (!list || !*list) return;
    // List<float>: klass, monitor, _items (0x10), _size (0x18)
    void *items = *(void **)((char *)*list + 0x10);
    int size = *(int *)((char *)*list + 0x18);
    for (int i = 0; i < size && i < ARRAY_LEN(items); i++) {
        float *v = &ARRAY_AT(items, i, float);
        if (*v < MONEY_FULL) *v = MONEY_FULL;
    }
}

// Vida cheia original de cada configuração de zumbi (para restaurar ao desligar).
#define MAX_ZCFG 64
static float zombieHealth[MAX_ZCFG];
static int zombieOneHit;

static void apply_one_hit(int on) {
    void **arr = (void **)field_ptr(gZombies, kZombieManager, "zombieConfigs");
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
        } else if (zombieOneHit && zombieHealth[i] > 0) {
            *hp = zombieHealth[i];
        }
    }
    zombieOneHit = on;
}

static float dropOriginal = -1;
static void apply_drops(int on) {
    float *mul = (float *)field_ptr(gInventory, kInventoryManager, "itemDropMultiplier");
    if (!mul) return;
    if (on) {
        if (*mul < 20.0f) { dropOriginal = *mul; *mul = 25.0f; }
    } else if (dropOriginal >= 0) {
        *mul = dropOriginal;
        dropOriginal = -1;
    }
}

static int autoOriginal[2] = { -1, -1 };
static void apply_autofire(int on) {
    char *fire = (char *)field_ptr(gClick, kClickManager, "autoFireAvailable");
    char *gren = (char *)field_ptr(gClick, kClickManager, "autoGrenadesAvailable");
    if (!fire || !gren) return;
    if (on) {
        if (autoOriginal[0] < 0) { autoOriginal[0] = *fire; autoOriginal[1] = *gren; }
        *fire = 1; *gren = 1;
    } else if (autoOriginal[0] >= 0) {
        *fire = (char)autoOriginal[0]; *gren = (char)autoOriginal[1];
        autoOriginal[0] = autoOriginal[1] = -1;
    }
}

static void game_tick(const Cmd *c) {
    if (!hookFired) return; // só na thread principal
    static DWORD lastRefresh;
    DWORD now = GetTickCount();
    if (!gScore || now - lastRefresh > 5000) { lastRefresh = now; refresh_instances(); }
    playerFound = gScore != NULL;
    if (c->money) apply_money();
    apply_one_hit(c->god);
    apply_autofire(c->ammo);
    apply_drops(c->items);
}

// ---- Pedidos únicos

static void game_add_item(const char *id, int count) {
    if (!hookFired) return;
    if (!gScore) refresh_instances();
    if (str_starts(id, "item:")) {
        int quality = to_int(id + 5);
        float point[2] = { 0, 0 }; // Vector2 particlePoint
        for (int i = 0; i < count && i < 200; i++) {
            void *args[2] = { &quality, point };
            if (!call(gInventory, kInventoryManager, "addItem", 2, args)) break;
        }
        set_msg("Itens adicionados ao inventário");
    } else if (str_starts(id, "money:")) {
        int type = to_int(id + 6);
        float amount = 1000000.0f * (float)count;
        void *args[2] = { &type, &amount };
        call(gScore, kScoreManager, "addMoney", 2, args);
        set_msg("Moedas adicionadas");
    } else if (str_eq(id, "prestige")) {
        int *pts = (int *)field_ptr(gPrestige, kPrestigeManager, "prestigePoints");
        if (pts) {
            int value = *pts + count;
            char force = 1;
            void *args[2] = { &value, &force };
            if (!call(gPrestige, kPrestigeManager, "updatePrestigePoints", 2, args)) *pts = value;
            call(gPrestige, kPrestigeManager, "refreshEntitiesState", 0, NULL);
        }
        set_msg("Pontos de prestígio adicionados");
    }
}

static void game_action(const char *name) {
    if (!hookFired) return;
    if (!gScore) refresh_instances();
    if (str_eq(name, "unlock_skills")) {
        set_msg(call(gDebug, kDebugManager, "unlockAllSkills", 0, NULL) ? "Habilidades desbloqueadas" : "Não foi possível desbloquear as habilidades");
    } else if (str_eq(name, "reveal_skills")) {
        call(gDebug, kDebugManager, "revealAllSkills", 0, NULL);
        set_msg("Árvore de habilidades revelada");
    } else if (str_eq(name, "save")) {
        set_msg(call(gGame, kGameManager, "writeSave", 0, NULL) ? "Jogo salvo" : "Não foi possível salvar");
    }
}

static char *game_write_items(char *p, char *limit) { (void)limit; return p; }
