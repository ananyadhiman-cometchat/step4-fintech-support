import SwiftUI

struct TicketCreateView: View {
    @StateObject private var vm = TicketCreateViewModel()
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            Form {
                Section("Details") {
                    TextField("Title (max 120 chars)", text: $vm.title)
                        .onChange(of: vm.title) {
                            if vm.title.count > 120 { vm.title = String(vm.title.prefix(120)) }
                        }
                    TextEditor(text: $vm.description)
                        .frame(minHeight: 80)
                        .overlay(
                            Group {
                                if vm.description.isEmpty {
                                    Text("Description").foregroundStyle(.secondary).padding(.top, 6).padding(.leading, 4)
                                }
                            },
                            alignment: .topLeading
                        )
                }

                Section("Category & Priority") {
                    Picker("Category", selection: $vm.category) {
                        ForEach(TicketCategory.allCases, id: \.rawValue) { c in
                            Text(c.displayName).tag(c)
                        }
                    }
                    Picker("Priority", selection: $vm.priority) {
                        ForEach(TicketPriority.allCases, id: \.rawValue) { p in
                            Text(p.displayName).tag(p)
                        }
                    }
                }

                Section("Attachment") {
                    TextField("Image URL (optional)", text: $vm.attachmentUrl)
                        .keyboardType(.URL)
                        .autocapitalization(.none)
                }

                if let error = vm.errorMessage {
                    Section {
                        Text(error).foregroundStyle(.red).font(.callout)
                    }
                }
            }
            .navigationTitle("New Ticket")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar(content: formToolbar)
            .onChange(of: vm.createdTicket) {
                if vm.createdTicket != nil { dismiss() }
            }
        }
    }

    @ToolbarContentBuilder
    private func formToolbar() -> some ToolbarContent {
        ToolbarItem(placement: .topBarLeading) {
            Button("Cancel") { dismiss() }
        }
        ToolbarItem(placement: .topBarTrailing) {
            Button("Submit") { vm.submit() }
                .disabled(vm.isSubmitting || !vm.isValid)
                .overlay(vm.isSubmitting ? ProgressView().scaleEffect(0.7) : nil)
        }
    }
}
