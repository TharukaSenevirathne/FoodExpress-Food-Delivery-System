<#
.SYNOPSIS
    Builds (unless -SkipBuild) and starts every FoodExpress backend service.

.DESCRIPTION
    Services are started in dependency order: the Eureka registry first, then the
    business services, then the API gateway. Each one runs as its own java process
    with its log written to logs\<service>.log, and the process ids are recorded in
    scripts\.running-pids so that stop-all.ps1 can shut them down again.

.EXAMPLE
    .\scripts\start-all.ps1
    .\scripts\start-all.ps1 -SkipBuild
#>
param(
    [switch]$SkipBuild,
    [int]$StartupTimeoutSeconds = 180
)

$ErrorActionPreference = 'Stop'

$projectRoot = Split-Path -Parent $PSScriptRoot
$backendDir  = Join-Path $projectRoot 'backend'
$logDir      = Join-Path $projectRoot 'logs'
$pidFile     = Join-Path $PSScriptRoot '.running-pids'

if (-not (Test-Path $logDir)) {
    New-Item -ItemType Directory -Path $logDir | Out-Null
}

# Service name, port and whether we wait for it before starting the next group.
$services = @(
    @{ Name = 'discovery-server';     Port = 8761 },
    @{ Name = 'user-service';         Port = 8081 },
    @{ Name = 'restaurant-service';   Port = 8082 },
    @{ Name = 'order-service';        Port = 8083 },
    @{ Name = 'payment-service';      Port = 8084 },
    @{ Name = 'delivery-service';     Port = 8085 },
    @{ Name = 'notification-service'; Port = 8086 },
    @{ Name = 'review-service';       Port = 8087 },
    @{ Name = 'api-gateway';          Port = 8080 }
)

function Wait-ForService {
    param([string]$Name, [int]$Port, [int]$TimeoutSeconds)

    $url = "http://localhost:$Port/actuator/health"
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)

    while ((Get-Date) -lt $deadline) {
        try {
            $response = Invoke-RestMethod -Uri $url -TimeoutSec 3 -ErrorAction Stop
            if ($response.status -eq 'UP') {
                Write-Host ("  {0,-22} UP on port {1}" -f $Name, $Port) -ForegroundColor Green
                return $true
            }
        } catch {
            Start-Sleep -Milliseconds 800
        }
    }

    Write-Host ("  {0,-22} did NOT start within {1}s - see logs\{0}.log" -f $Name, $TimeoutSeconds) -ForegroundColor Red
    return $false
}

# ----------------------------------------------------------------- build step

if (-not $SkipBuild) {
    Write-Host 'Building all modules (this takes a minute the first time)...' -ForegroundColor Cyan
    Push-Location $backendDir
    try {
        & (Join-Path $backendDir 'mvnw.cmd') -B install -DskipTests
        if ($LASTEXITCODE -ne 0) {
            throw 'The Maven build failed. Fix the errors above and run this script again.'
        }
    } finally {
        Pop-Location
    }
    Write-Host 'Build finished.' -ForegroundColor Green
}

# ------------------------------------------------------------------- start up

if (Test-Path $pidFile) {
    Remove-Item $pidFile -Force
}

Write-Host ''
Write-Host 'Starting services...' -ForegroundColor Cyan

$failed = @()

foreach ($service in $services) {
    $name = $service.Name
    $jar  = Join-Path $backendDir "$name\target\$name-1.0.0.jar"

    if (-not (Test-Path $jar)) {
        throw "Cannot find $jar. Run this script without -SkipBuild first."
    }

    $stdout = Join-Path $logDir "$name.log"
    $stderr = Join-Path $logDir "$name.err.log"

    # Working directory is backend\, so every service writes its H2 file into
    # backend\data\ and the whole platform shares one data folder.
    # The jar path is quoted explicitly: the project directory may contain spaces,
    # and Start-Process passes the argument list through without quoting it.
    $process = Start-Process -FilePath 'java' `
        -ArgumentList '-jar', ('"' + $jar + '"') `
        -WorkingDirectory $backendDir `
        -RedirectStandardOutput $stdout `
        -RedirectStandardError $stderr `
        -WindowStyle Hidden `
        -PassThru

    Add-Content -Path $pidFile -Value "$($process.Id) $name" -Encoding utf8
    Write-Host ("  {0,-22} starting (pid {1})" -f $name, $process.Id)

    # The registry must be up before anything tries to register with it.
    if ($name -eq 'discovery-server') {
        if (-not (Wait-ForService -Name $name -Port $service.Port -TimeoutSeconds $StartupTimeoutSeconds)) {
            $failed += $name
            break
        }
    }
}

Write-Host ''
Write-Host 'Waiting for every service to report healthy...' -ForegroundColor Cyan

foreach ($service in $services) {
    if ($service.Name -eq 'discovery-server') { continue }
    if (-not (Wait-ForService -Name $service.Name -Port $service.Port -TimeoutSeconds $StartupTimeoutSeconds)) {
        $failed += $service.Name
    }
}

# ------------------------------------------------------- wait for discovery

# A service being healthy is not the same as the gateway being able to route to it.
# Each service has to register with Eureka and the gateway has to fetch the registry
# (every 5 seconds). Until that happens the gateway answers 503, which looks like a
# broken system. Waiting here means the platform is genuinely ready when we say it is.

if ($failed.Count -eq 0) {
    Write-Host ''
    Write-Host 'Waiting for the gateway to discover every service...' -ForegroundColor Cyan

    $expected = $services.Count - 1   # the registry itself does not register
    $deadline = (Get-Date).AddSeconds(90)
    $discovered = 0

    while ((Get-Date) -lt $deadline) {
        try {
            $registered = Invoke-RestMethod -Uri 'http://localhost:8080/api/registry/services' `
                -TimeoutSec 5 -ErrorAction Stop
            $discovered = @($registered).Count
            if ($discovered -ge $expected) { break }
        } catch {
            # The gateway is not answering yet.
        }
        Start-Sleep -Seconds 2
    }

    if ($discovered -ge $expected) {
        Write-Host ("  {0} of {1} services registered in Eureka" -f $discovered, $expected) -ForegroundColor Green
    } else {
        Write-Host ("  only {0} of {1} registered after 90s - the first request may return 503" -f $discovered, $expected) -ForegroundColor Yellow
    }
}

# --------------------------------------------------------------------- report

Write-Host ''
if ($failed.Count -gt 0) {
    Write-Host 'Some services did not start:' -ForegroundColor Red
    $failed | ForEach-Object { Write-Host "  - $_" -ForegroundColor Red }
    Write-Host 'Check the matching file in the logs folder.' -ForegroundColor Yellow
    exit 1
}

Write-Host 'FoodExpress backend is running.' -ForegroundColor Green
Write-Host ''
Write-Host '  API gateway        http://localhost:8080'
Write-Host '  Eureka dashboard   http://localhost:8761'
Write-Host '  Payment WSDL       http://localhost:8084/ws/payments.wsdl'
Write-Host '  H2 console         http://localhost:8081/h2-console  (and 8082..8087)'
Write-Host ''
Write-Host '  Start the web client with:  cd frontend ; npm install ; npm run dev'
Write-Host '  Stop everything with:       .\scripts\stop-all.ps1'
Write-Host ''
