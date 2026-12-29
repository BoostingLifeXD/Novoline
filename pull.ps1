# Novoline <- GitHub 拉取脚本（和 push 分开）
#
# 用法（在项目目录）:
#   .\pull.ps1               # 拉取 origin/main（能快进就快进，否则 rebase）
#   .\pull.ps1 -Rebase       # 强制 rebase 到远端
#   .\pull.ps1 -NoRebase     # 不允许 rebase，只用 --ff-only
#
# 说明:
#   - 先 fetch，再看落后几个提交
#   - 工作区有未提交改动会直接拒绝（请先 commit 或 git stash）
#   - 走本地代理 127.0.0.1:7890，失败自动尝试直连

param(
    [switch]$Rebase,
    [switch]$NoRebase
)

$ErrorActionPreference = "Stop"
$Proxy  = "http://127.0.0.1:7890"
$Remote = "origin"
$Branch = "main"

Set-Location -LiteralPath $PSScriptRoot

function Fail([string]$msg) {
    Write-Host "[ERROR] $msg" -ForegroundColor Red
    exit 1
}

if (-not (Get-Command git -ErrorAction SilentlyContinue)) { Fail "找不到 git，请安装并加入 PATH。" }

git rev-parse --is-inside-work-tree *> $null
if ($LASTEXITCODE -ne 0) { Fail "当前目录不是 git 仓库。" }

git remote get-url $Remote *> $null
if ($LASTEXITCODE -ne 0) { Fail "没有配置 remote: $Remote" }

$dirty = git status --porcelain
if ($dirty) {
    Write-Host "[ERROR] 工作区有未提交的改动，先处理掉再拉取：" -ForegroundColor Red
    $dirty | Select-Object -First 10 | ForEach-Object { Write-Host "    $_" }
    Write-Host "    提交: push.bat   或者暂存: git stash" -ForegroundColor Yellow
    exit 1
}
Write-Host "[INFO] 工作区干净。" -ForegroundColor Cyan

Write-Host "[INFO] fetch $Remote ..." -ForegroundColor Cyan
git -c "http.proxy=$Proxy" fetch $Remote
if ($LASTEXITCODE -ne 0) {
    Write-Host "[WARN] 代理 fetch 失败，尝试直连..." -ForegroundColor Yellow
    git -c "http.proxy=" fetch $Remote
    if ($LASTEXITCODE -ne 0) { Fail "fetch 失败，检查网络 / GitHub 登录 / 代理。" }
}

$behind = [int](git rev-list --count "HEAD..$Remote/$Branch")
if ($behind -eq 0) {
    Write-Host "[INFO] 已经和 $Remote/$Branch 一致，无需拉取。" -ForegroundColor Green
    exit 0
}
Write-Host "[INFO] 远端有 $behind 个新提交。" -ForegroundColor Cyan

if ($NoRebase) {
    git -c "http.proxy=$Proxy" pull --ff-only $Remote $Branch
    if ($LASTEXITCODE -ne 0) {
        Fail "无法快进（本地与远端分叉了）；去掉 -NoRebase 让我用 rebase 处理。"
    }
} else {
    git -c "http.proxy=$Proxy" pull --ff-only $Remote $Branch
    if ($LASTEXITCODE -ne 0) {
        Write-Host "[WARN] 无法快进，改用 rebase 到 $Remote/$Branch ..." -ForegroundColor Yellow
        git -c "http.proxy=$Proxy" pull --rebase $Remote $Branch
        if ($LASTEXITCODE -ne 0) {
            Write-Host "[ERROR] rebase 失败。解决冲突后执行:" -ForegroundColor Red
            Write-Host "    git rebase --continue   或   git rebase --abort"
            exit 1
        }
    }
}

Write-Host "[DONE] 已同步 https://github.com/BoostingLifeXD/novoline" -ForegroundColor Green
