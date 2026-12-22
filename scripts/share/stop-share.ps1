# Stops the shared copy and the public link (step 2.8). Safe to run when nothing is running.
param([switch]$Quiet)
$run = Join-Path $PSScriptRoot "run"
$file = Join-Path $run "pids.txt"
if (Test-Path $file) {
  foreach ($id in (Get-Content $file)) {
    if ($id -match "^\d+$") { & taskkill /PID $id /T /F 2>$null | Out-Null }
  }
  Remove-Item $file
}
Remove-Item (Join-Path $run "link.txt") -ErrorAction SilentlyContinue
if (-not $Quiet) { Write-Host "Sharing stopped. The link no longer works." -ForegroundColor Green }
