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

        if let authKey = AppConfig.cometchatAuthKey, !authKey.isEmpty {
            builder = builder.set(authKey: authKey)
        }

        let settings = builder.enable(inAppIncomingCall: true).build()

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

        // Already logged in with a valid session
        if CometChatUIKit.getLoggedInUser() != nil {
            completion(true)
            return
        }

        CometChatUIKit.login(authToken: authToken) { result in
            DispatchQueue.main.async {
                switch result {
                case .success(let user):
                    print("[CometChat] Logged in: \(user.name ?? "unknown")")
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
