import SwiftUI

struct IngredientDetailSheet: View {
    let ingredient: IngredientAnalysis
    let onEditClick: () -> Unit

    @Environment(\.openURL) private var openURL
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    tierHeaderBanner
                    titleAndChemicalHeader
                    Divider()

                    detailCard(
                        title: (ingredient.tier == .green || ingredient.tier == .yellow)
                            ? "Why It Is Good to Eat"
                            : "Why It Is Good / Bad to Eat",
                        bodyText: ingredient.whyGoodOrBad,
                        bgColor: Color(.secondarySystemBackground),
                        titleColor: .primary,
                        bodyColor: .primary
                    )

                    if let benefits = ingredient.bodyBenefits {
                        detailCard(
                            title: "How It Helps Your Body",
                            bodyText: benefits,
                            bgColor: Color(red: 0xEC / 255, green: 0xFD / 255, blue: 0xF5 / 255),
                            titleColor: Color(red: 0x06 / 255, green: 0x5F / 255, blue: 0x46 / 255),
                            bodyColor: Color(red: 0x06 / 255, green: 0x4E / 255, blue: 0x3B / 255)
                        )
                    }

                    if let harms = ingredient.harmsAndRisks {
                        let isSevere = (ingredient.tier == .deepRed || ingredient.tier == .red)
                        detailCard(
                            title: ingredient.tier == .yellow
                                ? "Why Eating Late / Old Stock Is Risky"
                                : "Why It Is Bad / Health Risks",
                            bodyText: harms,
                            bgColor: isSevere
                                ? Color(red: 0xFE / 255, green: 0xF2 / 255, blue: 0xF2 / 255)
                                : Color(red: 0xFF / 255, green: 0xF7 / 255, blue: 0xED / 255),
                            titleColor: isSevere
                                ? Color(red: 0x99 / 255, green: 0x1B / 255, blue: 0x1B / 255)
                                : Color(red: 0x9A / 255, green: 0x34 / 255, blue: 0x12 / 255),
                            bodyColor: Color(red: 0x1F / 255, green: 0x29 / 255, blue: 0x37 / 255)
                        )
                    }

                    if !ingredient.bans.isEmpty {
                        regulatoryGroupCard(
                            title: "Government Bans (\(ingredient.bans.count))",
                            subtitle: "Legally banned in food by these authorities. Tap any item to open the official source.",
                            icon: "nosign",
                            bgColor: Color(red: 0xFE / 255, green: 0xCD / 255, blue: 0xD3 / 255),
                            accentColor: Color(red: 0x7F / 255, green: 0x1D / 255, blue: 0x1D / 255),
                            findings: ingredient.bans
                        )
                    }

                    if !ingredient.restrictions.isEmpty {
                        regulatoryGroupCard(
                            title: "Legal Restrictions & Limits (\(ingredient.restrictions.count))",
                            subtitle: "Permitted only under legal caps, age exclusions, or mandatory warning labels. Tap to view source.",
                            icon: "exclamationmark.shield.fill",
                            bgColor: Color(red: 0xFF / 255, green: 0xED / 255, blue: 0xD5 / 255),
                            accentColor: Color(red: 0x9A / 255, green: 0x34 / 255, blue: 0x12 / 255),
                            findings: ingredient.restrictions
                        )
                    }

                    if !ingredient.recommendations.isEmpty {
                        regulatoryGroupCard(
                            title: "Usage Recommendations (\(ingredient.recommendations.count))",
                            subtitle: "Health-agency guidance on moderation or reducing intake (not a legal ban). Tap to view source.",
                            icon: "hand.thumbsup.fill",
                            bgColor: Color(red: 0xE0 / 255, green: 0xF2 / 255, blue: 0xFE / 255),
                            accentColor: Color(red: 0x07 / 255, green: 0x59 / 255, blue: 0x85 / 255),
                            findings: ingredient.recommendations
                        )
                    }

                    webResearchCard
                }
                .padding(18)
            }
            .navigationTitle("Ingredient Details")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button {
                        dismiss()
                        onEditClick()
                    } label: {
                        Label("Edit", systemImage: "pencil")
                    }
                }
                ToolbarItem(placement: .topBarTrailing) {
                    Button("Done") { dismiss() }
                }
            }
        }
    }

    private var tierHeaderBanner: some View {
        HStack(spacing: 12) {
            Image(systemName: ingredient.tier.systemIconName)
                .foregroundStyle(.white)
                .frame(width: 40, height: 40)
                .background(ingredient.tier.sliceColor)
                .clipShape(Circle())

            VStack(alignment: .leading, spacing: 2) {
                Text(ingredient.tier.shortBadge)
                    .font(.caption2)
                    .fontWeight(.bold)
                    .foregroundStyle(ingredient.tier.onContainerColor)
                Text(ingredient.tier.title)
                    .font(.subheadline)
                    .fontWeight(.bold)
                    .foregroundStyle(ingredient.tier.onContainerColor)
                Text(ingredient.tier.guidance)
                    .font(.caption)
                    .foregroundStyle(ingredient.tier.onContainerColor.opacity(0.88))
            }
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(ingredient.tier.containerColor)
        .clipShape(RoundedRectangle(cornerRadius: 16))
    }

    private var titleAndChemicalHeader: some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack {
                Text(ingredient.displayName)
                    .font(.title2)
                    .fontWeight(.bold)
                Spacer()
                if let pct = ingredient.percentage {
                    let label = pct.truncatingRemainder(dividingBy: 1) == 0 ? "\(Int(pct))%" : String(format: "%.1f%%", pct)
                    Text(label)
                        .font(.caption)
                        .fontWeight(.bold)
                        .foregroundStyle(.white)
                        .padding(.horizontal, 12)
                        .padding(.vertical, 5)
                        .background(ingredient.tier.sliceColor)
                        .clipShape(Capsule())
                }
            }

            HStack(alignment: .top, spacing: 6) {
                Image(systemName: "flask.fill")
                    .foregroundStyle(.tint)
                Text("Chemical / Scientific Name: \(ingredient.chemicalName)")
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
            }
        }
    }

    private func detailCard(title: String, bodyText: String, bgColor: Color, titleColor: Color, bodyColor: Color) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title)
                .font(.subheadline)
                .fontWeight(.bold)
                .foregroundStyle(titleColor)
            Text(bodyText)
                .font(.subheadline)
                .foregroundStyle(bodyColor)
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(bgColor)
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }

    private func regulatoryGroupCard(
        title: String,
        subtitle: String,
        icon: String,
        bgColor: Color,
        accentColor: Color,
        findings: [RegulatoryFinding]
    ) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 8) {
                Image(systemName: icon)
                    .foregroundStyle(accentColor)
                VStack(alignment: .leading, spacing: 2) {
                    Text(title)
                        .font(.subheadline)
                        .fontWeight(.bold)
                        .foregroundStyle(accentColor)
                    Text(subtitle)
                        .font(.caption2)
                        .foregroundStyle(accentColor.opacity(0.88))
                }
            }

            ForEach(findings) { finding in
                Button {
                    if let url = URL(string: finding.sourceUrl) {
                        openURL(url)
                    }
                } label: {
                    HStack(spacing: 8) {
                        VStack(alignment: .leading, spacing: 3) {
                            Text(finding.authority)
                                .font(.caption)
                                .fontWeight(.bold)
                                .foregroundStyle(accentColor)
                            Text(finding.detail)
                                .font(.caption)
                                .foregroundStyle(Color(red: 0x1F / 255, green: 0x29 / 255, blue: 0x37 / 255))
                                .multilineTextAlignment(.leading)
                            Text("Source: \(finding.sourceTitle)")
                                .font(.caption2)
                                .fontWeight(.semibold)
                                .foregroundStyle(.tint)
                        }
                        Spacer()
                        Image(systemName: "arrow.up.right")
                            .font(.caption)
                            .fontWeight(.bold)
                            .foregroundStyle(.white)
                            .frame(width: 30, height: 30)
                            .background(accentColor)
                            .clipShape(Circle())
                    }
                    .padding(12)
                    .background(.white)
                    .overlay(
                        RoundedRectangle(cornerRadius: 12)
                            .stroke(accentColor.opacity(0.35), lineWidth: 1)
                    )
                    .clipShape(RoundedRectangle(cornerRadius: 12))
                }
                .buttonStyle(.plain)
            }
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(bgColor)
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }

    private var webResearchCard: some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack(spacing: 6) {
                Image(systemName: "globe")
                    .foregroundStyle(.tint)
                Text(ingredient.sourceLabel)
                    .font(.caption)
                    .fontWeight(.bold)
                    .foregroundStyle(.tint)
            }
            Text(ingredient.webSummary
                 ?? (ingredient.searchedOnline
                     ? "Checked live multi-source databases on your iPhone; matched against food-safety knowledge base."
                     : "Device was offline or remote lookup timed out; showing built-in food safety reference."))
                .font(.caption)
                .foregroundStyle(.secondary)

            if !ingredient.verificationNote.isEmpty {
                Text(ingredient.verificationNote)
                    .font(.caption2)
                    .fontWeight(.semibold)
                    .foregroundStyle(.tint)
            }

            if let urlStr = ingredient.sourceUrl, let url = URL(string: urlStr) {
                Button {
                    openURL(url)
                } label: {
                    Label("Open Web Reference in Safari", systemImage: "arrow.up.right.square")
                        .font(.caption)
                }
                .buttonStyle(.bordered)
                .padding(.top, 4)
            }
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color(.secondarySystemBackground))
        .clipShape(RoundedRectangle(cornerRadius: 14))
    }
}
