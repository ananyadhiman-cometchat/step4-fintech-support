import SwiftUI
import CometChatUIKitSwift

struct ContentView: View {
    @ObservedObject private var authService = AuthService.shared

    var body: some View {
        ZStack {
            if authService.isAuthenticated {
                MainTabView()
            } else {
                LoginView()
            }
            // Foreground incoming-call overlay (handles calls when app is active)
            IncomingCallView()
        }
    }
}

struct MainTabView: View {
    @ObservedObject private var authService = AuthService.shared

    var body: some View {
        TabView {
            DashboardView()
                .tabItem { Label("Home", systemImage: "house") }

            TicketListView()
                .tabItem { Label("Tickets", systemImage: "ticket") }

            TransactionListView()
                .tabItem { Label("Transactions", systemImage: "creditcard") }

            ChatView()
                .tabItem { Label("Chat", systemImage: "message") }

            ProfileView()
                .tabItem { Label("Profile", systemImage: "person") }
        }
    }
}

// MARK: - Foreground incoming-call host

struct IncomingCallView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> CometChatIncomingCall {
        CometChatIncomingCall()
    }
    func updateUIViewController(_ uiViewController: CometChatIncomingCall, context: Context) {}
}
