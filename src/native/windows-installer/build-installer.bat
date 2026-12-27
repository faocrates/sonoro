@echo off
setlocal DisableDelayedExpansion
cd /d "%~dp0" || exit /b 1

REM Shared JARs are prepared once (usually on Linux) by Gradle. Only --rebuild
REM prepares them on this host; the Windows runtime and native launcher are always local.
set "APP_VERSION="
set "REBUILD=0"
:parse_args
if "%~1"=="" goto args_done
if /i "%~1"=="--rebuild" (
    set "REBUILD=1"
    shift
    goto parse_args
)
if /i "%~1"=="--help" goto usage_ok
if /i "%~1"=="-h" goto usage_ok
if defined APP_VERSION goto usage_failed
set "APP_VERSION=%~1"
shift
goto parse_args

:args_done
if "%REBUILD%"=="1" if not defined APP_VERSION (
    echo --rebuild requires an explicit x.y.z release version.
    goto usage_failed
)
if defined APP_VERSION (
    powershell -NoProfile -NonInteractive -Command "if ($env:APP_VERSION -notmatch '^[0-9]+\.[0-9]+\.[0-9]+$') { exit 1 }" || goto usage_failed
)

for %%I in ("%~dp0.") do set "SCRIPT_DIR=%%~fI"
for %%I in ("%SCRIPT_DIR%\..") do set "NATIVE_DIR=%%~fI"
for %%I in ("%NATIVE_DIR%\..\..") do set "PROJECT_ROOT=%%~fI"
set "LIB_DIR=%NATIVE_DIR%\release-libs"
set "BUILD_DIR=%SCRIPT_DIR%\out\install\build"
set "RUNTIME_IMAGE=%BUILD_DIR%\runtime"
set "OUTPUT_DIR=%SCRIPT_DIR%\out\install\dist"
set "ISS_FILE=%SCRIPT_DIR%\sonoro.iss"

if not defined JAVA_HOME (echo Set JAVA_HOME to the Windows x86_64 JDK 25. & goto failed)
if not defined PATH_TO_FX if defined JAVAFX_PATH set "PATH_TO_FX=%JAVAFX_PATH%"
if not defined PATH_TO_FX (echo Set PATH_TO_FX to the Windows JavaFX SDK lib directory. & goto failed)
for %%I in ("%PATH_TO_FX%\..\bin") do set "FX_BIN=%%~fI"

set "INNO_SETUP="
if defined INNO_HOME (
    set "INNO_SETUP=%INNO_HOME%\ISCC.exe"
) else (
    for /f "delims=" %%I in ('where ISCC.exe 2^>nul') do if not defined INNO_SETUP set "INNO_SETUP=%%I"
)
if not defined INNO_SETUP (echo Set INNO_HOME to the Inno Setup installation directory. & goto failed)

for %%F in ("%JAVA_HOME%\bin\java.exe" "%JAVA_HOME%\bin\jlink.exe" "%JAVA_HOME%\jmods\java.base.jmod" "%INNO_SETUP%" "%ISS_FILE%" "%NATIVE_DIR%\license.txt" "%NATIVE_DIR%\sonoro.bat" "%NATIVE_DIR%\sonoro.ico") do (
    if not exist "%%~fF" (echo Missing prerequisite: %%~fF & goto failed)
)
"%JAVA_HOME%\bin\java.exe" -XshowSettings:properties -version 2>&1 | findstr /r /c:"java.specification.version = 25$" >nul || (echo Sonoro requires JDK 25. & goto failed)
"%JAVA_HOME%\bin\java.exe" -XshowSettings:properties -version 2>&1 | findstr /r /c:"os.arch = amd64$" >nul || (echo Expected Windows x86_64 JDK. & goto failed)
for %%F in (javafx.base.jar javafx.graphics.jar javafx.controls.jar javafx.fxml.jar javafx.web.jar javafx.media.jar) do (
    if not exist "%PATH_TO_FX%\%%F" (echo Missing JavaFX module: %%F & goto failed)
)
for %%F in (glass.dll jfxwebkit.dll jfxmedia.dll) do (
    if not exist "%FX_BIN%\%%F" (echo Missing JavaFX native binary: %%F & goto failed)
)

if "%REBUILD%"=="1" (
    echo Preparing shared release libraries for %APP_VERSION%...
    pushd "%PROJECT_ROOT%" || goto failed
    call gradlew.bat prepareReleaseLibs "-Pversion=%APP_VERSION%"
    if errorlevel 1 (
        popd
        goto failed
    )
    popd
) else (
    echo Using existing shared release libraries - no local rebuild: "%LIB_DIR%"
)

if not exist "%BUILD_DIR%\" (
    mkdir "%BUILD_DIR%" || goto failed
)
set "VERSION_FILE=%BUILD_DIR%\verified-version.txt"
REM Java source-file helper is the same on both hosts; stdout is only the verified version.
"%JAVA_HOME%\bin\java.exe" "%NATIVE_DIR%\ReleaseLibsVerifier.java" "%LIB_DIR%" "%APP_VERSION%" > "%VERSION_FILE%" || goto failed
set "APP_VERSION="
set /p "APP_VERSION="<"%VERSION_FILE%"
if not defined APP_VERSION goto failed
echo Validated Sonoro %APP_VERSION% and all shared library checksums.

REM Ensure sonoro.exe is built from the current source, not a stale copied binary.
call "%NATIVE_DIR%\build-launcher.bat" || goto failed
cd /d "%SCRIPT_DIR%" || goto failed

echo Creating Sonoro %APP_VERSION% Windows runtime...
if exist "%RUNTIME_IMAGE%\" rmdir /s /q "%RUNTIME_IMAGE%"
if exist "%RUNTIME_IMAGE%\" goto failed
"%JAVA_HOME%\bin\jlink.exe" ^
  --module-path "%JAVA_HOME%\jmods;%PATH_TO_FX%" ^
  --add-modules "java.base,java.desktop,java.management,java.xml,javafx.controls,javafx.fxml,javafx.web,javafx.media" ^
  --ignore-signing-information ^
  --output "%RUNTIME_IMAGE%" ^
  --compress zip-6 --strip-debug --no-header-files --no-man-pages
if errorlevel 1 goto failed

echo Copying and checking shared release JARs...
for %%F in ("%LIB_DIR%\*.jar") do (
    copy /y "%%~fF" "%RUNTIME_IMAGE%\lib\" >nul || goto failed
    fc /b "%%~fF" "%RUNTIME_IMAGE%\lib\%%~nxF" >nul || goto failed
)
copy /y "%LIB_DIR%\SHA256SUMS" "%RUNTIME_IMAGE%\lib\" >nul || goto failed

REM Keep JDK-provided binaries; add the platform-specific JavaFX SDK DLLs.
for %%F in ("%FX_BIN%\*.dll") do (
    if not exist "%RUNTIME_IMAGE%\bin\%%~nxF" (
        copy /y "%%~fF" "%RUNTIME_IMAGE%\bin\" >nul || goto failed
    )
)
for %%F in (sonoro.exe sonoro.bat sonoro.ico) do (
    copy /y "%NATIVE_DIR%\%%F" "%RUNTIME_IMAGE%\bin\" >nul || goto failed
)
copy /y "%NATIVE_DIR%\license.txt" "%RUNTIME_IMAGE%\LICENSE.txt" >nul || goto failed
copy /y "%PROJECT_ROOT%\README.md" "%RUNTIME_IMAGE%\README.md" >nul || goto failed
if exist "%PATH_TO_FX%\..\legal\" (
    xcopy /e /i /q /y "%PATH_TO_FX%\..\legal" "%RUNTIME_IMAGE%\legal\javafx-sdk\" >nul || goto failed
)

echo Checking linked runtime...
for %%F in (java.exe javaw.exe java.dll server\jvm.dll glass.dll prism_common.dll prism_d3d.dll prism_sw.dll javafx_font.dll javafx_iio.dll jfxwebkit.dll jfxmedia.dll fxplugins.dll glib-lite.dll gstreamer-lite.dll sonoro.exe sonoro.bat sonoro.ico) do (
    if not exist "%RUNTIME_IMAGE%\bin\%%F" (echo Missing runtime binary: %%F & goto failed)
)
"%RUNTIME_IMAGE%\bin\java.exe" -version || goto failed
for %%M in (java.desktop javafx.graphics javafx.web javafx.media) do (
    "%RUNTIME_IMAGE%\bin\java.exe" --describe-module %%M >nul || goto failed
)

echo Running Inno Setup Compiler...
"%INNO_SETUP%" "/DReleaseVersion=%APP_VERSION%" "%ISS_FILE%" || goto failed
if not exist "%OUTPUT_DIR%\Sonoro-%APP_VERSION%-x86_64.exe" goto failed

echo ===== Sonoro installer build complete =====
echo "%OUTPUT_DIR%\Sonoro-%APP_VERSION%-x86_64.exe"
exit /b 0

:usage_ok
echo Usage: build-installer.bat [x.y.z] [--rebuild]
exit /b 0

:usage_failed
echo Usage: build-installer.bat [x.y.z] [--rebuild]
exit /b 1

:failed
echo ===== Sonoro installer build FAILED ===== 1>&2
exit /b 1
