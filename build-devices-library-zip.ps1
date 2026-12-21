#Requires -Version 5.1
<#
.SYNOPSIS
Build the MIDI Preset Manager devices-library archive.

.DESCRIPTION
Packs every device definition (*.yml) from the repository devices-library folder
into a zip whose root contains the devices-library directory, matching the
maven-assembly-plugin descriptor apps/midi-preset-manager/src/main/assembly/devices-library.xml.
User overrides (*-user.yml / *-user.yaml) are excluded.

After creating the archive, extracts it into the devices-library folder of the
centaurus file share (user overrides already present there are preserved).

.PARAMETER OutputPath
Destination zip file. Defaults to apps/midi-preset-manager/target/devices-library.zip.

.PARAMETER RemoteLibraryPath
Target devices-library folder on the file share. Defaults to
\\centaurus\Tools\midi-preset-manager\devices-library.

.PARAMETER SkipRemoteExtract
Only build the zip; do not extract it on centaurus.

.EXAMPLE
.\build-devices-library-zip.ps1

.EXAMPLE
.\build-devices-library-zip.ps1 -OutputPath .\dist\devices-library.zip -SkipRemoteExtract
#>
[CmdletBinding()]
param(
    [string]$OutputPath = (Join-Path $PSScriptRoot 'apps\midi-preset-manager\target\devices-library.zip'),
    [string]$RemoteLibraryPath = '\\centaurus\Tools\midi-preset-manager\devices-library',
    [switch]$SkipRemoteExtract
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem

$sourceDir = Join-Path $PSScriptRoot 'devices-library'
if (-not (Test-Path -LiteralPath $sourceDir -PathType Container)) {
    throw "Device library folder not found: $sourceDir"
}

$sourceFullPath = (Resolve-Path -LiteralPath $sourceDir).Path.TrimEnd('\', '/')
$outputFullPath = [System.IO.Path]::GetFullPath($OutputPath)
$outputDir = Split-Path -Parent $outputFullPath
if (-not [string]::IsNullOrEmpty($outputDir)) {
    New-Item -ItemType Directory -Path $outputDir -Force | Out-Null
}
if (Test-Path -LiteralPath $outputFullPath -PathType Leaf) {
    Remove-Item -LiteralPath $outputFullPath -Force
}

$files = Get-ChildItem -LiteralPath $sourceFullPath -Recurse -File |
    Where-Object {
        $_.Name -like '*.yml' -and
        $_.Name -notlike '*-user.yml' -and
        $_.Name -notlike '*-user.yaml'
    } |
    Sort-Object FullName

$archive = [System.IO.Compression.ZipFile]::Open(
    $outputFullPath,
    [System.IO.Compression.ZipArchiveMode]::Create)

try {
    foreach ($file in $files) {
        $relativePath = $file.FullName.Substring($sourceFullPath.Length).TrimStart('\', '/')
        $entryName = 'devices-library/' + ($relativePath -replace '\\', '/')
        [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
            $archive,
            $file.FullName,
            $entryName,
            [System.IO.Compression.CompressionLevel]::Optimal) | Out-Null
    }
}
finally {
    $archive.Dispose()
}

$size = (Get-Item -LiteralPath $outputFullPath).Length
Write-Host "Devices library archive created:"
Write-Host "  $outputFullPath ($($files.Count) files, $size bytes)"

if (-not $SkipRemoteExtract) {
    $remoteFullPath = $RemoteLibraryPath.TrimEnd('\', '/')
    $remoteParent = Split-Path -Parent $remoteFullPath
    $remoteLeaf = Split-Path -Leaf $remoteFullPath
    if ($remoteLeaf -ne 'devices-library') {
        throw "RemoteLibraryPath must end with devices-library: $RemoteLibraryPath"
    }
    if (-not (Test-Path -LiteralPath $remoteParent -PathType Container)) {
        throw "Remote devices-library parent folder not found: $remoteParent"
    }
    Expand-Archive -LiteralPath $outputFullPath -DestinationPath $remoteParent -Force
    Write-Host "Devices library extracted on centaurus:"
    Write-Host "  $remoteFullPath"
}
