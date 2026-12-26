<#
Deletes the demo database, its photos and its settings, so that you can start again with setup.ps1.
It asks first, and it can only delete the folder that setup.ps1 has created. Your own database is never touched.
#>
param([string]$Confirmation)
. "$PSScriptRoot\common.ps1"
try {
    $demo = Get-DemoSettings  # stops if this is not the demo
    if (Get-StartedPrograms) { throw 'The application is running. Run scripts\stop.ps1 first.' }
    if (-not $Confirmation) {
        Write-Host "This deletes the demo database, its photos and its settings for ever:`n  $DemoFolder" -ForegroundColor Yellow
        $Confirmation = Read-Host 'Type DELETE DEMO to continue'
    }
    if ($Confirmation -cne 'DELETE DEMO') { Write-Host 'Nothing was deleted.'; exit 0 }
    Stop-DemoDatabase
    # Only the known parts, in case somebody has put another file into the folder. The marker comes last.
    foreach ($item in $DemoData, (Join-Path $DemoFolder 'photos'), $SeedMarker, $DemoSettingsFile, $DemoMarker) {
        if (Test-Path $item) { Remove-Item $item -Recurse -Force }
    }
    Write-Host 'The demo was deleted. Create a new one with .\scripts\setup.ps1' -ForegroundColor Green
} catch {
    Write-Host "ERROR: $($_.Exception.Message)" -ForegroundColor Red
    exit 1
}
