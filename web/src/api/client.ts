import axios from 'axios'

const BASE = import.meta.env.VITE_API_URL ?? ''

export const apiClient = axios.create({
  baseURL: `${BASE}/api`,
  headers: { 'Content-Type': 'application/json' }
})

apiClient.interceptors.request.use((config) => {
  const token = localStorage.getItem('fin_token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

apiClient.interceptors.response.use(
  (r) => r,
  (err) => {
    if (err.response?.status === 401) {
      localStorage.removeItem('fin_token')
      localStorage.removeItem('fin_user')
      window.location.href = '/login'
    }
    return Promise.reject(err)
  }
)

export function extractError(err: unknown): string {
  if (axios.isAxiosError(err) && err.response?.data?.detail) {
    return err.response.data.detail as string
  }
  return 'An unexpected error occurred.'
}
