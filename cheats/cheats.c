// zomb1_cheats.dll: carregada pelo zomb1.exe dentro do processo do jogo (Wine).
// Usa a API pública do IL2CPP (exportada pelo GameAssembly.dll) para achar as classes do
// jogo pelo nome, ler e escrever campos e chamar métodos. Comandos chegam do painel Android
// por C:\zomb1\cmd.txt; a situação volta por C:\zomb1\status.txt.
// Sem CRT: só kernel32.
#define WIN32_LEAN_AND_MEAN
#include <windows.h>
#include "crt.h"

// ---------------------------------------------------------------------------
// API IL2CPP
// ---------------------------------------------------------------------------
typedef void Il2CppDomain, Il2CppAssembly, Il2CppImage, Il2CppClass, Il2CppType, Il2CppThread;
typedef void Il2CppObject, Il2CppString, FieldInfo;
typedef struct MethodInfo { void *methodPointer; void *virtualMethodPointer; void *invoker_method; const char *name; } MethodInfo;

#define API(ret, name, args) static ret(*name) args;
API(Il2CppDomain *, il2cpp_domain_get, (void))
API(const Il2CppAssembly **, il2cpp_domain_get_assemblies, (const Il2CppDomain *, size_t *))
API(const Il2CppImage *, il2cpp_assembly_get_image, (const Il2CppAssembly *))
API(const char *, il2cpp_image_get_name, (const Il2CppImage *))
API(size_t, il2cpp_image_get_class_count, (const Il2CppImage *))
API(const Il2CppClass *, il2cpp_image_get_class, (const Il2CppImage *, size_t))
API(Il2CppClass *, il2cpp_class_from_name, (const Il2CppImage *, const char *, const char *))
API(FieldInfo *, il2cpp_class_get_field_from_name, (Il2CppClass *, const char *))
API(const MethodInfo *, il2cpp_class_get_method_from_name, (Il2CppClass *, const char *, int))
API(const MethodInfo *, il2cpp_class_get_methods, (Il2CppClass *, void **))
API(FieldInfo *, il2cpp_class_get_fields, (Il2CppClass *, void **))
API(const char *, il2cpp_class_get_name, (Il2CppClass *))
API(const char *, il2cpp_class_get_namespace, (Il2CppClass *))
API(Il2CppClass *, il2cpp_class_get_parent, (Il2CppClass *))
API(const Il2CppType *, il2cpp_class_get_type, (Il2CppClass *))
API(Il2CppObject *, il2cpp_type_get_object, (const Il2CppType *))
API(Il2CppClass *, il2cpp_object_get_class, (Il2CppObject *))
API(size_t, il2cpp_field_get_offset, (FieldInfo *))
API(const char *, il2cpp_field_get_name, (FieldInfo *))
API(void, il2cpp_field_static_get_value, (FieldInfo *, void *))
API(void, il2cpp_field_static_set_value, (FieldInfo *, void *))
API(Il2CppObject *, il2cpp_runtime_invoke, (const MethodInfo *, void *, void **, Il2CppObject **))
API(Il2CppThread *, il2cpp_thread_attach, (Il2CppDomain *))
API(Il2CppString *, il2cpp_string_new, (const char *))
API(void *, il2cpp_object_unbox, (Il2CppObject *))
API(Il2CppClass *, il2cpp_class_from_type, (const Il2CppType *))
API(Il2CppObject *, il2cpp_value_box, (Il2CppClass *, void *))
API(unsigned, il2cpp_gchandle_new, (Il2CppObject *, int))
API(void, il2cpp_gchandle_free, (unsigned))
#undef API

static HMODULE gameAssembly;

#define RESOLVE(name) if (!(*(FARPROC *)&name = GetProcAddress(gameAssembly, #name))) return 0;
static int resolve_api(void) {
    RESOLVE(il2cpp_domain_get) RESOLVE(il2cpp_domain_get_assemblies) RESOLVE(il2cpp_assembly_get_image)
    RESOLVE(il2cpp_image_get_name) RESOLVE(il2cpp_image_get_class_count) RESOLVE(il2cpp_image_get_class)
    RESOLVE(il2cpp_class_from_name) RESOLVE(il2cpp_class_get_field_from_name) RESOLVE(il2cpp_class_get_method_from_name)
    RESOLVE(il2cpp_class_get_methods) RESOLVE(il2cpp_class_get_fields) RESOLVE(il2cpp_class_get_name)
    RESOLVE(il2cpp_class_get_namespace) RESOLVE(il2cpp_class_get_parent) RESOLVE(il2cpp_class_get_type)
    RESOLVE(il2cpp_type_get_object) RESOLVE(il2cpp_object_get_class) RESOLVE(il2cpp_field_get_offset)
    RESOLVE(il2cpp_field_get_name) RESOLVE(il2cpp_field_static_get_value) RESOLVE(il2cpp_field_static_set_value)
    RESOLVE(il2cpp_runtime_invoke) RESOLVE(il2cpp_thread_attach) RESOLVE(il2cpp_string_new)
    RESOLVE(il2cpp_object_unbox) RESOLVE(il2cpp_class_from_type) RESOLVE(il2cpp_value_box)
    RESOLVE(il2cpp_gchandle_new) RESOLVE(il2cpp_gchandle_free)
    return 1;
}

// ---------------------------------------------------------------------------
// Utilidades
// ---------------------------------------------------------------------------
static int str_eq(const char *a, const char *b) { while (*a && *a == *b) { a++; b++; } return *a == *b; }
static int str_len(const char *s) { int n = 0; while (s[n]) n++; return n; }
static int str_starts(const char *s, const char *p) { while (*p) if (*s++ != *p++) return 0; return 1; }
static int to_int(const char *s) { int v = 0, neg = 0; if (*s == '-') { neg = 1; s++; } while (*s >= '0' && *s <= '9') v = v * 10 + (*s++ - '0'); return neg ? -v : v; }
static char *append(char *d, const char *s) { while (*s) *d++ = *s++; *d = 0; return d; }
static char *append_int(char *d, int v) {
    char tmp[16]; int n = 0;
    if (v < 0) { *d++ = '-'; v = -v; }
    do { tmp[n++] = (char)('0' + v % 10); v /= 10; } while (v);
    while (n) *d++ = tmp[--n];
    *d = 0;
    return d;
}

/** Classe pelo nome em qualquer assembly (namespace pode ser ""). */
static Il2CppClass *find_class(const char *ns, const char *name) {
    size_t count = 0;
    const Il2CppAssembly **asms = il2cpp_domain_get_assemblies(il2cpp_domain_get(), &count);
    for (size_t i = 0; i < count; i++) {
        Il2CppClass *k = il2cpp_class_from_name(il2cpp_assembly_get_image(asms[i]), ns, name);
        if (k) return k;
    }
    return NULL;
}

/** Campo pelo nome, subindo pela hierarquia. */
static FieldInfo *find_field(Il2CppClass *k, const char *name) {
    for (; k; k = il2cpp_class_get_parent(k)) {
        FieldInfo *f = il2cpp_class_get_field_from_name(k, name);
        if (f) return f;
    }
    return NULL;
}

static const MethodInfo *find_method(Il2CppClass *k, const char *name, int argc) {
    for (; k; k = il2cpp_class_get_parent(k)) {
        const MethodInfo *m = il2cpp_class_get_method_from_name(k, name, argc);
        if (m) return m;
    }
    return NULL;
}

#define FIELD_PTR(obj, field, type) ((type *)((char *)(obj) + il2cpp_field_get_offset(field)))

/** Converte System.String (UTF-16) para UTF-8 em buf. */
static void string_to_utf8(Il2CppString *s, char *buf, int max) {
    buf[0] = 0;
    if (!s) return;
    int len = *(int *)((char *)s + 0x10);
    const WCHAR *chars = (const WCHAR *)((char *)s + 0x14);
    if (len < 0 || len > 4096) return;
    int n = WideCharToMultiByte(CP_UTF8, 0, chars, len, buf, max - 1, NULL, NULL);
    buf[n > 0 ? n : 0] = 0;
}

// Il2CppArray: klass, monitor, bounds, max_length, elementos em 0x20.
#define ARRAY_LEN(a) ((a) ? (int)*(size_t *)((char *)(a) + 0x18) : 0)
#define ARRAY_AT(a, i, type) (((type *)((char *)(a) + 0x20))[i])

// ---------------------------------------------------------------------------
// Arquivos de troca com o launcher
// ---------------------------------------------------------------------------
static DWORD mainThreadId;
static const WCHAR *CMD_PATH = L"C:\\zomb1\\cmd.txt";
static const WCHAR *STATUS_PATH = L"C:\\zomb1\\status.txt";
static const WCHAR *STATUS_TMP = L"C:\\zomb1\\status.tmp";
static const WCHAR *LOG_PATH = L"C:\\zomb1\\cheats.log";

static void write_file(const WCHAR *path, const char *data, int len, int appendMode) {
    HANDLE h = CreateFileW(path, appendMode ? FILE_APPEND_DATA : GENERIC_WRITE, FILE_SHARE_READ, NULL,
                           appendMode ? OPEN_ALWAYS : CREATE_ALWAYS, FILE_ATTRIBUTE_NORMAL, NULL);
    if (h == INVALID_HANDLE_VALUE) return;
    DWORD w;
    WriteFile(h, data, (DWORD)len, &w, NULL);
    CloseHandle(h);
}

static void log_line(const char *msg) {
    static char line[600];
    char *p = append(line, msg);
    p = append(p, "\r\n");
    write_file(LOG_PATH, line, (int)(p - line), 1);
}

static int read_file(const WCHAR *path, char *buf, int max) {
    HANDLE h = CreateFileW(path, GENERIC_READ, FILE_SHARE_READ | FILE_SHARE_WRITE | FILE_SHARE_DELETE, NULL, OPEN_EXISTING, 0, NULL);
    if (h == INVALID_HANDLE_VALUE) return -1;
    DWORD got = 0;
    ReadFile(h, buf, (DWORD)(max - 1), &got, NULL);
    CloseHandle(h);
    buf[got] = 0;
    return (int)got;
}

// Estado pedido pelo painel
typedef struct {
    int seq;
    int god, ammo, items, money, xp;
} Cmd;

static Cmd cmd;
static volatile LONG lastSeq = -1;

// Pedidos únicos (add=, do=) acumulados para a thread principal do jogo.
#define MAX_REQ 64
typedef struct { char id[96]; int count; int isAction; } Req;
static Req reqs[MAX_REQ];
static volatile LONG reqCount;
static CRITICAL_SECTION reqLock;

static void push_req(const char *v, int isAction) {
    EnterCriticalSection(&reqLock);
    if (reqCount < MAX_REQ) {
        Req *r = &reqs[reqCount];
        int i = 0;
        while (v[i] && v[i] != '|' && i < 95) { r->id[i] = v[i]; i++; }
        r->id[i] = 0;
        r->count = v[i] == '|' ? to_int(v + i + 1) : 1;
        if (r->count <= 0) r->count = 1;
        r->isAction = isAction;
        reqCount++;
    }
    LeaveCriticalSection(&reqLock);
}

static void read_commands(void) {
    static char buf[8192];
    if (read_file(CMD_PATH, buf, sizeof buf) <= 0) return;
    Cmd c = {0};
    int newSeq = -1;
    char *line = buf;
    while (*line) {
        char *end = line;
        while (*end && *end != '\n' && *end != '\r') end++;
        char saved = *end;
        *end = 0;
        char *eq = line;
        while (*eq && *eq != '=') eq++;
        if (*eq == '=') {
            *eq = 0;
            const char *k = line, *v = eq + 1;
            if (str_eq(k, "seq")) newSeq = to_int(v);
            else if (str_eq(k, "god")) c.god = to_int(v);
            else if (str_eq(k, "ammo")) c.ammo = to_int(v);
            else if (str_eq(k, "items")) c.items = to_int(v);
            else if (str_eq(k, "money")) c.money = to_int(v);
            else if (str_eq(k, "xp")) c.xp = to_int(v);
            *eq = '=';
        }
        *end = saved;
        line = end;
        while (*line == '\n' || *line == '\r') line++;
    }
    c.seq = newSeq;
    cmd = c;
    // Pedidos únicos só quando o seq muda (cada escrita do painel tem um seq novo).
    if (newSeq != lastSeq) {
        lastSeq = newSeq;
        line = buf;
        while (*line) {
            char *end = line;
            while (*end && *end != '\n' && *end != '\r') end++;
            char saved = *end;
            *end = 0;
            if (str_starts(line, "add=")) push_req(line + 4, 0);
            else if (str_starts(line, "do=")) push_req(line + 3, 1);
            *end = saved;
            line = end;
            while (*line == '\n' || *line == '\r') line++;
        }
    }
}

// ---------------------------------------------------------------------------
// Lógica específica do Shred Dead
// ---------------------------------------------------------------------------
static char statusMsg[200] = "Conectando…";
static void set_msg(const char *m) { char *p = statusMsg; int i = 0; while (m[i] && i < 190) { p[i] = m[i]; i++; } p[i] = 0; }

#include "game.h"
#include "proxy.h"

static void write_status(void) {
    static char buf[64 * 1024];
    char *p = buf;
    p = append(p, "attached=1\r\nplayer="); p = append_int(p, game_player_found());
    p = append(p, "\r\nmsg="); p = append(p, statusMsg);
    p = append(p, "\r\nhook="); p = append_int(p, game_hooked());
    p = append(p, "\r\n");
    p = game_write_items(p, buf + sizeof buf - 512);
    write_file(STATUS_TMP, buf, (int)(p - buf), 0);
    MoveFileExW(STATUS_TMP, STATUS_PATH, MOVEFILE_REPLACE_EXISTING);
}

/** Executa os pedidos pendentes (na thread principal, quando o gancho está ativo). */
static void drain_requests(void) {
    if (!reqCount) return;
    static Req local[MAX_REQ]; // estático: sem __chkstk (não há CRT)
    int n;
    EnterCriticalSection(&reqLock);
    n = reqCount;
    for (int i = 0; i < n; i++) local[i] = reqs[i];
    reqCount = 0;
    LeaveCriticalSection(&reqLock);
    for (int i = 0; i < n; i++) {
        if (local[i].isAction) game_action(local[i].id);
        else game_add_item(local[i].id, local[i].count);
    }
}

// Chamado pelo gancho, na thread principal do Unity: acha os gerenciadores e atende os pedidos.
static void on_main_thread(void) {
    refresh_instances();
    drain_requests();
}

static BOOL CALLBACK find_game_window(HWND w, LPARAM found) {
    DWORD pid = 0;
    GetWindowThreadProcessId(w, &pid);
    static WCHAR cls[32];
    if (pid == GetCurrentProcessId() && GetClassNameW(w, cls, 32) && IsWindowVisible(w)) {
        const WCHAR *want = L"UnityWndClass";
        int i = 0;
        while (want[i] && cls[i] == want[i]) i++;
        if (!want[i] && !cls[i]) { *(int *)found = 1; return FALSE; }
    }
    return TRUE;
}

static int game_window_exists(void) {
    int found = 0;
    EnumWindows(find_game_window, (LPARAM)&found);
    return found;
}

static DWORD WINAPI worker(LPVOID unused) {
    (void)unused;
    CreateDirectoryW(L"C:\\zomb1", NULL);
    write_file(LOG_PATH, "", 0, 0);
    log_line("zomb1_cheats: carregada");
    while (!(gameAssembly = GetModuleHandleW(L"GameAssembly.dll"))) Sleep(200);
    if (!resolve_api()) { log_line("API il2cpp incompleta"); set_msg("Versão do jogo não suportada"); write_status(); return 0; }
    // Nenhuma chamada ao il2cpp antes de o runtime terminar de subir: chamar cedo demais
    // (ou de uma thread não registrada) derruba o coletor de memória do jogo.
    // 1) il2cpp_get_corlib só lê uma variável: fica não nulo quando o runtime já iniciou.
    typedef const void *(*GetCorlibFn)(void);
    GetCorlibFn getCorlib = (GetCorlibFn)GetProcAddress(gameAssembly, "il2cpp_get_corlib");
    while (getCorlib && !getCorlib()) Sleep(250);
    log_line("runtime il2cpp iniciado");
    // 2) A janela do jogo já existe, e mais um tempo para a primeira cena carregar.
    while (!game_window_exists()) Sleep(500);
    Sleep(4000);
    // 3) Registra esta thread no runtime antes de qualquer outra chamada.
    il2cpp_thread_attach(il2cpp_domain_get());
    log_line("thread registrada no il2cpp");
    // 4) Espera os assemblies e as classes do jogo.
    for (;;) {
        size_t n = 0;
        if (il2cpp_domain_get_assemblies(il2cpp_domain_get(), &n) && n > 10 && game_classes_ready()) break;
        Sleep(500);
    }
    log_line("il2cpp pronto");
    game_init();
    set_msg("Conectado. Abra uma partida.");
    DWORD lastStatus = 0;
    for (;;) {
        read_commands();
        game_tick(&cmd);                         // cheats contínuos: campos simples, daqui mesmo
        if (need_main_thread(reqCount)) hook_arm(); // o resto na próxima chamada de GameManager.Update
        DWORD now = GetTickCount();
        if (now - lastStatus > 1000) { lastStatus = now; write_status(); }
        Sleep(100);
    }
}

// Exportações próprias de version.dll que o kernelbase não tem (o jogo não as usa).
DWORD WINAPI zomb1_VerInstallFileA(DWORD f, LPCSTR a, LPCSTR b, LPCSTR c, LPCSTR d, LPCSTR e, LPSTR g, PUINT h) {
    (void)f; (void)a; (void)b; (void)c; (void)d; (void)e; (void)g; (void)h; return 0x00040000; // VIF_CANNOTREADSRC
}
DWORD WINAPI zomb1_VerInstallFileW(DWORD f, LPCWSTR a, LPCWSTR b, LPCWSTR c, LPCWSTR d, LPCWSTR e, LPWSTR g, PUINT h) {
    (void)f; (void)a; (void)b; (void)c; (void)d; (void)e; (void)g; (void)h; return 0x00040000;
}

/** Só age dentro do ShredDead.exe (a DLL fica na pasta do jogo e outro programa poderia carregá-la). */
static int in_game_process(void) {
    static WCHAR path[MAX_PATH];
    DWORD n = GetModuleFileNameW(NULL, path, MAX_PATH);
    const WCHAR *want = L"shreddead.exe";
    int len = 13;
    if (n < (DWORD)len) return 0;
    for (int i = 0; i < len; i++) {
        WCHAR c = path[n - len + i];
        if (c >= L'A' && c <= L'Z') c = (WCHAR)(c + 32);
        if (c != want[i]) return 0;
    }
    return 1;
}

BOOL WINAPI DllMain(HINSTANCE dll, DWORD reason, LPVOID reserved) {
    (void)reserved;
    if (reason == DLL_PROCESS_ATTACH) {
        DisableThreadLibraryCalls(dll);
        if (!in_game_process()) return TRUE;
        // Carregada pelas importações do UnityPlayer.dll: estamos na thread principal do jogo.
        mainThreadId = GetCurrentThreadId();
        InitializeCriticalSection(&reqLock);
        HANDLE t = CreateThread(NULL, 0, worker, NULL, 0, NULL);
        if (t) CloseHandle(t);
    }
    return TRUE;
}
