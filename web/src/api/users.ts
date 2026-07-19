import { apiClient } from './client'
import type { User, PaginatedResponse, CreateUserPayload } from '@/types'

export function listUsers(params: { page?: number; limit?: number } = {}) {
  return apiClient.get<PaginatedResponse<User>>('/users', { params })
}

export function getUser(uid: string) {
  return apiClient.get<User>(`/users/${uid}`)
}

export function createUser(payload: CreateUserPayload) {
  return apiClient.post<User>('/users', payload)
}

export function updateUser(uid: string, payload: Partial<User>) {
  return apiClient.patch<User>(`/users/${uid}`, payload)
}

export function archiveUser(uid: string) {
  return apiClient.delete(`/users/${uid}`)
}
