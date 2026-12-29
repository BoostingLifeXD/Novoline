@echo off
setlocal
cd /d "%~dp0"

REM ============================================================
REM  Novoline one-click build (double-click this file)
REM    build.bat              -> compile + obfuscate
REM    build.bat -NoObfuscate -> compile only
REM    build.bat -Check       -> check environment only
REM ============================================================

REM Prefer PowerShell 7 (pwsh), fall back to Windows PowerShell.
where pwsh >nul 2>nul
if %ERRORLEVEL%==0 (
    set "PS=pwsh"
) else (
    set "PS=powershell"
)

if not exist "build-all.ps1" (
    echo [ERROR] build-all.ps1 not found in this folder.
    pause
    exit /b 1
)

%PS% -NoProfile -ExecutionPolicy Bypass -File "%~dp0build-all.ps1" %*
set "RC=%ERRORLEVEL%"

echo.
if not "%RC%"=="0" (
    echo [FAILED] build exited with code %RC%
) else (
    echo [OK] build finished.
)
echo.
pause
exit /b %RC%
