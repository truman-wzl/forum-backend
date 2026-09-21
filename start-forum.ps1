$ErrorActionPreference = 'SilentlyContinue'
$root = 'D:\Dev\projects\forum-backend'

function Test-Port($port) {
  # Independent of IPv4/IPv6: treat the port as ready as long as it is LISTENing.
  $l = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
  return [bool]$l
}

function Wait-Port($port, $label, $maxSec) {
  $elapsed = 0
  while ((-not (Test-Port $port)) -and ($elapsed -lt $maxSec)) {
    $pct = [math]::Min(90, [int](($elapsed / $maxSec) * 100))
    Write-Progress -Activity $label -Status ('waiting... ' + $elapsed + 's / max ' + $maxSec + 's') -PercentComplete $pct
    Start-Sleep -Seconds 1
    $elapsed++
  }
  Write-Progress -Activity $label -Status 'OK' -PercentComplete 100
  Start-Sleep -Milliseconds 400
  Write-Progress -Activity $label -Completed
  return (Test-Port $port)
}

$host.UI.RawUI.WindowTitle = 'JiZhi Forum Launcher'
Write-Host ''
Write-Host '  ==========================================' -ForegroundColor Cyan
Write-Host '        JiZhi Forum  starting, please wait' -ForegroundColor Cyan
Write-Host '  ==========================================' -ForegroundColor Cyan
Write-Host ''

# 1) Start frontend first: Vite is ready in seconds, so the page can open fast;
#    the resource-heavy backend Maven runs after it to avoid stealing CPU on cold start.
if (Test-Port 5173) {
  Write-Host '  [1/3] Frontend already running (port 5173)' -ForegroundColor Green
} else {
  Write-Host '  [1/3] Starting frontend Vite ...' -ForegroundColor Yellow
  $feCmd = 'cd /d "' + $root + '\frontend" && npm run dev'
  Start-Process cmd -WindowStyle Minimized -ArgumentList '/k', $feCmd
}

# 2) Start backend after (first run compiles and is slower); it warms up in its own
#    forum-backend window and never blocks opening the page.
if (Test-Port 8080) {
  Write-Host '  [2/3] Backend already running (port 8080)' -ForegroundColor Green
} else {
  Write-Host '  [2/3] Starting backend Spring Boot (first run compiles, please wait)...' -ForegroundColor Yellow
  $beCmd = 'cd /d "' + $root + '" && mvnw.cmd -DskipTests spring-boot:run'
  Start-Process cmd -WindowStyle Minimized -ArgumentList '/k', $beCmd
}

# 3) Open the browser as soon as the frontend is ready; allow generous cold-start time
#    (up to 90s) and never wait on the backend here.
Write-Host '  [3/3] Opening forum page (browser pops up once frontend is ready)...' -ForegroundColor Gray
$okFront = Wait-Port 5173 'Starting frontend Vite' 90

Write-Host ''
if ($okFront) {
  Start-Process 'http://localhost:5173'
  Write-Host '  >> Opened browser: http://localhost:5173' -ForegroundColor Green
  Write-Host '     Backend keeps warming in the forum-backend window; if login fails, wait a few seconds and refresh.' -ForegroundColor DarkGray
} else {
  Write-Host '  XX Frontend failed to start. Check the forum-frontend window for errors.' -ForegroundColor Red
}

Write-Host ''
Write-Host '  Note: the forum-backend / forum-frontend windows in the taskbar are service logs;' -ForegroundColor DarkGray
Write-Host '        keep them open (closing them stops the forum). This launcher closes soon.' -ForegroundColor DarkGray
Start-Sleep -Seconds 2
