# Functions that the other scripts share. This file does nothing by itself.
# All local data is in one folder outside the project, so OneDrive does not upload it:
#   electrohub-local\demo   database, photos and settings of the demo
#   electrohub-local\logs   output of the backend and the frontend, also the printed emails
#   electrohub-local\run    which programs were started by start.ps1

$ErrorActionPreference = 'Stop'

$ProjectRoot = Split-Path -Parent $PSScriptRoot
$LocalHome = if ($env:ELECTROHUB_HOME) { $env:ELECTROHUB_HOME } else { Join-Path $env:USERPROFILE 'electrohub-local' }
$DemoFolder = Join-Path $LocalHome 'demo'
$LogFolder = Join-Path $LocalHome 'logs'
$ProcessFile = Join-Path $LocalHome 'run\processes.json'
$DemoData = Join-Path $DemoFolder 'database'
$DemoSettingsFile = Join-Path $DemoFolder 'demo.env'
# This file proves that the folder belongs to the demo. Without it nothing is seeded or deleted.
$DemoMarker = Join-Path $DemoFolder 'THIS-IS-DEMO-DATA.txt'
$SeedMarker = Join-Path $DemoFolder 'seeded.txt'
$DemoDatabaseName = 'electrohub_demo'

$JarFile = Join-Path $ProjectRoot 'target\electricityservicemanagement-0.0.1-SNAPSHOT.jar'
$FrontendFolder = Join-Path $ProjectRoot 'frontend'
$BackendUrl = 'http://localhost:8080/electrohub/v1'
$FrontendUrl = 'http://localhost:5173'

function Write-Step($text) { Write-Host "==> $text" -ForegroundColor Cyan }
function Write-Ok($text) { Write-Host "    $text" -ForegroundColor Green }

# ---------- required software

# A JDK 21 or newer. JAVA_HOME and PATH often point to an old Java, so the usual folders are searched too.
function Find-Jdk {
    $folders = @($env:JAVA_HOME)
    $folders += Get-ChildItem -Directory -ErrorAction SilentlyContinue -Path "$env:USERPROFILE\.jdks", "$env:ProgramFiles\Java",
        "$env:ProgramFiles\Eclipse Adoptium", "$env:ProgramFiles\Microsoft", "$env:ProgramFiles\Zulu" | ForEach-Object { $_.FullName }
    $found = foreach ($folder in $folders) {
        if (-not $folder -or -not (Test-Path "$folder\bin\javac.exe") -or -not (Test-Path "$folder\release")) { continue }
        if ((Get-Content "$folder\release" -Raw) -match 'JAVA_VERSION="(\d+)([^"]*)"' -and [int]$Matches[1] -ge 21) {
            [pscustomobject]@{ Folder = $folder; Major = [int]$Matches[1]; Version = $Matches[1] + $Matches[2] }
        }
    }
    # The lowest suitable version comes first: 21 is the one that was tested
    $jdk = $found | Sort-Object Major | Select-Object -First 1
    if (-not $jdk) { throw 'No JDK 21 or newer was found. Install one, for example from https://adoptium.net, or set JAVA_HOME to its folder.' }
    return $jdk
}

function Find-Node {
    $node = Get-Command node.exe -ErrorAction SilentlyContinue | Select-Object -First 1
    if (-not $node) { throw 'Node.js was not found. Install version 22.22.2 or newer from https://nodejs.org and open a new PowerShell window.' }
    $version = [version]((& $node.Source --version).TrimStart('v'))
    if ($version -lt [version]'22.22.2') { throw "Node.js $version is too old. Install version 22.22.2 or newer from https://nodejs.org." }
    return [pscustomobject]@{ Program = $node.Source; Version = $version }
}

# The folder with initdb.exe, pg_ctl.exe and psql.exe. Only the programs are used, never the installed database server.
function Find-PostgresPrograms {
    $folders = @($env:POSTGRES_BIN)
    $folders += Get-ChildItem -Directory -ErrorAction SilentlyContinue "$env:ProgramFiles\PostgreSQL" |
        Sort-Object { [int]($_.Name -replace '\D.*$', '') } -Descending | ForEach-Object { Join-Path $_.FullName 'bin' }
    $folder = $folders | Where-Object { $_ -and (Test-Path "$_\initdb.exe") -and (Test-Path "$_\psql.exe") } | Select-Object -First 1
    if (-not $folder) { throw 'PostgreSQL was not found. Install it from https://www.postgresql.org/download/windows, or set POSTGRES_BIN to its "bin" folder.' }
    return $folder
}

# ---------- small helpers

# Reads NAME=value lines
function Read-EnvFile($file) {
    $values = [ordered]@{}
    foreach ($line in Get-Content $file) {
        if ($line -match '^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=(.*)$') { $values[$Matches[1]] = $Matches[2].Trim() }
    }
    return $values
}

# Runs a program and waits for it. "Start-Process -Wait" would also wait for the database server that pg_ctl leaves running.
function Invoke-Program($program, $arguments, $logFile) {
    $options = @{ FilePath = $program; ArgumentList = $arguments; WindowStyle = 'Hidden'; PassThru = $true }
    if ($logFile) { $options.RedirectStandardOutput = $logFile; $options.RedirectStandardError = "$logFile.err" }
    $process = Start-Process @options
    $null = $process.Handle  # without this line Windows forgets the exit code
    $process.WaitForExit()
    return $process.ExitCode
}

# Runs a block with extra environment variables and restores the old ones afterwards
function Use-Environment($values, $block) {
    $old = @{}
    foreach ($name in $values.Keys) { $old[$name] = [Environment]::GetEnvironmentVariable($name); [Environment]::SetEnvironmentVariable($name, $values[$name]) }
    try { & $block } finally { foreach ($name in $old.Keys) { [Environment]::SetEnvironmentVariable($name, $old[$name]) } }
}

# Which program listens on a port? Returns nothing if the port is free.
function Get-PortUser($port) {
    $connection = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($connection) { Get-Process -Id $connection.OwningProcess -ErrorAction SilentlyContinue }
}

function Assert-PortFree($port, $purpose) {
    $user = Get-PortUser $port
    if ($user) { throw "Port $port is needed for the $purpose, but '$($user.ProcessName)' (process $($user.Id)) uses it. Close that program and try again. This script does not stop programs that it did not start." }
}

# ---------- programs started by start.ps1

# Only programs that still run and are really the same ones. Windows gives old process numbers to new programs, so name and start time must match too.
function Get-StartedPrograms {
    if (-not (Test-Path $ProcessFile)) { return }
    foreach ($entry in (Get-Content $ProcessFile -Raw | ConvertFrom-Json).programs) {
        $process = Get-Process -Id $entry.id -ErrorAction SilentlyContinue
        if ($process -and $process.ProcessName -eq $entry.processName -and [string]$process.StartTime.Ticks -eq $entry.startTicks) {
            [pscustomobject]@{ Name = $entry.name; Process = $process }
        }
    }
}

function Save-StartedPrograms($mode, $programs) {
    New-Item -ItemType Directory -Force (Split-Path $ProcessFile) | Out-Null
    $entries = @(foreach ($name in $programs.Keys) {
        $process = $programs[$name]
        [ordered]@{ name = $name; id = $process.Id; processName = $process.ProcessName; startTicks = [string]$process.StartTime.Ticks }
    })
    [ordered]@{ mode = $mode; programs = $entries } | ConvertTo-Json -Depth 3 | Set-Content $ProcessFile -Encoding ASCII
}

function Get-StartedMode {
    if (Get-StartedPrograms) { (Get-Content $ProcessFile -Raw | ConvertFrom-Json).mode }
}

# ---------- demo database

# The settings of the demo. Stops if anything could point to another database, for example to your own one on port 5432.
function Get-DemoSettings {
    if (-not (Test-Path $DemoMarker) -or -not (Test-Path $DemoSettingsFile) -or -not (Test-Path "$DemoData\PG_VERSION")) {
        throw 'The demo environment does not exist yet. Run scripts\setup.ps1 first.'
    }
    $settings = Read-EnvFile $DemoSettingsFile
    if ($settings.DB_URL -notmatch "^jdbc:postgresql://127\.0\.0\.1:(\d+)/$DemoDatabaseName$" -or $Matches[1] -eq '5432') {
        throw "$DemoSettingsFile does not point to the demo database. Nothing was started or changed."
    }
    $settings.DB_PORT = $Matches[1]
    return $settings
}

# Is the server of the demo folder running, and on the expected port?
function Test-DemoDatabase($settings) {
    $pidFile = Join-Path $DemoData 'postmaster.pid'
    if (-not (Test-Path $pidFile)) { return $false }
    $lines = Get-Content $pidFile
    $process = Get-Process -Id $lines[0] -ErrorAction SilentlyContinue
    return [bool]($process -and $process.ProcessName -eq 'postgres' -and $lines.Count -gt 3 -and $lines[3].Trim() -eq $settings.DB_PORT)
}

function Start-DemoDatabase($settings) {
    if (Test-DemoDatabase $settings) { return }
    Assert-PortFree $settings.DB_PORT 'demo database'
    New-Item -ItemType Directory -Force $LogFolder | Out-Null
    $code = Invoke-Program "$(Find-PostgresPrograms)\pg_ctl.exe" "start -w -t 60 -D `"$DemoData`" -l `"$LogFolder\database.log`""
    if ($code -ne 0 -or -not (Test-DemoDatabase $settings)) { throw "The demo database did not start. Read $LogFolder\database.log." }
}

function Stop-DemoDatabase {
    if (-not (Test-Path $DemoMarker) -or -not (Test-Path "$DemoData\postmaster.pid")) { return }
    # -D names the data folder, so this can never stop another PostgreSQL server
    $code = Invoke-Program "$(Find-PostgresPrograms)\pg_ctl.exe" "stop -w -t 60 -m fast -D `"$DemoData`""
    if ($code -ne 0) { throw "The demo database could not be stopped. Read $LogFolder\database.log." }
}
