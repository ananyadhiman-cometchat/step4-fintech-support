import Foundation

final class AuthViewModel: ObservableObject {
    @Published var email = ""
    @Published var password = ""
    @Published var isLoading = false
    @Published var errorMessage: String?

    func login() {
        guard !email.isEmpty, !password.isEmpty else {
            errorMessage = "Email and password are required."
            return
        }
        isLoading = true
        errorMessage = nil
        Task {
            do {
                let response = try await APIClient.shared.login(email: email, password: password)
                await MainActor.run {
                    AuthService.shared.saveSession(response)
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

    func fillDemo(email: String, password: String) {
        self.email = email
        self.password = password
    }
}
