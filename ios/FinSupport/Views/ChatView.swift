import SwiftUI
import UIKit
import CometChatUIKitSwift
import CometChatSDK

struct ChatView: View {
    var body: some View {
        ChatConversationsView()
            .accessibilityIdentifier("conversations")
            .ignoresSafeArea()
    }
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
