import SwiftUI

struct ContentView: View {
    @ObservedObject private var authService = AuthService.shared

    var body: some View {
        if authService.isAuthenticated {
            MainTabView()
        } else {
            LoginView()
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
