import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

// 前端开发服务器：端口 5173，启动后自动打开浏览器；/api 代理到后端 8080
export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    host: true, // 监听 0.0.0.0，允许同局域网设备（如舍友）通过本机 IP 访问；改回 false/删除则仅本机
    port: 5173,
    strictPort: true, // 5173 被占时直接报错，不自动跳端5174，避免启动器死等 5173 造成“90 秒未就绪”的迷惑
    open: false, // 由启动器 start-forum.ps1 统一打开浏览器，避免重复弹标签
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      '/uploads': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  }
})
