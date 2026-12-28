$ErrorActionPreference = 'Stop'

$repoRoot = [System.IO.Path]::GetFullPath($PSScriptRoot)
$sourceRoot = Join-Path $repoRoot 'src\minecraft'
$libsRoot = Join-Path $repoRoot 'libs'
$outputRoot = Join-Path $repoRoot 'out\production'
$classesRoot = Join-Path $outputRoot 'novoline'
$sourceListPath = Join-Path $outputRoot 'novoline-sources.args'
$jarPath = Join-Path $outputRoot 'Novoline.jar'
$packImagePath = Join-Path $repoRoot 'resources\pack.png'

if (-not (Test-Path -LiteralPath $sourceRoot -PathType Container)) {
    throw "Source directory not found: $sourceRoot"
}
if (-not (Test-Path -LiteralPath $libsRoot -PathType Container)) {
    throw "Dependency directory not found: $libsRoot. Populate libs before building."
}
if (-not (Test-Path -LiteralPath $packImagePath -PathType Leaf)) {
    throw "Pack image not found: $packImagePath"
}
if (-not (Test-Path -LiteralPath (Join-Path $sourceRoot 'assets') -PathType Container)) {
    throw "Asset directory not found: $(Join-Path $sourceRoot 'assets')"
}

$sourceFiles = @(Get-ChildItem -LiteralPath $sourceRoot -Filter '*.java' -File -Recurse | Sort-Object -Property FullName)
if ($sourceFiles.Count -eq 0) {
    throw "No Java source files found under $sourceRoot"
}

$allJars = @(Get-ChildItem -LiteralPath $libsRoot -Filter '*.jar' -File -Recurse | Sort-Object -Property FullName)
if ($allJars.Count -eq 0) {
    throw "No dependency jars found under $libsRoot"
}

# These jars must precede the legacy Minecraft/OptiFine copies with the same classes.
$priorityJars = @(
    (Join-Path $libsRoot 'com\google\code\gson\gson\2.8.5\gson-2.8.5.jar'),
    (Join-Path $libsRoot 'javax\vecmath\vecmath\1.5.2\vecmath-1.5.2.jar')
)
foreach ($priorityJar in $priorityJars) {
    if (-not (Test-Path -LiteralPath $priorityJar -PathType Leaf)) {
        throw "Required compile dependency not found: $priorityJar"
    }
}
$priorityPaths = @($priorityJars | ForEach-Object { [System.IO.Path]::GetFullPath($_) })
$classpathJars = @($priorityJars) + @(
    $allJars | Where-Object { $priorityPaths -notcontains [System.IO.Path]::GetFullPath($_.FullName) } |
        ForEach-Object { $_.FullName }
)
$classPath = $classpathJars -join [System.IO.Path]::PathSeparator

$null = New-Item -ItemType Directory -Path $outputRoot -Force
$classesFullPath = [System.IO.Path]::GetFullPath($classesRoot)
$outputFullPath = [System.IO.Path]::GetFullPath($outputRoot).TrimEnd([System.IO.Path]::DirectorySeparatorChar) + [System.IO.Path]::DirectorySeparatorChar
if (-not $classesFullPath.StartsWith($outputFullPath, [System.StringComparison]::OrdinalIgnoreCase)) {
    throw "Refusing to clear a class output directory outside $outputRoot"
}
if (Test-Path -LiteralPath $jarPath) {
    Remove-Item -LiteralPath $jarPath -Force
}
if (Test-Path -LiteralPath $classesRoot) {
    Remove-Item -LiteralPath $classesRoot -Recurse -Force
}
$null = New-Item -ItemType Directory -Path $classesRoot -Force

$sourceArguments = @($sourceFiles | ForEach-Object {
    '"' + ($_.FullName.Replace('\', '/').Replace('"', '\"')) + '"'
})
[System.IO.File]::WriteAllLines($sourceListPath, $sourceArguments, [System.Text.UTF8Encoding]::new($false))

$javacArguments = @(
    '-J-Duser.language=en',
    '-J-Duser.country=US',
    '-encoding', 'UTF-8',
    '-nowarn',
    '-source', '8',
    '-target', '8',
    '-d', $classesRoot,
    '-cp', $classPath,
    "@$sourceListPath"
)
$javacOutput = @(& javac @javacArguments 2>&1)
$javacExitCode = $LASTEXITCODE
$javacErrors = @($javacOutput | Where-Object { "$_" -match '(error:|错误:)' })
foreach ($line in $javacOutput) {
    Write-Host "$line"
}
Write-Host "javac: $($sourceFiles.Count) source files, $($javacErrors.Count) errors."
if ($javacExitCode -ne 0) {
    exit $javacExitCode
}

$jarArguments = @(
    'cf', $jarPath,
    '-C', $classesRoot, '.',
    '-C', (Join-Path $repoRoot 'resources'), 'pack.png',
    '-C', $sourceRoot, 'assets'
)
& jar @jarArguments
if ($LASTEXITCODE -ne 0) {
    throw "jar failed with exit code $LASTEXITCODE"
}
if (-not (Test-Path -LiteralPath $jarPath -PathType Leaf)) {
    throw "jar did not produce the expected archive: $jarPath"
}

$classCount = @(Get-ChildItem -LiteralPath $classesRoot -Filter '*.class' -File -Recurse).Count
Write-Host "Build complete: $jarPath"
Write-Host "Compiled $classCount class files using $($allJars.Count) dependency jars."
