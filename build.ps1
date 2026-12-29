param(
    [switch]$CheckOnly
)

$ErrorActionPreference = 'Stop'

function Invoke-Javac([string[]]$CompilerArguments) {
    $compiler = Get-Command -Name javac -CommandType Application -TotalCount 1
    # Windows PowerShell treats even javac notes on stderr as errors under Stop.
    # Keep this preference local and let the caller check the compiler exit code.
    $ErrorActionPreference = 'Continue'
    & $compiler @CompilerArguments 2>&1 | ForEach-Object { "$_" }
}

# Resolves a "priority" jar: first the exact gradle-style path, then a flat
# libs/<name>.jar match. Supports both library layouts.
function Find-PriorityJar([string[]]$Candidates) {
    foreach ($candidate in $Candidates) {
        $path = Join-Path $libsRoot $candidate
        if (Test-Path -LiteralPath $path -PathType Leaf) { return $path }
        $match = Get-ChildItem -LiteralPath $libsRoot -Filter $candidate -File -Recurse -ErrorAction SilentlyContinue |
            Sort-Object -Property FullName | Select-Object -First 1
        if ($match) { return $match.FullName }
    }
    return Join-Path $libsRoot $Candidates[0]
}

$repoRoot = [System.IO.Path]::GetFullPath($PSScriptRoot)
$sourceRoot = Join-Path $repoRoot 'src\minecraft'
$libsRoot = Join-Path $repoRoot 'libs'
$outputRoot = Join-Path $repoRoot 'out\production'
$classesRoot = Join-Path $outputRoot 'novoline'
$sourceListPath = Join-Path $outputRoot 'novoline-sources.args'
$jarPath = Join-Path $outputRoot 'Novoline.jar'
$packImagePath = Join-Path $repoRoot 'resources\pack.png'
$checkRoot = Join-Path $repoRoot 'out\check'
$checkClassesRoot = Join-Path $checkRoot 'classes'
$checkSourceListPath = Join-Path $checkRoot 'sources.args'
$compileErrorsPath = Join-Path $repoRoot 'out\compile-errors.txt'

if (-not (Test-Path -LiteralPath $sourceRoot -PathType Container)) {
    throw "Source directory not found: $sourceRoot"
}
if (-not (Test-Path -LiteralPath $libsRoot -PathType Container)) {
    throw "Dependency directory not found: $libsRoot. Populate libs before building."
}
$sourceFiles = @(Get-ChildItem -LiteralPath $sourceRoot -Filter '*.java' -File -Recurse | Sort-Object -Property FullName)
if ($sourceFiles.Count -eq 0) {
    throw "No Java source files found under $sourceRoot"
}

$allJars = @(Get-ChildItem -LiteralPath $libsRoot -Filter '*.jar' -File -Recurse | Sort-Object -Property FullName)
if ($allJars.Count -eq 0) {
    throw "No dependency jars found under $libsRoot"
}

if ($CheckOnly) {
    $null = New-Item -ItemType Directory -Path $checkRoot -Force
    $checkClassesFullPath = [System.IO.Path]::GetFullPath($checkClassesRoot)
    $checkRootFullPath = [System.IO.Path]::GetFullPath($checkRoot).TrimEnd([System.IO.Path]::DirectorySeparatorChar) + [System.IO.Path]::DirectorySeparatorChar
    if (-not $checkClassesFullPath.StartsWith($checkRootFullPath, [System.StringComparison]::OrdinalIgnoreCase)) {
        throw "Refusing to clear a check output directory outside $checkRoot"
    }
    if (Test-Path -LiteralPath $checkClassesRoot) {
        Remove-Item -LiteralPath $checkClassesRoot -Recurse -Force
    }
    $null = New-Item -ItemType Directory -Path $checkClassesRoot -Force

    $checkSourceArguments = @($sourceFiles | ForEach-Object {
        '"' + ($_.FullName.Replace('\', '/').Replace('"', '\"')) + '"'
    })
    [System.IO.File]::WriteAllLines($checkSourceListPath, $checkSourceArguments, [System.Text.UTF8Encoding]::new($false))

    $checkPriorityJars = @(
        (Find-PriorityJar @('com\google\code\gson\gson\2.8.5\gson-2.8.5.jar', 'gson*.jar')),
        (Find-PriorityJar @('javax\vecmath\vecmath\1.5.2\vecmath-1.5.2.jar', 'vecmath*.jar'))
    ) | Where-Object { Test-Path -LiteralPath $_ -PathType Leaf }
    $checkPriorityPaths = @($checkPriorityJars | ForEach-Object { [System.IO.Path]::GetFullPath($_) })
    $checkClassPathJars = @($checkPriorityJars) + @(
        $allJars | Where-Object { $checkPriorityPaths -notcontains [System.IO.Path]::GetFullPath($_.FullName) } |
            ForEach-Object { $_.FullName }
    )
    $checkClassPath = $checkClassPathJars -join [System.IO.Path]::PathSeparator
    $checkJavacArguments = @(
        '-J-Duser.language=en',
        '-J-Duser.country=US',
        '-encoding', 'UTF-8',
        '-nowarn',
        '-XDrawDiagnostics',
        '-source', '8',
        '-target', '8',
        '-d', $checkClassesRoot,
        '-cp', $checkClassPath,
        "@$checkSourceListPath"
    )
    $checkJavacOutput = @(Invoke-Javac $checkJavacArguments)
    $checkJavacExitCode = $LASTEXITCODE
    $null = New-Item -ItemType Directory -Path (Split-Path -Parent $compileErrorsPath) -Force
    [System.IO.File]::WriteAllLines($compileErrorsPath, $checkJavacOutput, [System.Text.UTF8Encoding]::new($false))

    $diagnostics = [System.Collections.Generic.List[object]]::new()
    foreach ($line in $checkJavacOutput) {
        if ($line -match '^(?<file>.+\.java):(?<line>\d+)(?::(?<column>\d+))?: (?<code>compiler\.err\.[^:]+):?(?<message>.*)$') {
            $diagnostics.Add([pscustomobject]@{
                File = $Matches.file
                Line = [int]$Matches.line
                Code = $Matches.code
                Message = $Matches.message.Trim()
            })
        }
    }

    Write-Host "Check-only: $($sourceFiles.Count) source files, $($allJars.Count) dependency jars."
    Write-Host "Full javac output: $compileErrorsPath"
    if ($diagnostics.Count -eq 0) {
        if ($checkJavacExitCode -eq 0) {
            Write-Host 'javac: no errors.'
        } else {
            Write-Host "javac exited with code $checkJavacExitCode; no diagnostic lines could be categorized."
        }
    } else {
        Write-Host "javac: $($diagnostics.Count) errors. Top diagnostic codes:"
        $diagnostics | Group-Object -Property Code | Sort-Object -Property Count -Descending | Select-Object -First 10 | ForEach-Object {
            $sampleMessage = $_.Group[0].Message
            if ($sampleMessage.Length -gt 180) {
                $sampleMessage = $sampleMessage.Substring(0, 177) + '...'
            }
            $summary = "  $($_.Name): $($_.Count)"
            if ($sampleMessage) { $summary += " - $sampleMessage" }
            Write-Host $summary
        }

        Write-Host 'First 20 distinct file:line locations:'
        $diagnostics | Select-Object -Property File, Line -Unique | Select-Object -First 20 | ForEach-Object {
            Write-Host ("  {0}:{1}" -f $_.File, $_.Line)
        }
    }
    exit $checkJavacExitCode
}

if (-not (Test-Path -LiteralPath $packImagePath -PathType Leaf)) {
    throw "Pack image not found: $packImagePath"
}
if (-not (Test-Path -LiteralPath (Join-Path $sourceRoot 'assets') -PathType Container)) {
    throw "Asset directory not found: $(Join-Path $sourceRoot 'assets')"
}

# These jars must precede the legacy Minecraft/OptiFine copies with the same classes.
$priorityJars = @(
    (Find-PriorityJar @('com\google\code\gson\gson\2.8.5\gson-2.8.5.jar', 'gson*.jar')),
    (Find-PriorityJar @('javax\vecmath\vecmath\1.5.2\vecmath-1.5.2.jar', 'vecmath*.jar'))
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
$javacOutput = @(Invoke-Javac $javacArguments)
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
