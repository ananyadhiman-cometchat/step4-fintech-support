import Foundation

enum AppConfig {
    static let apiURL: String = {
        (Bundle.main.infoDictionary?["API_BASE_URL"] as? String)
            .flatMap { $0.isEmpty ? nil : $0 }
            ?? "http://localhost:8080"
    }()

    static let enableDemoLogins: Bool = {
        let v = Bundle.main.infoDictionary?["ENABLE_DEMO_LOGINS"] as? String ?? "YES"
        return v == "YES" || v == "true" || v == "1"
    }()

    static let demoAccounts: [(role: String, email: String, password: String)] = [
        (role: "Customer", email: "alice@fin.io",       password: "Fin@seed2026!"),
        (role: "Agent",    email: "bob.agent@fin.io",   password: "Fin@seed2026!"),
        (role: "Manager",  email: "carol.mgr@fin.io",   password: "Fin@seed2026!"),
        (role: "Admin",    email: "admin@fin.io",       password: "Fin@seed2026!"),
        (role: "Guest",    email: "eve.guest@fin.io",   password: "Fin@seed2026!")
    ]
}
