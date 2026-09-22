'use strict'

const { app, BrowserWindow, Menu, shell, dialog } = require('electron')
const { spawn } = require('child_process')
const net = require('net')
const http = require('http')
const fs = require('fs')
const path = require('path')
app.setAppUserModelId('com.jizhi.forum')
const BACKEND_PORT = 8080
const VITE_DEV_PORT = 5173
const WEB_HOST = '127.0.0.1'
const WEB_PORT = 5373
const PROJECT_ROOT = path.resolve(__dirname, '..')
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
const WEB_ROOT = app.isPackaged
  ? path.join(process.resourcesPath, 'web')
  : path.join(PROJECT_ROOT, 'frontend', 'dist')
const ICON = path.join(__dirname, 'icon.ico')
let mainWindow = null
let webServer = null
let backendProc = null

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
async function ensureBackend() {
  if (await portOpen(BACKEND_PORT)) {
    return true
  }
  const root = app.isPackaged
    ? findProjectRoot(path.dirname(process.execPath))
    : (fs.existsSync(path.join(PROJECT_ROOT, 'mvnw.cmd')) ? PROJECT_ROOT : findProjectRoot(__dirname))
  if (!root) {
    return waitForPort(BACKEND_PORT, 60)
  }
  backendProc = spawn('cmd.exe', ['/c', 'mvnw.cmd', '-DskipTests', 'spring-boot:run'], {
    cwd: root,
    windowsHide: true,
    stdio: 'ignore',
  })
  backendProc.on('exit', () => { backendProc = null })
  return waitForPort(BACKEND_PORT, 180)
}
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
  if (!target.startsWith(WEB_ROOT)) {
    res.writeHead(403); res.end('Forbidden'); return
  }
  fs.stat(target, (err, st) => {
    if (!err && st.isDirectory()) target = path.join(target, 'index.html')
    fs.readFile(target, (e, buf) => {
      if (e) {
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
function createWindow() {
  mainWindow = new BrowserWindow({
    width: 1280,
    height: 820,
    minWidth: 960,
    minHeight: 600,
    icon: ICON,
    backgroundColor: '#f5f7fb',
    show: false,
    autoHideMenuBar: true,
    webPreferences: {
      preload: path.join(__dirname, 'preload.cjs'),
      contextIsolation: true,
      nodeIntegration: false,
    },
  })
  Menu.setApplicationMenu(null)
  mainWindow.once('ready-to-show', () => mainWindow.show())
  mainWindow.on('closed', () => { mainWindow = null })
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
  let targetUrl
  if (!app.isPackaged && await portOpen(VITE_DEV_PORT)) {
    targetUrl = `http://127.0.0.1:${VITE_DEV_PORT}`
  } else {
    if (!fs.existsSync(path.join(WEB_ROOT, 'index.html'))) {
      dialog.showErrorBox('缺少前端构建', '未找到 frontend/dist，请先在 frontend 目录执行 npm run build。')
      app.quit()
      return
    }
    targetUrl = await startWebServer()
  }
  mainWindow.loadURL(targetUrl)
}
const gotLock = app.requestSingleInstanceLock()
if (!gotLock) {
  app.quit()
} else {
  app.on('second-instance', () => {
    if (mainWindow) { if (mainWindow.isMinimized()) mainWindow.restore(); mainWindow.focus() }
  })
  app.whenReady().then(boot)
  app.on('window-all-closed', () => {
    if (backendProc) {
      try { backendProc.kill('SIGTERM') } catch (e) {  }
    }
    if (webServer) webServer.close()
    app.quit()
  })
  app.on('activate', () => {
    if (BrowserWindow.getAllWindows().length === 0) createWindow()
  })
}
