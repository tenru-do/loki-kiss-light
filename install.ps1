param(
    [string]$Serial = "",
    [string]$Apk = "$PSScriptRoot\build\loki-kiss-light.apk",
    [int]$TimeoutSec = 120
)
$ErrorActionPreference = 'Stop'
if (!(Test-Path -LiteralPath $Apk)) { throw "APK not found: $Apk  (run build.ps1 first)" }

function Get-GlassesSerial {
    $lines = adb devices | Where-Object { $_ -match "device$" -and $_ -notmatch "List of devices" }
    foreach ($line in $lines) {
        $id = ($line -split "\s+")[0]
        if ($Serial -and $id -ne $Serial) { continue }
        return $id
    }
    return $null
}

Write-Host "Waiting for Rokid Glasses (ADB)..."
$deadline = (Get-Date).AddSeconds($TimeoutSec)
$dev = $null
while ((Get-Date) -lt $deadline) {
    $dev = Get-GlassesSerial
    if ($dev) { break }
    Start-Sleep -Seconds 2
}
if (!$dev) { throw "No device within ${TimeoutSec}s. Connect glasses and retry." }

Write-Host "Installing to $dev ..."
adb -s $dev install -r $Apk
if ($LASTEXITCODE) { throw "adb install failed: $LASTEXITCODE" }
adb -s $dev shell am start -n jp.codex.lokikisslight/.Encounter
Write-Host "Done."
