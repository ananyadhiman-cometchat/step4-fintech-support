import Foundation

final class UserViewModel: ObservableObject {
    @Published var users: [User] = []
    @Published var isLoading = false
    @Published var errorMessage: String?
    @Published var searchText = ""

    var filtered: [User] {
        guard !searchText.isEmpty else { return users }
        return users.filter {
            $0.name.localizedCaseInsensitiveContains(searchText) ||
            ($0.email ?? "").localizedCaseInsensitiveContains(searchText)
        }
    }

    func load() {
        isLoading = true
        errorMessage = nil
        Task {
            do {
                let result = try await APIClient.shared.getUsers()
                await MainActor.run {
                    self.users = result.data
                    self.isLoading = false
                }
            } catch {
                await MainActor.run {
                    self.errorMessage = error.localizedDescription
                    self.isLoading = false
                }
            }
        }
    }

    func deleteUser(_ uid: String) async throws {
        try await APIClient.shared.deleteUser(uid)
    }
}

final class UserCreateViewModel: ObservableObject {
    @Published var name = ""
    @Published var email = ""
    @Published var role: UserRole = .agent
    @Published var password = "Fin@seed2026!"
    @Published var isSubmitting = false
    @Published var errorMessage: String?
    @Published var created: User?

    var isValid: Bool { !name.isEmpty && !email.isEmpty && !password.isEmpty }

    func submit() {
        guard isValid else { errorMessage = "Name, email and password are required."; return }
        isSubmitting = true
        errorMessage = nil
        Task {
            do {
                let user = try await APIClient.shared.createUser(
                    name: name, email: email, role: role.rawValue, password: password
                )
                await MainActor.run {
                    self.created = user
                    self.isSubmitting = false
                }
            } catch {
                await MainActor.run {
                    self.errorMessage = error.localizedDescription
                    self.isSubmitting = false
                }
            }
        }
    }
}
