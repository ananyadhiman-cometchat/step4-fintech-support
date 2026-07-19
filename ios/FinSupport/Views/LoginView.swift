import SwiftUI

struct LoginView: View {
    @StateObject private var vm = AuthViewModel()

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 32) {
                    headerSection
                    formSection
                    if AppConfig.enableDemoLogins {
                        demoAccountsSection
                    }
                }
                .padding(.horizontal, 24)
                .padding(.vertical, 40)
            }
        }
    }

    private var headerSection: some View {
        VStack(spacing: 8) {
            Image(systemName: "creditcard.fill")
                .font(.system(size: 56))
                .foregroundStyle(.blue)
            Text("Welcome Back")
                .font(.largeTitle.bold())
            Text("Sign in to Fintech Support")
                .font(.subheadline)
                .foregroundStyle(.secondary)
        }
    }

    private var formSection: some View {
        VStack(spacing: 16) {
            VStack(alignment: .leading, spacing: 6) {
                Text("Email")
                    .font(.caption.weight(.medium))
                    .foregroundStyle(.secondary)
                TextField("Enter your email", text: $vm.email)
                    .textContentType(.emailAddress)
                    .keyboardType(.emailAddress)
                    .autocapitalization(.none)
                    .padding(12)
                    .background(Color(.systemGray6))
                    .cornerRadius(10)
                    .accessibilityIdentifier("email-input")
            }

            VStack(alignment: .leading, spacing: 6) {
                Text("Password")
                    .font(.caption.weight(.medium))
                    .foregroundStyle(.secondary)
                SecureField("Enter your password", text: $vm.password)
                    .textContentType(.password)
                    .padding(12)
                    .background(Color(.systemGray6))
                    .cornerRadius(10)
                    .accessibilityIdentifier("password-input")
            }

            if let errorMessage = vm.errorMessage {
                Text(errorMessage)
                    .font(.callout)
                    .foregroundStyle(.red)
                    .frame(maxWidth: .infinity, alignment: .leading)
            }

            Button {
                vm.login()
            } label: {
                Group {
                    if vm.isLoading {
                        ProgressView()
                    } else {
                        Text("Sign In").font(.headline)
                    }
                }
                .frame(maxWidth: .infinity)
                .padding(.vertical, 14)
            }
            .buttonStyle(.borderedProminent)
            .disabled(vm.isLoading)
            .accessibilityIdentifier("login-submit")
        }
    }

    private var demoAccountsSection: some View {
        VStack(spacing: 12) {
            HStack {
                Rectangle().fill(Color(.systemGray4)).frame(height: 1)
                Text("Demo Accounts")
                    .font(.caption)
                    .foregroundStyle(.secondary)
                    .fixedSize()
                Rectangle().fill(Color(.systemGray4)).frame(height: 1)
            }
            LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 3), spacing: 8) {
                ForEach(AppConfig.demoAccounts, id: \.role) { account in
                    Button(account.role) {
                        vm.fillDemo(email: account.email, password: account.password)
                    }
                    .font(.caption.weight(.medium))
                    .padding(.horizontal, 10)
                    .padding(.vertical, 8)
                    .frame(maxWidth: .infinity)
                    .background(Color(.systemGray6))
                    .foregroundStyle(.primary)
                    .cornerRadius(8)
                    .accessibilityIdentifier("demo-fill-\(account.role.lowercased())")
                }
            }
        }
    }
}
