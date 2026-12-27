@echo off
setlocal DisableDelayedExpansion
cd /d "%~dp0" || exit /b 1

REM Build x86_64 GUI launcher using MinGW-w64 (gcc and windres on PATH).
REM sonoro.ico contains the existing Sonoro multi-resolution icons.
where gcc.exe >nul 2>&1 || (echo Missing MinGW-w64 gcc.exe on PATH. & exit /b 1)
where windres.exe >nul 2>&1 || (echo Missing MinGW-w64 windres.exe on PATH. & exit /b 1)
gcc -dumpmachine | findstr /i /b /c:"x86_64-w64-mingw32" >nul || (echo Expected x86_64 MinGW-w64 compiler. & exit /b 1)

REM Never leave the old launcher masquerading as a newly rebuilt one.
if exist sonoro.exe del /q sonoro.exe
if exist sonoro.res del /q sonoro.res
if exist sonoro.exe exit /b 1
if exist sonoro.res exit /b 1
windres sonoro.rc -O coff -o sonoro.res || goto failed
gcc -O2 -Wall -Wextra -mwindows -municode -static-libgcc sonoro.c sonoro.res -o sonoro.exe || goto failed
if not exist sonoro.exe goto failed
echo Built "%CD%\sonoro.exe"
exit /b 0

:failed
if exist sonoro.exe del /q sonoro.exe
if exist sonoro.res del /q sonoro.res
echo Sonoro launcher build failed. 1>&2
exit /b 1
