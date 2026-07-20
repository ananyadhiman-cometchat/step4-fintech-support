import SwiftUI
import CometChatUIKitSwift
// CometChatCallDelegate / CometChat / Call / CometChatException live in the SDK, not the UI Kit.
import CometChatSDK

struct ContentView: View {
    @ObservedObject private var authService = AuthService.shared

    var body: some View {
        ZStack {
            if authService.isAuthenticated {
                MainTabView()
                // Foreground incoming-call overlay — ONLY inside the authenticated tree.
                //
                // Mounted unconditionally (outside this branch) it also renders over LoginView, where
                // it showed a stale call banner and dimmed/blocked the whole sign-in form: the fields
                // were unreachable and Maestro reported "element temporarily unavailable due to
                // loading state". A logged-out user has no CometChat session and cannot receive a
                // call, so the overlay has nothing to do there — and full-screen it intercepts touches.
                IncomingCallView()
            } else {
                LoginView()
            }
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

// Hosting `CometChatIncomingCall()` directly hits THREE stacked defects:
//
//  (a) Full-screen, it INTERCEPTS EVERY TOUCH — the app looks alive but nothing is tappable.
//      Fix: a passthrough container whose hitTest only claims points landing on a real subview.
//  (b) On iOS 26 the kit renders a PHANTOM empty banner at mount with no call behind it (an avatar
//      placeholder + accept/decline over a dimmed screen). Fix: keep the host HIDDEN until a real
//      onIncomingCallReceived arrives, and re-hide on cancel/reject/end.
//  (c) A listener registered before the ASYNC CometChatUIKit.init completes is DEAD, so a genuine
//      incoming call would show nothing. Fix: register only once a logged-in user exists.
//
// SDK callbacks are not guaranteed on the main thread, and mutating UIKit off-main crashes, so every
// handler hops to main.

/// Only real controls capture touches; empty areas fall through to the app beneath.
final class PassthroughView: UIView {
    override func hitTest(_ point: CGPoint, with event: UIEvent?) -> UIView? {
        let hit = super.hitTest(point, with: event)
        return hit === self ? nil : hit
    }
}

final class IncomingCallHostController: UIViewController, CometChatCallDelegate {
    private let callVC = CometChatIncomingCall()
    private let listenerID = "fin-incoming-call-host"
    private var readyTimer: Timer?

    override func loadView() { view = PassthroughView() }

    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = .clear
        addChild(callVC)
        callVC.view.frame = view.bounds
        callVC.view.autoresizingMask = [.flexibleWidth, .flexibleHeight]
        callVC.view.backgroundColor = .clear
        view.addSubview(callVC.view)
        callVC.didMove(toParent: self)
        view.isHidden = true                        // (b) nothing shown until a REAL call
        waitForLoginThenListen()                    // (c) never register pre-init
    }

    private func waitForLoginThenListen() {
        readyTimer = Timer.scheduledTimer(withTimeInterval: 1.0, repeats: true) { [weak self] t in
            guard CometChat.getLoggedInUser() != nil else { return }
            t.invalidate()
            guard let self else { return }
            CometChat.addCallListener(self.listenerID, self)
        }
    }

    private func setHidden(_ hidden: Bool) {
        DispatchQueue.main.async { [weak self] in self?.view.isHidden = hidden }
    }

    func onIncomingCallReceived(incomingCall: Call?, error: CometChatException?) { setHidden(false) }
    func onIncomingCallCancelled(canceledCall: Call?, error: CometChatException?) { setHidden(true) }
    func onOutgoingCallRejected(rejectedCall: Call?, error: CometChatException?) { setHidden(true) }
    func onCallEndedMessageReceived(endedCall: Call?, error: CometChatException?) { setHidden(true) }

    deinit {
        readyTimer?.invalidate()
        CometChat.removeCallListener(listenerID)
    }
}

struct IncomingCallView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> IncomingCallHostController {
        IncomingCallHostController()
    }
    func updateUIViewController(_ uiViewController: IncomingCallHostController, context: Context) {}
}
