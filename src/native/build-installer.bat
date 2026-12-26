@echo off
REM Compatibility entry point; output is now in nativewindows-installeroutinstalldist.
call "%~dp0windows-installer\build-installer.bat" %*
exit /b %ERRORLEVEL%
