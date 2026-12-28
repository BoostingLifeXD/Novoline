@echo off
setlocal
cd /d "%~dp0"

REM Novoline -> GitHub one-click push
REM Usage: push.bat            (auto commit message with date/time)
REM        push.bat "message"  (custom commit message)

set "PROXY=http://127.0.0.1:7890"
set "REMOTE=origin"
set "BRANCH=main"

set "MSG=%~1"
if "%MSG%"=="" set "MSG=update %DATE% %TIME%"

where git >nul 2>nul
if errorlevel 1 (
    echo [ERROR] git not found in PATH.
    pause
    exit /b 1
)

git add -A
if errorlevel 1 (
    echo [ERROR] git add failed.
    pause
    exit /b 1
)

git diff --cached --quiet
if errorlevel 1 (
    git commit -m "%MSG%"
    if errorlevel 1 (
        echo [ERROR] git commit failed.
        pause
        exit /b 1
    )
    echo [OK] committed: %MSG%
) else (
    echo [INFO] no changes to commit.
)

git -c http.proxy=%PROXY% push %REMOTE% %BRANCH%
if errorlevel 1 (
    echo [WARN] proxy push failed, trying direct...
    git -c http.proxy= push %REMOTE% %BRANCH%
    if errorlevel 1 (
        echo [ERROR] push failed. Check network / GitHub login.
        pause
        exit /b 1
    )
)

echo.
echo [DONE] pushed to https://github.com/BoostingLifeXD/novoline
pause
