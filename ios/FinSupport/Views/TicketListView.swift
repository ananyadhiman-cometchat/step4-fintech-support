import SwiftUI

struct TicketListView: View {
    @StateObject private var vm = TicketViewModel()
    @ObservedObject private var authService = AuthService.shared
    @State private var showCreate = false
    @State private var filterStatus: TicketStatus? = nil
    @State private var filterPriority: TicketPriority? = nil
    @State private var showFilters = false

    var body: some View {
        NavigationStack {
            Group {
                if vm.isLoading {
                    loadingView
                } else if let error = vm.errorMessage {
                    ErrorStateView(message: "Couldn't load tickets.") { vm.load() }
                        .navigationTitle("Tickets")
                } else if vm.tickets.isEmpty {
                    emptyView
                } else {
                    listView
                }
            }
            .navigationTitle("Tickets")
            .toolbar {
                ToolbarItem(placement: .navigationBarTrailing) {
                    HStack(spacing: 12) {
                        Button { showFilters = true } label: {
                            Label("Filter", systemImage: "line.3.horizontal.decrease.circle")
                        }
                        if authService.currentUser?.canCreateTicket == true {
                            Button { showCreate = true } label: {
                                Image(systemName: "plus")
                            }
                        }
                    }
                }
            }
            .task { vm.load() }
            .sheet(isPresented: $showCreate, onDismiss: { vm.load() }) {
                TicketCreateView()
            }
            .confirmationDialog("Filter Tickets", isPresented: $showFilters, titleVisibility: .visible) {
                filterActions
            }
        }
    }

    private var loadingView: some View {
        List {
            ForEach(0..<3, id: \.self) { _ in TicketSkeletonCard().listRowSeparator(.hidden) }
        }
        .listStyle(.plain)
    }

    private var emptyView: some View {
        EmptyStateView(
            systemImage: "ticket",
            title: "No tickets yet — tap + to submit one",
            actionTitle: "Submit a Ticket"
        ) { showCreate = true }
    }

    private var listView: some View {
        List {
            if filterStatus != nil || filterPriority != nil {
                Button("Clear Filters") {
                    filterStatus = nil; filterPriority = nil
                    vm.applyFilters(status: nil, priority: nil)
                }
                .font(.caption)
                .foregroundStyle(.blue)
            }
            ForEach(vm.tickets) { ticket in
                NavigationLink(destination: TicketDetailView(id: ticket.id)) {
                    TicketRowView(ticket: ticket)
                }
            }
        }
        .listStyle(.plain)
        .refreshable { vm.load() }
    }

    @ViewBuilder
    private var filterActions: some View {
        ForEach(TicketStatus.allCases, id: \.rawValue) { s in
            Button(s.displayName) {
                filterStatus = s
                vm.applyFilters(status: s.rawValue, priority: filterPriority?.rawValue)
            }
        }
        ForEach(TicketPriority.allCases, id: \.rawValue) { p in
            Button(p.displayName) {
                filterPriority = p
                vm.applyFilters(status: filterStatus?.rawValue, priority: p.rawValue)
            }
        }
        Button("Cancel", role: .cancel) {}
    }
}

struct TicketRowView: View {
    let ticket: SupportTicket

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(ticket.title)
                .font(.subheadline.weight(.semibold))
                .lineLimit(2)
            HStack(spacing: 6) {
                TicketStatusBadge(status: ticket.status)
                PriorityBadge(priority: ticket.priority)
                Spacer()
                Text(shortDate(ticket.createdAt))
                    .font(.caption2)
                    .foregroundStyle(.secondary)
            }
        }
        .padding(.vertical, 4)
    }

    private func shortDate(_ iso: String) -> String {
        let f = ISO8601DateFormatter()
        guard let d = f.date(from: iso) else { return iso }
        let df = DateFormatter()
        df.dateStyle = .short
        return df.string(from: d)
    }
}
