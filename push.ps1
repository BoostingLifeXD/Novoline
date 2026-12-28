# Novoline -> GitHub 一键推送
# 用法（在项目目录）:
#   .\push.ps1                 # 自动提交说明 = "update <日期 时间>"
#   .\push.ps1 "修复 xxx"      # 自定义提交说明
#   .\push.ps1 -NoCommit       # 只推送，不新建提交
#
# 说明:
#   - 会先 git add -A 再提交（没有改动就跳过提交）
#   - 推送走本地代理 127.0.0.1:7890，失败时自动尝试直连

param(
    [Parameter(Position = 0)]
    [string]$Message = "",
    [switch]$NoCommit
)

$ErrorActionPreference = "Stop"
$Proxy  = "http://127.0.0.1:7890"
$Remote = "origin"
$Branch = "main"

Set-Location -LiteralPath $PSScriptRoot

if (-not (Get-Command git -ErrorAction SilentlyContinue)) {
    Write-Host "[ERROR] 找不到 git，请先安装 Git 并加入 PATH。" -ForegroundColor Red
    exit 1
}

$CurrentBranch = git symbolic-ref --quiet --short HEAD 2>$null
if ($LASTEXITCODE -ne 0 -or -not $CurrentBranch) {
    Write-Host "[ERROR] 当前处于 detached HEAD，请先切换到 $Branch 分支。" -ForegroundColor Red
    exit 1
}
if ($CurrentBranch -ne $Branch) {
    Write-Host "[ERROR] 当前分支是 $CurrentBranch；此脚本只推送 $Branch。" -ForegroundColor Red
    exit 1
}

# Capture the URL only to verify the remote; never print it because it may contain credentials.
$RemoteUrl = git remote get-url $Remote 2>$null
if ($LASTEXITCODE -ne 0 -or -not $RemoteUrl) {
    Write-Host "[ERROR] 找不到远程仓库 $Remote，请先配置 Git remote。" -ForegroundColor Red
    exit 1
}

if ($NoCommit) {
    Write-Host "[INFO] -NoCommit：跳过提交，只推送。" -ForegroundColor Cyan
} else {
    if ([string]::IsNullOrWhiteSpace($Message)) {
        $Message = "update " + (Get-Date -Format "yyyy-MM-dd HH:mm:ss")
    } else {
        $Message = $Message.Trim()
    }

    git add -A
    if ($LASTEXITCODE -ne 0) { Write-Host "[ERROR] git add 失败" -ForegroundColor Red; exit 1 }

    git diff --cached --quiet
    $DiffExitCode = $LASTEXITCODE
    if ($DiffExitCode -eq 1) {
        git commit -m $Message
        if ($LASTEXITCODE -ne 0) { Write-Host "[ERROR] git commit 失败" -ForegroundColor Red; exit 1 }
        Write-Host "[OK] 已提交: $Message" -ForegroundColor Green
    } elseif ($DiffExitCode -eq 0) {
        Write-Host "[INFO] 没有改动需要提交。" -ForegroundColor Cyan
    } else {
        Write-Host "[ERROR] 检查暂存区失败 (git diff exit code: $DiffExitCode)" -ForegroundColor Red
        exit 1
    }
}

Write-Host "[INFO] 推送到 $Remote/$Branch ..." -ForegroundColor Cyan
git -c "http.proxy=$Proxy" push $Remote $Branch
if ($LASTEXITCODE -ne 0) {
    Write-Host "[WARN] 走代理 $Proxy 失败，尝试直连..." -ForegroundColor Yellow
    git -c "http.proxy=" push $Remote $Branch
    if ($LASTEXITCODE -ne 0) {
        Write-Host "[ERROR] 推送失败，请检查网络 / GitHub 登录。" -ForegroundColor Red
        exit 1
    }
}

Write-Host "[DONE] 已推送到 https://github.com/BoostingLifeXD/novoline" -ForegroundColor Green
