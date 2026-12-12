import SwiftUI

struct HistoryHomeView: View {
    @ObservedObject var viewModel: ScannerViewModel

    var body: some View {
        NavigationStack {
            ScrollView {
                LazyVStack(spacing: 14) {
                    newScanCard

                    HStack(spacing: 8) {
                        Image(systemName: "clock.arrow.circlepath")
                            .foregroundStyle(.tint)
                        Text("Previous Scans (\(viewModel.savedHistory.count))")
                            .font(.headline)
                        Spacer()
                    }
                    .padding(.top, 4)

                    if viewModel.isLoadingHistory {
                        ProgressView()
                            .padding(.vertical, 32)
                    } else if viewModel.savedHistory.isEmpty {
                        emptyHistoryCard
                    } else {
                        ForEach(viewModel.savedHistory) { item in
                            SavedScanCard(
                                summary: item,
                                onTap: { viewModel.openSavedScan(scanId: item.id) },
                                onDelete: { viewModel.deleteSavedScan(scanId: item.id) }
                            )
                        }
                    }
                }
                .padding(16)
            }
            .navigationTitle("Food Content Scanner")
            .navigationBarTitleDisplayMode(.large)
        }
    }

    private var newScanCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("Scan a New Food Packet")
                .font(.headline)
            Text("Open the camera only when ready to photograph an ingredients label, crop it cleanly, or review your saved scans below.")
                .font(.caption)
                .foregroundStyle(.secondary)

            HStack(spacing: 10) {
                Button {
                    viewModel.startNewScan()
                } label: {
                    Label("New Scan", systemImage: "camera.fill")
                        .fontWeight(.bold)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 12)
                }
                .buttonStyle(.borderedProminent)

                Button {
                    viewModel.runSampleScan()
                } label: {
                    Label("Demo", systemImage: "sparkles")
                        .padding(.vertical, 12)
                        .padding(.horizontal, 10)
                }
                .buttonStyle(.bordered)
            }
        }
        .padding(16)
        .background(Color.accentColor.opacity(0.10))
        .overlay(
            RoundedRectangle(cornerRadius: 18)
                .stroke(Color.accentColor.opacity(0.25), lineWidth: 1)
        )
        .clipShape(RoundedRectangle(cornerRadius: 18))
    }

    private var emptyHistoryCard: some View {
        VStack(spacing: 8) {
            Image(systemName: "clock.arrow.circlepath")
                .font(.system(size: 32))
                .foregroundStyle(.secondary)
            Text("No previous scans saved on this iPhone yet")
                .font(.subheadline)
                .fontWeight(.semibold)
                .multilineTextAlignment(.center)
            Text("Tap New Scan to capture a food label. Completed scans and their cropped photos are saved here automatically.")
                .font(.caption)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)
        }
        .frame(maxWidth: .infinity)
        .padding(24)
        .background(Color(.secondarySystemBackground))
        .clipShape(RoundedRectangle(cornerRadius: 16))
    }
}

private struct SavedScanCard: View {
    let summary: SavedScanSummary
    let onTap: () -> Unit
    let onDelete: () -> Unit

    private var formattedDate: String {
        let date = Date(timeIntervalSince1970: TimeInterval(summary.scanTimestampMs) / 1000.0)
        let formatter = DateFormatter()
        formatter.dateFormat = "dd MMM yyyy • hh:mm a"
        return formatter.string(from: date)
    }

    var body: some View {
        HStack(spacing: 12) {
            if let thumbPath = summary.croppedImagePaths.first,
               let uiImage = UIImage(contentsOfFile: thumbPath) {
                Image(uiImage: uiImage)
                    .resizable()
                    .scaledToFill()
                    .frame(width: 64, height: 64)
                    .clipShape(RoundedRectangle(cornerRadius: 12))
            } else {
                RoundedRectangle(cornerRadius: 12)
                    .fill(Color(.tertiarySystemFill))
                    .frame(width: 64, height: 64)
                    .overlay {
                        Image(systemName: "photo")
                            .foregroundStyle(.secondary)
                    }
            }

            VStack(alignment: .leading, spacing: 4) {
                Text(summary.title)
                    .font(.subheadline)
                    .fontWeight(.bold)
                    .foregroundStyle(.primary)
                    .lineLimit(1)

                Text("\(formattedDate) • \(summary.ingredientCount) items")
                    .font(.caption)
                    .foregroundStyle(.secondary)
                    .lineLimit(1)

                Text(summary.timingHeadline)
                    .font(.caption2)
                    .fontWeight(.semibold)
                    .foregroundStyle(.tint)
                    .lineLimit(1)

                HStack(spacing: 6) {
                    if summary.deepRedCount > 0 {
                        badge("\(summary.deepRedCount) Do Not Eat", bg: SafetyTier.deepRed.containerColor, fg: SafetyTier.deepRed.onContainerColor)
                    }
                    if summary.redCount > 0 {
                        badge("\(summary.redCount) Bad", bg: SafetyTier.red.containerColor, fg: SafetyTier.red.onContainerColor)
                    }
                    if summary.greenCount > 0 {
                        badge("\(summary.greenCount) Good", bg: SafetyTier.green.containerColor, fg: SafetyTier.green.onContainerColor)
                    }
                    if !summary.croppedImagePaths.isEmpty {
                        badge("\(summary.croppedImagePaths.count) crop(s)", bg: Color(.tertiarySystemFill), fg: .secondary)
                    }
                }
            }

            Spacer()

            Button(role: .destructive, action: onDelete) {
                Image(systemName: "trash")
                    .foregroundStyle(.secondary)
                    .padding(8)
            }
            .buttonStyle(.plain)
        }
        .padding(12)
        .background(Color(.secondarySystemBackground))
        .overlay(
            RoundedRectangle(cornerRadius: 16)
                .stroke(
                    summary.deepRedCount > 0 ? SafetyTier.deepRed.sliceColor.opacity(0.6) : Color(.separator).opacity(0.35),
                    lineWidth: summary.deepRedCount > 0 ? 1.5 : 1
                )
        )
        .clipShape(RoundedRectangle(cornerRadius: 16))
        .contentShape(Rectangle())
        .onTapGesture(perform: onTap)
    }

    private func badge(_ text: String, bg: Color, fg: Color) -> some View {
        Text(text)
            .font(.caption2)
            .fontWeight(.bold)
            .foregroundStyle(fg)
            .padding(.horizontal, 8)
            .padding(.vertical, 3)
            .background(bg)
            .clipShape(Capsule())
    }
}
