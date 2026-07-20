import SwiftUI

@main
struct FinSupportApp: App {
    init() {
        CometChatManager.shared.initialize { success in
            guard success else { return }
            // Re-login to CometChat when the app restarts with an existing session
            if let token = AuthService.shared.cometchatAuthToken, !token.isEmpty {
                CometChatManager.shared.loginWithToken(token) { _ in }
            }
        }
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
