<#
Stops the programs that start.ps1 has started, and the demo database. All data stays.
Other Java, Node.js and PostgreSQL programs are never touched.
#>
. "$PSScriptRoot\common.ps1"
try {
    $started = @(Get-StartedPrograms)
    [array]::Reverse($started)  # first the frontend, then the backend
    foreach ($program in $started) {
        Stop-Process -InputObject $program.Process -Force
        $null = $program.Process.WaitForExit(15000)
        Write-Host "Stopped the $($program.Name)"
    }
    if ($started.Count -eq 0) { Write-Host 'The application was not running.' }
    if (Test-Path $ProcessFile) { Remove-Item $ProcessFile }
    Stop-DemoDatabase
    Write-Host 'Done. The data was kept.'
} catch {
    Write-Host "ERROR: $($_.Exception.Message)" -ForegroundColor Red
    exit 1
}
