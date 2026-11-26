[CmdletBinding()]
param(
    [string]$Version = "",
    [string]$OutputDir = ""
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

function Resolve-ReleaseVersion {
    param([string]$RequestedVersion, [string]$RepoRoot)

    $raw = $RequestedVersion.Trim()
    if ([string]::IsNullOrWhiteSpace($raw)) {
        try {
            $tag = (& git -C $RepoRoot describe --tags --abbrev=0 2>$null | Out-String).Trim()
            if ($LASTEXITCODE -eq 0 -and -not [string]::IsNullOrWhiteSpace($tag)) {
                $raw = $tag
            }
        }
        catch {
        }
    }
    if ([string]::IsNullOrWhiteSpace($raw)) {
        throw "Version was not specified and no git tag could be resolved."
    }

    $trimmed = $raw -replace '^[vV]', ''
    $core = $trimmed -split '[-+]', 2 | Select-Object -First 1
    $parts = $core.Split('.')
    if ($parts.Count -lt 1 -or $parts.Count -gt 4) {
        throw "Cannot derive 4-part MSIX version from '$raw'."
    }

    $nums = New-Object System.Collections.Generic.List[string]
    foreach ($p in $parts) {
        $n = 0
        if (-not [uint16]::TryParse($p, [ref]$n)) {
            throw "Invalid numeric version segment '$p' in '$raw'."
        }
        $nums.Add($n.ToString())
    }
    while ($nums.Count -lt 4) {
        $nums.Add("0")
    }

    return @{
        AppVersion  = $trimmed
        MsixVersion = ($nums -join ".")
    }
}

function Find-WindowsSdkTool {
    param([string]$ToolName)

    $kitsRoot = "${env:ProgramFiles(x86)}\Windows Kits\10\bin"
    if (Test-Path $kitsRoot) {
        $candidates = Get-ChildItem -Path $kitsRoot -Directory |
            Sort-Object {
                $v = $null
                if ([version]::TryParse($_.Name, [ref]$v)) { $v } else { [version]"0.0.0.0" }
            } -Descending |
            ForEach-Object { Join-Path $_.FullName "x64\$ToolName" } |
            Where-Object { Test-Path $_ }
        if ($candidates) {
            return ($candidates | Select-Object -First 1)
        }
    }

    $fromPath = Get-Command $ToolName -ErrorAction SilentlyContinue
    if ($fromPath) {
        return $fromPath.Source
    }

    throw "Could not locate Windows SDK tool '$ToolName'. Install the Windows 10/11 SDK."
}

$desktopDir = $PSScriptRoot
$repoRoot = Split-Path -Parent $desktopDir
$msixSourceDir = Join-Path $desktopDir "msix"
$manifestTemplatePath = Join-Path $msixSourceDir "AppxManifest.xml"
$assetsSourceDir = Join-Path $msixSourceDir "Assets"

if (-not (Test-Path $manifestTemplatePath)) {
    throw "Missing manifest template: $manifestTemplatePath"
}
if (-not (Test-Path $assetsSourceDir)) {
    throw "Missing MSIX assets directory: $assetsSourceDir"
}

$ver = Resolve-ReleaseVersion -RequestedVersion $Version -RepoRoot $repoRoot
$appVersion = $ver.AppVersion
$msixVersion = $ver.MsixVersion

if ([string]::IsNullOrWhiteSpace($OutputDir)) {
    $OutputDir = Join-Path $repoRoot "store-submission"
}
$OutputDir = [System.IO.Path]::GetFullPath($OutputDir)
New-Item -ItemType Directory -Force -Path $OutputDir | Out-Null

$makeappx = Find-WindowsSdkTool -ToolName "makeappx.exe"
$makepri = Find-WindowsSdkTool -ToolName "makepri.exe"

Write-Host "Building Legacy Router Opener v$appVersion (MSIX $msixVersion)..."
& (Join-Path $desktopDir "build.ps1") -Version $appVersion
if ($LASTEXITCODE -ne 0) {
    throw "build.ps1 failed with exit code $LASTEXITCODE."
}

$exePath = Join-Path $desktopDir "legacy-router-opener.exe"
if (-not (Test-Path $exePath)) {
    throw "Expected executable not found at $exePath"
}

$stageDir = Join-Path $desktopDir "tmp\msix-stage"
$priConfigPath = Join-Path $desktopDir "tmp\priconfig.xml"
if (Test-Path $stageDir) {
    Remove-Item -Recurse -Force $stageDir
}
New-Item -ItemType Directory -Force -Path $stageDir | Out-Null
New-Item -ItemType Directory -Force -Path (Join-Path $stageDir "Assets") | Out-Null

Copy-Item -Path $exePath -Destination (Join-Path $stageDir "legacy-router-opener.exe") -Force
Copy-Item -Path (Join-Path $assetsSourceDir "*.png") -Destination (Join-Path $stageDir "Assets") -Force

$manifestContent = (Get-Content -Path $manifestTemplatePath -Raw -Encoding UTF8).Replace("{{VERSION}}", $msixVersion)
[System.IO.File]::WriteAllText(
    (Join-Path $stageDir "AppxManifest.xml"),
    $manifestContent,
    (New-Object System.Text.UTF8Encoding($false))
)

if (Test-Path $priConfigPath) {
    Remove-Item -Force $priConfigPath
}

Write-Host "Generating resources.pri with makepri.exe..."
& $makepri createconfig /cf $priConfigPath /dq en-US /o | Out-Null
if ($LASTEXITCODE -ne 0) {
    throw "makepri createconfig failed with exit code $LASTEXITCODE."
}

& $makepri new /pr $stageDir /cf $priConfigPath /mn (Join-Path $stageDir "AppxManifest.xml") /of (Join-Path $stageDir "resources.pri") /o | Out-Null
if ($LASTEXITCODE -ne 0) {
    throw "makepri new failed with exit code $LASTEXITCODE."
}

$msixPath = Join-Path $OutputDir "LegacyRouterOpener_${msixVersion}_x64.msix"
if (Test-Path $msixPath) {
    Remove-Item -Force $msixPath
}

Write-Host "Packing unsigned Store MSIX -> $msixPath"
& $makeappx pack /d $stageDir /p $msixPath /o
if ($LASTEXITCODE -ne 0) {
    throw "makeappx pack failed with exit code $LASTEXITCODE."
}

Remove-Item -Recurse -Force (Join-Path $desktopDir "tmp\msix-stage") -ErrorAction SilentlyContinue
Remove-Item -Force $priConfigPath -ErrorAction SilentlyContinue

Write-Host "Done: $msixPath"
