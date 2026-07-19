import SwiftUI

struct ChatView: View {
    var body: some View {
        NavigationStack {
            EmptyStateView(
                systemImage: "message",
                title: "No conversations yet",
                subtitle: "Chat will be available once CometChat is configured.",
                actionTitle: "Start a Chat"
            ) {}
            .navigationTitle("Chat")
        }
    }
}
