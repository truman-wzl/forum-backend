import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'

// 统一 axios 实例：baseURL 走 vite 代理到后端 8080
const request = axios.create({
  baseURL: '/api',
  timeout: 30000
})

// 请求拦截：自动携带 Token
request.interceptors.request.use((config) => {
  const token = localStorage.getItem('forum_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// 响应拦截：统一解包 { code, message, data }
request.interceptors.response.use(
  (response) => {
    const body = response.data
    if (body && body.code === 200) {
      return body.data
    }
    // 登录态失效
    if (body && body.code === 401) {
      localStorage.removeItem('forum_token')
      localStorage.removeItem('forum_user')
      ElMessage.warning('登录已过期，请重新登录')
      router.push('/login')
      return Promise.reject(new Error(body.message))
    }
    ElMessage.error((body && body.message) || '请求失败')
    return Promise.reject(new Error((body && body.message) || '请求失败'))
  },
  (error) => {
    ElMessage.error(error.message || '网络错误')
    return Promise.reject(error)
  }
)

export default request
