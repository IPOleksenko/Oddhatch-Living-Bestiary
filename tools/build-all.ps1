param(
    [string[]]$McVersions = @('26.1.2', '26.2', '26.3', '26.4.1'),
    [string]$GradleExe = '',
    [string]$JavaHome = 'C:\Program Files\Java\latest\jdk-25'
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot

if (-not $GradleExe) {
    $candidates = Get-ChildItem "$env:USERPROFILE\.gradle\wrapper\dists" -Recurse -Filter 'gradle.bat' -ErrorAction SilentlyContinue | Sort-Object FullName -Descending
    if (-not $candidates) {
        throw "No gradle.bat found in Gradle wrapper cache. Please pass -GradleExe."
    }
    $GradleExe = $candidates[0].FullName
}

$env:JAVA_HOME = $JavaHome
Write-Host "[Oddhatch] Using JAVA_HOME=$JavaHome"
Write-Host "[Oddhatch] Using Gradle=$GradleExe"

Write-Host "`n=== Step 1: Building core ==="
& $GradleExe -p (Join-Path $root 'core') build --no-daemon
if ($LASTEXITCODE -ne 0) { throw "Core build failed!" }

foreach ($mc in $McVersions) {
    Write-Host "`n=== Step 2: Building Fabric for MC $mc ==="
    & $GradleExe -p (Join-Path $root 'fabric') build "-PmcVersion=$mc" --no-daemon
    if ($LASTEXITCODE -ne 0) { throw "Fabric build failed for MC $mc!" }

    Write-Host "`n=== Step 3: Building Forge for MC $mc ==="
    & $GradleExe -p (Join-Path $root 'forge') build "-PmcVersion=$mc" --no-daemon
    if ($LASTEXITCODE -ne 0) { throw "Forge build failed for MC $mc!" }
}

Write-Host "`n[Oddhatch] All requested builds and tests succeeded!"
