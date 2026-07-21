import Foundation
import CometChatUIKitSwift
import CometChatSDK
import CometChatCallsSDK

final class CometChatManager {
    static let shared = CometChatManager()
    private(set) var isInitialized = false
    private var pendingAuthToken: String?

    private init() {}

    func initialize(completion: @escaping (Bool) -> Void) {
        guard !isInitialized else { completion(true); return }

        guard let appID = AppConfig.cometchatAppID, !appID.isEmpty,
              let region = AppConfig.cometchatRegion else {
            print("[CometChat] Missing credentials — skipping init")
            completion(false)
            return
        }

        var builder = UIKitSettings()
            .set(appID: appID)
            .set(region: region)
            .subscribePresenceForAllUsers()
            // Without this the SDK logs in over REST but does NOT bring up the realtime
            // (websocket/XMPP) connection, so the user shows OFFLINE, presence never updates, and —
            // critically — INCOMING calls are never delivered: the call listener is registered but
            // nothing arrives. Outgoing calls still work because initiateCall is a REST call, which
            // is exactly the "outgoing works, no incoming ring ever shows on iOS" symptom. Force the
            // socket up so the device can RECEIVE.
            .autoEstablishSocketConnection(bool: true)

        if let authKey = AppConfig.cometchatAuthKey, !authKey.isEmpty {
            builder = builder.set(authKey: authKey)
        }

        // NOTE: inAppIncomingCall is intentionally NOT enabled. The app presents the incoming-call
        // UI itself (ContentView.IncomingCallHostController) via an .overFullScreen modal on the key
        // window. Letting the kit ALSO auto-present its own incoming-call screen races ours: on this
        // SwiftUI app the kit's auto-present renders nothing but still occupies the presentation
        // slot, so our modal silently fails and the ring never appears. One owner only.
        let settings = builder.build()

        CometChatUIKit.init(uiKitSettings: settings) { [weak self] result in
            DispatchQueue.main.async {
                switch result {
                case .success(let ok):
                    self?.isInitialized = ok
                    if ok {
                        // CometChatCallsSDK is an explicit pod (UIKitSwift 5.1 does not bundle it),
                        // so it needs its own init call to wire WebRTC and the calls engine.
                        let callSettings = CallAppSettingsBuilder()
                            .setAppId(appID)
                            .setRegion(region)
                            .build()
                        CometChatCalls.init(callsAppSettings: callSettings, onSuccess: { _ in
                            print("[CometChat] Calls SDK initialized")
                        }, onError: { error in
                            print("[CometChat] Calls SDK init failed: \(error?.errorDescription ?? "")")
                        })
                        if let token = self?.pendingAuthToken {
                            self?.pendingAuthToken = nil
                            self?.loginWithToken(token) { _ in }
                        }
                    }
                    completion(ok)
                case .failure(let error):
                    print("[CometChat] Init failed: \(error.localizedDescription)")
                    completion(false)
                }
            }
        }
    }

    func loginWithToken(_ authToken: String, completion: @escaping (Bool) -> Void) {
        guard !authToken.isEmpty else { completion(false); return }

        guard isInitialized else {
            pendingAuthToken = authToken
            completion(false)
            return
        }

        // Already logged in with a valid session (e.g. app relaunch restoring a cached session).
        // Still force the realtime socket up: a restored session does NOT reliably re-establish the
        // websocket on its own, so without this the relaunched app is logged in but OFFLINE and
        // cannot receive incoming calls — the exact "outgoing works, incoming never rings" bug.
        if CometChatUIKit.getLoggedInUser() != nil {
            CometChat.connect(onSuccess: {
                NSLog("[fin-call] CometChat.connect (restored session) OK")
            }, onError: { err in
                NSLog("[fin-call] CometChat.connect (restored session) FAILED: \(err.errorDescription)")
            })
            completion(true)
            return
        }

        CometChatUIKit.login(authToken: authToken) { result in
            DispatchQueue.main.async {
                switch result {
                case .success(let user):
                    print("[CometChat] Logged in: \(user.name ?? "unknown")")
                    // Belt-and-braces: explicitly bring up the realtime socket after login so the
                    // device can RECEIVE (incoming calls, presence, live messages). Safe to call even
                    // when autoEstablishSocketConnection already did it.
                    CometChat.connect(onSuccess: {
                        NSLog("[fin-call] CometChat.connect OK status=\(String(describing: CometChat.getConnectionStatus))")
                    }, onError: { err in
                        NSLog("[fin-call] CometChat.connect FAILED: \(err.errorDescription)")
                    })
                    completion(true)
                case .onError(let error):
                    print("[CometChat] Login failed: \(error.errorDescription)")
                    completion(false)
                @unknown default:
                    completion(false)
                }
            }
        }
    }

    func logout() {
        guard let user = CometChatUIKit.getLoggedInUser() else { return }
        CometChatUIKit.logout(user: user) { result in
            switch result {
            case .success:
                print("[CometChat] Logged out")
            case .onError(let error):
                print("[CometChat] Logout failed: \(error.errorDescription)")
            @unknown default:
                break
            }
        }
    }
}
