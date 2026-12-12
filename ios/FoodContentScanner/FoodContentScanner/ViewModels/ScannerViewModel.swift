import SwiftUI

enum AppDestination: Equatable {
    case historyHome
    case cameraScan
    case results
}

struct NormalizedCropRect: Equatable {
    var left: CGFloat = 0.06
    var top: CGFloat = 0.20
    var right: CGFloat = 0.94
    var bottom: CGFloat = 0.78

    static let full = NormalizedCropRect(left: 0, top: 0, right: 1, bottom: 1)
    static let defaultIngredients = NormalizedCropRect(left: 0.06, top: 0.20, right: 0.94, bottom: 0.78)

    var isFullImage: Bool {
        left <= 0.01 && top <= 0.01 && right >= 0.99 && bottom >= 0.99
    }
}

struct QueuedPhotoItem: Identifiable {
    let id: UUID = UUID()
    let originalImage: UIImage
    var currentImage: UIImage
    var cropRect: NormalizedCropRect = .defaultIngredients
    var cropAppliedCount: Int = 0
}

@MainActor
final class ScannerViewModel: ObservableObject {

    @Published var destination: AppDestination = .historyHome
    @Published var savedHistory: [SavedScanSummary] = []
    @Published var isLoadingHistory: Bool = true
    @Published var queuedPhotos: [QueuedPhotoItem] = []
    @Published var activePhotoIndex: Int? = nil
    @Published var isAnalyzing: Bool = false
    @Published var analyzingStep: String = ""
    @Published var readabilityPopup: ReadabilityResult? = nil
    @Published var scanResult: ScanResult? = nil
    @Published var selectedIngredient: IngredientAnalysis? = nil
    @Published var highlightUnlistedSection: Bool = false
    @Published var isEditingIngredients: Bool = false
    @Published var focusEditIngredientId: String? = nil

    private let researchService = IngredientResearchService()
    private let historyRepository = ScanHistoryRepository()

    var activePhoto: QueuedPhotoItem? {
        guard let idx = activePhotoIndex, queuedPhotos.indices.contains(idx) else { return nil }
        return queuedPhotos[idx]
    }

    init() {
        Task { await refreshHistory() }
    }

    func refreshHistory() async {
        let items = await historyRepository.listHistory()
        savedHistory = items
        isLoadingHistory = false
    }

    func startNewScan() {
        destination = .cameraScan
        queuedPhotos = []
        activePhotoIndex = nil
        scanResult = nil
        selectedIngredient = nil
        highlightUnlistedSection = false
        readabilityPopup = nil
    }

    func openSavedScan(scanId: String) {
        Task {
            if let loaded = await historyRepository.loadScan(scanId: scanId) {
                scanResult = loaded
                selectedIngredient = nil
                highlightUnlistedSection = false
                destination = .results
            }
        }
    }

    func deleteSavedScan(scanId: String) {
        Task {
            await historyRepository.deleteScan(scanId: scanId)
            await refreshHistory()
        }
    }

    func backToHistoryHome() {
        destination = .historyHome
        queuedPhotos = []
        activePhotoIndex = nil
        scanResult = nil
        selectedIngredient = nil
        highlightUnlistedSection = false
        readabilityPopup = nil
        isAnalyzing = false
        Task { await refreshHistory() }
    }

    func onPhotoCapturedForReview(_ image: UIImage) {
        let upright = ImageCropUtils.normalizedUp(image)
        queuedPhotos.append(QueuedPhotoItem(originalImage: upright, currentImage: upright))
        activePhotoIndex = queuedPhotos.count - 1
        destination = .cameraScan
        readabilityPopup = nil
        isAnalyzing = false
    }

    func selectQueuedPhoto(index: Int) {
        if queuedPhotos.indices.contains(index) {
            activePhotoIndex = index
        }
    }

    func removeQueuedPhoto(index: Int) {
        guard queuedPhotos.indices.contains(index) else { return }
        queuedPhotos.remove(at: index)
        if queuedPhotos.isEmpty {
            activePhotoIndex = nil
        } else {
            activePhotoIndex = min(activePhotoIndex ?? 0, queuedPhotos.count - 1)
        }
    }

    func updateCropRect(_ rect: NormalizedCropRect) {
        guard let idx = activePhotoIndex, queuedPhotos.indices.contains(idx) else { return }
        queuedPhotos[idx].cropRect = rect
    }

    func applyCropSelection() {
        guard let idx = activePhotoIndex, queuedPhotos.indices.contains(idx) else { return }
        let item = queuedPhotos[idx]
        guard !item.cropRect.isFullImage else { return }

        let cropped = ImageCropUtils.cropNormalized(
            item.currentImage,
            left: item.cropRect.left,
            top: item.cropRect.top,
            right: item.cropRect.right,
            bottom: item.cropRect.bottom
        )
        queuedPhotos[idx].currentImage = cropped
        queuedPhotos[idx].cropRect = .full
        queuedPhotos[idx].cropAppliedCount += 1
    }

    func resetCropToOriginal() {
        guard let idx = activePhotoIndex, queuedPhotos.indices.contains(idx) else { return }
        queuedPhotos[idx].currentImage = queuedPhotos[idx].originalImage
        queuedPhotos[idx].cropRect = .defaultIngredients
        queuedPhotos[idx].cropAppliedCount = 0
    }

    func addAnotherPhoto() {
        applyCropSelection()
        activePhotoIndex = nil
        readabilityPopup = nil
    }

    func openQueuedPhotosReview() {
        guard !queuedPhotos.isEmpty else { return }
        activePhotoIndex = queuedPhotos.count - 1
    }

    func retakeActivePhoto() {
        if let idx = activePhotoIndex, queuedPhotos.indices.contains(idx) {
            queuedPhotos.remove(at: idx)
        }
        activePhotoIndex = nil
        readabilityPopup = nil
        isAnalyzing = false
        analyzingStep = ""
    }

    func proceedWithQueuedPhotos() {
        applyCropSelection()
        let photos = queuedPhotos
        guard !photos.isEmpty else { return }

        Task {
            isAnalyzing = true
            analyzingStep = "Reading ingredients from \(photos.count) photo(s)..."
            readabilityPopup = nil

            var perPhotoSections: [String] = []
            var perPhotoRaw: [String] = []
            var perPhotoParsed: [[ParsedIngredient]] = []
            let croppedImages = photos.map(\.currentImage)

            for (index, item) in photos.enumerated() {
                let photoLabel = photos.count > 1 ? "Photo \(index + 1) of \(photos.count)" : "image"
                analyzingStep = "Reading ingredients from \(photoLabel)..."

                let ocrText: String
                do {
                    ocrText = try await VisionOcrService.recognizeText(in: item.currentImage)
                } catch {
                    let diagnostic = ReadabilityChecker.diagnoseUnreadableImage(item.currentImage)
                    activePhotoIndex = index
                    isAnalyzing = false
                    analyzingStep = ""
                    readabilityPopup = diagnostic ?? ReadabilityResult(
                        isReadable: false,
                        reasonTitle: "Could Not Read \(photoLabel)",
                        reasonMessage: "OCR failed on \(photoLabel) (\(error.localizedDescription)). Adjust crop or retake it."
                    )
                    return
                }

                let textCheck = ReadabilityChecker.checkOcrTextReadability(ocrText)
                if !textCheck.isReadable {
                    let diagnostic = ReadabilityChecker.diagnoseUnreadableImage(item.currentImage) ?? textCheck
                    activePhotoIndex = index
                    isAnalyzing = false
                    analyzingStep = ""
                    readabilityPopup = ReadabilityResult(
                        isReadable: false,
                        reasonTitle: photos.count > 1 ? "Photo \(index + 1): \(diagnostic.reasonTitle)" : diagnostic.reasonTitle,
                        reasonMessage: diagnostic.reasonMessage,
                        extractedText: ocrText
                    )
                    return
                }

                let section = IngredientParser.extractIngredientsSection(ocrText)
                let parsed = IngredientParser.parseIngredients(section)
                if parsed.isEmpty {
                    activePhotoIndex = index
                    isAnalyzing = false
                    analyzingStep = ""
                    readabilityPopup = ReadabilityResult(
                        isReadable: false,
                        reasonTitle: photos.count > 1 ? "Photo \(index + 1): Ingredients Not Clear" : "Ingredients Box Not Clear",
                        reasonMessage: "Couldn't isolate clear ingredients in \(photoLabel). Adjust its crop box tightly around the text or retake it.",
                        extractedText: ocrText
                    )
                    return
                }

                perPhotoRaw.append(ocrText)
                perPhotoSections.append(section)
                perPhotoParsed.append(parsed)
            }

            let dedup = IngredientParser.mergeAndDeduplicate(perPhotoParsed)
            await analyzeAndSaveMergedIngredients(
                parsed: dedup.ingredients,
                duplicatesRemoved: dedup.duplicatesRemoved,
                photoCount: photos.count,
                croppedImages: croppedImages,
                rawOcrText: perPhotoRaw.joined(separator: "\n\n---\n\n"),
                section: perPhotoSections.joined(separator: "\n\n---\n\n"),
                productHint: photos.count > 1 ? "Scanned Food (\(photos.count) Photos)" : "Scanned Food Packet"
            )
        }
    }

    func runSampleScan() {
        let samplePacketText = """
        INGREDIENTS: Potato (62%), Edible Vegetable Oil (Palmolein Oil) (28%),
        Seasoning 10% (Iodised Salt, Sugar, Onion Powder, Chilli Powder, Turmeric,
        Maltodextrin, Flavour Enhancers (INS 621, INS 627, INS 631),
        Acidity Regulator (INS 330), Antioxidant (TBHQ / INS 319),
        Colours (Tartrazine E102, Titanium Dioxide E171)),
        Cold-Pressed Mustard Oil.
        NUTRITIONAL INFORMATION: Energy 535 kcal per 100g.
        """

        Task {
            destination = .cameraScan
            queuedPhotos = []
            activePhotoIndex = nil
            isAnalyzing = true
            analyzingStep = "Parsing sample chips packet..."
            readabilityPopup = nil

            let section = IngredientParser.extractIngredientsSection(samplePacketText)
            let parsed = IngredientParser.parseIngredients(section)
            await analyzeAndSaveMergedIngredients(
                parsed: parsed,
                duplicatesRemoved: 0,
                photoCount: 1,
                croppedImages: [],
                rawOcrText: samplePacketText,
                section: section,
                productHint: "Sample Chips Packet"
            )
        }
    }

    private func analyzeAndSaveMergedIngredients(
        parsed: [ParsedIngredient],
        duplicatesRemoved: Int,
        photoCount: Int,
        croppedImages: [UIImage],
        rawOcrText: String,
        section: String,
        productHint: String
    ) async {
        analyzingStep = "Searching Wikipedia, PubChem (NIH), DuckDuckGo & Open Food Facts for \(parsed.count) unique ingredients..."

        let analyzed = await researchService.researchAll(parsed)
        let timing = MealTimingAnalyzer.evaluate(analyzed)
        let hasAnyPct = analyzed.contains { $0.percentage != nil }
        let onlineOk = analyzed.contains { $0.searchedOnline }

        let draft = ScanResult(
            id: "",
            productHint: productHint,
            rawOcrText: rawOcrText,
            ingredientsSectionText: section,
            editedIngredientsText: nil,
            ingredients: analyzed,
            timingRecommendation: timing,
            hasAnyPercentage: hasAnyPct,
            onlineSearchSucceeded: onlineOk,
            photoCount: photoCount,
            duplicatesRemoved: duplicatesRemoved,
            croppedImagePaths: [],
            scanTimestampMs: Int64(Date().timeIntervalSince1970 * 1000)
        )

        let saved = await historyRepository.saveScan(result: draft, croppedImages: croppedImages)
        let updatedHistory = await historyRepository.listHistory()

        savedHistory = updatedHistory
        queuedPhotos = []
        activePhotoIndex = nil
        isAnalyzing = false
        analyzingStep = ""
        scanResult = saved
        selectedIngredient = nil
        highlightUnlistedSection = false
        destination = .results
    }

    func openIngredientEditor(focusIngredientId: String? = nil) {
        selectedIngredient = nil
        focusEditIngredientId = focusIngredientId
        isEditingIngredients = true
    }

    func dismissIngredientEditor() {
        isEditingIngredients = false
        focusEditIngredientId = nil
    }

    func reanalyzeEditedIngredients(_ edits: [EditableIngredientDraft]) {
        guard let current = scanResult else { return }
        let parsed = edits.compactMap { IngredientParser.fromEditedEntry(name: $0.name, percentageText: $0.percentageText) }
        guard !parsed.isEmpty else { return }

        Task {
            isEditingIngredients = false
            focusEditIngredientId = nil
            selectedIngredient = nil
            isAnalyzing = true
            analyzingStep = "Re-analyzing \(parsed.count) corrected ingredients across multiple public web sources..."

            let dedup = IngredientParser.mergeAndDeduplicate([parsed])
            let analyzed = await researchService.researchAll(dedup.ingredients)
            let timing = MealTimingAnalyzer.evaluate(analyzed)
            let hasAnyPct = analyzed.contains { $0.percentage != nil }
            let onlineOk = analyzed.contains { $0.searchedOnline }

            let editedSummaryText = dedup.ingredients.map { item -> String in
                if let pct = item.percentage {
                    let pctLabel = pct.truncatingRemainder(dividingBy: 1) == 0 ? "\(Int(pct))%" : String(format: "%.1f%%", pct)
                    return "\(item.displayName) (\(pctLabel))"
                }
                return item.displayName
            }.joined(separator: ", ")

            let updated = ScanResult(
                id: current.id,
                productHint: current.productHint,
                rawOcrText: current.rawOcrText,
                ingredientsSectionText: current.ingredientsSectionText,
                editedIngredientsText: editedSummaryText,
                ingredients: analyzed,
                timingRecommendation: timing,
                hasAnyPercentage: hasAnyPct,
                onlineSearchSucceeded: onlineOk,
                photoCount: current.photoCount,
                duplicatesRemoved: dedup.duplicatesRemoved,
                croppedImagePaths: current.croppedImagePaths,
                scanTimestampMs: current.scanTimestampMs
            )

            let saved = await historyRepository.saveScan(result: updated, croppedImages: [])
            let updatedHistory = await historyRepository.listHistory()

            isAnalyzing = false
            analyzingStep = ""
            scanResult = saved
            savedHistory = updatedHistory
        }
    }

    func dismissReadabilityPopupToAdjustCrop() {
        readabilityPopup = nil
    }

    func dismissReadabilityPopupAndRetake() {
        retakeActivePhoto()
    }
}
