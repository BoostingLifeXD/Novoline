# 带混淆的构建脚本：build.ps1 -> ProGuard -> Novoline-obf.jar
#
# 用法（在项目目录）:
#   .\build-obf.ps1
#
# 流程:
#   1. 调用 build.ps1 编译出 out\production\novoline（class 文件）和 Novoline.jar
#   2. 用 ProGuard（tools\proguard-base-6.2.2.jar + proguard\obfuscate.pro）混淆
#      -> out\production\novoline-obf
#   3. 把混淆后的 class + assets + pack.png 打成 out\production\Novoline-obf.jar

$ErrorActionPreference = 'Stop'

$repoRoot    = [System.IO.Path]::GetFullPath($PSScriptRoot)
$buildScript = Join-Path $repoRoot 'build.ps1'
$proguardJar = Join-Path $repoRoot 'tools\proguard-base-6.2.2.jar'
$proguardCfg = Join-Path $repoRoot 'proguard\obfuscate.pro'
$classesRoot = Join-Path $repoRoot 'out\production\novoline'
$obfRoot     = Join-Path $repoRoot 'out\production\novoline-obf'
$jarPath     = Join-Path $repoRoot 'out\production\Novoline-obf.jar'
$sourceRoot  = Join-Path $repoRoot 'src\minecraft'
$packImage   = Join-Path $repoRoot 'resources\pack.png'

function Fail([string]$message) {
    Write-Host "[ERROR] $message" -ForegroundColor Red
    exit 1
}

if (-not (Test-Path -LiteralPath $buildScript -PathType Leaf)) { Fail "build.ps1 not found" }
if (-not (Test-Path -LiteralPath $proguardJar -PathType Leaf)) { Fail "ProGuard jar not found: $proguardJar" }
if (-not (Test-Path -LiteralPath $proguardCfg -PathType Leaf)) { Fail "ProGuard config not found: $proguardCfg" }

# 1) 编译
Write-Host "[1/3] 编译 (build.ps1) ..." -ForegroundColor Cyan
& powershell -NoProfile -ExecutionPolicy Bypass -File $buildScript
if ($LASTEXITCODE -ne 0) { Fail "build.ps1 failed with exit code $LASTEXITCODE" }
if (-not (Test-Path -LiteralPath $classesRoot -PathType Container)) { Fail "compiled classes not found: $classesRoot" }

# 2) ProGuard 混淆
Write-Host "[2/3] ProGuard 混淆 ..." -ForegroundColor Cyan
if (Test-Path -LiteralPath $obfRoot) { Remove-Item -LiteralPath $obfRoot -Recurse -Force }

$java = (Get-Command java -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1).Source
if (-not $java) { Fail "java not found in PATH" }

# ProGuard needs the JDK runtime (rt.jar) on its library path for java.* superclasses;
# without it preverification fails with "Can't find common super class".
$javaHome = Split-Path -Parent (Split-Path -Parent $java)
$rtJar = Join-Path $javaHome 'jre\lib\rt.jar'
if (-not (Test-Path -LiteralPath $rtJar -PathType Leaf)) {
    $rtJar = Join-Path $javaHome 'lib\rt.jar'
}
if (-not (Test-Path -LiteralPath $rtJar -PathType Leaf)) {
    Fail "JDK rt.jar not found under: $javaHome (need a JDK 8 install)"
}

$effectiveCfg = Join-Path $repoRoot 'out\production\obfuscate-effective.pro'
$cfgLines = @(Get-Content -LiteralPath $proguardCfg)
$cfgLines = @("-libraryjars $rtJar") + $cfgLines
[System.IO.File]::WriteAllLines($effectiveCfg, $cfgLines, [System.Text.UTF8Encoding]::new($false))

& $java -Xmx2g -cp $proguardJar proguard.ProGuard "@$effectiveCfg"
if ($LASTEXITCODE -ne 0) { Fail "ProGuard failed with exit code $LASTEXITCODE" }
if (-not (Test-Path -LiteralPath $obfRoot -PathType Container)) { Fail "ProGuard output not found: $obfRoot" }

# 3) 打包（混淆后的 class + assets + pack.png）
Write-Host "[3/3] 打包 jar ..." -ForegroundColor Cyan
if (Test-Path -LiteralPath $jarPath) { Remove-Item -LiteralPath $jarPath -Force }

$jar = (Get-Command jar -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1).Source
if (-not $jar) { Fail "jar tool not found in PATH (need JDK bin on PATH)" }

$jarArgs = @(
    'cf', $jarPath,
    '-C', $obfRoot, '.',
    '-C', (Join-Path $repoRoot 'resources'), 'pack.png',
    '-C', $sourceRoot, 'assets'
)
& $jar @jarArgs
if ($LASTEXITCODE -ne 0) { Fail "jar failed with exit code $LASTEXITCODE" }

$classCount = @(Get-ChildItem -LiteralPath $obfRoot -Filter '*.class' -File -Recurse).Count
$jarSize = (Get-Item -LiteralPath $jarPath).Length
Write-Host ""
Write-Host "[DONE] $jarPath" -ForegroundColor Green
Write-Host "       混淆后 class 数: $classCount, jar 大小: $([math]::Round($jarSize/1MB,2)) MB"
