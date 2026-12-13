# Stop all Shop Backend microservices in reverse wave order
$ErrorActionPreference = 'SilentlyContinue'
$Root = Split-Path -Parent $PSScriptRoot
$PidFile = Join-Path $Root 'logs\pids.json'

if (Test-Path $PidFile) {
  $entries = Get-Content $PidFile -Raw | ConvertFrom-Json
  if ($entries -isnot [System.Array]) { $entries = @($entries) }

  # Reverse order: Gateway -> Domain Services -> Auth/User
  [Array]::Reverse($entries)
  foreach ($entry in $entries) {
    if ($entry.pid) {
      Write-Host "Stopping $($entry.service) (PID $($entry.pid))..."
      Stop-Process -Id $entry.pid -Force -ErrorAction SilentlyContinue
    }
  }
  Remove-Item $PidFile -Force -ErrorAction SilentlyContinue
  Write-Host "All tracked services stopped." -ForegroundColor Green
} else {
  Write-Host "No pids.json found. Checking Java processes on standard ports (8000-8004, 8085)..." -ForegroundColor Yellow
  $ports = @(8000, 8004, 8002, 8085, 8003, 8001)
  foreach ($p in $ports) {
    Get-NetTCPConnection -LocalPort $p -State Listen -ErrorAction SilentlyContinue | ForEach-Object {
      Write-Host "Stopping PID $($_.OwningProcess) on port $p..."
      Stop-Process -Id $_.OwningProcess -Force -ErrorAction SilentlyContinue
    }
  }
}
