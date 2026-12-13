<#
.SYNOPSIS
  Publica o APK de dist\ como release no GitHub (requer gh autenticado).
  Rode .\scripts\build.ps1 antes.
#>
param(
    [string]$Version,
    [string]$Notes = ''
)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root
if (-not $Version) {
    $Version = (Select-String -Path gradle.properties -Pattern '^zomb1\.version=(.+)$').Matches[0].Groups[1].Value.Trim()
}
$files = Get-ChildItem dist -File | ForEach-Object { $_.FullName }
if (-not $files) { throw 'dist\ está vazio: rode .\scripts\build.ps1 primeiro.' }
$tag = "v$Version"
if (-not $Notes) {
    $section = (Get-Content CHANGELOG.md -Raw) -split "(?m)^## " | Where-Object { $_ -match "^\[$([regex]::Escape($Version))\]" } | Select-Object -First 1
    $Notes = if ($section) { ($section -split "`n", 2)[1].Trim() } else { "Zomb1 $Version para Android." }
}
gh release create $tag @files --title "Zomb1 $Version" --notes $Notes --latest
