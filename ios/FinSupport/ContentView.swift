import SwiftUI
import CometChatUIKitSwift
// CometChatCallDelegate / CometChat / Call / CometChatException live in the SDK, not the UI Kit.
import CometChatSDK

struct ContentView: View {
    @ObservedObject private var authService = AuthService.shared

    var body: some View {
        Group {
            if authService.isAuthenticated {
                // The incoming-call ring is NOT a SwiftUI child here — it is shown in its own
                // UIWindow (see IncomingCallStore). Neither a ZStack sibling of the TabView nor a
                // .fullScreenCover on it actually displays over the tab UI on iOS 26: the view is
                // built (onAppear fires) but stays invisible under the UITabBarController. A separate
                // window at alert level always wins.
                MainTabView()
                    .onAppear { IncomingCallStore.shared.arm() }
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

// MARK: - Incoming-call store (owns the call listener + the published ringing call)

// WHY A CUSTOM OVERLAY INSTEAD OF THE KIT'S CometChatIncomingCall:
// On iOS 26 the kit's `CometChatIncomingCall` view controller renders NOTHING — presented full-screen
// (or embedded) it draws an empty/transparent view, so an incoming call arrived (the delegate fired)
// but no ring ever appeared. That was the "outgoing works, no incoming toast on iOS" bug. A plain
// SwiftUI overlay we control always renders, so the call is actually visible and answerable.
//
// This store also OWNS the call listener. It is a long-lived singleton, so the listener survives any
// SwiftUI view churn (a listener held by a transient view controller can be torn down and go deaf).
// The ObjC call-delegate MUST be an NSObject (CometChatCallDelegate is an @objc protocol), but an
// NSObject that also tries to be an @Published ObservableObject does not reliably publish changes to
// SwiftUI — the delegate fired but `@Published var call` never moved the view. So the SwiftUI store
// is a PLAIN ObservableObject, and a tiny separate NSObject proxy carries the delegate callbacks into
// it. This is the split that actually updates the overlay.
final class CallListenerProxy: NSObject, CometChatCallDelegate {
    weak var store: IncomingCallStore?
    func onIncomingCallReceived(incomingCall: Call?, error: CometChatException?) {
        NSLog("[fin-call] incoming \(incomingCall?.sessionID ?? "nil")")
        DispatchQueue.main.async { if let c = incomingCall { self.store?.showRing(c) } }
    }
    func onIncomingCallCancelled(canceledCall: Call?, error: CometChatException?) {
        DispatchQueue.main.async { self.store?.hideRing() }
    }
    func onOutgoingCallRejected(rejectedCall: Call?, error: CometChatException?) {
        DispatchQueue.main.async { self.store?.hideRing() }
    }
    func onCallEndedMessageReceived(endedCall: Call?, error: CometChatException?) {
        DispatchQueue.main.async { self.store?.hideRing() }
    }
}

final class IncomingCallStore: ObservableObject {
    static let shared = IncomingCallStore()

    private let listenerID = "fin-incoming-call-store"
    private let proxy = CallListenerProxy()
    private var readyTimer: Timer?
    private var armed = false
    // The ring is a UIHostingController of our OWN SwiftUI view, presented modally on the top-most
    // controller. (The kit's CometChatIncomingCall renders empty on iOS 26; a ZStack sibling / a
    // .fullScreenCover on the TabView build but never display; a separate UIWindow also stayed
    // invisible. A modal of our own content is what actually shows.)
    private var ringVC: UIViewController?

    /// Register the call listener once a CometChat session exists. A listener added before the async
    /// init/login completes is dead (never invoked), so poll until there is a logged-in user.
    func arm() {
        guard !armed else { return }
        proxy.store = self
        readyTimer?.invalidate()
        readyTimer = Timer.scheduledTimer(withTimeInterval: 1.0, repeats: true) { [weak self] t in
            guard let self, CometChat.getLoggedInUser() != nil else { return }
            t.invalidate()
            CometChat.addCallListener(self.listenerID, self.proxy)
            self.armed = true
            NSLog("[fin-call] listener armed for \(CometChat.getLoggedInUser()?.uid ?? "?")")
        }
    }

    // MARK: - Ring window

    private var ringHost: UIHostingController<IncomingCallRingView>?

    func showRing(_ call: Call) {
        guard ringHost == nil else { return }
        let scenes = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }
        let windows = scenes.flatMap { $0.windows }
        guard let window = windows.first(where: { $0.isKeyWindow }) ?? windows.first,
              let root = window.rootViewController else {
            NSLog("[fin-call] showRing: no window/root"); return
        }
        // Embed the ring with PROPER view-controller containment on the window's root VC.
        // A UIHostingController's view added as a bare subview (no addChild) never runs its SwiftUI
        // render pass, so it stays transparent — which is why every earlier attempt "presented" but
        // showed nothing. addChild + didMove connects the render lifecycle; adding it on top of the
        // root's view (over the TabView) makes it the front-most, full-screen layer.
        let host = UIHostingController(rootView: IncomingCallRingView(call: call))
        host.view.backgroundColor = .clear
        root.addChild(host)
        host.view.frame = root.view.bounds
        host.view.autoresizingMask = [.flexibleWidth, .flexibleHeight]
        root.view.addSubview(host.view)
        root.view.bringSubviewToFront(host.view)
        host.didMove(toParent: root)
        ringHost = host
        NSLog("[fin-call] ring embedded on \(type(of: root))")
    }

    func hideRing() {
        guard let host = ringHost else { return }
        host.willMove(toParent: nil)
        host.view.removeFromSuperview()
        host.removeFromParent()
        ringHost = nil
    }

    // MARK: - Call actions

    func accept(_ call: Call) {
        guard let sid = call.sessionID else { hideRing(); return }
        CometChat.acceptCall(sessionID: sid, onSuccess: { _ in
            DispatchQueue.main.async {
                self.hideRing()
                IncomingCallStore.presentOngoing(sessionID: sid)
            }
        }, onError: { err in
            NSLog("[fin-call] acceptCall failed: \(err?.errorDescription ?? "?")")
            DispatchQueue.main.async { self.hideRing() }
        })
    }

    func decline(_ call: Call) {
        if let sid = call.sessionID {
            CometChat.rejectCall(sessionID: sid, status: .rejected, onSuccess: { _ in }, onError: { _ in })
        }
        hideRing()
    }

    /// Present the kit's ongoing-call surface on the key window after accept.
    static func presentOngoing(sessionID: String) {
        let vc = CometChatOngoingCall().set(sessionId: sessionID)
        vc.modalPresentationStyle = .overFullScreen
        topViewController()?.present(vc, animated: true)
    }

    static func topViewController() -> UIViewController? {
        let scenes = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }
        let keyWindow = scenes.flatMap { $0.windows }.first(where: { $0.isKeyWindow })
            ?? scenes.first?.windows.first
        var top = keyWindow?.rootViewController
        while let presented = top?.presentedViewController { top = presented }
        return top
    }
}

// MARK: - Custom SwiftUI incoming-call ring

struct IncomingCallRingView: View {
    let call: Call
    private var store: IncomingCallStore { .shared }

    var body: some View {
        let caller = call.callInitiator as? CometChatSDK.User
        ZStack {
            Color.black.opacity(0.95).ignoresSafeArea()
            VStack(spacing: 20) {
                Spacer()
                avatar(url: caller?.avatar)
                Text(caller?.name ?? "Unknown caller")
                    .font(.system(size: 30, weight: .bold))
                    .foregroundColor(.white)
                Text(call.callType == .audio ? "Incoming voice call" : "Incoming video call")
                    .font(.system(size: 16))
                    .foregroundColor(.white.opacity(0.75))
                Spacer()
                HStack(spacing: 70) {
                    callButton("phone.down.fill", .red, label: "Decline") { store.decline(call) }
                        .accessibilityIdentifier("decline-call")
                    callButton("phone.fill", .green, label: "Accept") { store.accept(call) }
                        .accessibilityIdentifier("accept-call")
                }
                Spacer().frame(height: 70)
            }
        }
    }

    private func avatar(url: String?) -> some View {
        Group {
            if let s = url, let u = URL(string: s) {
                AsyncImage(url: u) { img in img.resizable().scaledToFill() }
                    placeholder: { Circle().fill(Color.gray.opacity(0.4)) }
            } else {
                Circle().fill(Color.gray.opacity(0.4))
            }
        }
        .frame(width: 128, height: 128)
        .clipShape(Circle())
        .overlay(Circle().stroke(Color.white.opacity(0.25), lineWidth: 2))
    }

    private func callButton(_ system: String, _ color: Color, label: String,
                            action: @escaping () -> Void) -> some View {
        VStack(spacing: 8) {
            Button(action: action) {
                Image(systemName: system)
                    .font(.system(size: 28, weight: .semibold))
                    .foregroundColor(.white)
                    .frame(width: 72, height: 72)
                    .background(Circle().fill(color))
            }
            Text(label).font(.system(size: 13)).foregroundColor(.white.opacity(0.8))
        }
    }
}
