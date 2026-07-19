import { apiClient } from './client'
import type { AuthResponse } from '@/types'

export function login(email: string, password: string) {
  return apiClient.post<AuthResponse>('/auth/login', { email, password })
}

export function signup(payload: {
  name: string
  email: string
  password: string
  role: string
}) {
  return apiClient.post<AuthResponse>('/auth/signup', payload)
}
