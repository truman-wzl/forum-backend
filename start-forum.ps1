$ErrorActionPreference = 'SilentlyContinue'
$root = 'D:\Dev\projects\forum-backend'

function Test-Port($port) {
  # 与 IPv4/IPv6 无关：只要该端口处于 LISTEN 即视为就绪（Vite 默认只监听 ::1）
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

$host.UI.RawUI.WindowTitle = '简易智能贴吧 启动器'
Write-Host ''
Write-Host '  ==========================================' -ForegroundColor Cyan
Write-Host '         简易智能贴吧  正在启动，请稍候' -ForegroundColor Cyan
Write-Host '  ==========================================' -ForegroundColor Cyan
Write-Host ''

# 1) 后端
if (Test-Port 8080) {
  Write-Host '  [1/3] 后端已在运行 (端口 8080)' -ForegroundColor Green
} else {
  Write-Host '  [1/3] 正在启动后端 Spring Boot ...' -ForegroundColor Yellow
  Start-Process cmd -WindowStyle Minimized -ArgumentList '/k', 'cd /d "' + $root + '" && mvnw.cmd -DskipTests spring-boot:run'
}

# 2) 前端
if (Test-Port 5173) {
  Write-Host '  [2/3] 前端已在运行 (端口 5173)' -ForegroundColor Green
} else {
  Write-Host '  [2/3] 正在启动前端 Vite ...' -ForegroundColor Yellow
  Start-Process cmd -WindowStyle Minimized -ArgumentList '/k', 'cd /d "' + $root + '\frontend" && npm run dev'
}

# 3) 等待就绪（带进度条）
Write-Host '  [3/3] 等待服务就绪（首次启动约需 30~90 秒）...' -ForegroundColor Gray
$okBackend = Wait-Port 8080 '启动后端 Spring Boot' 120
$okFront = Wait-Port 5173 '启动前端 Vite' 60

Write-Host ''
if ($okFront) {
  Start-Process 'http://localhost:5173'
  Write-Host '  >> 已为你打开浏览器：http://localhost:5173' -ForegroundColor Green
  if (-not $okBackend) {
    Write-Host '  !! 后端似乎还没完全就绪，若登录失败请再等几秒后刷新页面。' -ForegroundColor DarkYellow
  }
} else {
  Write-Host '  XX 前端未能启动，请查看任务栏中 forum-frontend 窗口的报错信息。' -ForegroundColor Red
}

Write-Host ''
Write-Host '  提示：任务栏里 forum-backend / forum-frontend 两个窗口是服务日志，' -ForegroundColor DarkGray
Write-Host '        请保持它们开启（关闭即停止论坛）。本启动器窗口稍后会自动关闭。' -ForegroundColor DarkGray
Start-Sleep -Seconds 8
