import Foundation
import Combine

final class AuthService: ObservableObject {
    static let shared = AuthService()

    @Published var currentUser: User?
    @Published var isAuthenticated = false

    private let tokenKey = "fin_auth_token"
    private let userKey = "fin_current_user"
    private let cometchatTokenKey = "fin_cometchat_auth_token"

    private init() {
        restoreSession()
    }

    var cometchatAuthToken: String? {
        UserDefaults.standard.string(forKey: cometchatTokenKey)
    }

    func saveSession(_ response: AuthResponse) {
        UserDefaults.standard.set(response.token, forKey: tokenKey)
        if let data = try? JSONEncoder().encode(response.user) {
            UserDefaults.standard.set(data, forKey: userKey)
        }
        if let ccToken = response.cometchatAuthToken, !ccToken.isEmpty {
            UserDefaults.standard.set(ccToken, forKey: cometchatTokenKey)
            CometChatManager.shared.loginWithToken(ccToken) { _ in }
        }
        APIClient.shared.setToken(response.token)
        currentUser = response.user
        isAuthenticated = true
    }

    func clearSession() {
        UserDefaults.standard.removeObject(forKey: tokenKey)
        UserDefaults.standard.removeObject(forKey: userKey)
        UserDefaults.standard.removeObject(forKey: cometchatTokenKey)
        APIClient.shared.setToken(nil)
        CometChatManager.shared.logout()
        currentUser = nil
        isAuthenticated = false
    }

    private func restoreSession() {
        guard
            let token = UserDefaults.standard.string(forKey: tokenKey),
            let data = UserDefaults.standard.data(forKey: userKey),
            let user = try? JSONDecoder().decode(User.self, from: data)
        else { return }
        APIClient.shared.setToken(token)
        currentUser = user
        isAuthenticated = true
        // CometChat re-login happens in FinSupportApp.init() after SDK initializes
    }
}
