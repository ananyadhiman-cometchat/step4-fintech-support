import { apiClient } from './client'
import type {
  SupportTicket,
  TicketNote,
  PaginatedResponse,
  CreateTicketPayload,
  TicketStatus
} from '@/types'

export interface TicketFilters {
  status?: string
  priority?: string
  page?: number
  limit?: number
}

export function listTickets(filters: TicketFilters = {}) {
  return apiClient.get<PaginatedResponse<SupportTicket>>('/tickets', { params: filters })
}

export function getTicket(id: string) {
  return apiClient.get<SupportTicket>(`/tickets/${id}`)
}

export function createTicket(payload: CreateTicketPayload) {
  return apiClient.post<SupportTicket>('/tickets', payload)
}

export function updateTicket(id: string, payload: Partial<SupportTicket>) {
  return apiClient.patch<SupportTicket>(`/tickets/${id}`, payload)
}

export function advanceTicketStatus(id: string, status: TicketStatus, note?: string) {
  return apiClient.patch<SupportTicket>(`/tickets/${id}/status`, { status, note })
}

export function deleteTicket(id: string, hard = false) {
  return apiClient.delete(`/tickets/${id}`, { params: hard ? { hard: true } : {} })
}

export function listNotes(ticketId: string) {
  return apiClient.get<PaginatedResponse<TicketNote>>(`/tickets/${ticketId}/notes`)
}

export function addNote(ticketId: string, content: string, is_internal: boolean) {
  return apiClient.post<TicketNote>(`/tickets/${ticketId}/notes`, { content, is_internal })
}
