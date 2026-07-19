import Foundation

final class TransactionViewModel: ObservableObject {
    @Published var transactions: [Transaction] = []
    @Published var isLoading = false
    @Published var errorMessage: String?
    @Published var selectedStatus: String? = nil
    @Published var selectedType: String? = nil

    func load() {
        isLoading = true
        errorMessage = nil
        Task {
            do {
                let result = try await APIClient.shared.getTransactions(status: selectedStatus, type: selectedType)
                await MainActor.run {
                    self.transactions = result.data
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

    func applyFilters(status: String?, type: String?) {
        selectedStatus = status
        selectedType = type
        load()
    }
}

final class TransactionDetailViewModel: ObservableObject {
    @Published var transaction: Transaction?
    @Published var isLoading = false
    @Published var errorMessage: String?
    @Published var isSaving = false
    @Published var saveError: String?

    func load(id: String) {
        isLoading = true
        errorMessage = nil
        Task {
            do {
                let t = try await APIClient.shared.getTransaction(id)
                await MainActor.run {
                    self.transaction = t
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

    func advanceStatus(id: String, to status: TransactionStatus) {
        isSaving = true
        saveError = nil
        Task {
            do {
                let updated = try await APIClient.shared.advanceTransactionStatus(id, status: status.rawValue)
                await MainActor.run {
                    self.transaction = updated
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

    func delete(id: String) async throws {
        try await APIClient.shared.deleteTransaction(id)
    }
}

final class TransactionCreateViewModel: ObservableObject {
    @Published var customerId = ""
    @Published var amount = ""
    @Published var currency = "USD"
    @Published var type: TransactionType = .credit
    @Published var description = ""
    @Published var referenceCode = ""
    @Published var isSubmitting = false
    @Published var errorMessage: String?
    @Published var created: Transaction?

    var isValid: Bool {
        !customerId.isEmpty && !amount.isEmpty && !description.isEmpty && !referenceCode.isEmpty
    }

    func submit() {
        guard isValid else { errorMessage = "All required fields must be filled."; return }
        isSubmitting = true
        errorMessage = nil
        Task {
            do {
                let t = try await APIClient.shared.createTransaction(
                    customerId: customerId, amount: amount, currency: currency,
                    type: type.rawValue, description: description, referenceCode: referenceCode
                )
                await MainActor.run {
                    self.created = t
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
