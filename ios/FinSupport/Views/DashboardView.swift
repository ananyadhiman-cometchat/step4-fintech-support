import SwiftUI

struct DashboardView: View {
    @ObservedObject private var authService = AuthService.shared
    @StateObject private var ticketVM = TicketViewModel()
    @StateObject private var transactionVM = TransactionViewModel()

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 20) {
                    greetingSection
                    ticketSummarySection
                    recentTransactionsSection
                }
                .padding()
            }
            .navigationTitle("Dashboard")
            .task {
                ticketVM.load()
                transactionVM.load()
            }
        }
    }

    private var greetingSection: some View {
        VStack(alignment: .leading, spacing: 4) {
            if let user = authService.currentUser {
                Text("Hello, \(user.name.components(separatedBy: " ").first ?? user.name)")
                    .font(.title2.bold())
                Text(user.role.displayName)
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
            }
        }
    }

    private var ticketSummarySection: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("Ticket Overview")
                .font(.headline)

            if ticketVM.isLoading {
                HStack(spacing: 12) {
                    ForEach(0..<3, id: \.self) { _ in
                        SkeletonRect(height: 80, cornerRadius: 12).frame(maxWidth: .infinity)
                    }
                }
            } else {
                HStack(spacing: 12) {
                    SummaryCard(
                        title: "Open",
                        count: ticketVM.tickets.filter { $0.status == .open }.count,
                        color: .blue
                    )
                    SummaryCard(
                        title: "In Progress",
                        count: ticketVM.tickets.filter { $0.status == .inProgress }.count,
                        color: .orange
                    )
                    SummaryCard(
                        title: "Resolved",
                        count: ticketVM.tickets.filter { $0.status == .resolved }.count,
                        color: .green
                    )
                }
            }
        }
    }

    private var recentTransactionsSection: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Text("Recent Transactions")
                    .font(.headline)
                Spacer()
                NavigationLink("See All") {
                    TransactionListView()
                }
                .font(.subheadline)
            }

            if transactionVM.isLoading {
                VStack(spacing: 12) {
                    ForEach(0..<3, id: \.self) { _ in TransactionSkeletonRow() }
                }
            } else if transactionVM.transactions.isEmpty {
                Text("No transactions yet.")
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                    .padding(.vertical, 8)
            } else {
                VStack(spacing: 0) {
                    ForEach(transactionVM.transactions.prefix(5)) { tx in
                        NavigationLink(destination: TransactionDetailView(id: tx.id)) {
                            TransactionRowView(transaction: tx)
                        }
                        .buttonStyle(.plain)
                        Divider()
                    }
                }
                .background(Color(.systemBackground))
                .cornerRadius(12)
                .shadow(color: .black.opacity(0.05), radius: 4, y: 2)
            }
        }
    }
}

struct SummaryCard: View {
    let title: String
    let count: Int
    let color: Color

    var body: some View {
        VStack(spacing: 6) {
            Text("\(count)")
                .font(.title.bold())
                .foregroundStyle(color)
            Text(title)
                .font(.caption)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 16)
        .background(color.opacity(0.08))
        .cornerRadius(12)
    }
}

struct TransactionRowView: View {
    let transaction: Transaction

    var body: some View {
        HStack(spacing: 12) {
            AsyncImage(url: URL(string: transaction.imageUrl ?? "")) { img in
                img.resizable().scaledToFill()
            } placeholder: {
                Image(systemName: transaction.type.systemImage)
                    .font(.title2)
                    .foregroundStyle(.secondary)
            }
            .frame(width: 44, height: 44)
            .clipShape(Circle())
            .background(Color(.systemGray5).clipShape(Circle()))

            VStack(alignment: .leading, spacing: 3) {
                Text(transaction.description)
                    .font(.subheadline.weight(.medium))
                    .lineLimit(1)
                Text(transaction.referenceCode)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            Spacer()
            VStack(alignment: .trailing, spacing: 3) {
                Text(transaction.formattedAmount)
                    .font(.subheadline.weight(.semibold))
                TransactionStatusBadge(status: transaction.status)
            }
        }
        .padding(.vertical, 10)
        .padding(.horizontal, 14)
    }
}
