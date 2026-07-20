import SwiftUI

struct TicketDetailView: View {
    let id: String
    @StateObject private var vm = TicketDetailViewModel()
    @ObservedObject private var authService = AuthService.shared
    @State private var showEdit = false
    @State private var showAdvanceStatus = false
    @State private var showCancelConfirm = false
    @State private var newNote = ""
    @State private var noteIsInternal = false
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        Group {
            if vm.isLoading {
                ScrollView { DetailSkeletonView() }
            } else if let error = vm.errorMessage {
                ErrorStateView(message: "Couldn't load this ticket.") {
                    dismiss()
                }
            } else if let ticket = vm.ticket {
                ticketContent(ticket)
            } else {
                // NEVER leave this Group without a branch. The initial state is
                // isLoading=false / ticket=nil / errorMessage=nil, so with no `else` the Group
                // resolved to an EmptyView: the screen rendered blank AND, with no view to appear,
                // `.task` never fired — so load() never ran and it stayed blank forever.
                ScrollView { DetailSkeletonView() }
            }
        }
        .navigationTitle("Ticket")
        .navigationBarTitleDisplayMode(.inline)
        .task { vm.load(id: id) }
        .sheet(isPresented: $showEdit) {
            if let ticket = vm.ticket {
                TicketEditView(ticket: ticket) { fields in
                    vm.update(id: ticket.id, fields: fields)
                }
            }
        }
        .alert("Cancel Ticket", isPresented: $showCancelConfirm) {
            Button("Cancel Ticket", role: .destructive) {
                vm.advanceStatus(id: id, to: .cancelled)
            }
            Button("Keep", role: .cancel) {}
        } message: {
            Text("Are you sure you want to cancel this ticket?")
        }
    }

    @ViewBuilder
    private func ticketContent(_ ticket: SupportTicket) -> some View {
        let user = authService.currentUser

        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                headerCard(ticket)
                if let txId = ticket.linkedTransactionId {
                    linkedTransactionSection(txId)
                }
                if let url = ticket.attachmentUrl, let imgURL = URL(string: url) {
                    attachmentSection(imgURL)
                }
                notesSection(ticket)
                actionButtons(ticket, user: user)
            }
            .padding()
        }
        .toolbar {
            ToolbarItem(placement: .navigationBarTrailing) {
                HStack(spacing: 12) {
                    if user?.canAdvanceTicketStatus == true {
                        let nexts = ticket.status.nextStatuses(for: user?.role ?? .guest)
                        if !nexts.isEmpty {
                            Menu("Advance") {
                                ForEach(nexts, id: \.rawValue) { s in
                                    Button(s.displayName) {
                                        vm.advanceStatus(id: id, to: s)
                                    }
                                }
                            }
                        }
                    }
                    if canEdit(ticket: ticket, user: user) {
                        Button("Edit") { showEdit = true }
                    }
                }
            }
        }
    }

    private func headerCard(_ ticket: SupportTicket) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(ticket.title)
                .font(.title3.bold())
            HStack(spacing: 8) {
                TicketStatusBadge(status: ticket.status)
                PriorityBadge(priority: ticket.priority)
                Spacer()
                Text(ticket.category.displayName)
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            if !ticket.description.isEmpty {
                Text(ticket.description)
                    .font(.body)
                    .foregroundStyle(.secondary)
            }
            HStack(spacing: 16) {
                Label(shortDate(ticket.createdAt), systemImage: "calendar")
                if let agentId = ticket.assignedAgentId {
                    Label(agentId, systemImage: "person.circle")
                }
            }
            .font(.caption)
            .foregroundStyle(.secondary)
        }
        .padding()
        .background(Color(.systemBackground))
        .cornerRadius(14)
        .shadow(color: .black.opacity(0.06), radius: 6, y: 2)
    }

    private func linkedTransactionSection(_ txId: String) -> some View {
        NavigationLink(destination: TransactionDetailView(id: txId)) {
            HStack {
                Image(systemName: "creditcard")
                    .foregroundStyle(.blue)
                VStack(alignment: .leading, spacing: 3) {
                    Text("Linked Transaction")
                        .font(.caption.weight(.medium))
                        .foregroundStyle(.secondary)
                    Text(txId)
                        .font(.subheadline)
                }
                Spacer()
                Image(systemName: "chevron.right")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            .padding()
            .background(Color(.systemBackground))
            .cornerRadius(12)
            .shadow(color: .black.opacity(0.05), radius: 4, y: 2)
        }
        .buttonStyle(.plain)
    }

    private func attachmentSection(_ url: URL) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("Attachment")
                .font(.caption.weight(.medium))
                .foregroundStyle(.secondary)
            AsyncImage(url: url) { img in
                img.resizable().scaledToFit().cornerRadius(10)
            } placeholder: {
                SkeletonRect(height: 160, cornerRadius: 10)
            }
        }
    }

    private func notesSection(_ ticket: SupportTicket) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("Notes (\(vm.notes.count))")
                .font(.headline)

            ForEach(vm.notes) { note in
                NoteCard(note: note)
            }

            if authService.currentUser?.canAdvanceTicketStatus == true || authService.currentUser?.role == .manager || authService.currentUser?.role == .admin {
                addNoteForm(ticket)
            }
        }
    }

    private func addNoteForm(_ ticket: SupportTicket) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("Add Note")
                .font(.subheadline.weight(.medium))
            TextEditor(text: $newNote)
                .frame(height: 80)
                .padding(8)
                .background(Color(.systemGray6))
                .cornerRadius(8)
            HStack {
                Toggle("Internal", isOn: $noteIsInternal)
                    .font(.caption)
                Spacer()
                Button("Post") {
                    guard !newNote.isEmpty else { return }
                    vm.addNote(ticketId: ticket.id, content: newNote, isInternal: noteIsInternal)
                    newNote = ""
                }
                .buttonStyle(.bordered)
                .disabled(newNote.isEmpty)
            }
        }
        .padding()
        .background(Color(.systemBackground))
        .cornerRadius(12)
        .shadow(color: .black.opacity(0.05), radius: 4, y: 2)
    }

    private func actionButtons(_ ticket: SupportTicket, user: User?) -> some View {
        VStack(spacing: 10) {
            if vm.saveError != nil {
                Text(vm.saveError ?? "")
                    .font(.callout)
                    .foregroundStyle(.red)
            }
            if canCancel(ticket: ticket, user: user) {
                Button(role: .destructive) {
                    showCancelConfirm = true
                } label: {
                    Label("Cancel Ticket", systemImage: "xmark.circle")
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.bordered)
                .tint(.red)
            }
        }
    }

    private func canEdit(ticket: SupportTicket, user: User?) -> Bool {
        guard let user else { return false }
        if user.role == .manager || user.role == .admin { return true }
        if user.role == .customer && ticket.customerId == user.id &&
            (ticket.status == .open || ticket.status == .assigned) { return true }
        return false
    }

    private func canCancel(ticket: SupportTicket, user: User?) -> Bool {
        guard let user else { return false }
        if ticket.status == .cancelled || ticket.status == .closed || ticket.status == .resolved { return false }
        if user.role == .manager || user.role == .admin { return true }
        if user.role == .customer && ticket.customerId == user.id &&
            (ticket.status == .open || ticket.status == .assigned) { return true }
        return false
    }

    private func shortDate(_ iso: String) -> String {
        let f = ISO8601DateFormatter()
        guard let d = f.date(from: iso) else { return iso }
        let df = DateFormatter()
        df.dateStyle = .medium
        return df.string(from: d)
    }
}

struct NoteCard: View {
    let note: TicketNote

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack {
                if note.isInternal {
                    Label("Internal", systemImage: "lock.fill")
                        .font(.caption2.weight(.semibold))
                        .foregroundStyle(.orange)
                } else {
                    Label("Public", systemImage: "person.fill")
                        .font(.caption2.weight(.semibold))
                        .foregroundStyle(.blue)
                }
                Spacer()
                Text(shortDate(note.createdAt))
                    .font(.caption2)
                    .foregroundStyle(.secondary)
            }
            Text(note.content)
                .font(.callout)
        }
        .padding(12)
        .background(note.isInternal ? Color.orange.opacity(0.05) : Color(.systemBackground))
        .cornerRadius(10)
        .overlay(RoundedRectangle(cornerRadius: 10).stroke(note.isInternal ? Color.orange.opacity(0.2) : Color(.systemGray5), lineWidth: 1))
    }

    private func shortDate(_ iso: String) -> String {
        let f = ISO8601DateFormatter()
        guard let d = f.date(from: iso) else { return iso }
        let df = DateFormatter()
        df.dateStyle = .short; df.timeStyle = .short
        return df.string(from: d)
    }
}

struct TicketEditView: View {
    let ticket: SupportTicket
    let onSave: ([String: Any]) -> Void
    @Environment(\.dismiss) private var dismiss
    @State private var title: String
    @State private var description: String
    @State private var priority: TicketPriority

    init(ticket: SupportTicket, onSave: @escaping ([String: Any]) -> Void) {
        self.ticket = ticket
        self.onSave = onSave
        _title = State(initialValue: ticket.title)
        _description = State(initialValue: ticket.description)
        _priority = State(initialValue: ticket.priority)
    }

    var body: some View {
        NavigationStack {
            Form {
                Section("Title") {
                    TextField("Title", text: $title)
                }
                Section("Description") {
                    TextEditor(text: $description).frame(height: 100)
                }
                Section("Priority") {
                    Picker("Priority", selection: $priority) {
                        ForEach(TicketPriority.allCases, id: \.rawValue) { p in
                            Text(p.displayName).tag(p)
                        }
                    }
                }
            }
            .navigationTitle("Edit Ticket")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar(content: editToolbar)
        }
    }

    @ToolbarContentBuilder
    private func editToolbar() -> some ToolbarContent {
        ToolbarItem(placement: .topBarLeading) {
            Button("Cancel") { dismiss() }
        }
        ToolbarItem(placement: .topBarTrailing) {
            Button("Save") {
                onSave(["title": title, "description": description, "priority": priority.rawValue])
                dismiss()
            }
            .disabled(title.isEmpty)
        }
    }
}
