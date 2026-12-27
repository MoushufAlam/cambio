# Stops the shared copy and the public link (step 2.8). Safe to run when nothing is running.
param([switch]$Quiet)
$ErrorActionPreference = "Continue"
$run = Join-Path $PSScriptRoot "run"
$file = Join-Path $run "pids.txt"
if (Test-Path $file) {
  foreach ($id in (Get-Content $file)) {
    # A program that is already gone (for example after a restart) is fine, not an error.
    if ($id -match "^\d+$" -and (Get-Process -Id ([int]$id) -ErrorAction SilentlyContinue)) { & taskkill /PID $id /T /F *> $null }
  }
  Remove-Item $file
}
Remove-Item (Join-Path $run "link.txt") -ErrorAction SilentlyContinue
if (-not $Quiet) { Write-Host "Sharing stopped. The link no longer works." -ForegroundColor Green }
