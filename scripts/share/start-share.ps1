# Starts a shared copy of Cambio and a public https link to it (step 2.8). See docs/SHARING.md.
# Nothing here touches the normal local site on ports 3000 and 8080.
$ErrorActionPreference = "Stop"
$root = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
$run = Join-Path $PSScriptRoot "run"
New-Item -ItemType Directory -Force $run | Out-Null

$BackPort = 8081; $FrontPort = 3100; $ProxyPort = 8088
$cloudflared = "C:\Program Files (x86)\cloudflared\cloudflared.exe"
if (-not (Test-Path $cloudflared)) { $cloudflared = (Get-Command cloudflared -ErrorAction Stop).Source }

function Newest($path) {
  (Get-ChildItem $path -Recurse -File -ErrorAction SilentlyContinue | Sort-Object LastWriteTime -Descending | Select-Object -First 1).LastWriteTime
}
function Wait-Until($what, $seconds, $test) {
  $end = (Get-Date).AddSeconds($seconds)
  while ((Get-Date) -lt $end) { if (& $test) { return } Start-Sleep -Milliseconds 700 }
  throw "Timed out waiting for $what. Logs are in $run"
}
function Status($url) {
  try { (Invoke-WebRequest -UseBasicParsing $url -TimeoutSec 5 -MaximumRedirection 0).StatusCode }
  catch { if ($_.Exception.Response) { [int]$_.Exception.Response.StatusCode } else { 0 } }
}

& (Join-Path $PSScriptRoot "stop-share.ps1") -Quiet
$pids = @()

# 1. The game server: a copy of the built jar, so the normal local server can keep running.
$jar = Join-Path $root "backend\target\cambio-backend-0.0.1-SNAPSHOT.jar"
if (-not (Test-Path $jar)) { throw "The game server is not built. Run:  cd backend ; .\mvnw package -DskipTests" }
if ((Newest (Join-Path $root "backend\src\main")) -gt (Get-Item $jar).LastWriteTime) {
  Write-Host "WARNING: the backend code is newer than its build. Rebuild it to share the latest." -ForegroundColor Yellow
}
Copy-Item $jar (Join-Path $run "cambio-share.jar") -Force

# 2. The website, built to talk to whatever address it is opened from.
$front = Join-Path $root "frontend"
$built = Join-Path $front ".next-share\BUILD_ID"
if (-not (Test-Path $built) -or (Newest (Join-Path $front "src")) -gt (Get-Item $built).LastWriteTime) {
  Write-Host "Building the website for sharing (about a minute)..."
  Push-Location $front
  $env:NEXT_PUBLIC_API_URL = "same-origin"; $env:NEXT_DIST_DIR = ".next-share"
  cmd /c "npm run build > ""$run\build.log"" 2>&1"
  $code = $LASTEXITCODE
  Pop-Location
  if ($code -ne 0) { throw "The website build failed. See $run\build.log" }
}

# 3. The single public address: the proxy.
$p = Start-Process node -ArgumentList "scripts/share/proxy.mjs --listen $ProxyPort --frontend $FrontPort --backend $BackPort" `
  -WorkingDirectory $root -WindowStyle Hidden -PassThru -RedirectStandardOutput "$run\proxy.log" -RedirectStandardError "$run\proxy.err.log"
$pids += $p.Id

# 4. The tunnel. Its address is only known once it is up.
Remove-Item "$run\tunnel.log" -ErrorAction SilentlyContinue
$t = Start-Process $cloudflared -ArgumentList "tunnel --no-autoupdate --url http://127.0.0.1:$ProxyPort" `
  -WindowStyle Hidden -PassThru -RedirectStandardOutput "$run\tunnel.out.log" -RedirectStandardError "$run\tunnel.log"
$pids += $t.Id
$url = $null
Wait-Until "the tunnel address" 60 {
  if (Test-Path "$run\tunnel.log") {
    $text = Get-Content "$run\tunnel.log" -Raw
    if ($text) {
      $m = [regex]::Match($text, "https://[a-z0-9-]+\.trycloudflare\.com")
      if ($m.Success) { $script:url = $m.Value; return $true }
    }
  }
  return $false
}

# 5. Start the game server and the website, reachable only from this laptop (the proxy and tunnel are the way in).
$b = Start-Process java -ArgumentList "-jar", "$run\cambio-share.jar", "--spring.profiles.active=prod", "--server.address=127.0.0.1",
  "--server.port=$BackPort", "--server.forward-headers-strategy=native", "--cambio.allowed-origins=$url" `
  -WindowStyle Hidden -PassThru -RedirectStandardOutput "$run\backend.log" -RedirectStandardError "$run\backend.err.log"
$pids += $b.Id
$env:NEXT_DIST_DIR = ".next-share"; $env:NEXT_PUBLIC_API_URL = "same-origin"
$f = Start-Process cmd -ArgumentList "/c", "npx next start -p $FrontPort -H 127.0.0.1" -WorkingDirectory $front -WindowStyle Hidden -PassThru `
  -RedirectStandardOutput "$run\frontend.log" -RedirectStandardError "$run\frontend.err.log"
$pids += $f.Id
$pids | Set-Content (Join-Path $run "pids.txt")

Wait-Until "the game server" 90 { (Status "http://127.0.0.1:$BackPort/actuator/health") -eq 200 }
Wait-Until "the website" 60 { (Status "http://127.0.0.1:$FrontPort/") -eq 200 }

# 6. Check the public link the way a stranger would use it, including what must NOT work.
Write-Host "Waiting for the public link to come online (Cloudflare can take a minute or two)..."
Wait-Until "the public link" 240 { (Status "$url/") -eq 200 }
$checks = @(
  @{ Path = "/";                  Want = 200 },
  @{ Path = "/api/rooms/ZZZZZ";   Want = 404 },
  @{ Path = "/dev/sandbox";       Want = 404 },
  @{ Path = "/sandbox";           Want = 404 },
  @{ Path = "/dev/console";       Want = 404 },
  @{ Path = "/actuator/health";   Want = 404 }
)
foreach ($c in $checks) {
  $got = Status ($url + $c.Path)
  if ($got -ne $c.Want) { throw "Safety check failed: $($c.Path) answered $got, expected $($c.Want). Sharing stopped." }
}

$url | Set-Content (Join-Path $run "link.txt")
try { Set-Clipboard $url } catch { }
Write-Host ""
Write-Host "  Your link (also copied to the clipboard):" -ForegroundColor Green
Write-Host ""
Write-Host "      $url" -ForegroundColor Green
Write-Host ""
Write-Host "  Send it to your friend. They need a laptop or tablet."
Write-Host "  Keep this laptop on, awake and online. To stop sharing, run Stop sharing.bat"
