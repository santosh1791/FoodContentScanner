import SwiftUI

struct EditIngredientsSheet: View {
    let initialIngredients: [IngredientAnalysis]
    let onDismiss: () -> Unit
    let onReanalyze: ([EditableIngredientDraft]) -> Unit

    @State private var drafts: [EditableIngredientDraft] = []

    private var validCount: Int {
        drafts.filter { $0.name.trimmingCharacters(in: .whitespacesAndNewlines).count >= 2 }.count
    }

    var body: some View {
        NavigationStack {
            List {
                Section {
                    Text("Fix any OCR typos, update or add % values, remove wrong lines, or add missing ingredients, then tap Re-Analyze.")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }

                Section("Ingredients (\(drafts.count))") {
                    ForEach($drafts) { $draft in
                        HStack(spacing: 8) {
                            TextField("Ingredient Name", text: $draft.name)
                                .textFieldStyle(.roundedBorder)

                            TextField("%", text: $draft.percentageText)
                                .keyboardType(.decimalPad)
                                .textFieldStyle(.roundedBorder)
                                .frame(width: 68)
                        }
                    }
                    .onDelete { offsets in
                        drafts.remove(atOffsets: offsets)
                    }

                    Button {
                        drafts.append(EditableIngredientDraft(id: UUID().uuidString, name: "", percentageText: ""))
                    } label: {
                        Label("Add Missing Ingredient", systemImage: "plus.circle.fill")
                    }
                }
            }
            .navigationTitle("Edit Ingredients & %")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel", action: onDismiss)
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Re-Analyze (\(validCount))") {
                        onReanalyze(drafts)
                    }
                    .disabled(validCount == 0)
                    .fontWeight(.bold)
                }
            }
            .onAppear {
                if drafts.isEmpty {
                    drafts = initialIngredients.map { ing in
                        let pct = ing.percentage.map {
                            $0.truncatingRemainder(dividingBy: 1) == 0 ? "\(Int($0))" : String(format: "%.1f", $0)
                        } ?? ""
                        return EditableIngredientDraft(id: ing.id, name: ing.displayName, percentageText: pct)
                    }
                }
            }
        }
    }
}
