<#
.SYNOPSIS
    Stops the FoodExpress services started by start-all.ps1.

.DESCRIPTION
    Reads scripts\.running-pids and stops each recorded process. Use -Force to also
    stop any java process still listening on one of the FoodExpress ports, which is
    useful if a service was started by hand or the pid file was lost.

.EXAMPLE
    .\scripts\stop-all.ps1
    .\scripts\stop-all.ps1 -Force
#>
param([switch]$Force)

$ErrorActionPreference = 'Stop'

$pidFile = Join-Path $PSScriptRoot '.running-pids'
$ports   = @(8080, 8081, 8082, 8083, 8084, 8085, 8086, 8087, 8761)
$stopped = 0

if (Test-Path $pidFile) {
    foreach ($line in Get-Content $pidFile) {
        if ([string]::IsNullOrWhiteSpace($line)) { continue }

        $parts = $line.Trim().Split(' ', 2)
        $processId = [int]$parts[0]
        $name = if ($parts.Length -gt 1) { $parts[1] } else { 'service' }

        try {
            $process = Get-Process -Id $processId -ErrorAction Stop
            Stop-Process -Id $processId -Force -ErrorAction Stop
            Write-Host ("  stopped {0,-22} (pid {1})" -f $name, $processId) -ForegroundColor Yellow
            $stopped++
        } catch {
            Write-Host ("  {0,-22} (pid {1}) was not running" -f $name, $processId) -ForegroundColor DarkGray
        }
    }
    Remove-Item $pidFile -Force
} else {
    Write-Host 'No pid file found.' -ForegroundColor DarkGray
}

if ($Force) {
    Write-Host 'Checking the FoodExpress ports for anything still listening...' -ForegroundColor Cyan

    foreach ($port in $ports) {
        $connections = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
        foreach ($connection in $connections) {
            try {
                $process = Get-Process -Id $connection.OwningProcess -ErrorAction Stop
                if ($process.ProcessName -eq 'java') {
                    Stop-Process -Id $process.Id -Force
                    Write-Host ("  stopped java on port {0} (pid {1})" -f $port, $process.Id) -ForegroundColor Yellow
                    $stopped++
                }
            } catch {
                # Nothing listening, or it disappeared between the two calls.
            }
        }
    }
}

Write-Host ''
if ($stopped -eq 0) {
    Write-Host 'Nothing was running.' -ForegroundColor DarkGray
} else {
    Write-Host "Stopped $stopped process(es)." -ForegroundColor Green
}
