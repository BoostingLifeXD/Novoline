# Novoline 一键构建脚本（检查环境 -> 编译 -> 混淆 -> 打包）
#
# 用法（在项目根目录）:
#   pwsh -NoProfile -File .\build-all.ps1              # 普通构建 + 混淆
#   pwsh -NoProfile -File .\build-all.ps1 -NoObfuscate # 只普通构建（不混淆）
#   pwsh -NoProfile -File .\build-all.ps1 -Check       # 只检查环境，不编译
#
# 产物:
#   out\production\Novoline.jar       普通构建
#   out\production\Novoline-obf.jar   混淆构建
#   out\production\novoline-obf.map   混淆映射（反混淆用）

param(
    [switch]$NoObfuscate,
    [switch]$Check
)

$ErrorActionPreference = 'Stop'

$repoRoot    = [System.IO.Path]::GetFullPath($PSScriptRoot)
$sourceRoot  = Join-Path $repoRoot 'src\minecraft'
$libsRoot    = Join-Path $repoRoot 'libs'
$buildScript = Join-Path $repoRoot 'build.ps1'
$obfScript   = Join-Path $repoRoot 'build-obf.ps1'
$proguardJar = Join-Path $repoRoot 'tools\proguard-base-6.2.2.jar'
$proguardCfg = Join-Path $repoRoot 'proguard\obfuscate.pro'
$jarPlain    = Join-Path $repoRoot 'out\production\Novoline.jar'
$jarObf      = Join-Path $repoRoot 'out\production\Novoline-obf.jar'
$mapObf      = Join-Path $repoRoot 'out\production\novoline-obf.map'

function Fail([string]$message) {
    Write-Host "[ERROR] $message" -ForegroundColor Red
    exit 1
}

function Ok([string]$message) {
    Write-Host "[OK] $message" -ForegroundColor Green
}

Write-Host "=== Novoline build ===" -ForegroundColor Cyan
Write-Host "repo: $repoRoot"

# ---------- 环境检查 ----------
$javac = (Get-Command javac -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1)
$java  = (Get-Command java  -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1)
if (-not $javac) { Fail "javac not found in PATH. Install JDK 8 (Temurin 8) and add its bin to PATH." }
if (-not $java)  { Fail "java not found in PATH. Install JDK 8 (Temurin 8) and add its bin to PATH." }
$jdkVersion = ''
try { $jdkVersion = (& $javac.Source -version 2>&1 | Select-Object -First 1) } catch { $jdkVersion = "$_" }
Ok "javac: $($javac.Source) ($jdkVersion)"

if (-not (Test-Path -LiteralPath $sourceRoot -PathType Container)) { Fail "source dir not found: $sourceRoot" }
$sourceCount = @(Get-ChildItem -LiteralPath $sourceRoot -Filter '*.java' -File -Recurse).Count
if ($sourceCount -eq 0) { Fail "no java sources under $sourceRoot" }
Ok "sources: $sourceCount .java files"

if (-not (Test-Path -LiteralPath $libsRoot -PathType Container)) { Fail "libs dir not found: $libsRoot" }
$jarCount = @(Get-ChildItem -LiteralPath $libsRoot -Filter '*.jar' -File -Recurse).Count
if ($jarCount -eq 0) {
    Fail "libs has no .jar files. Copy the Minecraft 1.8.9 client and its dependencies into libs/."
}
Ok "libs: $jarCount dependency jars"

# 混淆所需
if (-not $NoObfuscate) {
    $javaHome = Split-Path -Parent (Split-Path -Parent $java.Source)
    if (!(Test-Path -LiteralPath (Join-Path $javaHome 'jre\lib\rt.jar') -PathType Leaf) -and
        !(Test-Path -LiteralPath (Join-Path $javaHome 'lib\rt.jar') -PathType Leaf)) {
        Fail "Obfuscation requires JDK 8 with rt.jar. Check PATH (java: $($java.Source))."
    }
    foreach ($tool in 'tools\asm-9.6.jar', 'tools\RecomputeFrames.java') {
        if (!(Test-Path -LiteralPath (Join-Path $repoRoot $tool) -PathType Leaf)) { Fail "Missing $tool" }
    }
    if (-not (Test-Path -LiteralPath $proguardJar -PathType Leaf)) { Fail "ProGuard jar not found: $proguardJar" }
    if (-not (Test-Path -LiteralPath $proguardCfg -PathType Leaf)) { Fail "ProGuard config not found: $proguardCfg" }
    Ok "ProGuard: tools\proguard-base-6.2.2.jar + proguard\obfuscate.pro"
}

if ($Check) {
    Write-Host ""
    Ok "environment check passed."
    exit 0
}

# ---------- 编译 ----------
Write-Host ""
# build-obf.ps1 already runs build.ps1 and produces both archives.
$buildEntry = if ($NoObfuscate) { $buildScript } else { $obfScript }
& $buildEntry
if ($LASTEXITCODE -ne 0) { Fail "$buildEntry failed with exit code $LASTEXITCODE" }
if (-not (Test-Path -LiteralPath $jarPlain -PathType Leaf)) { Fail "build did not produce $jarPlain" }
Ok "Novoline.jar: $([math]::Round((Get-Item -LiteralPath $jarPlain).Length / 1MB, 2)) MB"

# ---------- 混淆 ----------
if (-not $NoObfuscate) {
    if (-not (Test-Path -LiteralPath $jarObf -PathType Leaf)) { Fail "obfuscation did not produce $jarObf" }
    Ok "Novoline-obf.jar: $([math]::Round((Get-Item -LiteralPath $jarObf).Length / 1MB, 2)) MB"
    if (!(Test-Path -LiteralPath $mapObf -PathType Leaf)) { Fail "missing mapping: $mapObf" }
    Ok "mapping: out\production\novoline-obf.map"
}

# ---------- 结果 ----------
Write-Host ""
Write-Host "=== 构建完成 ===" -ForegroundColor Green
Write-Host "  普通 jar:  out\production\Novoline.jar"
if (-not $NoObfuscate) { Write-Host "  混淆 jar:  out\production\Novoline-obf.jar" }
Write-Host "  装进游戏:  把上面的 jar 复制到 .novoline\versions\Novoline\Novoline.jar"
