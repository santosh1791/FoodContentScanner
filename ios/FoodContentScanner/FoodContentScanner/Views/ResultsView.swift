import SwiftUI

struct ResultsView: View {
    @ObservedObject var viewModel: ScannerViewModel
    let scanResult: ScanResult

    @Environment(\.openURL) private var openURL
    @State private var showScannedText = false
    @State private var zoomedPhotoPath: String?

    private var percentageItems: [IngredientAnalysis] {
        scanResult.ingredients.filter { $0.percentage != nil }
    }

    private var nonPercentageItems: [IngredientAnalysis] {
        scanResult.ingredients.filter { $0.percentage == nil }
    }

    private var deepRedCount: Int {
        scanResult.ingredients.filter { $0.tier == .deepRed }.count
    }

    var body: some View {
        NavigationStack {
            ZStack {
                ScrollView {
                    LazyVStack(alignment: .leading, spacing: 14) {
                        if deepRedCount > 0 {
                            deepRedBanner
                        }

                        statusSummaryCard

                        if !scanResult.croppedImagePaths.isEmpty {
                            croppedPhotosCard
                        }

                        mealTimingCard

                        pieChartCard

                        if !percentageItems.isEmpty {
                            sectionHeader(
                                title: "Ingredients with Printed Percentage (\(percentageItems.count))",
                                showEdit: true
                            )
                            ForEach(percentageItems) { item in
                                ingredientRowCard(item)
                            }
                        }

                        if !nonPercentageItems.isEmpty {
                            sectionHeader(
                                title: percentageItems.isEmpty
                                    ? "Detected Ingredients (\(nonPercentageItems.count))"
                                    : "Other Ingredients Without Printed % (\(nonPercentageItems.count))",
                                showEdit: percentageItems.isEmpty
                            )
                            ForEach(nonPercentageItems) { item in
                                ingredientRowCard(item)
                            }
                        }

                        scannedLabelTextCard
                    }
                    .padding(16)
                }

                if viewModel.isAnalyzing {
                    ZStack {
                        Color.black.opacity(0.72).ignoresSafeArea()
                        VStack(spacing: 14) {
                            ProgressView().scaleEffect(1.3)
                            Text("Re-Analyzing Ingredients")
                                .font(.headline)
                            Text(viewModel.analyzingStep)
                                .font(.caption)
                                .foregroundStyle(.secondary)
                                .multilineTextAlignment(.center)
                        }
                        .padding(24)
                        .frame(maxWidth: 320)
                        .background(Color(.systemBackground))
                        .clipShape(RoundedRectangle(cornerRadius: 22))
                    }
                }
            }
            .navigationTitle("Ingredient Analysis")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button {
                        viewModel.backToHistoryHome()
                    } label: {
                        Label("Scans", systemImage: "chevron.left")
                    }
                }
                ToolbarItemGroup(placement: .topBarTrailing) {
                    Button {
                        viewModel.openIngredientEditor(focusIngredientId: nil)
                    } label: {
                        Image(systemName: "pencil")
                    }
                    Button {
                        viewModel.startNewScan()
                    } label: {
                        Label("New Scan", systemImage: "camera.fill")
                    }
                }
            }
            .sheet(item: $viewModel.selectedIngredient) { ing in
                IngredientDetailSheet(
                    ingredient: ing,
                    onEditClick: { viewModel.openIngredientEditor(focusIngredientId: ing.id) }
                )
            }
            .sheet(isPresented: $viewModel.isEditingIngredients) {
                EditIngredientsSheet(
                    initialIngredients: scanResult.ingredients,
                    onDismiss: { viewModel.dismissIngredientEditor() },
                    onReanalyze: { drafts in viewModel.reanalyzeEditedIngredients(drafts) }
                )
            }
            .fullScreenCover(item: Binding(
                get: { zoomedPhotoPath.map { IdentifiablePath(id: $0) } },
                set: { zoomedPhotoPath = $0?.id }
            )) { item in
                ZStack(alignment: .topTrailing) {
                    Color.black.ignoresSafeArea()
                    if let uiImage = UIImage(contentsOfFile: item.id) {
                        Image(uiImage: uiImage)
                            .resizable()
                            .scaledToFit()
                            .frame(maxWidth: .infinity, maxHeight: .infinity)
                    }
                    Button {
                        zoomedPhotoPath = nil
                    } label: {
                        Image(systemName: "xmark")
                            .foregroundStyle(.white)
                            .frame(width: 40, height: 40)
                            .background(.white.opacity(0.2))
                            .clipShape(Circle())
                    }
                    .padding()
                }
            }
        }
    }

    private var deepRedBanner: some View {
        HStack(spacing: 12) {
            Image(systemName: "xmark.octagon.fill")
                .font(.title2)
                .foregroundStyle(SafetyTier.deepRed.sliceColor)
            VStack(alignment: .leading, spacing: 2) {
                Text("DO NOT EAT ALERT (\(deepRedCount) Banned/Toxic)")
                    .font(.subheadline)
                    .fontWeight(.heavy)
                    .foregroundStyle(SafetyTier.deepRed.onContainerColor)
                Text("Contains ingredient(s) rated Deep Red due to government bans or severe toxicity.")
                    .font(.caption)
                    .foregroundStyle(SafetyTier.deepRed.onContainerColor)
            }
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(SafetyTier.deepRed.containerColor)
        .overlay(
            RoundedRectangle(cornerRadius: 16)
                .stroke(SafetyTier.deepRed.sliceColor, lineWidth: 1.5)
        )
        .clipShape(RoundedRectangle(cornerRadius: 16))
    }

    private var statusSummaryCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 6) {
                Image(systemName: "globe")
                    .foregroundStyle(scanResult.onlineSearchSucceeded ? .green : .orange)
                Text(scanResult.onlineSearchSucceeded
                     ? "2-pass multi-source internet verification completed"
                     : "Offline mode — using built-in food safety database")
                    .font(.caption)
                    .fontWeight(.semibold)
                    .foregroundStyle(.secondary)
            }

            if scanResult.photoCount > 1 {
                Text("\(scanResult.ingredients.count) unique ingredients • \(scanResult.photoCount) photos (\(scanResult.duplicatesRemoved) duplicates removed)")
                    .font(.caption2)
                    .foregroundStyle(.secondary)
            }

            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(SafetyTier.allCases, id: \.self) { tier in
                        let count = scanResult.ingredients.filter { $0.tier == tier }.count
                        if count > 0 {
                            HStack(spacing: 6) {
                                Circle().fill(tier.sliceColor).frame(width: 9, height: 9)
                                Text("\(count) \(tier.shortLabel)")
                                    .font(.caption2)
                                    .fontWeight(.bold)
                                    .foregroundStyle(tier.onContainerColor)
                            }
                            .padding(.horizontal, 10)
                            .padding(.vertical, 5)
                            .background(tier.containerColor)
                            .clipShape(Capsule())
                        }
                    }
                }
            }
        }
        .padding(12)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color(.secondarySystemBackground))
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }

    private var croppedPhotosCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 8) {
                Image(systemName: "crop")
                    .foregroundStyle(.tint)
                VStack(alignment: .leading) {
                    Text("Cropped Label Photo\(scanResult.croppedImagePaths.count > 1 ? "s (\(scanResult.croppedImagePaths.count))" : "")")
                        .font(.headline)
                    Text("Tap any cropped photo to view full size")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
            }

            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 10) {
                    ForEach(Array(scanResult.croppedImagePaths.enumerated()), id: \.offset) { idx, path in
                        if let uiImage = UIImage(contentsOfFile: path) {
                            ZStack(alignment: .bottomLeading) {
                                Image(uiImage: uiImage)
                                    .resizable()
                                    .scaledToFill()
                                    .frame(width: 170, height: 100)
                                    .clipShape(RoundedRectangle(cornerRadius: 12))

                                Text("Crop \(idx + 1)")
                                    .font(.caption2)
                                    .foregroundStyle(.white)
                                    .padding(.horizontal, 8)
                                    .padding(.vertical, 3)
                                    .background(.black.opacity(0.65))
                                    .clipShape(Capsule())
                                    .padding(6)
                            }
                            .onTapGesture { zoomedPhotoPath = path }
                        }
                    }
                }
            }
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color(.secondarySystemBackground))
        .clipShape(RoundedRectangle(cornerRadius: 18))
    }

    private var mealTimingCard: some View {
        let timing = scanResult.timingRecommendation
        return VStack(alignment: .leading, spacing: 12) {
            HStack(spacing: 8) {
                Image(systemName: "clock.fill")
                    .foregroundStyle(.tint)
                VStack(alignment: .leading, spacing: 2) {
                    Text("Best Time of Day to Eat")
                        .font(.headline)
                    Text(timing.headline)
                        .font(.caption)
                        .fontWeight(.semibold)
                        .foregroundStyle(.tint)
                }
            }

            HStack(spacing: 8) {
                timePill(label: "Morning", icon: "sunrise.fill", verdict: timing.morningVerdict)
                timePill(label: "Evening", icon: "sunset.fill", verdict: timing.eveningVerdict)
                timePill(label: "Night", icon: "moon.stars.fill", verdict: timing.nightVerdict)
            }

            Text("Why: \(timing.whyExplanation)")
                .font(.caption)
                .foregroundStyle(.secondary)
                .padding(12)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(Color(.tertiarySystemBackground))
                .clipShape(RoundedRectangle(cornerRadius: 12))
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color(.secondarySystemBackground))
        .clipShape(RoundedRectangle(cornerRadius: 18))
    }

    private func timePill(label: String, icon: String, verdict: TimeSlotVerdict) -> some View {
        VStack(spacing: 4) {
            Image(systemName: icon)
                .foregroundStyle(verdict.textColor)
            Text(label)
                .font(.caption)
                .fontWeight(.bold)
                .foregroundStyle(verdict.textColor)
            Text(verdict.label)
                .font(.caption2)
                .fontWeight(.semibold)
                .foregroundStyle(verdict.textColor.opacity(0.9))
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 10)
        .background(verdict.bgColor)
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }

    private var pieChartCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("Packet Composition Pie Chart")
                .font(.headline)

            if scanResult.hasAnyPercentage && !percentageItems.isEmpty {
                IngredientPieChartView(
                    percentageIngredients: percentageItems,
                    selectedIngredientId: viewModel.selectedIngredient?.id,
                    onSliceTapped: { viewModel.selectedIngredient = $0 },
                    onUnlistedSliceTapped: { viewModel.highlightUnlistedSection = true }
                )
            } else {
                HStack(spacing: 10) {
                    Image(systemName: "info.circle.fill")
                        .foregroundStyle(.tint)
                    Text("No printed % values were found on this label. All detected ingredients are listed below—tap any item for full health & ban details.")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                .padding(12)
                .background(Color(.tertiarySystemBackground))
                .clipShape(RoundedRectangle(cornerRadius: 12))
            }

            VStack(alignment: .leading, spacing: 6) {
                Text("5-Tier Safety Color Guide")
                    .font(.caption)
                    .fontWeight(.bold)
                legendRow(.green, "Green: Good to eat (nutritious & safe)")
                legendRow(.yellow, "Yellow: Good to eat, but as early as possible (freshness sensitive)")
                legendRow(.orange, "Orange: Good to eat, but bad to eat more (moderation)")
                legendRow(.red, "Red: Bad to eat (harmful additive / risk)")
                legendRow(.deepRed, "Deep Red: Very very bad — DO NOT EAT AT ALL")
            }
            .padding(12)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(Color(.tertiarySystemBackground))
            .clipShape(RoundedRectangle(cornerRadius: 12))
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color(.secondarySystemBackground))
        .clipShape(RoundedRectangle(cornerRadius: 18))
    }

    private func legendRow(_ tier: SafetyTier, _ text: String) -> some View {
        HStack(spacing: 8) {
            Circle().fill(tier.sliceColor).frame(width: 11, height: 11)
            Text(text)
                .font(.caption2)
                .foregroundStyle(.secondary)
        }
    }

    private func sectionHeader(title: String, showEdit: Bool) -> some View {
        HStack {
            Text(title)
                .font(.headline)
            Spacer()
            if showEdit {
                Button {
                    viewModel.openIngredientEditor(focusIngredientId: nil)
                } label: {
                    Label("Edit / Fix", systemImage: "pencil")
                        .font(.caption)
                }
            }
        }
        .padding(.top, 4)
    }

    private func ingredientRowCard(_ ingredient: IngredientAnalysis) -> some View {
        HStack(spacing: 12) {
            RoundedRectangle(cornerRadius: 4)
                .fill(ingredient.tier.sliceColor)
                .frame(width: 7, height: 48)

            VStack(alignment: .leading, spacing: 4) {
                HStack(spacing: 6) {
                    Text(ingredient.displayName)
                        .font(.subheadline)
                        .fontWeight(.bold)
                        .foregroundStyle(.primary)
                        .lineLimit(1)

                    if let pct = ingredient.percentage {
                        let label = pct.truncatingRemainder(dividingBy: 1) == 0 ? "\(Int(pct))%" : String(format: "%.1f%%", pct)
                        Text(label)
                            .font(.caption2)
                            .fontWeight(.bold)
                            .foregroundStyle(ingredient.tier.onContainerColor)
                            .padding(.horizontal, 8)
                            .padding(.vertical, 2)
                            .background(ingredient.tier.containerColor)
                            .clipShape(Capsule())
                    }
                }

                Text("\(ingredient.tier.title) • \(ingredient.chemicalName)")
                    .font(.caption)
                    .foregroundStyle(.secondary)
                    .lineLimit(1)

                if !ingredient.bans.isEmpty || !ingredient.restrictions.isEmpty || !ingredient.recommendations.isEmpty {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 6) {
                            ForEach(ingredient.bans) { ban in
                                findingChip("Banned: \(ban.authority)", bg: Color(red: 0xFE / 255, green: 0xCD / 255, blue: 0xD3 / 255), fg: Color(red: 0x7F / 255, green: 0x1D / 255, blue: 0x1D / 255), url: ban.sourceUrl)
                            }
                            ForEach(ingredient.restrictions) { res in
                                findingChip("Restricted: \(res.authority)", bg: Color(red: 0xFF / 255, green: 0xED / 255, blue: 0xD5 / 255), fg: Color(red: 0x9A / 255, green: 0x34 / 255, blue: 0x12 / 255), url: res.sourceUrl)
                            }
                            ForEach(ingredient.recommendations) { rec in
                                findingChip("Advised: \(rec.authority)", bg: Color(red: 0xE0 / 255, green: 0xF2 / 255, blue: 0xFE / 255), fg: Color(red: 0x07 / 255, green: 0x59 / 255, blue: 0x85 / 255), url: rec.sourceUrl)
                            }
                        }
                    }
                }
            }

            Spacer()

            Button {
                viewModel.openIngredientEditor(focusIngredientId: ingredient.id)
            } label: {
                Image(systemName: "pencil")
                    .foregroundStyle(.tint)
                    .padding(6)
            }
            .buttonStyle(.plain)

            Image(systemName: "chevron.right")
                .font(.caption)
                .foregroundStyle(.secondary)
        }
        .padding(12)
        .background(Color(.secondarySystemBackground))
        .overlay(
            RoundedRectangle(cornerRadius: 16)
                .stroke(
                    ingredient.tier == .deepRed ? SafetyTier.deepRed.sliceColor.opacity(0.6) : Color(.separator).opacity(0.35),
                    lineWidth: ingredient.tier == .deepRed ? 1.5 : 1
                )
        )
        .clipShape(RoundedRectangle(cornerRadius: 16))
        .contentShape(Rectangle())
        .onTapGesture {
            viewModel.selectedIngredient = ingredient
        }
    }

    private func findingChip(_ text: String, bg: Color, fg: Color, url: String) -> some View {
        Button {
            if let u = URL(string: url) { openURL(u) }
        } label: {
            HStack(spacing: 4) {
                Text(text)
                    .font(.caption2)
                    .fontWeight(.semibold)
                Image(systemName: "arrow.up.right")
                    .font(.caption2)
            }
            .foregroundStyle(fg)
            .padding(.horizontal, 8)
            .padding(.vertical, 3)
            .background(bg)
            .clipShape(Capsule())
        }
        .buttonStyle(.plain)
    }

    private var scannedLabelTextCard: some View {
        VStack(alignment: .leading, spacing: 8) {
            Button {
                showScannedText.toggle()
            } label: {
                HStack {
                    Text(showScannedText ? "Hide Scanned Label Text" : "View Scanned Label Text")
                        .fontWeight(.semibold)
                    Image(systemName: showScannedText ? "chevron.up" : "chevron.down")
                }
                .font(.subheadline)
            }

            if showScannedText {
                VStack(alignment: .leading, spacing: 10) {
                    VStack(alignment: .leading, spacing: 3) {
                        Text(scanResult.editedIngredientsText != nil ? "Original Scanned Label Text:" : "Scanned Label Text:")
                            .font(.caption)
                            .fontWeight(.bold)
                        Text(scanResult.ingredientsSectionText)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }

                    if let edited = scanResult.editedIngredientsText {
                        VStack(alignment: .leading, spacing: 3) {
                            Text("Edited Text (Used for Re-Analysis):")
                                .font(.caption)
                                .fontWeight(.bold)
                                .foregroundStyle(.tint)
                            Text(edited)
                                .font(.caption)
                                .foregroundStyle(.primary)
                        }
                        .padding(10)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(Color.accentColor.opacity(0.12))
                        .clipShape(RoundedRectangle(cornerRadius: 10))
                    }
                }
            }
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color(.secondarySystemBackground))
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }
}

private struct IdentifiablePath: Identifiable {
    let id: String
}
