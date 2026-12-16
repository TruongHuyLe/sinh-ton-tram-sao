param(
    [switch]$TestOnly,
    [switch]$Install
)

$ErrorActionPreference = "Stop"
$androidDir = Split-Path -Parent $MyInvocation.MyCommand.Path

if (-not $env:JAVA_HOME) {
    $jdkCandidates = @(
        "C:\Program Files\Java\jdk-21.0.11",
        "C:\Program Files\Android\Android Studio\jbr"
    )
    foreach ($c in $jdkCandidates) {
        if (Test-Path "$c\bin\java.exe") {
            $env:JAVA_HOME = $c
            break
        }
    }
}

if (-not $env:ANDROID_HOME) {
    $sdk = "$env:LOCALAPPDATA\Android\Sdk"
    if (Test-Path $sdk) { $env:ANDROID_HOME = $sdk }
}

Push-Location $androidDir
try {
    $tasks = if ($TestOnly) { @("testDebugUnitTest") } else { @("testDebugUnitTest", "assembleDebug") }
    & ".\gradlew.bat" @tasks --no-daemon
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

    $apk = Join-Path $androidDir "app\build\outputs\apk\debug\app-debug.apk"
    if (-not $TestOnly -and (Test-Path $apk)) {
        $distDir = Join-Path $androidDir "dist"
        New-Item -ItemType Directory -Force -Path $distDir | Out-Null
        $namedApk = Join-Path $distDir "SinhTonTramSao-Android.apk"
        Copy-Item $apk $namedApk -Force
        $sizeMb = [Math]::Round((Get-Item $namedApk).Length / 1MB, 2)
        Write-Host "`nAPK build thanh cong: $namedApk ($sizeMb MB)" -ForegroundColor Green
        if ($Install) {
            $adb = Join-Path $env:ANDROID_HOME "platform-tools\adb.exe"
            if (Test-Path $adb) {
                & $adb install -r $namedApk
            } else {
                Write-Warning "Khong tim thay adb.exe tai $adb"
            }
        }
    }
} finally {
    Pop-Location
}
