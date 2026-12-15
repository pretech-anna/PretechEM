import axios from 'axios'
import type { AxiosInstance, InternalAxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import { getToken, removeToken, removeUserInfo } from './auth'

export interface ApiResponse<T = any> {
  code: number
  message: string
  data: T
  traceId?: string
  retryable?: boolean
}

const service: AxiosInstance = axios.create({
  // 后端 context-path 为 /api/emm/v1；开发环境由 vite proxy 转发
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api/emm/v1',
  timeout: 15000,
})

service.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = getToken()
  if (token && config.headers) {
    config.headers.Authorization = `Bearer ${token}`
  }
  config.headers = config.headers || {}
  config.headers['X-Request-Id'] = crypto.randomUUID?.() || String(Date.now())
  return config
})

function redirectToLogin(): void {
  removeToken()
  removeUserInfo()
  if (window.location.pathname !== '/login') {
    window.location.href = '/login'
  }
}

service.interceptors.response.use(
  (response) => {
    const res = response.data as ApiResponse
    if (res.code === 0) return res.data as any
    if (res.code === 40101 || res.code === 40102) {
      ElMessage.error('登录已失效，请重新登录')
      redirectToLogin()
      return Promise.reject(res)
    }
    ElMessage.error(res.message || '请求失败')
    return Promise.reject(res)
  },
  (error) => {
    const status = error?.response?.status
    if (status === 401) {
      ElMessage.error('未认证，请重新登录')
      redirectToLogin()
    } else {
      ElMessage.error(error?.response?.data?.message || '网络错误')
    }
    return Promise.reject(error)
  },
)

export default service
