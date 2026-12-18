param(
    [string]$ProjectId = $env:CURSEFORGE_PROJECT_ID,
    [string]$ApiToken = $env:CURSEFORGE_API_KEY,
    [string]$DisplayName,
    [ValidateSet('release', 'beta', 'alpha')]
    [string]$ReleaseType = 'release',
    [switch]$SkipBuild,
    [switch]$DryRun
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

# Local secrets file (gitignored): { "projectId": "...", "apiToken": "..." }
$localConfig = Join-Path $PSScriptRoot 'curseforge.local.json'
if (Test-Path $localConfig) {
    $cfg = Get-Content -Raw -Encoding UTF8 $localConfig | ConvertFrom-Json
    if (-not $ProjectId) { $ProjectId = [string]$cfg.projectId }
    if (-not $ApiToken) { $ApiToken = [string]$cfg.apiToken }
}

# Read mod version from gradle.properties
$props = Get-Content -Encoding UTF8 (Join-Path $root 'gradle.properties')
$version = ($props | Where-Object { $_ -match '^\s*version\s*=' } | Select-Object -First 1) -replace '^\s*version\s*=\s*', ''
$version = $version.Trim()
if (-not $version) { throw 'Could not read version from gradle.properties' }

if (-not $DisplayName) { $DisplayName = "Skinsies $version" }

$jar = Join-Path $root "build\libs\skinsies-$version.jar"

if (-not $SkipBuild) {
    Write-Host "Building Skinsies $version..."
    & (Join-Path $root 'gradlew.bat') clean build --console=plain
    if ($LASTEXITCODE -ne 0) { throw 'Gradle build failed' }
}
if (-not (Test-Path $jar)) { throw "Jar not found: $jar (run without -SkipBuild)" }

$changelogPath = Join-Path $root 'CHANGELOG.md'
# IO.File.ReadAllText returns a plain string (Get-Content -Raw in Windows PowerShell 5.1
# attaches PSPath/PSDrive note properties that ConvertTo-Json would serialize as an object).
$changelog = if (Test-Path $changelogPath) {
    [IO.File]::ReadAllText($changelogPath, [Text.Encoding]::UTF8)
} else {
    "Skinsies $version"
}

# CurseForge game version IDs (GET https://minecraft.curseforge.com/api/game/versions):
#   14406 = Minecraft 1.21.11 (group "Minecraft 1.21"), 7499 = Fabric, 9638 = Client
$gameVersionIds = @(14406, 7499, 9638)

$metadata = [ordered]@{
    changelog     = $changelog
    changelogType = 'markdown'
    displayName   = $DisplayName
    releaseType   = $ReleaseType
    gameVersions  = $gameVersionIds
}
$metaPath = Join-Path $root 'build\curseforge-metadata.json'
$json = $metadata | ConvertTo-Json -Depth 5
[IO.File]::WriteAllText($metaPath, $json, (New-Object System.Text.UTF8Encoding($false)))

Write-Host "Jar:      $jar"
Write-Host "Metadata: $metaPath"
Write-Host $json

if ($DryRun) {
    Write-Host 'Dry run: upload skipped.'
    return
}

if (-not $ProjectId) { throw 'Project ID is missing. Pass -ProjectId or set CURSEFORGE_PROJECT_ID (see curseforge/PUBLISHING.md).' }
if (-not $ApiToken) { throw 'API token is missing. Pass -ApiToken or set CURSEFORGE_API_KEY (see curseforge/PUBLISHING.md).' }

$curl = Get-Command curl.exe -ErrorAction SilentlyContinue
if (-not $curl) { throw 'curl.exe not found (Windows 10 1803+ ships with it).' }

$url = "https://minecraft.curseforge.com/api/projects/$ProjectId/upload-file"
Write-Host "Uploading to CurseForge (project $ProjectId)..."

$response = (& $curl.Source -sS -X POST $url -H "X-Api-Token: $ApiToken" -F "metadata=<$metaPath" -F "file=@$jar") -join "`n"
$exit = $LASTEXITCODE
Write-Host $response
if ($exit -ne 0) { throw "curl failed with exit code $exit" }
if ($response -notmatch '"id"\s*:\s*\d+') { throw 'CurseForge rejected the upload (see response above).' }

Write-Host 'Done: file uploaded to CurseForge.'
