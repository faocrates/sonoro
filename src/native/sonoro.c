#include <windows.h>
#include <stdio.h>

int WINAPI WinMain(HINSTANCE hInstance, HINSTANCE hPrevInstance,
                   LPSTR lpCmdLine, int nCmdShow) {
    const char *cmd = ".\\javaw.exe -Dfile.encoding=UTF-8 --enable-native-access=ALL-UNNAMED,javafx.graphics,javafx.web --add-modules javafx.controls,javafx.fxml,javafx.web,javafx.media -classpath ..\\lib\\javafx.base.jar;..\\lib\\javafx.controls.jar;..\\lib\\javafx.fxml.jar;..\\lib\\javafx.graphics.jar;..\\lib\\javafx.media.jar;..\\lib\\javafx.web.jar;..\\lib\\log4j-api-2.25.5.jar;..\\lib\\log4j-core-2.25.5;..\\lib\\sonoro.jar uk.co.connectina.sonoro.Main";

    STARTUPINFOA si;
    PROCESS_INFORMATION pi;
    char stderrPath[MAX_PATH];
    char sonoroDir[MAX_PATH];
    char errorMsg[512];
    char *userProfile;
    HANDLE hStderrFile;
    SECURITY_ATTRIBUTES sa;

    // Locate user home directory
    userProfile = getenv("USERPROFILE");
    if (userProfile == NULL) {
        MessageBoxA(NULL, "Could not determine user home directory.",
                    "Sonoro Launcher Error", MB_ICONERROR | MB_OK);
        return 1;
    }

    // Ensure .sonoro directory exists
    snprintf(sonoroDir, sizeof(sonoroDir), "%s\\.sonoro", userProfile);
    CreateDirectoryA(sonoroDir, NULL);

    // Fixed-name stderr log, overwritten on each launch.
    // Captures only JVM-level output (renderer failures, OOM errors, etc.)
    // Log4J never writes here provided no ConsoleAppender targets stderr.
    snprintf(stderrPath, sizeof(stderrPath), "%s\\jvm-stderr.log", sonoroDir);

    // Create an inheritable handle so the child process can write to it
    sa.nLength = sizeof(sa);
    sa.lpSecurityDescriptor = NULL;
    sa.bInheritHandle = TRUE;

    hStderrFile = CreateFileA(
        stderrPath,
        GENERIC_WRITE,
        FILE_SHARE_READ,    // allow reading the file externally while the child holds it
        &sa,
        CREATE_ALWAYS,      // overwrite the previous run's output
        FILE_ATTRIBUTE_NORMAL,
        NULL
    );

    if (hStderrFile == INVALID_HANDLE_VALUE) {
        // Non-fatal: fall back to the parent's stderr (nul for a GUI app)
        hStderrFile = GetStdHandle(STD_ERROR_HANDLE);
    }

    ZeroMemory(&si, sizeof(si));
    si.cb         = sizeof(si);
    si.dwFlags    = STARTF_USESTDHANDLES;
    si.hStdInput  = GetStdHandle(STD_INPUT_HANDLE);
    si.hStdOutput = GetStdHandle(STD_OUTPUT_HANDLE);
    si.hStdError  = hStderrFile;

    ZeroMemory(&pi, sizeof(pi));

    if (!CreateProcessA(
            NULL,
            (LPSTR)cmd,
            NULL,
            NULL,
            TRUE,           // inherit handles so the child gets hStderrFile
            0,
            NULL,
            NULL,
            &si,
            &pi)
    ) {
        DWORD err = GetLastError();
        char fmtMsg[256];

        CloseHandle(hStderrFile);

        FormatMessageA(
            FORMAT_MESSAGE_FROM_SYSTEM | FORMAT_MESSAGE_IGNORE_INSERTS,
            NULL, err,
            MAKELANGID(LANG_NEUTRAL, SUBLANG_DEFAULT),
            fmtMsg, sizeof(fmtMsg), NULL
        );

        snprintf(errorMsg, sizeof(errorMsg),
                "Sonoro could not start the Java application.\n\n"
                "Error %lu: %s\n"
                "Possible causes:\n"
                "  - javaw.exe not found\n"
                "  - sonoro.jar or a dependency is missing",
                err, fmtMsg);

        MessageBoxA(NULL, errorMsg, "Sonoro Launcher Error", MB_ICONERROR | MB_OK);
        return 1;
    }

    // Release the parent's copy of the handle immediately.
    // The child now solely owns the write end; the log file stays open until
    // the child exits naturally. The launcher's job is done.
    CloseHandle(hStderrFile);
    CloseHandle(pi.hProcess);
    CloseHandle(pi.hThread);

    return 0;
}

