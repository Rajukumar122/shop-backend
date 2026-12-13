# Start all Shop Backend microservices in dependency waves
param(
  [int]$PortWaitSeconds = 45
)

$ErrorActionPreference = 'Stop'
$Root = Split-Path -Parent $PSScriptRoot
$EnvFile = Join-Path $Root '.env'
$LogsDir = Join-Path $Root 'logs'
$PidFile = Join-Path $LogsDir 'pids.json'

if (-not (Test-Path $LogsDir)) {
  New-Item -ItemType Directory -Path $LogsDir | Out-Null
}

# Load .env into current process environment (inherited by all child JVMs)
if (Test-Path $EnvFile) {
  Get-Content $EnvFile | ForEach-Object {
    $line = $_.Trim()
    if (-not $line -or $line.StartsWith('#')) { return }
    $idx = $line.IndexOf('=')
    if ($idx -gt 0) {
      $key = $line.Substring(0, $idx).Trim()
      $val = $line.Substring($idx + 1).Trim()
      [System.Environment]::SetEnvironmentVariable($key, $val, 'Process')
    }
  }
  Write-Host "[env] Loaded $EnvFile" -ForegroundColor Cyan
} else {
  Write-Warning ".env not found at $EnvFile — using application.properties defaults."
}

function Wait-ForPort([int]$Port, [int]$TimeoutSec) {
  $deadline = (Get-Date).AddSeconds($TimeoutSec)
  while ((Get-Date) -lt $deadline) {
    try {
      $tcp = New-Object System.Net.Sockets.TcpClient
      $iar = $tcp.BeginConnect('127.0.0.1', $Port, $null, $null)
      if ($iar.AsyncWaitHandle.WaitOne(300, $false) -and $tcp.Connected) {
        $tcp.EndConnect($iar)
        $tcp.Close()
        return $true
      }
      $tcp.Close()
    } catch {}
    Start-Sleep -Milliseconds 500
  }
  return $false
}

$waves = @(
  @{
    Name = 'Wave 1 (Auth & User Identity)'
    Services = @(
      @{ Name = 'auth-microservice'; Port = 8001 },
      @{ Name = 'user-microservice'; Port = 8003 }
    )
  },
  @{
    Name = 'Wave 2 (Product, Billing & Batch)'
    Services = @(
      @{ Name = 'product-microservice'; Port = 8002 },
      @{ Name = 'billing-microservice'; Port = 8004 },
      @{ Name = 'batch-service'; Port = 8085 }
    )
  },
  @{
    Name = 'Wave 3 (API Gateway)'
    Services = @(
      @{ Name = 'api-gateway'; Port = 8000 }
    )
  }
)

$startedPids = @()

foreach ($wave in $waves) {
  Write-Host "`n=== Starting $($wave.Name) ===" -ForegroundColor Yellow
  foreach ($svc in $wave.Services) {
    $svcDir = Join-Path $Root $svc.Name
    $mvnw = Join-Path $svcDir 'mvnw.cmd'
    $outLog = Join-Path $LogsDir "$($svc.Name).out.log"
    $errLog = Join-Path $LogsDir "$($svc.Name).err.log"

    $proc = Start-Process -FilePath $mvnw `
      -ArgumentList 'spring-boot:run' `
      -WorkingDirectory $svcDir `
      -RedirectStandardOutput $outLog `
      -RedirectStandardError $errLog `
      -PassThru `
      -WindowStyle Hidden

    $startedPids += [PSCustomObject]@{
      service = $svc.Name
      port = $svc.Port
      pid = $proc.Id
    }
    Write-Host "  -> Launched $($svc.Name) (PID $($proc.Id), Port $($svc.Port))"
  }

  foreach ($svc in $wave.Services) {
    Write-Host "  Waiting for $($svc.Name) on port $($svc.Port)..." -NoNewline
    if (Wait-ForPort -Port $svc.Port -TimeoutSec $PortWaitSeconds) {
      Write-Host " READY" -ForegroundColor Green
    } else {
      Write-Host " TIMEOUT (check logs/$($svc.Name).err.log)" -ForegroundColor Red
    }
  }
}

$startedPids | ConvertTo-Json | Set-Content -Path $PidFile -Encoding UTF8
Write-Host "`nAll waves processed. PIDs saved to $PidFile" -ForegroundColor Green
