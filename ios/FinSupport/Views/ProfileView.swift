import SwiftUI

struct ProfileView: View {
    @ObservedObject private var authService = AuthService.shared
    @State private var showLogoutConfirm = false

    var body: some View {
        NavigationStack {
            List {
                if let user = authService.currentUser {
                    Section {
                        HStack(spacing: 16) {
                            AsyncImage(url: URL(string: user.avatarUrl ?? "")) { img in
                                img.resizable().scaledToFill()
                            } placeholder: {
                                Image(systemName: "person.circle.fill")
                                    .font(.system(size: 52))
                                    .foregroundStyle(.secondary)
                            }
                            .frame(width: 64, height: 64)
                            .clipShape(Circle())

                            VStack(alignment: .leading, spacing: 4) {
                                Text(user.name).font(.headline)
                                if let email = user.email {   // absent on the auth-response user
                                    Text(email).font(.subheadline).foregroundStyle(.secondary)
                                }
                                Text(user.role.displayName)
                                    .font(.caption.weight(.semibold))
                                    .padding(.horizontal, 8).padding(.vertical, 3)
                                    .background(Color.blue.opacity(0.12))
                                    .foregroundStyle(.blue)
                                    .clipShape(Capsule())
                            }
                        }
                        .padding(.vertical, 6)
                    }

                    Section("Account") {
                        DetailRow(label: "UID", value: user.id)
                        DetailRow(label: "Role", value: user.role.displayName)
                    }

                    if authService.currentUser?.canManageUsers == true {
                        Section("Admin") {
                            NavigationLink("Manage Users") {
                                UserListView()
                            }
                        }
                    }
                }

                Section {
                    Button(role: .destructive) {
                        showLogoutConfirm = true
                    } label: {
                        HStack {
                            Image(systemName: "arrow.right.square")
                            Text("Sign Out")
                        }
                    }
                }
            }
            .navigationTitle("Profile")
            .alert("Sign Out", isPresented: $showLogoutConfirm) {
                Button("Sign Out", role: .destructive) { authService.clearSession() }
                Button("Cancel", role: .cancel) {}
            } message: {
                Text("You will be signed out of your account.")
            }
        }
    }
}

struct UserListView: View {
    @StateObject private var vm = UserViewModel()
    @State private var showCreate = false

    var body: some View {
        Group {
            if vm.isLoading {
                List {
                    ForEach(0..<3, id: \.self) { _ in UserSkeletonRow().listRowSeparator(.hidden) }
                }
            } else if vm.errorMessage != nil {
                ErrorStateView(message: "Couldn't load users.") { vm.load() }
            } else if vm.filtered.isEmpty {
                EmptyStateView(systemImage: "person.2", title: "No users found")
            } else {
                List(vm.filtered) { user in
                    UserRowView(user: user) {
                        Task {
                            try? await vm.deleteUser(user.id)
                            vm.load()
                        }
                    }
                }
                .searchable(text: $vm.searchText, prompt: "Search by name or email")
                .refreshable { vm.load() }
            }
        }
        .navigationTitle("Users")
        .toolbar {
            ToolbarItem(placement: .navigationBarTrailing) {
                Button { showCreate = true } label: { Image(systemName: "plus") }
            }
        }
        .task { vm.load() }
        .sheet(isPresented: $showCreate, onDismiss: { vm.load() }) {
            UserCreateView()
        }
    }
}

struct UserRowView: View {
    let user: User
    let onArchive: () -> Void

    var body: some View {
        HStack(spacing: 12) {
            AsyncImage(url: URL(string: user.avatarUrl ?? "")) { img in
                img.resizable().scaledToFill()
            } placeholder: {
                Image(systemName: "person.circle.fill")
                    .font(.title)
                    .foregroundStyle(.secondary)
            }
            .frame(width: 44, height: 44)
            .clipShape(Circle())

            VStack(alignment: .leading, spacing: 3) {
                Text(user.name).font(.subheadline.weight(.medium))
                if let email = user.email {   // absent on the auth-response user
                    Text(email).font(.caption).foregroundStyle(.secondary)
                }
            }
            Spacer()
            Text(user.role.displayName)
                .font(.caption2.weight(.semibold))
                .padding(.horizontal, 6).padding(.vertical, 3)
                .background(Color.blue.opacity(0.1))
                .foregroundStyle(.blue)
                .clipShape(Capsule())
        }
        .swipeActions(edge: .trailing) {
            Button(role: .destructive, action: onArchive) {
                Label("Archive", systemImage: "archivebox")
            }
        }
    }
}

struct UserCreateView: View {
    @StateObject private var vm = UserCreateViewModel()
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            Form {
                Section("User Details") {
                    TextField("Full Name", text: $vm.name)
                    TextField("Email", text: $vm.email)
                        .keyboardType(.emailAddress)
                        .autocapitalization(.none)
                    SecureField("Password", text: $vm.password)
                }
                Section("Role") {
                    Picker("Role", selection: $vm.role) {
                        ForEach(UserRole.allCases, id: \.rawValue) { r in
                            Text(r.displayName).tag(r)
                        }
                    }
                }
                if let error = vm.errorMessage {
                    Section { Text(error).foregroundStyle(.red).font(.callout) }
                }
            }
            .navigationTitle("New User")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar(content: formToolbar)
            .onChange(of: vm.created) {
                if vm.created != nil { dismiss() }
            }
        }
    }

    @ToolbarContentBuilder
    private func formToolbar() -> some ToolbarContent {
        ToolbarItem(placement: .topBarLeading) {
            Button("Cancel") { dismiss() }
        }
        ToolbarItem(placement: .topBarTrailing) {
            Button("Create") { vm.submit() }
                .disabled(vm.isSubmitting || !vm.isValid)
        }
    }
}
