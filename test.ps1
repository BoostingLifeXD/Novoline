# Run the Java main-based tests in separate JVMs so client singletons cannot leak across tests.
$ErrorActionPreference = 'Stop'
& (Join-Path $PSScriptRoot 'build.ps1') -CheckOnly
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$tests = @(Get-ChildItem -LiteralPath (Join-Path $PSScriptRoot 'tests') -Filter '*.java' -File -Recurse |
    Sort-Object FullName)
if (!$tests.Count) { throw 'No Java test sources found' }
$output = Join-Path $PSScriptRoot 'out\test-classes'
$null = New-Item -ItemType Directory -Path $output -Force

# The original obfuscated game jar has a default-package cc.class that shadows
# cc.novoline in default-package tests. Use the freshly compiled game classes.
$libraries = Get-ChildItem -LiteralPath (Join-Path $PSScriptRoot 'libs') -Filter '*.jar' -File -Recurse |
    Where-Object { $_.Name -notlike 'minecraft-1.*.jar' } |
    Sort-Object @{Expression = { $_.Name -notin 'gson-2.8.5.jar', 'vecmath-1.5.2.jar' }}, FullName
$classpath = @(
    (Join-Path $PSScriptRoot 'out\check\classes')
    (Join-Path $PSScriptRoot 'src\minecraft')
    $libraries.FullName
) -join [System.IO.Path]::PathSeparator
& javac -encoding UTF-8 -source 8 -target 8 -cp $classpath -d $output $tests.FullName
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$count = 0
$failures = @()
$runtimeClasspath = @($output, $classpath) -join [System.IO.Path]::PathSeparator
foreach ($test in $tests) {
    if ($test.BaseName -notlike '*Test') { continue }
    $class = $test.BaseName
    $package = Select-String -LiteralPath $test.FullName -Pattern '^\s*package\s+([^;]+);' -Encoding UTF8
    if ($package) { $class = $package.Matches[0].Groups[1].Value + '.' + $class }
    $count++
    Write-Host "Running $class"
    & java -ea '-Dfile.encoding=UTF-8' -cp $runtimeClasspath $class
    if ($LASTEXITCODE -ne 0) { $failures += $class }
}
if ($count -eq 0) { throw 'No tests found' }
if ($failures.Count) { throw "Failed tests ($($failures.Count)/$count): $($failures -join ', ')" }
Write-Host "Passed all $count tests."
