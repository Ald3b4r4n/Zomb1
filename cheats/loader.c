// Zomb1 loader: inicia o ShredDead.exe da mesma pasta (repassando os argumentos)
// e carrega a zomb1_cheats.dll no processo do jogo. Roda dentro do Wine.
// Sem CRT: só kernel32.
#define WIN32_LEAN_AND_MEAN
#include <windows.h>
#include "crt.h"

static void copyw(WCHAR *dst, const WCHAR *src) { while ((*dst++ = *src++)) {} }
static int lenw(const WCHAR *s) { int n = 0; while (s[n]) n++; return n; }

// Registro em C:\zomb1\loader.log (o launcher junta no diagnóstico).
static void log_text(const char *a, DWORD num, int withNum) {
    static char line[512];
    int n = 0;
    while (*a && n < 400) line[n++] = *a++;
    if (withNum) {
        char tmp[12]; int k = 0;
        line[n++] = ' ';
        do { tmp[k++] = (char)('0' + num % 10); num /= 10; } while (num);
        while (k) line[n++] = tmp[--k];
    }
    line[n++] = '\r'; line[n++] = '\n';
    CreateDirectoryW(L"C:\\zomb1", NULL);
    HANDLE h = CreateFileW(L"C:\\zomb1\\loader.log", FILE_APPEND_DATA, FILE_SHARE_READ, NULL, OPEN_ALWAYS, FILE_ATTRIBUTE_NORMAL, NULL);
    if (h == INVALID_HANDLE_VALUE) return;
    DWORD w;
    WriteFile(h, line, (DWORD)n, &w, NULL);
    CloseHandle(h);
}
#define LOG(msg) log_text(msg, 0, 0)
#define LOGN(msg, v) log_text(msg, (DWORD)(v), 1)

// Argumentos da nossa linha de comando, sem o nome do próprio executável.
static const WCHAR *args_after_exe(const WCHAR *cmd) {
    if (*cmd == L'"') {
        cmd++;
        while (*cmd && *cmd != L'"') cmd++;
        if (*cmd) cmd++;
    } else {
        while (*cmd && *cmd != L' ' && *cmd != L'\t') cmd++;
    }
    while (*cmd == L' ' || *cmd == L'\t') cmd++;
    return cmd;
}

static BOOL inject(HANDLE process, const WCHAR *dll) {
    SIZE_T bytes = (SIZE_T)(lenw(dll) + 1) * sizeof(WCHAR);
    void *remote = VirtualAllocEx(process, NULL, bytes, MEM_COMMIT | MEM_RESERVE, PAGE_READWRITE);
    if (!remote) return FALSE;
    if (!WriteProcessMemory(process, remote, dll, bytes, NULL)) return FALSE;
    FARPROC load = GetProcAddress(GetModuleHandleW(L"kernel32.dll"), "LoadLibraryW");
    HANDLE thread = CreateRemoteThread(process, NULL, 0, (LPTHREAD_START_ROUTINE)load, remote, 0, NULL);
    if (!thread) { LOGN("CreateRemoteThread falhou, erro", GetLastError()); return FALSE; }
    WaitForSingleObject(thread, 15000);
    DWORD module = 0;
    GetExitCodeThread(thread, &module);
    CloseHandle(thread);
    LOGN("LoadLibraryW da DLL devolveu", module);
    return module != 0;
}

void __stdcall start(void) {
    static WCHAR dir[MAX_PATH], exe[MAX_PATH], dll[MAX_PATH], cmd[4096];
    DeleteFileW(L"C:\\zomb1\\loader.log");
    LOG("zomb1.exe iniciado");
    GetModuleFileNameW(NULL, dir, MAX_PATH);
    int n = lenw(dir);
    while (n > 0 && dir[n - 1] != L'\\' && dir[n - 1] != L'/') n--;
    dir[n] = 0;

    copyw(exe, dir); copyw(exe + lenw(exe), L"ShredDead.exe");
    copyw(dll, dir); copyw(dll + lenw(dll), L"zomb1_cheats.dll");

    // "ShredDead.exe" argumentos...
    cmd[0] = L'"';
    copyw(cmd + 1, exe);
    int c = lenw(cmd);
    cmd[c++] = L'"';
    cmd[c++] = L' ';
    const WCHAR *extra = args_after_exe(GetCommandLineW());
    if (lenw(extra) + c < 3000) copyw(cmd + c, extra); else cmd[c] = 0;

    // Argumentos escolhidos no launcher (zomb1.args, ASCII, uma linha).
    static WCHAR argsPath[MAX_PATH];
    copyw(argsPath, dir); copyw(argsPath + lenw(argsPath), L"zomb1.args");
    HANDLE f = CreateFileW(argsPath, GENERIC_READ, FILE_SHARE_READ, NULL, OPEN_EXISTING, 0, NULL);
    if (f != INVALID_HANDLE_VALUE) {
        static char buf[1024];
        DWORD got = 0;
        ReadFile(f, buf, sizeof buf - 1, &got, NULL);
        CloseHandle(f);
        c = lenw(cmd);
        if (c > 0 && cmd[c - 1] != L' ') cmd[c++] = L' ';
        for (DWORD i = 0; i < got && c < 4090; i++) {
            if (buf[i] == '\r' || buf[i] == '\n') continue;
            cmd[c++] = (WCHAR)(unsigned char)buf[i];
        }
        cmd[c] = 0;
    }

    STARTUPINFOW si;
    PROCESS_INFORMATION pi;
    for (unsigned i = 0; i < sizeof si; i++) ((char *)&si)[i] = 0;
    si.cb = sizeof si;
    if (!CreateProcessW(exe, cmd, NULL, NULL, FALSE, CREATE_SUSPENDED, NULL, dir, &si, &pi)) {
        LOGN("CreateProcess do ShredDead.exe falhou, erro", GetLastError());
        ExitProcess(1);
    }
    LOGN("ShredDead.exe criado, pid", pi.dwProcessId);

    ResumeThread(pi.hThread);
    LOG("ShredDead.exe liberado para rodar");
    // Só injeta se a DLL de cheats estiver lá (o usuário pode desligá-los no launcher).
    if (GetFileAttributesW(dll) != INVALID_FILE_ATTRIBUTES) {
        Sleep(300);
        if (!inject(pi.hProcess, dll)) {
            Sleep(2000);
            inject(pi.hProcess, dll);
        }
    }

    // Fica vivo enquanto o jogo roda: o Winlator encerra a sessão quando o programa termina.
    WaitForSingleObject(pi.hProcess, INFINITE);
    DWORD code = 0;
    GetExitCodeProcess(pi.hProcess, &code);
    LOGN("ShredDead.exe terminou com codigo", code);
    ExitProcess(code);
}
