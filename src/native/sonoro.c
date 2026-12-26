/*
 * Sonoro GUI launcher. Copyright (C) 2026 Dr Christos Bohoris.
 * GPL-3.0-or-later, as in the Sonoro Java sources.
 */
#include <windows.h>
#include <wchar.h>
#include <stdio.h>

static int fail(const wchar_t *stage, DWORD error) {
    wchar_t msg[1536], detail[512] = L"";
    FormatMessageW(FORMAT_MESSAGE_FROM_SYSTEM | FORMAT_MESSAGE_IGNORE_INSERTS,
                   NULL, error, 0, detail, 512, NULL);
    swprintf(msg, 1536, L"%ls\n\nWindows error %lu: %ls", stage,
             (unsigned long)error, detail);
    MessageBoxW(NULL, msg, L"Sonoro Launcher Error", MB_OK | MB_ICONERROR);
    return 1;
}

int WINAPI wWinMain(HINSTANCE instance, HINSTANCE previous, LPWSTR args, int show) {
    wchar_t bin[4096], home[4096], java[8192], profile[4096];
    wchar_t dir[8192], log[8192], cmd[32767];
    wchar_t *slash;
    DWORD n, error, status;
    HANDLE input, output, stderrFile;
    SECURITY_ATTRIBUTES sa = { sizeof(sa), NULL, TRUE };
    STARTUPINFOW si = {0};
    PROCESS_INFORMATION pi = {0};
    BOOL ok;
    (void)instance; (void)previous; (void)show;

    n = GetModuleFileNameW(NULL, bin, 4096);
    if (!n) return fail(L"Cannot locate launcher", GetLastError());
    if (n >= 4096) return fail(L"Launcher path is too long", ERROR_INSUFFICIENT_BUFFER);
    slash = wcsrchr(bin, L'\\');
    if (!slash) return fail(L"Invalid launcher path", ERROR_INVALID_NAME);
    *slash = 0;
    wcscpy(home, bin);
    slash = wcsrchr(home, L'\\');
    if (!slash) return fail(L"Invalid runtime path", ERROR_INVALID_NAME);
    *slash = 0;

    if (swprintf(java, 8192, L"%ls\\javaw.exe", bin) < 0)
        return fail(L"Bundled Java path is too long", ERROR_BUFFER_OVERFLOW);
    if (!SetEnvironmentVariableW(L"JAVA_HOME", home))
        return fail(L"Cannot set JAVA_HOME", GetLastError());

    /* JavaFX is in the jlink image, not on the classpath. Quote all installed paths. */
    if (swprintf(cmd, 32767,
        L"\"%ls\" -Dfile.encoding=UTF-8 "
        L"-XX:+UseCompactObjectHeaders "
        L"--enable-native-access=ALL-UNNAMED "
        L"--enable-native-access=javafx.graphics "
        L"--enable-native-access=javafx.web "
        L"--add-modules=javafx.controls,javafx.fxml,javafx.web,javafx.media "
        L"\"-Djava.library.path=%ls\" -classpath \"%ls\\lib\\*\" "
        L"uk.co.connectina.sonoro.Main %ls", java, bin, home, args ? args : L"") < 0)
        return fail(L"Java command is too long", ERROR_BUFFER_OVERFLOW);

    n = GetEnvironmentVariableW(L"USERPROFILE", profile, 4096);
    if (!n) return fail(L"Cannot locate user profile", GetLastError());
    if (n >= 4096) return fail(L"User profile path is too long", ERROR_INSUFFICIENT_BUFFER);
    if (swprintf(dir, 8192, L"%ls\\.sonoro", profile) < 0 ||
        swprintf(log, 8192, L"%ls\\jvm-stderr.log", dir) < 0)
        return fail(L"JVM log path is too long", ERROR_BUFFER_OVERFLOW);
    if (!CreateDirectoryW(dir, NULL) && GetLastError() != ERROR_ALREADY_EXISTS)
        return fail(L"Cannot create Sonoro log directory", GetLastError());

    stderrFile = CreateFileW(log, GENERIC_WRITE, FILE_SHARE_READ | FILE_SHARE_WRITE,
                             &sa, CREATE_ALWAYS, FILE_ATTRIBUTE_NORMAL, NULL);
    if (stderrFile == INVALID_HANDLE_VALUE)
        return fail(L"Cannot open JVM log", GetLastError());
    input = CreateFileW(L"NUL", GENERIC_READ, FILE_SHARE_READ | FILE_SHARE_WRITE,
                        &sa, OPEN_EXISTING, FILE_ATTRIBUTE_NORMAL, NULL);
    if (input == INVALID_HANDLE_VALUE) {
        error = GetLastError();
        CloseHandle(stderrFile);
        return fail(L"Cannot open standard input", error);
    }
    output = CreateFileW(L"NUL", GENERIC_WRITE, FILE_SHARE_READ | FILE_SHARE_WRITE,
                         &sa, OPEN_EXISTING, FILE_ATTRIBUTE_NORMAL, NULL);
    if (output == INVALID_HANDLE_VALUE) {
        error = GetLastError();
        CloseHandle(input);
        CloseHandle(stderrFile);
        return fail(L"Cannot open standard output", error);
    }
    si.cb = sizeof(si);
    si.dwFlags = STARTF_USESTDHANDLES;
    si.hStdInput = input;
    si.hStdOutput = output;
    si.hStdError = stderrFile;

    /* CreateProcessW accepts a mutable command buffer; no shell and no console window. */
    ok = CreateProcessW(java, cmd, NULL, NULL, TRUE, 0, NULL, bin, &si, &pi);
    error = ok ? 0 : GetLastError();
    CloseHandle(input);
    CloseHandle(output);
    CloseHandle(stderrFile);
    if (!ok) return fail(L"Cannot start bundled javaw.exe", error);

    CloseHandle(pi.hThread);
    /* Catch an immediate startup failure without keeping the GUI launcher alive. */
    if (WaitForSingleObject(pi.hProcess, 3000) == WAIT_OBJECT_0 &&
        GetExitCodeProcess(pi.hProcess, &status) && status != 0) {
        wchar_t msg[512];
        swprintf(msg, 512,
            L"Java exited during startup (code %lu).\nCheck .sonoro\\jvm-stderr.log in your user profile.",
            (unsigned long)status);
        MessageBoxW(NULL, msg, L"Sonoro Launcher Error", MB_OK | MB_ICONERROR);
        CloseHandle(pi.hProcess);
        return 1;
    }
    CloseHandle(pi.hProcess);
    return 0;
}
