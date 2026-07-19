import Foundation

final class TicketViewModel: ObservableObject {
    @Published var tickets: [SupportTicket] = []
    @Published var isLoading = false
    @Published var errorMessage: String?
    @Published var selectedStatus: String? = nil
    @Published var selectedPriority: String? = nil

    func load() {
        isLoading = true
        errorMessage = nil
        Task {
            do {
                let result = try await APIClient.shared.getTickets(status: selectedStatus, priority: selectedPriority)
                await MainActor.run {
                    self.tickets = result.data
                    self.isLoading = false
                }
            } catch {
                await MainActor.run {
                    self.errorMessage = error.localizedDescription
                    self.isLoading = false
                }
            }
        }
    }

    func applyFilters(status: String?, priority: String?) {
        selectedStatus = status
        selectedPriority = priority
        load()
    }
}

final class TicketDetailViewModel: ObservableObject {
    @Published var ticket: SupportTicket?
    @Published var notes: [TicketNote] = []
    @Published var isLoading = false
    @Published var errorMessage: String?
    @Published var isSaving = false
    @Published var saveError: String?

    func load(id: String) {
        isLoading = true
        errorMessage = nil
        Task {
            do {
                async let ticketResult = APIClient.shared.getTicket(id)
                async let notesResult = APIClient.shared.getTicketNotes(id)
                let (t, n) = try await (ticketResult, notesResult)
                await MainActor.run {
                    self.ticket = t
                    self.notes = n
                    self.isLoading = false
                }
            } catch {
                await MainActor.run {
                    self.errorMessage = error.localizedDescription
                    self.isLoading = false
                }
            }
        }
    }

    func advanceStatus(id: String, to status: TicketStatus, note: String? = nil) {
        isSaving = true
        saveError = nil
        Task {
            do {
                let updated = try await APIClient.shared.advanceTicketStatus(id, status: status.rawValue, note: note)
                await MainActor.run {
                    self.ticket = updated
                    self.isSaving = false
                }
            } catch {
                await MainActor.run {
                    self.saveError = error.localizedDescription
                    self.isSaving = false
                }
            }
        }
    }

    func addNote(ticketId: String, content: String, isInternal: Bool) {
        Task {
            do {
                let note = try await APIClient.shared.addTicketNote(ticketId, content: content, isInternal: isInternal)
                await MainActor.run {
                    self.notes.append(note)
                }
            } catch {
                await MainActor.run {
                    self.saveError = error.localizedDescription
                }
            }
        }
    }

    func update(id: String, fields: [String: Any]) {
        isSaving = true
        saveError = nil
        Task {
            do {
                let updated = try await APIClient.shared.updateTicket(id, fields: fields)
                await MainActor.run {
                    self.ticket = updated
                    self.isSaving = false
                }
            } catch {
                await MainActor.run {
                    self.saveError = error.localizedDescription
                    self.isSaving = false
                }
            }
        }
    }

    func deleteTicket(id: String, hard: Bool = false) async throws {
        try await APIClient.shared.deleteTicket(id, hard: hard)
    }
}

final class TicketCreateViewModel: ObservableObject {
    @Published var title = ""
    @Published var description = ""
    @Published var category: TicketCategory = .other
    @Published var priority: TicketPriority = .medium
    @Published var attachmentUrl = ""
    @Published var isSubmitting = false
    @Published var errorMessage: String?
    @Published var createdTicket: SupportTicket?

    var isValid: Bool { !title.trimmingCharacters(in: .whitespaces).isEmpty }

    func submit() {
        guard isValid else { errorMessage = "Title is required."; return }
        isSubmitting = true
        errorMessage = nil
        Task {
            do {
                let ticket = try await APIClient.shared.createTicket(
                    title: title,
                    description: description,
                    category: category.rawValue,
                    priority: priority.rawValue,
                    attachmentUrl: attachmentUrl.isEmpty ? nil : attachmentUrl
                )
                await MainActor.run {
                    self.createdTicket = ticket
                    self.isSubmitting = false
                }
            } catch {
                await MainActor.run {
                    self.errorMessage = error.localizedDescription
                    self.isSubmitting = false
                }
            }
        }
    }
}
