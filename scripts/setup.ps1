<#
Prepares this computer for the application. Run it once, and again after you have updated the project.
  .\scripts\setup.ps1             checks the software, builds the backend, installs the frontend packages, creates the demo database
  .\scripts\setup.ps1 -CheckOnly  only checks the software and the configuration
It installs no software, changes no system settings and never overwrites an existing configuration file.
#>
param([switch]$CheckOnly)
. "$PSScriptRoot\common.ps1"

function New-RandomText($bytes) {
    $data = New-Object byte[] $bytes
    [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($data)
    return -join ($data | ForEach-Object { $_.ToString('x2') })
}

function New-DemoEnvironment($postgres) {
    if (Test-Path $DemoMarker) {
        $null = Get-DemoSettings
        Write-Ok "Already exists, nothing was changed: $DemoFolder"
        return
    }
    if ((Test-Path $DemoFolder) -and (Get-ChildItem $DemoFolder)) { throw "$DemoFolder contains files that were not made by this script. Move them away and try again." }
    # 5432 is left out on purpose: there may be your own database
    $port = 5433..5450 | Where-Object { -not (Get-PortUser $_) } | Select-Object -First 1
    if (-not $port) { throw 'The ports 5433 to 5450 are all in use. The demo database needs one of them.' }
    New-Item -ItemType Directory -Force $DemoFolder, (Join-Path $DemoFolder 'photos') | Out-Null

    $password = New-RandomText 16
    $passwordFile = Join-Path $DemoFolder 'password.tmp'
    Set-Content $passwordFile $password -Encoding ASCII
    try {
        $code = Invoke-Program "$postgres\initdb.exe" "-D `"$DemoData`" -U electrohub_demo -E UTF8 -A scram-sha-256 --pwfile=`"$passwordFile`"" "$LogFolder\initdb.log"
    } finally { Remove-Item $passwordFile }
    if ($code -ne 0) { throw "The demo database could not be created. Read $LogFolder\initdb.log.err." }
    Add-Content "$DemoData\postgresql.conf" "`nport = $port`nlisten_addresses = '127.0.0.1'" -Encoding ASCII

    $photos = (Join-Path $DemoFolder 'photos') -replace '\\', '/'
    Set-Content $DemoSettingsFile -Encoding ASCII -Value @(
        '# Settings of the demo environment, created by scripts\setup.ps1. Used only for the demo database on this computer.'
        "DB_URL=jdbc:postgresql://127.0.0.1:$port/$DemoDatabaseName"
        'DB_USERNAME=electrohub_demo'
        "DB_PASSWORD=$password"
        "JWT_SECRET=$(New-RandomText 32)"
        'ADMIN_EMAIL=atharvabhatkande@electrohub.com'
        '# The public password of all demo accounts, see docs\DEMO_ACCOUNTS.md'
        'ADMIN_PASSWORD=DemoOnly-2026'
        "PHOTO_DIRECTORY=$photos"
    )
    Set-Content $DemoMarker 'Demo data of ElectroHub, made by scripts\setup.ps1. scripts\reset-demo.ps1 may delete it.' -Encoding ASCII
    $settings = Get-DemoSettings
    Start-DemoDatabase $settings
    Use-Environment @{ PGPASSWORD = $password } {
        $code = Invoke-Program "$postgres\createdb.exe" "-w -h 127.0.0.1 -p $port -U electrohub_demo $DemoDatabaseName" "$LogFolder\createdb.log"
        if ($code -ne 0) { throw "The demo database could not be created. Read $LogFolder\createdb.log.err." }
    }
    Stop-DemoDatabase
    Write-Ok "Created in $DemoFolder (port $port)"
}

try {
    Write-Step 'Checking the software'
    $jdk = Find-Jdk
    Write-Ok "JDK $($jdk.Version): $($jdk.Folder)"
    $node = Find-Node
    if (-not (Get-Command npm.cmd -ErrorAction SilentlyContinue)) { throw 'npm was not found. It is part of Node.js: install Node.js again.' }
    Write-Ok "Node.js $($node.Version), npm $(& npm.cmd --version)"
    $postgres = Find-PostgresPrograms
    Write-Ok "PostgreSQL programs: $postgres"

    Write-Step 'Checking the configuration'
    if (Test-Path "$ProjectRoot\.env") { Write-Ok 'You have your own .env file. "start.ps1 -UseMyDatabase" uses it, the demo does not.' }
    else { Write-Ok 'No .env file. The demo does not need it. For your own database copy .env.example to .env.' }
    if ($ProjectRoot -match 'OneDrive') { Write-Host '    The project is inside OneDrive. That works, but pause the synchronisation during the setup: thousands of small files are created.' -ForegroundColor Yellow }
    if ($CheckOnly) { Write-Host 'Everything that is needed is installed.'; exit 0 }
    if (Get-StartedPrograms) { throw 'The application is running. Run scripts\stop.ps1 first.' }
    New-Item -ItemType Directory -Force $LogFolder | Out-Null

    Write-Step 'Building the backend (the first time takes some minutes)'
    Push-Location $ProjectRoot
    try { Use-Environment @{ JAVA_HOME = $jdk.Folder } { & .\mvnw.cmd -q '-Dmaven.test.skip=true' package | Out-Host } } finally { Pop-Location }
    if ($LASTEXITCODE -ne 0 -or -not (Test-Path $JarFile)) { throw 'The backend could not be built. Read the messages above.' }
    Write-Ok $JarFile

    Write-Step 'Installing the frontend packages'
    Push-Location $FrontendFolder
    try { & npm.cmd ci --no-audit --no-fund | Out-Host } finally { Pop-Location }
    if ($LASTEXITCODE -ne 0) { throw 'npm ci failed. Read the messages above. Close programs that use frontend\node_modules, for example an editor, and try again.' }

    Write-Step 'Creating the demo environment'
    New-DemoEnvironment $postgres

    Write-Host "`nReady. Next: .\scripts\start.ps1 and then, only once, .\scripts\seed-demo.ps1" -ForegroundColor Green
} catch {
    Write-Host "ERROR: $($_.Exception.Message)" -ForegroundColor Red
    exit 1
}
