<#
Starts the application on this computer.
  .\scripts\start.ps1                 with the demo database
  .\scripts\start.ps1 -OpenBrowser    also opens the login page
  .\scripts\start.ps1 -UseMyDatabase  with the database and the settings of your own .env file in the project folder
Stop it with .\scripts\stop.ps1.
#>
param([switch]$UseMyDatabase, [switch]$OpenBrowser)
. "$PSScriptRoot\common.ps1"

# The important lines of the backend log. The complete log also contains the printed emails.
function Show-BackendErrors($log) {
    Select-String -Path $log -Pattern ' ERROR ', '^Caused by:', '^Description:', '^Action:' -Context 0, 2 | Select-Object -Last 6 |
        ForEach-Object { @($_.Line) + $_.Context.PostContext } | Where-Object { $_.Trim() -and $_ -notmatch '^\s+at ' } |
        ForEach-Object { Write-Host ('    ' + $_.Substring(0, [Math]::Min(300, $_.Length))) -ForegroundColor Yellow }
}

function Wait-Until($seconds, $process, $test, $failure) {
    $end = (Get-Date).AddSeconds($seconds)
    while (-not (& $test)) {
        if ($process.HasExited) { throw "$failure It stopped by itself." }
        if ((Get-Date) -gt $end) { throw "$failure It did not answer within $seconds seconds." }
        Start-Sleep -Milliseconds 500
    }
}

function Test-Url($url) {
    try { $null = Invoke-WebRequest $url -UseBasicParsing -TimeoutSec 3; return $true }
    catch { return [bool]$_.Exception.Response }  # an error answer such as 401 also proves that the server works
}

$programs = [ordered]@{}
$mode = if ($UseMyDatabase) { 'own' } else { 'demo' }
try {
    if (Get-StartedPrograms) { throw "The application is already running: $FrontendUrl. Stop it with scripts\stop.ps1." }
    $jdk = Find-Jdk
    $node = Find-Node
    if (-not (Test-Path "$FrontendFolder\node_modules\vite\bin\vite.js")) { throw 'The frontend packages are missing. Run scripts\setup.ps1 first.' }

    Write-Step 'Loading the configuration'
    # The backend reads the file .env of its working folder. In the demo that is a folder without one, so your own settings are never used.
    if ($UseMyDatabase) {
        if (-not (Test-Path "$ProjectRoot\.env")) { throw 'There is no .env file in the project folder. Copy .env.example to .env and fill in the values.' }
        $own = Read-EnvFile "$ProjectRoot\.env"
        $missing = 'DB_URL', 'DB_USERNAME', 'DB_PASSWORD', 'JWT_SECRET' | Where-Object { -not $own[$_] -and -not [Environment]::GetEnvironmentVariable($_) }
        if ($missing) { throw "These values are missing in .env: $($missing -join ', ')" }
        $workingFolder = $ProjectRoot
        $environment = @{}
        Write-Ok 'Your own .env file. New migrations change your database, so make a backup before you start a new version.'
    } else {
        $demo = Get-DemoSettings
        $workingFolder = $DemoFolder
        $environment = @{
            SPRING_DATASOURCE_URL = $demo.DB_URL; SPRING_DATASOURCE_USERNAME = $demo.DB_USERNAME; SPRING_DATASOURCE_PASSWORD = $demo.DB_PASSWORD
            DB_URL = $demo.DB_URL; DB_USERNAME = $demo.DB_USERNAME; DB_PASSWORD = $demo.DB_PASSWORD; JWT_SECRET = $demo.JWT_SECRET
            ADMIN_EMAIL = $demo.ADMIN_EMAIL; ADMIN_PASSWORD = $demo.ADMIN_PASSWORD; PHOTO_DIRECTORY = $demo.PHOTO_DIRECTORY; FRONTEND_URL = $FrontendUrl
            # nobody else in the network can open the demo, and no email leaves this computer
            SERVER_ADDRESS = '127.0.0.1'; VITE_API_URL = 'http://127.0.0.1:8080/electrohub/v1'
            APP_MAIL_ENABLED = 'false'; MAIL_USERNAME = ''; MAIL_PASSWORD = ''
        }
        Write-Ok "Demo settings: $DemoSettingsFile"
    }
    $environment.SPRING_PROFILES_ACTIVE = 'local'
    $environment.SPRING_JPA_SHOW_SQL = 'false'

    Assert-PortFree 8080 'backend'
    Assert-PortFree 5173 'frontend'
    New-Item -ItemType Directory -Force $LogFolder | Out-Null

    $newestSource = Get-ChildItem "$ProjectRoot\src\main", "$ProjectRoot\pom.xml" -Recurse -File | Sort-Object LastWriteTime | Select-Object -Last 1
    if (-not (Test-Path $JarFile) -or (Get-Item $JarFile).LastWriteTime -lt $newestSource.LastWriteTime) {
        Write-Step 'Building the backend, because the Java code has changed'
        Push-Location $ProjectRoot
        try { Use-Environment @{ JAVA_HOME = $jdk.Folder } { & .\mvnw.cmd -q '-Dmaven.test.skip=true' package | Out-Host } } finally { Pop-Location }
        if ($LASTEXITCODE -ne 0) { throw 'The backend could not be built. Read the messages above.' }
    }

    if (-not $UseMyDatabase) {
        Write-Step 'Starting the demo database'
        Start-DemoDatabase $demo
        Write-Ok "Port $($demo.DB_PORT)"
    }

    Write-Step 'Starting the backend and updating the database schemas'
    $log = Join-Path $LogFolder 'backend.log'
    Use-Environment $environment {
        $programs.backend = Start-Process "$($jdk.Folder)\bin\java.exe" -ArgumentList "-jar `"$JarFile`"" -WorkingDirectory $workingFolder -WindowStyle Hidden -PassThru `
            -RedirectStandardOutput $log -RedirectStandardError "$LogFolder\backend-errors.log"
    }
    Save-StartedPrograms $mode $programs
    # This line appears after the platform schema and all provider schemas were updated
    Wait-Until 240 $programs.backend { Select-String -Path $log -Pattern 'Started ElectricityservicemanagementApplication' -Quiet } 'The backend did not start.'
    Wait-Until 20 $programs.backend { Test-Url "$BackendUrl/platform/me" } 'The backend does not answer.'
    Write-Ok "$BackendUrl"

    Write-Step 'Starting the frontend'
    Use-Environment $environment {
        $programs.frontend = Start-Process $node.Program -ArgumentList 'node_modules/vite/bin/vite.js' -WorkingDirectory $FrontendFolder -WindowStyle Hidden -PassThru `
            -RedirectStandardOutput "$LogFolder\frontend.log" -RedirectStandardError "$LogFolder\frontend-errors.log"
    }
    Save-StartedPrograms $mode $programs
    Wait-Until 60 $programs.frontend { Test-Url $FrontendUrl } "The frontend did not start. Read $LogFolder\frontend-errors.log."

    Write-Host ''
    Write-Host 'The application is running.' -ForegroundColor Green
    Write-Host "  Platform login:    $FrontendUrl/login"
    Write-Host "  Provider login:    $FrontendUrl/tenant/login"
    Write-Host "  API documentation: $BackendUrl/swagger-ui/index.html"
    Write-Host "  Printed emails:    $log"
    Write-Host '  Stop it with:      .\scripts\stop.ps1'
    if (-not $UseMyDatabase -and -not (Test-Path $SeedMarker)) { Write-Host '  The demo database is still empty. Fill it with: .\scripts\seed-demo.ps1' -ForegroundColor Yellow }
    if ($OpenBrowser) { Start-Process "$FrontendUrl/login" }
} catch {
    Write-Host "ERROR: $($_.Exception.Message)" -ForegroundColor Red
    # Leave nothing half started
    if ($programs.Count -gt 0) {
        if (-not $programs.frontend) { Show-BackendErrors $log; Write-Host "    Complete log: $log" }
        & "$PSScriptRoot\stop.ps1" | Out-Null
        Write-Host '    Everything that was started has been stopped again. The data was not deleted.'
    }
    exit 1
}
