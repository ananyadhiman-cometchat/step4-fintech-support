import Foundation

enum NetworkError: LocalizedError {
    case invalidURL
    case unauthorized
    case serverError(Int, String)
    case decodingError(Error)
    case noResponse

    var errorDescription: String? {
        switch self {
        case .invalidURL: return "Invalid URL"
        case .unauthorized: return "Session expired. Please log in again."
        case .serverError(_, let msg): return msg
        case .decodingError(let e): return "Data error: \(e.localizedDescription)"
        case .noResponse: return "No response from server"
        }
    }
}

final class APIClient {
    static let shared = APIClient()
    private var authToken: String?

    private init() {}

    func setToken(_ token: String?) {
        authToken = token
    }

    private func buildRequest(path: String, method: String, body: Data?) throws -> URLRequest {
        let urlString = AppConfig.apiURL + path
        guard let url = URL(string: urlString) else { throw NetworkError.invalidURL }
        var req = URLRequest(url: url)
        req.httpMethod = method
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        if let token = authToken {
            req.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        }
        req.httpBody = body
        return req
    }

    private func execute(path: String, method: String = "GET", body: [String: Any]? = nil) async throws -> Data {
        let bodyData: Data?
        if let body {
            bodyData = try JSONSerialization.data(withJSONObject: body)
        } else {
            bodyData = nil
        }
        let request = try buildRequest(path: path, method: method, body: bodyData)
        let (data, response) = try await URLSession.shared.data(for: request)
        guard let http = response as? HTTPURLResponse else { throw NetworkError.noResponse }
        if http.statusCode == 401 { throw NetworkError.unauthorized }
        guard (200...299).contains(http.statusCode) else {
            let msg = (try? JSONDecoder().decode(MessageResponse.self, from: data))?.detail
                ?? "Server error \(http.statusCode)"
            throw NetworkError.serverError(http.statusCode, msg)
        }
        return data
    }

    func request<T: Decodable>(_ path: String, method: String = "GET", body: [String: Any]? = nil) async throws -> T {
        let data = try await execute(path: path, method: method, body: body)
        do {
            return try JSONDecoder().decode(T.self, from: data)
        } catch {
            throw NetworkError.decodingError(error)
        }
    }

    func voidRequest(_ path: String, method: String, body: [String: Any]? = nil) async throws {
        _ = try await execute(path: path, method: method, body: body)
    }

    // MARK: - Auth
    func login(email: String, password: String) async throws -> AuthResponse {
        try await request("/api/auth/login", method: "POST", body: ["email": email, "password": password])
    }

    // MARK: - Tickets
    func getTickets(status: String? = nil, priority: String? = nil, page: Int = 1) async throws -> PaginatedResponse<SupportTicket> {
        var path = "/api/tickets?page=\(page)&limit=20"
        if let s = status { path += "&status=\(s)" }
        if let p = priority { path += "&priority=\(p)" }
        return try await request(path)
    }

    func getTicket(_ id: String) async throws -> SupportTicket {
        try await request("/api/tickets/\(id)")
    }

    func createTicket(title: String, description: String, category: String, priority: String,
                      linkedTransactionId: String? = nil, attachmentUrl: String? = nil) async throws -> SupportTicket {
        var body: [String: Any] = ["title": title, "description": description, "category": category, "priority": priority]
        if let txId = linkedTransactionId { body["linked_transaction_id"] = txId }
        if let url = attachmentUrl { body["attachment_url"] = url }
        return try await request("/api/tickets", method: "POST", body: body)
    }

    func updateTicket(_ id: String, fields: [String: Any]) async throws -> SupportTicket {
        try await request("/api/tickets/\(id)", method: "PATCH", body: fields)
    }

    func advanceTicketStatus(_ id: String, status: String, note: String? = nil) async throws -> SupportTicket {
        var body: [String: Any] = ["status": status]
        if let note { body["note"] = note }
        return try await request("/api/tickets/\(id)/status", method: "PATCH", body: body)
    }

    func deleteTicket(_ id: String, hard: Bool = false) async throws {
        let path = hard ? "/api/tickets/\(id)?hard=true" : "/api/tickets/\(id)"
        try await voidRequest(path, method: "DELETE")
    }

    func getTicketNotes(_ ticketId: String) async throws -> [TicketNote] {
        try await request("/api/tickets/\(ticketId)/notes")
    }

    func addTicketNote(_ ticketId: String, content: String, isInternal: Bool = false) async throws -> TicketNote {
        try await request("/api/tickets/\(ticketId)/notes", method: "POST",
                          body: ["content": content, "is_internal": isInternal])
    }

    // MARK: - Transactions
    func getTransactions(status: String? = nil, type: String? = nil, page: Int = 1) async throws -> PaginatedResponse<Transaction> {
        var path = "/api/transactions?page=\(page)&limit=20"
        if let s = status { path += "&status=\(s)" }
        if let t = type { path += "&type=\(t)" }
        return try await request(path)
    }

    func getTransaction(_ id: String) async throws -> Transaction {
        try await request("/api/transactions/\(id)")
    }

    func createTransaction(customerId: String, amount: String, currency: String, type: String,
                           description: String, referenceCode: String, imageUrl: String? = nil) async throws -> Transaction {
        var body: [String: Any] = [
            "customer_id": customerId, "amount": amount, "currency": currency,
            "type": type, "description": description, "reference_code": referenceCode
        ]
        if let url = imageUrl { body["image_url"] = url }
        return try await request("/api/transactions", method: "POST", body: body)
    }

    func updateTransaction(_ id: String, fields: [String: Any]) async throws -> Transaction {
        try await request("/api/transactions/\(id)", method: "PATCH", body: fields)
    }

    func advanceTransactionStatus(_ id: String, status: String) async throws -> Transaction {
        try await request("/api/transactions/\(id)/status", method: "PATCH", body: ["status": status])
    }

    func deleteTransaction(_ id: String) async throws {
        try await voidRequest("/api/transactions/\(id)", method: "DELETE")
    }

    // MARK: - Users
    func getUsers() async throws -> PaginatedResponse<User> {
        try await request("/api/users?limit=100")
    }

    func getUser(_ uid: String) async throws -> User {
        try await request("/api/users/\(uid)")
    }

    func createUser(name: String, email: String, role: String, password: String) async throws -> User {
        try await request("/api/users", method: "POST",
                          body: ["name": name, "email": email, "role": role, "password": password])
    }

    func updateUser(_ uid: String, fields: [String: Any]) async throws -> User {
        try await request("/api/users/\(uid)", method: "PATCH", body: fields)
    }

    func deleteUser(_ uid: String) async throws {
        try await voidRequest("/api/users/\(uid)", method: "DELETE")
    }
}
