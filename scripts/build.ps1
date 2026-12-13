<#
.SYNOPSIS
  Compila o Zomb1 (APK Android via Gradle), copia o pacote para dist\ e apaga todos os
  resíduos de build. Ao final fica só a build atual em dist\.
  Sem Android Studio e sem emulador: só Gradle, JDK 17+, Android SDK/NDK e o Visual Studio
  Build Tools (C++ x64) para o loader e a DLL de cheats que rodam dentro do Wine.

.EXAMPLE
  .\scripts\build.ps1                 # versão do gradle.properties
  .\scripts\build.ps1 -Version 1.1.0
#>
param(
    [string]$Version
)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

if (-not $Version) {
    $Version = (Select-String -Path gradle.properties -Pattern '^zomb1\.version=(.+)$').Matches[0].Groups[1].Value.Trim()
}
if (-not (Test-Path keystore.properties) -and -not $env:ZOMB1_KEYSTORE_PATH) {
    throw 'keystore.properties não encontrado: o APK de release precisa ser assinado.'
}
if (-not (Test-Path engine\winlator\app\src)) {
    git submodule update --init --recursive --depth 1
}
Write-Host "==> Zomb1 $Version" -ForegroundColor Cyan

# Somente a build atual fica em dist\.
if (Test-Path dist) { Remove-Item dist -Recurse -Force }
New-Item -ItemType Directory dist | Out-Null

& .\gradlew.bat "-Pzomb1.version=$Version" --console=plain :app:assembleRelease
if ($LASTEXITCODE -ne 0) { throw 'Falha na build do Gradle.' }

$apk = Get-ChildItem app\build\outputs\apk\release -Filter *.apk | Select-Object -First 1
Copy-Item $apk.FullName "dist\Zomb1-$Version-android.apk"

Get-ChildItem dist | ForEach-Object {
    $hash = (Get-FileHash $_.FullName -Algorithm SHA256).Hash.ToLower()
    "$hash  $($_.Name)"
} | Set-Content dist\SHA256SUMS.txt -Encoding ascii

# Limpeza: para os daemons e remove todo resíduo de build do projeto.
& .\gradlew.bat --stop | Out-Null
$residue = @('.gradle', '.kotlin', 'build', 'app\build', 'app\.cxx', 'art\__pycache__')
foreach ($r in $residue) { if (Test-Path $r) { Remove-Item $r -Recurse -Force } }
Get-ChildItem -Recurse -Include 'hs_err_pid*.log', 'replay_pid*.log', '*.obj' -File -ErrorAction SilentlyContinue |
    Where-Object { $_.FullName -notmatch '\\engine\\' } | Remove-Item -Force

Write-Host "`n==> Pacotes em dist\:" -ForegroundColor Green
Get-ChildItem dist | Format-Table Name, @{ n = 'MB'; e = { [math]::Round($_.Length / 1MB, 1) } } -AutoSize
