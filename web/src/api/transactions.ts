import { apiClient } from './client'
import type {
  Transaction,
  PaginatedResponse,
  CreateTransactionPayload,
  TransactionStatus
} from '@/types'

export interface TransactionFilters {
  status?: string
  type?: string
  page?: number
  limit?: number
}

export function listTransactions(filters: TransactionFilters = {}) {
  return apiClient.get<PaginatedResponse<Transaction>>('/transactions', { params: filters })
}

export function getTransaction(id: string) {
  return apiClient.get<Transaction>(`/transactions/${id}`)
}

export function createTransaction(payload: CreateTransactionPayload) {
  return apiClient.post<Transaction>('/transactions', payload)
}

export function updateTransaction(id: string, payload: Partial<Transaction>) {
  return apiClient.patch<Transaction>(`/transactions/${id}`, payload)
}

export function advanceTransactionStatus(id: string, status: TransactionStatus) {
  return apiClient.patch<Transaction>(`/transactions/${id}/status`, { status })
}

export function archiveTransaction(id: string) {
  return apiClient.delete(`/transactions/${id}`)
}
