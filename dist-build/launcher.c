#define UNICODE
#define _UNICODE
#include <windows.h>
#include <stdio.h>
#include <wchar.h>

/* OpenWorld! Windows launcher: starts the bundled 64-bit Java runtime with OpenWorld.jar */

static void show_error(const wchar_t *msg) {
    MessageBoxW(NULL, msg, L"OpenWorld!", MB_OK | MB_ICONERROR);
}

int WINAPI wWinMain(HINSTANCE hInst, HINSTANCE hPrev, PWSTR cmdLine, int showCmd) {
    (void)hInst; (void)hPrev; (void)cmdLine; (void)showCmd;

    wchar_t exePath[MAX_PATH * 2];
    DWORD len = GetModuleFileNameW(NULL, exePath, MAX_PATH * 2);
    if (len == 0 || len >= MAX_PATH * 2) {
        show_error(L"Could not determine the location of OpenWorld.exe.");
        return 1;
    }
    wchar_t *slash = wcsrchr(exePath, L'\\');
    if (slash) *slash = L'\0';
    else exePath[0] = L'\0';

    wchar_t javaExe[MAX_PATH * 2];
    wchar_t jarPath[MAX_PATH * 2];
    _snwprintf(javaExe, MAX_PATH * 2, L"%s\\jre\\bin\\javaw.exe", exePath);
    _snwprintf(jarPath, MAX_PATH * 2, L"%s\\OpenWorld.jar", exePath);

    DWORD javaAttrs = GetFileAttributesW(javaExe);
    if (javaAttrs == INVALID_FILE_ATTRIBUTES || (javaAttrs & FILE_ATTRIBUTE_DIRECTORY)) {
        show_error(L"The bundled Java runtime is missing.\nPlease re-extract the full OpenWorld! folder.");
        return 1;
    }
    DWORD jarAttrs = GetFileAttributesW(jarPath);
    if (jarAttrs == INVALID_FILE_ATTRIBUTES || (jarAttrs & FILE_ATTRIBUTE_DIRECTORY)) {
        show_error(L"OpenWorld.jar is missing.\nPlease re-extract the full OpenWorld! folder.");
        return 1;
    }

    /* Quote every path so spaces in the install directory work. */
    wchar_t command[MAX_PATH * 4];
    _snwprintf(command, MAX_PATH * 4,
               L"\"%s\" -Xmx1024m -Dfile.encoding=UTF-8 -jar \"%s\"", javaExe, jarPath);

    STARTUPINFOW si;
    PROCESS_INFORMATION pi;
    ZeroMemory(&si, sizeof(si));
    si.cb = sizeof(si);
    ZeroMemory(&pi, sizeof(pi));

    if (!CreateProcessW(javaExe, command, NULL, NULL, FALSE, 0, NULL, exePath, &si, &pi)) {
        wchar_t buf[512];
        _snwprintf(buf, 512, L"Could not start OpenWorld! (error %lu).", GetLastError());
        show_error(buf);
        return 1;
    }

    /* Keep the launcher alive until the game exits. */
    WaitForSingleObject(pi.hProcess, INFINITE);
    DWORD code = 0;
    GetExitCodeProcess(pi.hProcess, &code);
    CloseHandle(pi.hThread);
    CloseHandle(pi.hProcess);
    return (int)code;
}
