export type Role = 'admin' | 'manager' | 'agent' | 'customer' | 'guest'

export type TicketStatus =
  | 'open'
  | 'assigned'
  | 'in_progress'
  | 'pending_review'
  | 'resolved'
  | 'closed'
  | 'cancelled'

export type TicketCategory =
  | 'account_access'
  | 'transaction_dispute'
  | 'fraud_report'
  | 'product_inquiry'
  | 'other'

export type TicketPriority = 'low' | 'medium' | 'high' | 'critical'

export type TransactionStatus =
  | 'pending'
  | 'processing'
  | 'completed'
  | 'refunded'
  | 'failed'

export type TransactionType = 'debit' | 'credit' | 'refund' | 'transfer'

export interface User {
  uid: string
  name: string
  email: string
  role: Role
  avatar_url?: string
}

export interface SupportTicket {
  id: string
  title: string
  description: string
  category: TicketCategory
  priority: TicketPriority
  status: TicketStatus
  customer_id: string
  assigned_agent_id?: string
  linked_transaction_id?: string
  attachment_url?: string
  created_at: string
  updated_at: string
  customer?: User
  assigned_agent?: User
  linked_transaction?: Transaction
}

export interface Transaction {
  id: string
  customer_id: string
  amount: string
  currency: string
  type: TransactionType
  status: TransactionStatus
  description: string
  reference_code: string
  image_url?: string
  created_at: string
  updated_at: string
  customer?: User
}

export interface TicketNote {
  id: string
  ticket_id: string
  content: string
  is_internal: boolean
  author_id: string
  author?: User
  created_at: string
}

export interface PaginatedResponse<T> {
  data: T[]
  pagination: {
    page: number
    limit: number
    total: number
  }
}

export interface AuthResponse {
  token: string
  cometchat_auth_token: string
  user: User
}

export interface CreateTicketPayload {
  title: string
  description: string
  category: TicketCategory
  priority: TicketPriority
  linked_transaction_id?: string
  attachment_url?: string
}

export interface CreateTransactionPayload {
  customer_id: string
  amount: string
  currency: string
  type: TransactionType
  description: string
  reference_code: string
  image_url?: string
}

export interface CreateUserPayload {
  name: string
  email: string
  password: string
  role: Role
  avatar_url?: string
}
