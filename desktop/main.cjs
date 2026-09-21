'use strict'

/*
 * 吉智论坛桌面客户端主进程。
 * 职责：
 *   1. 确保后端 Spring Boot(8080) 在跑，没跑就自动拉起；
 *   2. 前端来源二选一：
 *        - 若 Vite 开发服务器(5173) 在跑 → 直连它（开发热更新）；
 *        - 否则用内置静态服务器托管打包好的 dist，并把 /api、/uploads 代理到 8080；
 *   3. 开一个带专属图标的原生窗口，任务栏显示独立应用身份（蓝条 = 正在运行）。
 */

const { app, BrowserWindow, Menu, shell, dialog } = require('electron')
const { spawn } = require('child_process')
const net = require('net')
const http = require('http')
const fs = require('fs')
const path = require('path')

// Windows 任务栏独立身份：不设这个，图标会归到「Electron」下，也不显示本应用蓝条
app.setAppUserModelId('com.jizhi.forum')

const BACKEND_PORT = 8080
const VITE_DEV_PORT = 5173
const WEB_HOST = '127.0.0.1'
const WEB_PORT = 5373 // 内置静态服务器端口（仅本机回环，不对外）

// 项目根（开发态：desktop 的上一级）；打包态由 exe 位置向上探测
const PROJECT_ROOT = path.resolve(__dirname, '..')

/** 从给定目录逐级向上找同时含 pom.xml 与 mvnw.cmd 的目录，即论坛项目根 */
function findProjectRoot(startDir) {
  let dir = path.resolve(startDir)
  for (let i = 0; i < 8; i++) {
    if (fs.existsSync(path.join(dir, 'pom.xml')) && fs.existsSync(path.join(dir, 'mvnw.cmd'))) {
      return dir
    }
    const parent = path.dirname(dir)
    if (parent === dir) break
    dir = parent
  }
  return null
}
// 打包态前端资源目录：extraResources 把 frontend/dist 拷到 resources/web
const WEB_ROOT = app.isPackaged
  ? path.join(process.resourcesPath, 'web')
  : path.join(PROJECT_ROOT, 'frontend', 'dist')

const ICON = path.join(__dirname, 'icon.ico')

let mainWindow = null
let webServer = null
let backendProc = null // 仅当我们亲自拉起后端时才持有句柄

// ---------- 工具：探测某端口是否已有监听 ----------
function portOpen(port, host = '127.0.0.1') {
  return new Promise((resolve) => {
    const sock = new net.Socket()
    sock.setTimeout(400)
    sock.once('connect', () => { sock.destroy(); resolve(true) })
    sock.once('timeout', () => { sock.destroy(); resolve(false) })
    sock.once('error', () => { sock.destroy(); resolve(false) })
    sock.connect(port, host)
  })
}

const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

async function waitForPort(port, maxSec) {
  for (let i = 0; i < maxSec; i++) {
    if (await portOpen(port)) return true
    await sleep(1000)
  }
  return false
}

// ---------- 拉起后端（若没在跑） ----------
async function ensureBackend() {
  if (await portOpen(BACKEND_PORT)) {
    console.log('[forum] backend already running on', BACKEND_PORT)
    return true
  }
  // 定位项目根：开发态用 __dirname/..；打包态从 exe 所在目录向上找
  const root = app.isPackaged
    ? findProjectRoot(path.dirname(process.execPath))
    : (fs.existsSync(path.join(PROJECT_ROOT, 'mvnw.cmd')) ? PROJECT_ROOT : findProjectRoot(__dirname))
  if (!root) {
    // 找不到源码，只能等后端被别的方式启动
    console.log('[forum] project root not found; waiting for external backend')
    return waitForPort(BACKEND_PORT, 60)
  }
  console.log('[forum] starting backend via mvnw spring-boot:run at', root)
  backendProc = spawn('cmd.exe', ['/c', 'mvnw.cmd', '-DskipTests', 'spring-boot:run'], {
    cwd: root,
    windowsHide: true,
    stdio: 'ignore',
  })
  backendProc.on('exit', () => { backendProc = null })
  return waitForPort(BACKEND_PORT, 180) // 首次编译较慢，给足 3 分钟
}

// ---------- 内置静态服务器：托管 dist + 代理 /api、/uploads ----------
const MIME = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.mjs': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.gif': 'image/gif',
  '.webp': 'image/webp',
  '.ico': 'image/x-icon',
  '.woff': 'font/woff',
  '.woff2': 'font/woff2',
  '.ttf': 'font/ttf',
  '.mp4': 'video/mp4',
}

function proxyToBackend(req, res) {
  const options = {
    host: '127.0.0.1',
    port: BACKEND_PORT,
    path: req.url,
    method: req.method,
    headers: { ...req.headers, host: `127.0.0.1:${BACKEND_PORT}` },
  }
  const upstream = http.request(options, (ur) => {
    res.writeHead(ur.statusCode || 502, ur.headers)
    ur.pipe(res)
  })
  upstream.on('error', () => {
    if (!res.headersSent) res.writeHead(502, { 'Content-Type': 'text/plain; charset=utf-8' })
    res.end('后端服务不可用')
  })
  req.pipe(upstream)
}

function serveStatic(req, res) {
  const urlPath = decodeURIComponent((req.url || '/').split('?')[0])
  let target = path.normalize(path.join(WEB_ROOT, urlPath))
  if (!target.startsWith(WEB_ROOT)) { // 防目录穿越
    res.writeHead(403); res.end('Forbidden'); return
  }
  fs.stat(target, (err, st) => {
    if (!err && st.isDirectory()) target = path.join(target, 'index.html')
    fs.readFile(target, (e, buf) => {
      if (e) {
        // SPA history 模式回退：找不到文件且有扩展名以外的路径 → 交 index.html
        const fallback = path.join(WEB_ROOT, 'index.html')
        fs.readFile(fallback, (e2, html) => {
          if (e2) { res.writeHead(404); res.end('Not Found'); return }
          res.writeHead(200, { 'Content-Type': MIME['.html'] })
          res.end(html)
        })
        return
      }
      const ext = path.extname(target).toLowerCase()
      res.writeHead(200, { 'Content-Type': MIME[ext] || 'application/octet-stream' })
      res.end(buf)
    })
  })
}

function startWebServer() {
  return new Promise((resolve) => {
    webServer = http.createServer((req, res) => {
      if (req.url.startsWith('/api') || req.url.startsWith('/uploads')) {
        proxyToBackend(req, res)
      } else {
        serveStatic(req, res)
      }
    })
    webServer.listen(WEB_PORT, WEB_HOST, () => resolve(`http://${WEB_HOST}:${WEB_PORT}`))
  })
}

// ---------- 主窗口 ----------
function createWindow() {
  mainWindow = new BrowserWindow({
    width: 1280,
    height: 820,
    minWidth: 960,
    minHeight: 600,
    icon: ICON,
    backgroundColor: '#f5f7fb',
    show: false,
    autoHideMenuBar: true, // 隐藏 File/Edit 菜单，更像原生应用
    webPreferences: {
      preload: path.join(__dirname, 'preload.cjs'),
      contextIsolation: true,
      nodeIntegration: false,
    },
  })
  Menu.setApplicationMenu(null)
  mainWindow.once('ready-to-show', () => mainWindow.show())
  mainWindow.on('closed', () => { mainWindow = null })
  // 外部链接交系统浏览器，不在应用窗口内跳转
  mainWindow.webContents.setWindowOpenHandler(({ url }) => {
    if (/^https?:\/\//.test(url)) shell.openExternal(url)
    return { action: 'deny' }
  })
}

async function boot() {
  createWindow()
  mainWindow.loadFile(path.join(__dirname, 'loading.html')).catch(() => {})

  const backendOk = await ensureBackend()
  if (!backendOk) {
    dialog.showErrorBox('启动失败', '后端服务未能就绪，请检查 Java / Maven 环境或查看后端窗口日志。')
    app.quit()
    return
  }

  // 优先用 Vite 开发服务器（若在跑，享受热更新）；否则内置静态托管 dist
  let targetUrl
  if (!app.isPackaged && await portOpen(VITE_DEV_PORT)) {
    targetUrl = `http://127.0.0.1:${VITE_DEV_PORT}`
    console.log('[forum] using Vite dev server', targetUrl)
  } else {
    if (!fs.existsSync(path.join(WEB_ROOT, 'index.html'))) {
      dialog.showErrorBox('缺少前端构建', '未找到 frontend/dist，请先在 frontend 目录执行 npm run build。')
      app.quit()
      return
    }
    targetUrl = await startWebServer()
    console.log('[forum] using bundled static server ' + targetUrl)
  }
  mainWindow.loadURL(targetUrl)
}

// ---------- 生命周期 ----------
const gotLock = app.requestSingleInstanceLock()
if (!gotLock) {
  app.quit()
} else {
  app.on('second-instance', () => {
    if (mainWindow) { if (mainWindow.isMinimized()) mainWindow.restore(); mainWindow.focus() }
  })

  app.whenReady().then(boot)

  app.on('window-all-closed', () => {
    // 关闭窗口即退出（含回收我们亲自拉起的后端）
    if (backendProc) {
      try { backendProc.kill('SIGTERM') } catch (e) { /* ignore */ }
    }
    if (webServer) webServer.close()
    app.quit()
  })

  app.on('activate', () => {
    if (BrowserWindow.getAllWindows().length === 0) createWindow()
  })
}
