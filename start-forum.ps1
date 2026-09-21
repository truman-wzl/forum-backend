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

$host.UI.RawUI.WindowTitle = '吉智论坛 启动器'
Write-Host ''
Write-Host '  ==========================================' -ForegroundColor Cyan
Write-Host '         吉智论坛  正在启动，请稍候' -ForegroundColor Cyan
Write-Host '  ==========================================' -ForegroundColor Cyan
Write-Host ''

# 1) 前端先起：Vite 秒级就绪即可开页面；把耗资源的后端 Maven 放到后面，避免冷启动时抢占 CPU 拖慢前端
if (Test-Port 5173) {
  Write-Host '  [1/3] 前端已在运行 (端口 5173)' -ForegroundColor Green
} else {
  Write-Host '  [1/3] 正在启动前端 Vite ...' -ForegroundColor Yellow
  $feCmd = 'cd /d "' + $root + '\frontend" && npm run dev'
  Start-Process cmd -WindowStyle Minimized -ArgumentList '/k', $feCmd
}

# 2) 后端随后起（首次会编译，较耗时），在 forum-backend 窗口后台预热，不阻塞开页面
if (Test-Port 8080) {
  Write-Host '  [2/3] 后端已在运行 (端口 8080)' -ForegroundColor Green
} else {
  Write-Host '  [2/3] 正在启动后端 Spring Boot（首次编译较慢，请稍候）...' -ForegroundColor Yellow
  $beCmd = 'cd /d "' + $root + '" && mvnw.cmd -DskipTests spring-boot:run'
  Start-Process cmd -WindowStyle Minimized -ArgumentList '/k', $beCmd
}

# 3) 只等前端 Vite 就绪就开浏览器；给足冷启动时间（最多 90 秒），不再为后端读秒
Write-Host '  [3/3] 正在打开论坛页面（前端就绪即刻弹出）...' -ForegroundColor Gray
$okFront = Wait-Port 5173 '启动前端 Vite' 90

Write-Host ''
if ($okFront) {
  Start-Process 'http://localhost:5173'
  Write-Host '  >> 已为你打开浏览器：http://localhost:5173' -ForegroundColor Green
  Write-Host '     后端在 forum-backend 窗口继续预热；若登录失败，稍等两三秒再刷新即可。' -ForegroundColor DarkGray
} else {
  Write-Host '  XX 前端未能启动，请查看任务栏中 forum-frontend 窗口的报错信息。' -ForegroundColor Red
}

Write-Host ''
Write-Host '  提示：任务栏里 forum-backend / forum-frontend 两个窗口是服务日志，' -ForegroundColor DarkGray
Write-Host '        请保持它们开启（关闭即停止论坛）。本启动器窗口即将自动关闭。' -ForegroundColor DarkGray
Start-Sleep -Seconds 2
