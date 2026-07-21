import SwiftUI
import UIKit
import CometChatUIKitSwift
import CometChatSDK

struct ChatView: View {
    /// Chats = existing threads. Contacts = the directory you need to START one.
    ///
    /// With only the conversations list, a user who has never chatted sees an EMPTY screen and has
    /// no way to open a conversation — and therefore no way to place a call either, since calls are
    /// initiated from inside a conversation. Chat only ever looked working because the test harness
    /// seeded a thread out of band; a real customer could not reach support at all.
    @State private var showContacts = false

    var body: some View {
        VStack(spacing: 0) {
            Picker("", selection: $showContacts) {
                Text("Chats").tag(false)
                Text("Contacts").tag(true)
            }
            .pickerStyle(.segmented)
            .padding(.horizontal, 12)
            .padding(.vertical, 8)
            .accessibilityIdentifier("chat-pane-picker")

            if showContacts {
                ChatContactsView()
                    .accessibilityIdentifier("contacts")
            } else {
                ChatConversationsView()
                    .accessibilityIdentifier("conversations")
            }
        }
    }
}

// MARK: - Contacts wrapper — the entry point for STARTING a conversation

struct ChatContactsView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UINavigationController {
        let usersVC = CometChatUsers()
        let nav = UINavigationController(rootViewController: usersVC)

        // NB the users variant takes an OPTIONAL IndexPath, unlike the conversations one.
        _ = usersVC.set(onItemClick: { [weak nav] user, _ in
            let messagesVC = MessagesVC()
            messagesVC.user = user
            nav?.pushViewController(messagesVC, animated: true)
        })
        return nav
    }

    func updateUIViewController(_ uiViewController: UINavigationController, context: Context) {}
}

// MARK: - Conversations wrapper (UIKit → SwiftUI bridge)

struct ChatConversationsView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UINavigationController {
        let conversationsVC = CometChatConversations()
        let nav = UINavigationController(rootViewController: conversationsVC)

        conversationsVC.set(onItemClick: { [weak nav] conversation, _ in
            let messagesVC = MessagesVC()
            if let user = conversation.conversationWith as? CometChatSDK.User {
                messagesVC.user = user
            } else if let group = conversation.conversationWith as? CometChatSDK.Group {
                messagesVC.group = group
            }
            nav?.pushViewController(messagesVC, animated: true)
        })
        return nav
    }

    func updateUIViewController(_ uiViewController: UINavigationController, context: Context) {}
}
