# 带混淆的构建脚本：build.ps1 -> ProGuard -> ASM 重算 stack frames -> Novoline-obf.jar
#
# 用法（在项目目录）:
#   .\build-obf.ps1
#
# 为什么需要 ASM 重算:
#   ProGuard 6/7 在重算 StackMapTable 时，会把多 catch（如
#   `catch (IllegalBlockSizeException | BadPaddingException e)`）的共同父类算成
#   java/lang/Object（正确应为 GeneralSecurityException），于是 JVM 在运行时报
#   "Bad type on operand stack / VerifyError"。所以：
#     1) 用 -dontpreverify 让 ProGuard 不去 preverify（它会写错 frames）
#     2) 用 ASM 的 ClassWriter(COMPUTE_FRAMES) 重新计算所有 class 的 stack map
#        （ASM 用真实类层次，结果正确）
#
# 流程:
#   1. 调用 build.ps1 编译出 out\production\novoline（class 文件）和 Novoline.jar
#   2. ProGuard（tools\proguard-base-6.2.2.jar + proguard\obfuscate.pro）混淆
#      -> out\production\novoline-obf
#   3. ASM 重算 novoline-obf 里所有 class 的 stack map（tools\RecomputeFrames.java）
#   4. 把混淆后的 class + assets + pack.png 打成 out\production\Novoline-obf.jar

$ErrorActionPreference = 'Stop'

$repoRoot     = [System.IO.Path]::GetFullPath($PSScriptRoot)
$buildScript  = Join-Path $repoRoot 'build.ps1'
$proguardJar  = Join-Path $repoRoot 'tools\proguard-base-6.2.2.jar'
$asmJar       = Join-Path $repoRoot 'tools\asm-9.6.jar'
$framesSrc    = Join-Path $repoRoot 'tools\RecomputeFrames.java'
$proguardCfg  = Join-Path $repoRoot 'proguard\obfuscate.pro'
$classesRoot  = Join-Path $repoRoot 'out\production\novoline'
$obfRoot      = Join-Path $repoRoot 'out\production\novoline-obf'
$jarPath      = Join-Path $repoRoot 'out\production\Novoline-obf.jar'
$sourceRoot   = Join-Path $repoRoot 'src\minecraft'
$packImage    = Join-Path $repoRoot 'resources\pack.png'

function Fail([string]$message) {
    Write-Host "[ERROR] $message" -ForegroundColor Red
    exit 1
}

if (-not (Test-Path -LiteralPath $buildScript -PathType Leaf)) { Fail "build.ps1 not found" }
if (-not (Test-Path -LiteralPath $proguardJar -PathType Leaf)) { Fail "ProGuard jar not found: $proguardJar" }
if (-not (Test-Path -LiteralPath $asmJar -PathType Leaf)) { Fail "ASM jar not found: $asmJar" }
if (-not (Test-Path -LiteralPath $framesSrc -PathType Leaf)) { Fail "RecomputeFrames.java not found: $framesSrc" }
if (-not (Test-Path -LiteralPath $proguardCfg -PathType Leaf)) { Fail "ProGuard config not found: $proguardCfg" }

$java = (Get-Command java -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1).Source
if (-not $java) { Fail "java not found in PATH" }
$javac = (Get-Command javac -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1).Source
if (-not $javac) { Fail "javac not found in PATH" }

# 1) 编译
Write-Host "[1/3] 编译 (build.ps1) ..." -ForegroundColor Cyan
& $buildScript
if ($LASTEXITCODE -ne 0) { Fail "build.ps1 failed with exit code $LASTEXITCODE" }
if (-not (Test-Path -LiteralPath $classesRoot -PathType Container)) { Fail "compiled classes not found: $classesRoot" }

# 2) ProGuard 混淆（-dontpreverify：ProGuard 的 frames 是错的，交给下一步 ASM 重算）
Write-Host "[2/3] ProGuard 混淆 ..." -ForegroundColor Cyan
if (Test-Path -LiteralPath $obfRoot) { Remove-Item -LiteralPath $obfRoot -Recurse -Force }

# ProGuard needs the JDK runtime (rt.jar) on its library path for java.* superclasses.
$javaHome = Split-Path -Parent (Split-Path -Parent $java)
$rtJar = Join-Path $javaHome 'jre\lib\rt.jar'
if (-not (Test-Path -LiteralPath $rtJar -PathType Leaf)) {
    $rtJar = Join-Path $javaHome 'lib\rt.jar'
}
if (-not (Test-Path -LiteralPath $rtJar -PathType Leaf)) {
    Fail "JDK rt.jar not found under: $javaHome (need a JDK 8 install)"
}

$effectiveCfg = Join-Path $repoRoot 'out\production\obfuscate-effective.pro'
# Keep the same nested library layout as build.ps1.
$libJars = @(Get-ChildItem -LiteralPath (Join-Path $repoRoot 'libs') -Filter '*.jar' -File -Recurse |
    Sort-Object @{Expression = { $_.Name -notin 'gson-2.8.5.jar', 'vecmath-1.5.2.jar' }}, FullName |
    ForEach-Object { $_.FullName })
$dictPath = (Join-Path $repoRoot 'proguard\dictionary.txt').Replace('\', '/')
$cfgLines = @('-dontpreverify')
$cfgLines += @(@($rtJar) + $libJars | ForEach-Object { '-libraryjars "' + $_.Replace('\', '/') + '"' })
# ProGuard resolves relative paths in an -include'd file against the INCLUDING
# file (this generated config lives in out/production), not against
# proguard/obfuscate.pro. Supply every path with an absolute path here.
$cfgLines += '-injars "' + $classesRoot.Replace('\', '/') + '"'
$cfgLines += '-outjars "' + $obfRoot.Replace('\', '/') + '"'
$cfgLines += '-printmapping "' + (Join-Path $repoRoot 'out\production\novoline-obf.map').Replace('\', '/') + '"'
$cfgLines += '-obfuscationdictionary "' + $dictPath + '"'
$cfgLines += '-packageobfuscationdictionary "' + $dictPath + '"'
$cfgLines += '-classobfuscationdictionary "' + $dictPath + '"'
$cfgLines += '-include ../../proguard/obfuscate.pro'
[System.IO.File]::WriteAllLines($effectiveCfg, $cfgLines, [System.Text.UTF8Encoding]::new($false))

& $java -Xmx2g -cp $proguardJar proguard.ProGuard "@$effectiveCfg"
if ($LASTEXITCODE -ne 0) { Fail "ProGuard failed with exit code $LASTEXITCODE" }
if (-not (Test-Path -LiteralPath $obfRoot -PathType Container)) { Fail "ProGuard output not found: $obfRoot" }

# 3) ASM 重算 stack frames
Write-Host "[3/3] ASM 重算 stack frames + 打包 jar ..." -ForegroundColor Cyan
$framesOut = Join-Path $repoRoot 'out\frames'
$null = New-Item -ItemType Directory -Path $framesOut -Force

& $javac -encoding UTF-8 -cp $asmJar -d $framesOut $framesSrc
if ($LASTEXITCODE -ne 0) { Fail "failed to compile RecomputeFrames.java" }

$framesCp = (@($asmJar, $framesOut, $obfRoot) + $libJars) -join [System.IO.Path]::PathSeparator

& $java -cp $framesCp RecomputeFrames $obfRoot
if ($LASTEXITCODE -ne 0) { Fail "ASM frame recomputation failed with exit code $LASTEXITCODE" }

# 4) 打包（混淆后的 class + assets + pack.png）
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
