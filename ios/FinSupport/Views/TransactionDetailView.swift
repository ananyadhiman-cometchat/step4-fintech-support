import SwiftUI

struct TransactionDetailView: View {
    let id: String
    @StateObject private var vm = TransactionDetailViewModel()
    @ObservedObject private var authService = AuthService.shared
    @State private var showDeleteConfirm = false
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        Group {
            if vm.isLoading {
                ScrollView { DetailSkeletonView() }
            } else if vm.errorMessage != nil {
                ErrorStateView(message: "Couldn't load this transaction.") {
                    dismiss()
                }
            } else if let tx = vm.transaction {
                detailContent(tx)
            } else {
                // Same defect as TicketDetailView: with no `else` the initial state
                // (isLoading=false / transaction=nil / errorMessage=nil) resolved to an EmptyView,
                // so the screen was blank and `.task` had no view to attach to — load() never ran.
                ScrollView { DetailSkeletonView() }
            }
        }
        .navigationTitle("Transaction")
        .navigationBarTitleDisplayMode(.inline)
        .task { vm.load(id: id) }
        .alert("Archive Transaction", isPresented: $showDeleteConfirm) {
            Button("Archive", role: .destructive) {
                Task {
                    try? await vm.delete(id: id)
                    dismiss()
                }
            }
            Button("Cancel", role: .cancel) {}
        } message: {
            Text("This transaction will be archived.")
        }
    }

    @ViewBuilder
    private func detailContent(_ tx: Transaction) -> some View {
        let user = authService.currentUser

        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                transactionCard(tx)

                if let error = vm.saveError {
                    Text(error).font(.callout).foregroundStyle(.red).padding(.horizontal)
                }

                if let user, user.canManageTransactions {
                    let nexts = tx.status.nextStatuses(for: user.role)
                    if !nexts.isEmpty {
                        VStack(alignment: .leading, spacing: 8) {
                            Text("Advance Status")
                                .font(.headline)
                                .padding(.horizontal)
                            ScrollView(.horizontal, showsIndicators: false) {
                                HStack(spacing: 10) {
                                    ForEach(nexts, id: \.rawValue) { s in
                                        Button(s.displayName) {
                                            vm.advanceStatus(id: id, to: s)
                                        }
                                        .buttonStyle(.bordered)
                                    }
                                }
                                .padding(.horizontal)
                            }
                        }
                    }

                    Button(role: .destructive) {
                        showDeleteConfirm = true
                    } label: {
                        Label("Archive Transaction", systemImage: "archivebox")
                            .frame(maxWidth: .infinity)
                    }
                    .buttonStyle(.bordered)
                    .tint(.red)
                    .padding(.horizontal)
                }
            }
            .padding(.vertical)
        }
    }

    private func transactionCard(_ tx: Transaction) -> some View {
        VStack(alignment: .leading, spacing: 16) {
            HStack {
                AsyncImage(url: URL(string: tx.imageUrl ?? "")) { img in
                    img.resizable().scaledToFill()
                } placeholder: {
                    Image(systemName: tx.type.systemImage)
                        .font(.title)
                        .foregroundStyle(.secondary)
                }
                .frame(width: 64, height: 64)
                .clipShape(RoundedRectangle(cornerRadius: 12))
                .background(Color(.systemGray5).clipShape(RoundedRectangle(cornerRadius: 12)))

                VStack(alignment: .leading, spacing: 4) {
                    Text(tx.description).font(.headline)
                    Text(tx.type.displayName).font(.subheadline).foregroundStyle(.secondary)
                }
                Spacer()
            }

            HStack {
                Text(tx.formattedAmount)
                    .font(.title2.bold())
                Spacer()
                TransactionStatusBadge(status: tx.status)
            }

            Divider()

            VStack(spacing: 10) {
                DetailRow(label: "Reference", value: tx.referenceCode)
                DetailRow(label: "Customer", value: tx.customerId)
                DetailRow(label: "Created", value: isoToDisplay(tx.createdAt))
                DetailRow(label: "Updated", value: isoToDisplay(tx.updatedAt))
            }
        }
        .padding()
        .background(Color(.systemBackground))
        .cornerRadius(14)
        .shadow(color: .black.opacity(0.06), radius: 6, y: 2)
        .padding(.horizontal)
    }

    private func isoToDisplay(_ iso: String) -> String {
        let f = ISO8601DateFormatter()
        guard let d = f.date(from: iso) else { return iso }
        let df = DateFormatter()
        df.dateStyle = .medium; df.timeStyle = .short
        return df.string(from: d)
    }
}

struct TransactionCreateView: View {
    @StateObject private var vm = TransactionCreateViewModel()
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            Form {
                Section("Transaction") {
                    TextField("Customer ID (e.g. fin-usr-001)", text: $vm.customerId)
                        .autocapitalization(.none)
                    TextField("Amount (e.g. 100.00)", text: $vm.amount)
                        .keyboardType(.decimalPad)
                    TextField("Currency (e.g. USD)", text: $vm.currency)
                        .autocapitalization(.allCharacters)
                }
                Section("Type & Description") {
                    Picker("Type", selection: $vm.type) {
                        ForEach(TransactionType.allCases, id: \.rawValue) { t in
                            Text(t.displayName).tag(t)
                        }
                    }
                    TextField("Description", text: $vm.description)
                    TextField("Reference Code", text: $vm.referenceCode)
                        .autocapitalization(.none)
                }
                if let error = vm.errorMessage {
                    Section { Text(error).foregroundStyle(.red).font(.callout) }
                }
            }
            .navigationTitle("New Transaction")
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

struct DetailRow: View {
    let label: String
    let value: String

    var body: some View {
        HStack {
            Text(label)
                .font(.subheadline)
                .foregroundStyle(.secondary)
                .frame(width: 90, alignment: .leading)
            Text(value)
                .font(.subheadline)
                .foregroundStyle(.primary)
            Spacer()
        }
    }
}
