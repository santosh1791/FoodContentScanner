import UIKit

final class ScanHistoryRepository {

    private let historyRoot: URL

    init() {
        let docs = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask).first!
        self.historyRoot = docs.appendingPathComponent("scan_history", isDirectory: true)
        try? FileManager.default.createDirectory(at: historyRoot, withIntermediateDirectories: true)
    }

    func saveScan(result: ScanResult, croppedImages: [UIImage]) async -> ScanResult {
        await Task.detached(priority: .utility) {
            let scanId = result.id.isEmpty
                ? "\(result.scanTimestampMs)_\(UUID().uuidString.prefix(8))"
                : result.id
            let scanDir = self.historyRoot.appendingPathComponent(scanId, isDirectory: true)
            try? FileManager.default.createDirectory(at: scanDir, withIntermediateDirectories: true)

            let savedPaths: [String]
            if !croppedImages.isEmpty {
                savedPaths = croppedImages.enumerated().compactMap { idx, img in
                    let fileURL = scanDir.appendingPathComponent("crop_\(idx).jpg")
                    guard let data = img.jpegData(compressionQuality: 0.9) else { return nil }
                    do {
                        try data.write(to: fileURL, options: .atomic)
                        return fileURL.path
                    } catch {
                        return nil
                    }
                }
            } else {
                savedPaths = result.croppedImagePaths
            }

            var finalResult = result
            finalResult.id = scanId
            finalResult.croppedImagePaths = savedPaths

            let reportURL = scanDir.appendingPathComponent("report.json")
            let encoder = JSONEncoder()
            encoder.outputFormatting = [.prettyPrinted]
            if let data = try? encoder.encode(finalResult) {
                try? data.write(to: reportURL, options: .atomic)
            }
            return finalResult
        }.value
    }

    func listHistory() async -> [SavedScanSummary] {
        await Task.detached(priority: .utility) {
            guard let dirs = try? FileManager.default.contentsOfDirectory(
                at: self.historyRoot,
                includingPropertiesForKeys: [.isDirectoryKey]
            ) else {
                return []
            }

            let decoder = JSONDecoder()
            let summaries: [SavedScanSummary] = dirs.compactMap { dir in
                let reportURL = dir.appendingPathComponent("report.json")
                guard let data = try? Data(contentsOf: reportURL),
                      let result = try? decoder.decode(ScanResult.self, from: data) else {
                    return nil
                }
                let topNames = result.ingredients.prefix(3).map(\.displayName).joined(separator: ", ")
                let remainder = max(result.ingredients.count - 3, 0)
                let title: String
                if topNames.isEmpty {
                    title = result.productHint
                } else if remainder > 0 {
                    title = "\(topNames) +\(remainder) more"
                } else {
                    title = topNames
                }

                let existingCrops = result.croppedImagePaths.filter {
                    FileManager.default.fileExists(atPath: $0)
                }

                return SavedScanSummary(
                    id: result.id,
                    title: title,
                    ingredientCount: result.ingredients.count,
                    deepRedCount: result.ingredients.filter { $0.tier == .deepRed }.count,
                    redCount: result.ingredients.filter { $0.tier == .red }.count,
                    greenCount: result.ingredients.filter { $0.tier == .green }.count,
                    timingHeadline: result.timingRecommendation.headline,
                    photoCount: result.photoCount,
                    croppedImagePaths: existingCrops,
                    scanTimestampMs: result.scanTimestampMs
                )
            }

            return summaries.sorted { $0.scanTimestampMs > $1.scanTimestampMs }
        }.value
    }

    func loadScan(scanId: String) async -> ScanResult? {
        await Task.detached(priority: .utility) {
            let reportURL = self.historyRoot
                .appendingPathComponent(scanId, isDirectory: true)
                .appendingPathComponent("report.json")
            guard let data = try? Data(contentsOf: reportURL),
                  var loaded = try? JSONDecoder().decode(ScanResult.self, from: data) else {
                return nil
            }
            loaded.croppedImagePaths = loaded.croppedImagePaths.filter {
                FileManager.default.fileExists(atPath: $0)
            }
            return loaded
        }.value
    }

    func deleteScan(scanId: String) async {
        await Task.detached(priority: .utility) {
            let dir = self.historyRoot.appendingPathComponent(scanId, isDirectory: true)
            try? FileManager.default.removeItem(at: dir)
        }.value
    }
}
