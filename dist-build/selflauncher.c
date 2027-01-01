/* OpenWorld! self-contained Windows launcher.
 * The full JRE and OpenWorld.jar are appended as a compressed ZIP payload at the
 * end of this EXE. On first run the launcher extracts them to %LOCALAPPDATA%
 * and starts the game. No other files are needed beside OpenWorld.exe. */
#define WIN32_LEAN_AND_MEAN
#define UNICODE
#define _UNICODE
#include <windows.h>
#include <shlobj.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <stdint.h>
#include "zipread.h"

#define FOOTER_MAGIC "OWSELF01"
#define FOOTER_SIZE 24

typedef struct { uint64_t offset, size; } PayloadInfo;

static void show_error(const wchar_t *msg) {
    MessageBoxW(NULL, msg, L"OpenWorld!", MB_OK | MB_ICONERROR);
}

static int read_payload_info(const wchar_t *exePath, PayloadInfo *info) {
    FILE *f = _wfopen(exePath, L"rb");
    if (!f) return 0;
    if (fseek(f, 0, SEEK_END) != 0) { fclose(f); return 0; }
    long long fileSize = _ftelli64(f);
    if (fileSize < FOOTER_SIZE + 1024) { fclose(f); return 0; }
    uint8_t footer[FOOTER_SIZE];
    if (_fseeki64(f, fileSize - FOOTER_SIZE, SEEK_SET) != 0 ||
        fread(footer, 1, FOOTER_SIZE, f) != FOOTER_SIZE) { fclose(f); return 0; }
    if (memcmp(footer, FOOTER_MAGIC, 8) != 0) { fclose(f); return 0; }
    info->offset = (uint64_t)(fileSize - FOOTER_SIZE) -
            ((uint64_t)footer[8] | ((uint64_t)footer[9] << 8) |
             ((uint64_t)footer[10] << 16) | ((uint64_t)footer[11] << 24) |
             ((uint64_t)footer[12] << 32) | ((uint64_t)footer[13] << 40) |
             ((uint64_t)footer[14] << 48) | ((uint64_t)footer[15] << 56));
    info->size = (uint64_t)footer[16] | ((uint64_t)footer[17] << 8) |
            ((uint64_t)footer[18] << 16) | ((uint64_t)footer[19] << 24) |
            ((uint64_t)footer[20] << 32) | ((uint64_t)footer[21] << 40) |
            ((uint64_t)footer[22] << 48) | ((uint64_t)footer[23] << 56);
    if (info->offset > (uint64_t)fileSize || info->size > (uint64_t)fileSize ||
        info->offset + info->size != (uint64_t)(fileSize - FOOTER_SIZE)) { fclose(f); return 0; }
    fclose(f);
    return 1;
}

static uint8_t *read_payload(const wchar_t *exePath, const PayloadInfo *info) {
    FILE *f = _wfopen(exePath, L"rb");
    if (!f) return NULL;
    uint8_t *buf = (uint8_t *)malloc((size_t)info->size);
    if (!buf) { fclose(f); return NULL; }
    if (_fseeki64(f, (long long)info->offset, SEEK_SET) != 0 ||
        fread(buf, 1, (size_t)info->size, f) != (size_t)info->size) {
        free(buf); fclose(f); return NULL;
    }
    fclose(f);
    return buf;
}

static uint64_t hash_payload(const uint8_t *data, size_t len) {
    uint64_t h = 14695981039346656037ull;
    for (size_t i = 0; i < len; i++) { h ^= data[i]; h *= 1099511628211ull; }
    h ^= len; h *= 1099511628211ull;
    return h;
}

/* Simple progress window */
static HWND gProgWin = NULL, gProgText = NULL;
static LRESULT CALLBACK prog_wndproc(HWND h, UINT msg, WPARAM wp, LPARAM lp) {
    switch (msg) {
        case WM_PAINT: {
            PAINTSTRUCT ps;
            HDC dc = BeginPaint(h, &ps);
            FillRect(dc, &ps.rcPaint, (HBRUSH)(COLOR_WINDOW + 1));
            EndPaint(h, &ps);
            return 0;
        }
        case WM_DESTROY: return 0;
    }
    return DefWindowProcW(h, msg, wp, lp);
}

static void progress_ui(const char *name, int percent) {
    if (!gProgText) return;
    wchar_t buf[512];
    if (percent >= 100) {
        _snwprintf(buf, 512, L"Finishing setup...");
    } else {
        wchar_t wname[300];
        MultiByteToWideChar(CP_UTF8, 0, name, -1, wname, 300);
        _snwprintf(buf, 512, L"Setting up OpenWorld! (first run only)\n%d%%  %s", percent, wname);
    }
    SetWindowTextW(gProgText, buf);
    MSG m;
    while (PeekMessageW(&m, NULL, 0, 0, PM_REMOVE)) {
        TranslateMessage(&m);
        DispatchMessageW(&m);
    }
}

static void create_progress_ui(void) {
    WNDCLASSW wc;
    ZeroMemory(&wc, sizeof(wc));
    wc.lpfnWndProc = prog_wndproc;
    wc.hInstance = GetModuleHandleW(NULL);
    wc.lpszClassName = L"OpenWorldSetup";
    wc.hbrBackground = (HBRUSH)(COLOR_WINDOW + 1);
    RegisterClassW(&wc);
    int sw = GetSystemMetrics(SM_CXSCREEN), sh = GetSystemMetrics(SM_CYSCREEN);
    gProgWin = CreateWindowExW(WS_EX_TOPMOST, L"OpenWorldSetup", L"OpenWorld!",
            WS_OVERLAPPED | WS_CAPTION | WS_SYSMENU,
            (sw - 440) / 2, (sh - 120) / 2, 440, 120, NULL, NULL, wc.hInstance, NULL);
    if (gProgWin) {
        gProgText = CreateWindowExW(0, L"STATIC", L"Setting up OpenWorld! (first run only)...",
                WS_CHILD | WS_VISIBLE | SS_CENTER, 10, 18, 410, 65,
                gProgWin, NULL, wc.hInstance, NULL);
        ShowWindow(gProgWin, SW_SHOW);
        UpdateWindow(gProgWin);
    }
}

static void close_progress_ui(void) {
    if (gProgWin) DestroyWindow(gProgWin);
    gProgWin = gProgText = NULL;
}

static int dir_exists(const wchar_t *p) {
    DWORD a = GetFileAttributesW(p);
    return a != INVALID_FILE_ATTRIBUTES && (a & FILE_ATTRIBUTE_DIRECTORY);
}

static int file_exists(const wchar_t *p) {
    DWORD a = GetFileAttributesW(p);
    return a != INVALID_FILE_ATTRIBUTES && !(a & FILE_ATTRIBUTE_DIRECTORY);
}

int WINAPI wWinMain(HINSTANCE hInst, HINSTANCE hPrev, PWSTR cmdLine, int showCmd) {
    (void)hInst; (void)hPrev; (void)cmdLine; (void)showCmd;

    wchar_t exePath[MAX_PATH * 2];
    DWORD len = GetModuleFileNameW(NULL, exePath, MAX_PATH * 2);
    if (len == 0 || len >= MAX_PATH * 2) { show_error(L"Could not locate OpenWorld.exe."); return 1; }

    PayloadInfo info;
    if (!read_payload_info(exePath, &info)) {
        show_error(L"This OpenWorld.exe is incomplete.\nPlease download the full self-contained OpenWorld.exe again.");
        return 1;
    }

    /* Choose a cache directory in LOCALAPPDATA (fallback TEMP). */
    wchar_t base[MAX_PATH * 2];
    if (!GetEnvironmentVariableW(L"LOCALAPPDATA", base, MAX_PATH * 2)) {
        if (!GetEnvironmentVariableW(L"TEMP", base, MAX_PATH * 2)) {
            GetWindowsDirectoryW(base, MAX_PATH * 2);
        }
    }
    uint8_t *payload = read_payload(exePath, &info);
    if (!payload) { show_error(L"Could not read the embedded game data."); return 1; }
    uint64_t hash = hash_payload(payload, (size_t)info.size);
    wchar_t hashStr[17];
    _snwprintf(hashStr, 17, L"%016llx", (unsigned long long)hash);

    wchar_t dest[MAX_PATH * 2];
    _snwprintf(dest, MAX_PATH * 2, L"%s\\OpenWorldGame\\%s", base, hashStr);

    wchar_t marker[MAX_PATH * 2], javaExe[MAX_PATH * 2], jarPath[MAX_PATH * 2];
    _snwprintf(marker, MAX_PATH * 2, L"%s\\installed.ok", dest);
    _snwprintf(javaExe, MAX_PATH * 2, L"%s\\jre\\bin\\javaw.exe", dest);
    _snwprintf(jarPath, MAX_PATH * 2, L"%s\\OpenWorld.jar", dest);

    if (!file_exists(marker) || !file_exists(javaExe) || !file_exists(jarPath)) {
        create_progress_ui();
        if (!dir_exists(dest)) {
            SHCreateDirectoryExW(NULL, dest, NULL);
        }
        char destUtf8[1024];
        WideCharToMultiByte(CP_UTF8, 0, dest, -1, destUtf8, 1024, NULL, NULL);
        int r = ow_extract_zip(payload, (size_t)info.size, destUtf8, progress_ui);
        if (r != 0) {
            close_progress_ui();
            free(payload);
            wchar_t msg[512];
            _snwprintf(msg, 512, L"Could not unpack OpenWorld! (code %d).\nPlease try again.", r);
            show_error(msg);
            return 1;
        }
        FILE *ok = _wfopen(marker, L"wb");
        if (ok) { fputs("ok", ok); fclose(ok); }
        close_progress_ui();
    }
    free(payload);

    wchar_t command[MAX_PATH * 4];
    _snwprintf(command, MAX_PATH * 4,
               L"\"%s\" -Xmx1024m -Dfile.encoding=UTF-8 -jar \"%s\"", javaExe, jarPath);

    STARTUPINFOW si;
    PROCESS_INFORMATION pi;
    ZeroMemory(&si, sizeof(si));
    si.cb = sizeof(si);
    ZeroMemory(&pi, sizeof(pi));
    if (!CreateProcessW(javaExe, command, NULL, NULL, FALSE, 0, NULL, dest, &si, &pi)) {
        wchar_t msg[512];
        _snwprintf(msg, 512, L"Could not start OpenWorld! (error %lu).", GetLastError());
        show_error(msg);
        return 1;
    }
    WaitForSingleObject(pi.hProcess, INFINITE);
    DWORD code = 0;
    GetExitCodeProcess(pi.hProcess, &code);
    CloseHandle(pi.hThread);
    CloseHandle(pi.hProcess);
    return (int)code;
}
