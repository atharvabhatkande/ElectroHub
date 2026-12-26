<#
Fills the empty demo database with accounts and data for all roles. Start the application with start.ps1 first.
It works only with the demo database. A second run changes nothing.
#>
. "$PSScriptRoot\common.ps1"
try {
    $demo = Get-DemoSettings
    if (Test-Path $SeedMarker) {
        if ((Get-Content $SeedMarker -Raw) -match 'complete') { Write-Host 'The demo data already exists. Nothing was changed.'; exit 0 }
        throw 'An earlier run stopped in the middle. Run scripts\stop.ps1, scripts\reset-demo.ps1, scripts\setup.ps1 and scripts\start.ps1, then try again.'
    }
    if ((Get-StartedMode) -ne 'demo') { throw 'The application is not running with the demo database. Run scripts\start.ps1 first (without -UseMyDatabase).' }
    if (-not (Test-DemoDatabase $demo)) { throw 'The demo database is not running. Run scripts\stop.ps1 and scripts\start.ps1.' }

    Write-Step 'Creating the demo data (one to three minutes)'
    Set-Content $SeedMarker 'started' -Encoding ASCII
    Use-Environment @{
        DEMO_DATA_FOLDER = $DemoData; DEMO_LOG = "$LogFolder\backend.log"; DEMO_PSQL = "$(Find-PostgresPrograms)\psql.exe"; DEMO_PASSWORD = $demo.ADMIN_PASSWORD; DEMO_ADMIN = $demo.ADMIN_EMAIL
        PGHOST = '127.0.0.1'; PGPORT = $demo.DB_PORT; PGUSER = $demo.DB_USERNAME; PGPASSWORD = $demo.DB_PASSWORD; PGDATABASE = $DemoDatabaseName
    } { & (Find-Node).Program "$PSScriptRoot\seed-demo.mjs" | Out-Host }
    if ($LASTEXITCODE -ne 0) { throw 'The demo data is not complete. Read the message above.' }
    Set-Content $SeedMarker "complete $(Get-Date -Format s)" -Encoding ASCII
    Write-Host 'The demo data is ready. All accounts are in docs\DEMO_ACCOUNTS.md.' -ForegroundColor Green
} catch {
    Write-Host "ERROR: $($_.Exception.Message)" -ForegroundColor Red
    exit 1
}
