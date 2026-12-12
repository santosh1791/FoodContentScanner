import SwiftUI

enum SafetyTier: String, Codable, CaseIterable {
    case green = "GREEN"
    case yellow = "YELLOW"
    case orange = "ORANGE"
    case red = "RED"
    case deepRed = "DEEP_RED"

    var title: String {
        switch self {
        case .green: return "Good to Eat"
        case .yellow: return "Eat Early (Freshness Sensitive)"
        case .orange: return "Good, But Bad to Eat More"
        case .red: return "Bad to Eat"
        case .deepRed: return "Very Bad — DO NOT EAT AT ALL"
        }
    }

    var shortBadge: String {
        switch self {
        case .green: return "GREEN • SAFE"
        case .yellow: return "YELLOW • EAT EARLY"
        case .orange: return "ORANGE • MODERATION"
        case .red: return "RED • AVOID"
        case .deepRed: return "DEEP RED • DO NOT EAT"
        }
    }

    var shortLabel: String {
        switch self {
        case .green: return "Good"
        case .yellow: return "Eat Early"
        case .orange: return "Moderation"
        case .red: return "Bad"
        case .deepRed: return "DO NOT EAT"
        }
    }

    var guidance: String {
        switch self {
        case .green: return "Wholesome, nutritious, and generally safe for regular consumption."
        case .yellow: return "Good to eat when fresh, but degrades, oxidizes, or loses quality if kept or eaten late."
        case .orange: return "Acceptable in small quantities, but excessive or frequent intake is harmful."
        case .red: return "Synthetic additive or high-risk processed ingredient linked to health concerns."
        case .deepRed: return "Banned or strictly prohibited by food safety authorities due to severe health risks."
        }
    }

    var sliceColor: Color {
        switch self {
        case .green: return Color(red: 0x16 / 255, green: 0xA3 / 255, blue: 0x4A / 255)
        case .yellow: return Color(red: 0xEA / 255, green: 0xB3 / 255, blue: 0x08 / 255)
        case .orange: return Color(red: 0xF9 / 255, green: 0x73 / 255, blue: 0x16 / 255)
        case .red: return Color(red: 0xDC / 255, green: 0x26 / 255, blue: 0x26 / 255)
        case .deepRed: return Color(red: 0x7F / 255, green: 0x1D / 255, blue: 0x1D / 255)
        }
    }

    var containerColor: Color {
        switch self {
        case .green: return Color(red: 0xDC / 255, green: 0xFC / 255, blue: 0xE7 / 255)
        case .yellow: return Color(red: 0xFE / 255, green: 0xF9 / 255, blue: 0xC3 / 255)
        case .orange: return Color(red: 0xFF / 255, green: 0xED / 255, blue: 0xD5 / 255)
        case .red: return Color(red: 0xFE / 255, green: 0xE2 / 255, blue: 0xE2 / 255)
        case .deepRed: return Color(red: 0xFE / 255, green: 0xCD / 255, blue: 0xD3 / 255)
        }
    }

    var onContainerColor: Color {
        switch self {
        case .green: return Color(red: 0x14 / 255, green: 0x53 / 255, blue: 0x2D / 255)
        case .yellow: return Color(red: 0x71 / 255, green: 0x3F / 255, blue: 0x12 / 255)
        case .orange: return Color(red: 0x7C / 255, green: 0x2D / 255, blue: 0x12 / 255)
        case .red: return Color(red: 0x7F / 255, green: 0x1D / 255, blue: 0x1D / 255)
        case .deepRed: return Color(red: 0x4C / 255, green: 0x05 / 255, blue: 0x19 / 255)
        }
    }

    var systemIconName: String {
        switch self {
        case .green: return "checkmark.circle.fill"
        case .yellow: return "clock.fill"
        case .orange, .red: return "exclamationmark.triangle.fill"
        case .deepRed: return "xmark.octagon.fill"
        }
    }
}

enum TimeSlotVerdict: String, Codable {
    case best = "BEST"
    case okay = "OKAY"
    case avoid = "AVOID"

    var label: String {
        switch self {
        case .best: return "Best"
        case .okay: return "Small Portion"
        case .avoid: return "Avoid"
        }
    }

    var bgColor: Color {
        switch self {
        case .best: return Color(red: 0xDC / 255, green: 0xFC / 255, blue: 0xE7 / 255)
        case .okay: return Color(red: 0xFE / 255, green: 0xF9 / 255, blue: 0xC3 / 255)
        case .avoid: return Color(red: 0xFE / 255, green: 0xE2 / 255, blue: 0xE2 / 255)
        }
    }

    var textColor: Color {
        switch self {
        case .best: return Color(red: 0x14 / 255, green: 0x53 / 255, blue: 0x2D / 255)
        case .okay: return Color(red: 0x71 / 255, green: 0x3F / 255, blue: 0x12 / 255)
        case .avoid: return Color(red: 0x7F / 255, green: 0x1D / 255, blue: 0x1D / 255)
        }
    }
}

struct MealTimingRecommendation: Codable, Equatable {
    let headline: String
    let morningVerdict: TimeSlotVerdict
    let eveningVerdict: TimeSlotVerdict
    let nightVerdict: TimeSlotVerdict
    let whyExplanation: String
}

enum RegulatoryCategory: String, Codable {
    case ban = "BAN"
    case restriction = "RESTRICTION"
    case recommendation = "RECOMMENDATION"
}

struct RegulatoryFinding: Codable, Identifiable, Equatable {
    var id: String { "\(category.rawValue)|\(authority)|\(sourceTitle)" }
    let category: RegulatoryCategory
    let authority: String
    let detail: String
    let sourceTitle: String
    let sourceUrl: String
}

struct ParsedIngredient: Equatable {
    let rawText: String
    let displayName: String
    let searchQueryName: String
    let additiveCode: String?
    let percentage: Double?
}

struct IngredientAnalysis: Codable, Identifiable, Equatable {
    let id: String
    let displayName: String
    let chemicalName: String
    let additiveCode: String?
    let percentage: Double?
    let tier: SafetyTier
    let whyGoodOrBad: String
    let bodyBenefits: String?
    let harmsAndRisks: String?
    let bans: [RegulatoryFinding]
    let restrictions: [RegulatoryFinding]
    let recommendations: [RegulatoryFinding]
    let webSummary: String?
    let sourceLabel: String
    let sourceUrl: String?
    let searchedOnline: Bool
    let verificationNote: String
}

struct ReadabilityResult: Equatable {
    let isReadable: Bool
    let reasonTitle: String
    let reasonMessage: String
    var extractedText: String = ""
}

struct ScanResult: Codable, Identifiable, Equatable {
    var id: String
    let productHint: String
    let rawOcrText: String
    let ingredientsSectionText: String
    var editedIngredientsText: String?
    let ingredients: [IngredientAnalysis]
    let timingRecommendation: MealTimingRecommendation
    let hasAnyPercentage: Bool
    let onlineSearchSucceeded: Bool
    let photoCount: Int
    let duplicatesRemoved: Int
    var croppedImagePaths: [String]
    let scanTimestampMs: Int64
}

struct SavedScanSummary: Identifiable, Equatable {
    let id: String
    let title: String
    let ingredientCount: Int
    let deepRedCount: Int
    let redCount: Int
    let greenCount: Int
    let timingHeadline: String
    let photoCount: Int
    let croppedImagePaths: [String]
    let scanTimestampMs: Int64
}

struct EditableIngredientDraft: Identifiable, Equatable {
    let id: String
    var name: String
    var percentageText: String
}
