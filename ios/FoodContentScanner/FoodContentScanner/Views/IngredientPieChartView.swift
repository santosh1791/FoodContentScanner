import SwiftUI

private struct PieSlice: Identifiable {
    let id: String
    let ingredient: IngredientAnalysis?
    let label: String
    let displayPercent: Double
    let color: Color
    let startDeg: Double
    let sweepDeg: Double
}

struct IngredientPieChartView: View {
    let percentageIngredients: [IngredientAnalysis]
    let selectedIngredientId: String?
    let onSliceTapped: (IngredientAnalysis) -> Unit
    let onUnlistedSliceTapped: () -> Unit

    private var slices: [PieSlice] {
        buildSlices(from: percentageIngredients)
    }

    var body: some View {
        VStack(spacing: 8) {
            Canvas { ctx, size in
                let cx = size.width / 2
                let cy = size.height / 2
                let baseRadius = min(size.width, size.height) * 0.42

                for slice in slices {
                    let isSelected = slice.ingredient?.id == selectedIngredientId
                    let pop: CGFloat = isSelected ? 8 : 0
                    let midRad = (slice.startDeg + slice.sweepDeg / 2) * .pi / 180.0
                    let center = CGPoint(x: cx + cos(midRad) * pop, y: cy + sin(midRad) * pop)

                    var path = Path()
                    path.move(to: center)
                    path.addArc(
                        center: center,
                        radius: baseRadius,
                        startAngle: .degrees(slice.startDeg),
                        endAngle: .degrees(slice.startDeg + slice.sweepDeg),
                        clockwise: false
                    )
                    path.closeSubpath()

                    ctx.fill(path, with: .color(slice.color))
                    ctx.stroke(path, with: .color(.white), lineWidth: isSelected ? 3.5 : 2)

                    if slice.sweepDeg >= 22 {
                        let labelRadius = baseRadius * 0.64
                        let lx = center.x + cos(midRad) * labelRadius
                        let ly = center.y + sin(midRad) * labelRadius
                        let pctText = slice.displayPercent.truncatingRemainder(dividingBy: 1) == 0
                            ? "\(Int(slice.displayPercent))%"
                            : String(format: "%.1f%%", slice.displayPercent)

                        let resolved = ctx.resolve(
                            Text(pctText)
                                .font(.system(size: 13, weight: .bold))
                                .foregroundColor(.white)
                        )
                        ctx.draw(resolved, at: CGPoint(x: lx, y: ly), anchor: .center)
                    }
                }
            }
            .frame(width: 270, height: 270)
            .contentShape(Circle())
            .gesture(
                SpatialTapGesture()
                    .onEnded { value in
                        let cx: CGFloat = 135
                        let cy: CGFloat = 135
                        let dx = value.location.x - cx
                        let dy = value.location.y - cy
                        let radius = 270 * 0.42
                        guard hypot(dx, dy) <= radius + 12 else { return }

                        let rawDeg = atan2(dy, dx) * 180.0 / .pi
                        let clockDeg = ((rawDeg + 90).truncatingRemainder(dividingBy: 360) + 360).truncatingRemainder(dividingBy: 360)
                        let hit = slices.first { slice in
                            let start = ((slice.startDeg + 90).truncatingRemainder(dividingBy: 360) + 360).truncatingRemainder(dividingBy: 360)
                            return clockDeg >= start && clockDeg < start + slice.sweepDeg
                        } ?? slices.last

                        if let hit {
                            if let ing = hit.ingredient {
                                onSliceTapped(ing)
                            } else {
                                onUnlistedSliceTapped()
                            }
                        }
                    }
            )

            Text("Tap any pie slice to inspect chemical name, health impact & bans")
                .font(.caption)
                .fontWeight(.medium)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)
        }
        .frame(maxWidth: .infinity)
    }

    private func buildSlices(from items: [IngredientAnalysis]) -> [PieSlice] {
        guard !items.isEmpty else { return [] }
        let rawTotal = items.compactMap(\.percentage).reduce(0, +)
        let hasRemainder = rawTotal < 99.0
        let scale = rawTotal > 100.0 ? (100.0 / rawTotal) : 1.0

        var out: [PieSlice] = []
        var start = -90.0

        for item in items {
            guard let pct = item.percentage else { continue }
            let sweep = (pct * scale) / 100.0 * 360.0
            out.append(PieSlice(
                id: item.id,
                ingredient: item,
                label: item.displayName,
                displayPercent: pct,
                color: item.tier.sliceColor,
                startDeg: start,
                sweepDeg: sweep
            ))
            start += sweep
        }

        if hasRemainder {
            let remPct = max(100.0 - rawTotal, 0.5)
            let sweep = min(remPct / 100.0 * 360.0, 270.0 - start)
            if sweep > 1.0 {
                out.append(PieSlice(
                    id: "unlisted_remainder",
                    ingredient: nil,
                    label: "Other Unlisted %",
                    displayPercent: remPct,
                    color: Color(red: 0x94 / 255, green: 0xA3 / 255, blue: 0xB8 / 255),
                    startDeg: start,
                    sweepDeg: sweep
                ))
            }
        }
        return out
    }
}
