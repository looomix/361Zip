# Download the official 7-Zip 26.06 binaries (Windows x64) into src\main\resources\engine\.
#
# Usage (PowerShell 5+ / pwsh):
#   powershell -ExecutionPolicy Bypass -File scripts\fetch-7zip.ps1
#
# Requires an existing 7z.exe (a standard 7-Zip installation) to unpack the official
# installer; if none is found the installer is run silently to install 7-Zip first.
# Binaries are verified against the official SHA-256 checksum before use.
$ErrorActionPreference = "Stop"

$Root = Split-Path -Parent $PSScriptRoot
$Dest = Join-Path $Root "src\main\resources\engine"
$Url  = "https://github.com/ip7z/7zip/releases/download/26.06/7z2606-x64.exe"
$Sha  = "9b697f65ecc2d9b0152f5ee96d72dde522a7827690349d9307935dacf40f42ec"

New-Item -ItemType Directory -Force -Path $Dest | Out-Null
$Tmp = Join-Path ([System.IO.Path]::GetTempPath()) ("7zip-" + [guid]::NewGuid().ToString("N"))
New-Item -ItemType Directory -Force -Path $Tmp | Out-Null

try {
    $Installer = Join-Path $Tmp "7z2606-x64.exe"
    Write-Host "Downloading $Url"
    Invoke-WebRequest -Uri $Url -OutFile $Installer -UseBasicParsing

    $Hash = (Get-FileHash -Path $Installer -Algorithm SHA256).Hash.ToLowerInvariant()
    if ($Hash -ne $Sha) { throw "SHA-256 mismatch: got $Hash, expected $Sha" }
    Write-Host "SHA-256 verified"

    $SevenZip = $null
    $Candidates = @(
        (Join-Path $env:ProgramFiles "7-Zip\7z.exe"),
        (Join-Path ${env:ProgramFiles(x86)} "7-Zip\7z.exe")
    )
    foreach ($c in $Candidates) { if ($c -and (Test-Path $c)) { $SevenZip = $c; break } }
    if (-not $SevenZip) {
        $Cmd = Get-Command "7z.exe" -ErrorAction SilentlyContinue
        if ($Cmd) { $SevenZip = $Cmd.Source }
    }
    if (-not $SevenZip) {
        Write-Host "No 7z.exe found; installing 7-Zip 26.06 silently to unpack its files..."
        Start-Process -FilePath $Installer -ArgumentList "/S" -Wait
        $Default = Join-Path $env:ProgramFiles "7-Zip\7z.exe"
        if (Test-Path $Default) { $SevenZip = $Default } else { throw "7z.exe not found after install" }
    }

    $Extract = Join-Path $Tmp "extracted"
    New-Item -ItemType Directory -Force -Path $Extract | Out-Null
    Write-Host "Unpacking installer with $SevenZip"
    & $SevenZip x $Installer "-o$Extract" -y | Out-Null

    foreach ($Name in @("7z.exe", "7z.dll")) {
        $File = Get-ChildItem -Path $Extract -Recurse -Filter $Name -File | Select-Object -First 1
        if (-not $File) { throw "$Name not found inside the official installer" }
        Copy-Item -Path $File.FullName -Destination (Join-Path $Dest $Name) -Force
    }
    $License = Get-ChildItem -Path $Extract -Recurse -Filter "License.txt" -File | Select-Object -First 1
    if ($License) { Copy-Item -Path $License.FullName -Destination (Join-Path $Dest "License.txt") -Force }

    Write-Host "Installed 7-Zip 26.06 into $Dest"
} finally {
    Remove-Item -Path $Tmp -Recurse -Force -ErrorAction SilentlyContinue
}