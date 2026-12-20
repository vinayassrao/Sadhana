param(
    [switch]$Install,
    [switch]$SkipLint
)

$ErrorActionPreference = "Stop"

$repoRoot = Split-Path -Parent $PSScriptRoot
$androidDir = Join-Path $repoRoot "android"
$keyProps = Join-Path $androidDir "key.properties"
$gradleFile = Join-Path $androidDir "app\build.gradle.kts"
$distDir = Join-Path $repoRoot "dist"

if (-not (Test-Path -LiteralPath $keyProps))
{
    Write-Host "ERROR: Missing $keyProps" -ForegroundColor Red
    Write-Host ""
    Write-Host "Generate a release keystore first:"
    Write-Host "  keytool -genkeypair -v -keystore android/sadhana-release.jks -alias sadhana -keyalg RSA -keysize 2048 -validity 10000"
    Write-Host ""
    Write-Host "Then create android/key.properties with:"
    Write-Host "  storeFile=sadhana-release.jks"
    Write-Host "  storePassword=<your-store-password>"
    Write-Host "  keyAlias=sadhana"
    Write-Host "  keyPassword=<your-key-password>"
    exit 1
}

Push-Location $androidDir
try
{
    $gradleArgs = @("testDebugUnitTest", "assembleRelease")
    if ($SkipLint)
    {
        $gradleArgs += "-x", "lintVitalRelease", "-x", "lintVitalAnalyzeRelease", "-x", "lintVitalReportRelease"
    }
    & .\gradlew.bat @gradleArgs
    if ($LASTEXITCODE -ne 0)
    {
        exit $LASTEXITCODE
    }
}
finally
{
    Pop-Location
}

$gradleContent = Get-Content -LiteralPath $gradleFile -Raw
if ($gradleContent -notmatch 'versionName\s*=\s*"([^"]+)"')
{
    Write-Host "ERROR: Could not read versionName from $gradleFile" -ForegroundColor Red
    exit 1
}
$versionName = $Matches[1]
$releaseApk = Join-Path $androidDir "app\build\outputs\apk\release\app-release.apk"
if (-not (Test-Path -LiteralPath $releaseApk))
{
    Write-Host "ERROR: Release APK not found at $releaseApk" -ForegroundColor Red
    exit 1
}

if (-not (Test-Path -LiteralPath $distDir))
{
    New-Item -ItemType Directory -Path $distDir | Out-Null
}
$targetApk = Join-Path $distDir "Sadhana-v$versionName.apk"
Copy-Item -LiteralPath $releaseApk -Destination $targetApk -Force
Write-Host "OK: copied signed release APK to $targetApk" -ForegroundColor Green

if ($Install)
{
    & adb install -r $targetApk
    if ($LASTEXITCODE -ne 0)
    {
        exit $LASTEXITCODE
    }
    Write-Host "OK: installed $targetApk via adb" -ForegroundColor Green
}
