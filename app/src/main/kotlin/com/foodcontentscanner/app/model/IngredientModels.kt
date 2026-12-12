package com.foodcontentscanner.app.model

import androidx.compose.ui.graphics.Color

enum class SafetyTier(
    val title: String,
    val shortBadge: String,
    val guidance: String,
    val sliceColor: Color,
    val containerColor: Color,
    val onContainerColor: Color,
    val severityRank: Int,
) {
    GREEN(
        title = "Good to Eat",
        shortBadge = "GREEN • SAFE",
        guidance = "Wholesome, nutritious, and generally safe for regular consumption.",
        sliceColor = Color(0xFF16A34A),
        containerColor = Color(0xFFDCFCE7),
        onContainerColor = Color(0xFF14532D),
        severityRank = 0,
    ),
    YELLOW(
        title = "Eat Early (Freshness Sensitive)",
        shortBadge = "YELLOW • EAT EARLY",
        guidance = "Good to eat when fresh, but degrades, oxidizes, or loses quality if kept or eaten late.",
        sliceColor = Color(0xFFEAB308),
        containerColor = Color(0xFFFEF9C3),
        onContainerColor = Color(0xFF713F12),
        severityRank = 1,
    ),
    ORANGE(
        title = "Good, But Bad to Eat More",
        shortBadge = "ORANGE • MODERATION",
        guidance = "Acceptable in small quantities, but excessive or frequent intake is harmful.",
        sliceColor = Color(0xFFF97316),
        containerColor = Color(0xFFFFEDD5),
        onContainerColor = Color(0xFF7C2D12),
        severityRank = 2,
    ),
    RED(
        title = "Bad to Eat",
        shortBadge = "RED • AVOID",
        guidance = "Synthetic additive or high-risk processed ingredient linked to health concerns.",
        sliceColor = Color(0xFFDC2626),
        containerColor = Color(0xFFFEE2E2),
        onContainerColor = Color(0xFF7F1D1D),
        severityRank = 3,
    ),
    DEEP_RED(
        title = "Very Bad — DO NOT EAT AT ALL",
        shortBadge = "DEEP RED • DO NOT EAT",
        guidance = "Banned or strictly prohibited by food safety authorities due to severe health risks.",
        sliceColor = Color(0xFF7F1D1D),
        containerColor = Color(0xFFFECDD3),
        onContainerColor = Color(0xFF4C0519),
        severityRank = 4,
    ),
}

enum class TimeSlotVerdict(
    val label: String,
    val bgColor: Color,
    val textColor: Color,
) {
    BEST("Best", Color(0xFFDCFCE7), Color(0xFF14532D)),
    OKAY("Small Portion", Color(0xFFFEF9C3), Color(0xFF713F12)),
    AVOID("Avoid", Color(0xFFFEE2E2), Color(0xFF7F1D1D)),
}

data class MealTimingRecommendation(
    val headline: String,
    val morningVerdict: TimeSlotVerdict,
    val eveningVerdict: TimeSlotVerdict,
    val nightVerdict: TimeSlotVerdict,
    val whyExplanation: String,
)

enum class RegulatoryCategory {
    BAN,
    RESTRICTION,
    RECOMMENDATION,
}

data class RegulatoryFinding(
    val category: RegulatoryCategory,
    val authority: String,
    val detail: String,
    val sourceTitle: String,
    val sourceUrl: String,
)

data class ParsedIngredient(
    val rawText: String,
    val displayName: String,
    val searchQueryName: String,
    val additiveCode: String? = null,
    val percentage: Double? = null,
)

data class IngredientAnalysis(
    val id: String,
    val displayName: String,
    val chemicalName: String,
    val additiveCode: String?,
    val percentage: Double?,
    val tier: SafetyTier,
    val whyGoodOrBad: String,
    val bodyBenefits: String?,
    val harmsAndRisks: String?,
    val bans: List<RegulatoryFinding>,
    val restrictions: List<RegulatoryFinding>,
    val recommendations: List<RegulatoryFinding>,
    val webSummary: String?,
    val sourceLabel: String,
    val sourceUrl: String?,
    val searchedOnline: Boolean,
    val verificationNote: String = "",
)

data class ReadabilityResult(
    val isReadable: Boolean,
    val reasonTitle: String,
    val reasonMessage: String,
    val extractedText: String = "",
)

data class ScanResult(
    val id: String = "",
    val productHint: String,
    val rawOcrText: String,
    val ingredientsSectionText: String,
    val editedIngredientsText: String? = null,
    val ingredients: List<IngredientAnalysis>,
    val timingRecommendation: MealTimingRecommendation,
    val hasAnyPercentage: Boolean,
    val onlineSearchSucceeded: Boolean,
    val photoCount: Int = 1,
    val duplicatesRemoved: Int = 0,
    val croppedImagePaths: List<String> = emptyList(),
    val scanTimestampMs: Long = System.currentTimeMillis(),
)

data class SavedScanSummary(
    val id: String,
    val title: String,
    val ingredientCount: Int,
    val deepRedCount: Int,
    val redCount: Int,
    val greenCount: Int,
    val timingHeadline: String,
    val photoCount: Int,
    val croppedImagePaths: List<String>,
    val scanTimestampMs: Long,
)
