@echo off
setlocal DisableDelayedExpansion

REM Sonoro console launcher; the same bundled runtime is used by sonoro.exe.
for %%I in ("%~dp0.") do set "BIN_DIR=%%~fI"
for %%I in ("%BIN_DIR%\..") do set "JAVA_HOME=%%~fI"
set "LIB_DIR=%JAVA_HOME%\lib"

if not exist "%BIN_DIR%\java.exe" (
    echo Sonoro: bundled java.exe is missing. 1>&2
    exit /b 1
)
if not exist "%LIB_DIR%\sonoro.jar" (
    echo Sonoro: sonoro.jar is missing. 1>&2
    exit /b 1
)

REM Console output is deliberate; use sonoro.exe for the normal GUI launch.
REM Use JDK_JAVA_OPTIONS for optional JVM diagnostics.
"%BIN_DIR%\java.exe" ^
    -Dfile.encoding=UTF-8 ^
    -XX:+UseCompactObjectHeaders ^
    --enable-native-access=ALL-UNNAMED ^
    --enable-native-access=javafx.graphics ^
    --enable-native-access=javafx.web ^
    --add-modules=javafx.controls,javafx.fxml,javafx.web,javafx.media ^
    "-Djava.library.path=%BIN_DIR%" ^
    -classpath "%LIB_DIR%\*" ^
    uk.co.connectina.sonoro.Main %*

exit /b %ERRORLEVEL%
