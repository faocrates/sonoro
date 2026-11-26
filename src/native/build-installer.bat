@echo off
setlocal
cd /d "%~dp0" || exit /b 1

echo ===== Building Sonoro installer =====

REM === Configuration ===
set "APP_NAME=Sonoro"
set "APP_VERSION=1.0.0"
if not "%~1"=="" set "APP_VERSION=%~1"
set "INSTALL_DIR=%~dp0"
set "BUILD_DIR=%INSTALL_DIR%output-windows\install\build"
set "RUNTIME_IMAGE=%BUILD_DIR%\runtime"
set "ISS_FILE=%BUILD_DIR%\sonoro.iss"
set "OUTPUT_DIR=%INSTALL_DIR%output-windows\install\dist"
set "LIB_DIR=%INSTALL_DIR%release-libs"
set "LICENSE_FILE=%INSTALL_DIR%license.txt"
set "INNO_SETUP=C:\Program Files (x86)\Inno Setup 6\ISCC.exe"

REM === Validate prerequisites ===
echo Checking build prerequisites...
if not defined JAVA_HOME (
    echo Error: JAVA_HOME is not defined.
    goto :failed
)
if not defined PATH_TO_FX (
    echo Error: PATH_TO_FX is not defined.
    goto :failed
)
set "JAVAFX_BIN_DIR=%PATH_TO_FX%\..\bin"

for %%F in ("%JAVA_HOME%\bin\jlink.exe" "%INNO_SETUP%" "%PATH_TO_FX%\javafx.graphics.jar" "%JAVAFX_BIN_DIR%\glass.dll" "%LICENSE_FILE%" "%INSTALL_DIR%sonoro.exe" "%INSTALL_DIR%sonoro.bat" "%INSTALL_DIR%sonoro.ico") do (
    if not exist "%%~F" (
        echo Error: Missing prerequisite: %%~F
        goto :failed
    )
)

for %%F in (sonoro.jar log4j-api-*.jar log4j-core-*.jar) do (
    if not exist "%LIB_DIR%\%%F" (
        echo Error: Missing application library: %%F
        goto :failed
    )
)

REM === Clean and create runtime ===
if not exist "%BUILD_DIR%" mkdir "%BUILD_DIR%"
if not exist "%BUILD_DIR%" goto :failed
if exist "%RUNTIME_IMAGE%" (
    echo Removing old runtime image...
    rmdir /s /q "%RUNTIME_IMAGE%"
    if errorlevel 1 goto :failed
)

echo Creating custom Java runtime...
"%JAVA_HOME%\bin\jlink.exe" ^
  --module-path "%JAVA_HOME%\jmods;%PATH_TO_FX%" ^
  --add-modules "java.base,java.desktop,java.management,javafx.controls,javafx.fxml,javafx.web" ^
  --output "%RUNTIME_IMAGE%" ^
  --compress zip-6 ^
  --strip-debug ^
  --no-header-files ^
  --no-man-pages
if errorlevel 1 goto :failed
echo jlink completed.

REM === Copy application JARs only ===
echo Copying application libraries...
copy /y "%LIB_DIR%\*.jar" "%RUNTIME_IMAGE%\lib\" >nul
if errorlevel 1 goto :failed

REM === Copy optional application native DLLs ===
if exist "%INSTALL_DIR%*.dll" (
    xcopy /y /q "%INSTALL_DIR%*.dll" "%RUNTIME_IMAGE%\bin\" >nul
    if errorlevel 1 goto :failed
)

REM === Copy JavaFX native DLLs ===
echo Copying JavaFX native libraries...
REM Preserve existing JDK DLLs; add JavaFX-specific and missing support DLLs.
for %%F in ("%JAVAFX_BIN_DIR%\*.dll") do (
    if not exist "%RUNTIME_IMAGE%\bin\%%~nxF" (
        copy /y "%%~fF" "%RUNTIME_IMAGE%\bin\%%~nxF" >nul
        if errorlevel 1 goto :failed
    )
)

REM === Copy launchers and icon ===
for %%F in (sonoro.exe sonoro.bat sonoro.ico) do (
    copy /y "%INSTALL_DIR%%%F" "%RUNTIME_IMAGE%\bin\%%F" >nul
    if errorlevel 1 goto :failed
)

REM === Validate runtime ===
echo Validating runtime...
for %%F in (java.exe javaw.exe java.dll jimage.dll jli.dll server\jvm.dll glass.dll prism_common.dll prism_d3d.dll prism_sw.dll decora_sse.dll javafx_font.dll javafx_iio.dll jfxwebkit.dll jfxmedia.dll fxplugins.dll glib-lite.dll gstreamer-lite.dll msvcp140.dll msvcp140_1.dll msvcp140_2.dll vcruntime140.dll vcruntime140_1.dll sonoro.exe sonoro.bat sonoro.ico) do (
    if not exist "%RUNTIME_IMAGE%\bin\%%F" (
        echo Error: Missing runtime binary: %%F
        goto :failed
    )
)
for %%F in (modules sonoro.jar log4j-api-*.jar log4j-core-*.jar) do (
    if not exist "%RUNTIME_IMAGE%\lib\%%F" (
        echo Error: Missing runtime library: %%F
        goto :failed
    )
)
"%RUNTIME_IMAGE%\bin\java.exe" -version
if errorlevel 1 goto :failed
"%RUNTIME_IMAGE%\bin\java.exe" --describe-module javafx.graphics
if errorlevel 1 goto :failed
"%RUNTIME_IMAGE%\bin\java.exe" --describe-module javafx.web
if errorlevel 1 goto :failed

REM === Generate Inno Setup script ===
echo Generating Inno Setup script...
(
echo [Setup]
echo AppName=%APP_NAME%
echo AppVersion=%APP_VERSION%
echo AppPublisher=Connectina
echo AppPublisherURL=https://www.connectina.co.uk
echo DefaultDirName={autopf}\%APP_NAME%
echo DefaultGroupName=%APP_NAME%
echo OutputDir=%OUTPUT_DIR%
echo OutputBaseFilename=%APP_NAME%-%APP_VERSION%-x86_64
echo ArchitecturesAllowed=x64compatible
echo ArchitecturesInstallIn64BitMode=x64compatible
echo Compression=lzma2
echo SolidCompression=yes
echo SetupIconFile=%RUNTIME_IMAGE%\bin\sonoro.ico
echo LicenseFile=%LICENSE_FILE%
echo UninstallDisplayIcon={app}\runtime\bin\sonoro.ico
echo WizardStyle=modern
echo SetupLogging=yes
echo.
echo [Files]
echo Source: "%RUNTIME_IMAGE%\*"; DestDir: "{app}\runtime"; Flags: recursesubdirs createallsubdirs ignoreversion
echo Source: "%LICENSE_FILE%"; DestDir: "{app}"; Flags: ignoreversion
echo.
echo [InstallDelete]
echo Type: filesandordirs; Name: "{app}\runtime"
echo.
echo [Icons]
echo Name: "{group}\%APP_NAME%"; Filename: "{app}\runtime\bin\sonoro.exe"; WorkingDir: "{app}\runtime\bin"; IconFilename: "{app}\runtime\bin\sonoro.ico"
echo Name: "{commondesktop}\%APP_NAME%"; Filename: "{app}\runtime\bin\sonoro.exe"; WorkingDir: "{app}\runtime\bin"; IconFilename: "{app}\runtime\bin\sonoro.ico"
echo.
) > "%ISS_FILE%"
if errorlevel 1 goto :failed

REM === Compile installer ===
echo Running Inno Setup Compiler...
"%INNO_SETUP%" "%ISS_FILE%"
if errorlevel 1 goto :failed

echo ===== Sonoro installer build complete =====
echo "%OUTPUT_DIR%\%APP_NAME%-%APP_VERSION%-x86_64.exe"
pause
exit /b 0

:failed
echo ===== Sonoro installer build FAILED =====
pause
exit /b 1
