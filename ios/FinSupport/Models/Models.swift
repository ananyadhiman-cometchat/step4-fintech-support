import Foundation

// MARK: - User

struct User: Codable, Identifiable, Equatable {
    let id: String
    let name: String
    // OPTIONAL by contract: the auth response is {uid,name,role,avatar_url} with NO email (spec §REST),
    // while /api/users DOES include it. Declaring this non-optional made every login fail to decode
    // ("The data couldn't be read because it is missing"). Android models the same split correctly via a
    // separate UserSummary for auth.
    let email: String?
    let role: UserRole
    let avatarUrl: String?

    enum CodingKeys: String, CodingKey {
        case id = "uid"
        case name, email, role
        case avatarUrl = "avatar_url"
    }

    var canSeeAllTickets: Bool { role == .manager || role == .admin }
    var canManageTransactions: Bool { role == .manager || role == .admin }
    var canManageUsers: Bool { role == .admin }
    var canAdvanceTicketStatus: Bool { role == .agent || role == .manager || role == .admin }
    var canCreateTransaction: Bool { role == .manager || role == .admin }
    var canCreateTicket: Bool { role == .customer || role == .manager || role == .admin }
}

enum UserRole: String, Codable, CaseIterable {
    case admin, manager, agent, customer, guest

    var displayName: String { rawValue.capitalized }
}

// MARK: - SupportTicket

struct SupportTicket: Codable, Identifiable, Equatable {
    let id: String
    let title: String
    let description: String
    let category: TicketCategory
    let priority: TicketPriority
    var status: TicketStatus
    let customerId: String
    var assignedAgentId: String?
    var linkedTransactionId: String?
    var attachmentUrl: String?
    let createdAt: String
    var updatedAt: String

    enum CodingKeys: String, CodingKey {
        case id, title, description, category, priority, status
        case customerId = "customer_id"
        case assignedAgentId = "assigned_agent_id"
        case linkedTransactionId = "linked_transaction_id"
        case attachmentUrl = "attachment_url"
        case createdAt = "created_at"
        case updatedAt = "updated_at"
    }
}

enum TicketCategory: String, Codable, CaseIterable {
    case accountAccess = "account_access"
    case transactionDispute = "transaction_dispute"
    case fraudReport = "fraud_report"
    case productInquiry = "product_inquiry"
    case other

    var displayName: String {
        switch self {
        case .accountAccess: return "Account Access"
        case .transactionDispute: return "Transaction Dispute"
        case .fraudReport: return "Fraud Report"
        case .productInquiry: return "Product Inquiry"
        case .other: return "Other"
        }
    }
}

enum TicketPriority: String, Codable, CaseIterable {
    case low, medium, high, critical

    var displayName: String { rawValue.capitalized }
}

enum TicketStatus: String, Codable, CaseIterable {
    case open
    case assigned
    case inProgress = "in_progress"
    case pendingReview = "pending_review"
    case resolved
    case closed
    case cancelled

    var displayName: String {
        switch self {
        case .open: return "Open"
        case .assigned: return "Assigned"
        case .inProgress: return "In Progress"
        case .pendingReview: return "Pending Review"
        case .resolved: return "Resolved"
        case .closed: return "Closed"
        case .cancelled: return "Cancelled"
        }
    }

    func nextStatuses(for role: UserRole) -> [TicketStatus] {
        switch self {
        case .open:
            if role == .manager || role == .admin { return [.assigned, .cancelled] }
            if role == .customer { return [.cancelled] }
            return []
        case .assigned:
            if role == .agent || role == .manager || role == .admin { return [.inProgress] }
            if role == .customer { return [.cancelled] }
            return []
        case .inProgress:
            if role == .agent || role == .manager || role == .admin { return [.pendingReview] }
            if role == .customer { return [.cancelled] }
            return []
        case .pendingReview:
            if role == .manager || role == .admin { return [.resolved, .inProgress] }
            return []
        case .resolved:
            if role == .customer { return [.inProgress] }
            if role == .manager || role == .admin { return [.closed] }
            return []
        case .closed, .cancelled:
            return []
        }
    }
}

// MARK: - Transaction

struct Transaction: Codable, Identifiable, Equatable {
    let id: String
    let customerId: String
    let amount: String
    let currency: String
    let type: TransactionType
    var status: TransactionStatus
    let description: String
    let referenceCode: String
    let imageUrl: String?
    let createdAt: String
    var updatedAt: String

    enum CodingKeys: String, CodingKey {
        case id, amount, currency, type, status, description
        case customerId = "customer_id"
        case referenceCode = "reference_code"
        case imageUrl = "image_url"
        case createdAt = "created_at"
        case updatedAt = "updated_at"
    }

    var formattedAmount: String {
        let num = Double(amount) ?? 0
        return String(format: "%@ %.2f", currency, num)
    }
}

enum TransactionType: String, Codable, CaseIterable {
    case debit, credit, refund, transfer

    var displayName: String { rawValue.capitalized }

    var systemImage: String {
        switch self {
        case .debit: return "arrow.down.circle"
        case .credit: return "arrow.up.circle"
        case .refund: return "arrow.uturn.left.circle"
        case .transfer: return "arrow.left.arrow.right.circle"
        }
    }
}

enum TransactionStatus: String, Codable, CaseIterable {
    case pending, processing, completed, refunded, failed

    var displayName: String { rawValue.capitalized }

    func nextStatuses(for role: UserRole) -> [TransactionStatus] {
        guard role == .manager || role == .admin else { return [] }
        switch self {
        case .pending: return [.processing, .failed]
        case .processing: return [.completed, .failed]
        case .completed: return role == .admin ? [.refunded] : []
        case .refunded, .failed: return []
        }
    }
}

// MARK: - TicketNote

struct TicketNote: Codable, Identifiable, Equatable {
    let id: String
    let content: String
    let isInternal: Bool
    let authorId: String?
    let createdAt: String

    enum CodingKeys: String, CodingKey {
        case id, content
        case isInternal = "is_internal"
        case authorId = "author_id"
        case createdAt = "created_at"
    }
}

// MARK: - API Envelopes

struct AuthResponse: Codable {
    let token: String
    let cometchatAuthToken: String?
    let user: User

    enum CodingKeys: String, CodingKey {
        case token, user
        case cometchatAuthToken = "cometchat_auth_token"
    }
}

struct PaginatedResponse<T: Codable>: Codable {
    let data: [T]
    let pagination: Pagination
}

struct Pagination: Codable {
    let page: Int
    let limit: Int
    let total: Int
}

struct MessageResponse: Codable {
    let detail: String?
    let message: String?
}
