import SwiftUI

struct TransactionListView: View {
    @StateObject private var vm = TransactionViewModel()
    @ObservedObject private var authService = AuthService.shared
    @State private var showCreate = false
    @State private var showFilters = false
    @State private var filterStatus: TransactionStatus? = nil
    @State private var filterType: TransactionType? = nil

    var body: some View {
        NavigationStack {
            Group {
                if vm.isLoading {
                    List {
                        ForEach(0..<3, id: \.self) { _ in
                            TransactionSkeletonRow().listRowSeparator(.hidden)
                        }
                    }
                    .listStyle(.plain)
                } else if vm.errorMessage != nil {
                    ErrorStateView(message: "Couldn't load transactions.") { vm.load() }
                } else if vm.transactions.isEmpty {
                    EmptyStateView(
                        systemImage: "creditcard",
                        title: "No transactions found",
                        actionTitle: "Contact Support"
                    ) {}
                } else {
                    List {
                        if filterStatus != nil || filterType != nil {
                            Button("Clear Filters") {
                                filterStatus = nil; filterType = nil
                                vm.applyFilters(status: nil, type: nil)
                            }
                            .font(.caption).foregroundStyle(.blue)
                        }
                        ForEach(vm.transactions) { tx in
                            NavigationLink(destination: TransactionDetailView(id: tx.id)) {
                                TransactionRowView(transaction: tx)
                            }
                        }
                    }
                    .listStyle(.plain)
                    .refreshable { vm.load() }
                }
            }
            .navigationTitle("Transactions")
            .toolbar {
                ToolbarItem(placement: .navigationBarTrailing) {
                    HStack(spacing: 12) {
                        Button { showFilters = true } label: {
                            Label("Filter", systemImage: "line.3.horizontal.decrease.circle")
                        }
                        if authService.currentUser?.canCreateTransaction == true {
                            Button { showCreate = true } label: { Image(systemName: "plus") }
                        }
                    }
                }
            }
            .task { vm.load() }
            .sheet(isPresented: $showCreate, onDismiss: { vm.load() }) {
                TransactionCreateView()
            }
            .confirmationDialog("Filter Transactions", isPresented: $showFilters, titleVisibility: .visible) {
                ForEach(TransactionStatus.allCases, id: \.rawValue) { s in
                    Button(s.displayName) {
                        filterStatus = s
                        vm.applyFilters(status: s.rawValue, type: filterType?.rawValue)
                    }
                }
                ForEach(TransactionType.allCases, id: \.rawValue) { t in
                    Button(t.displayName) {
                        filterType = t
                        vm.applyFilters(status: filterStatus?.rawValue, type: t.rawValue)
                    }
                }
                Button("Cancel", role: .cancel) {}
            }
        }
    }
}
