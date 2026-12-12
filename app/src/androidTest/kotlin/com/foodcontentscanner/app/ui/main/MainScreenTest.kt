package com.foodcontentscanner.app.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.foodcontentscanner.app.domain.MealTimingAnalyzer
import com.foodcontentscanner.app.model.IngredientAnalysis
import com.foodcontentscanner.app.model.RegulatoryCategory
import com.foodcontentscanner.app.model.RegulatoryFinding
import com.foodcontentscanner.app.model.SafetyTier
import com.foodcontentscanner.app.model.ScanResult
import com.foodcontentscanner.app.ui.results.ResultsScreen
import org.junit.Rule
import org.junit.Test

class MainScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun resultsScreen_displaysTimingCardChartAndSeparatedFindings() {
        val ingredients = listOf(
            IngredientAnalysis(
                id = "1",
                displayName = "Potato",
                chemicalName = "Solanum tuberosum",
                additiveCode = null,
                percentage = 62.0,
                tier = SafetyTier.GREEN,
                whyGoodOrBad = "Whole natural vegetable.",
                bodyBenefits = "Supplies potassium and vitamin C.",
                harmsAndRisks = null,
                bans = emptyList(),
                restrictions = emptyList(),
                recommendations = emptyList(),
                webSummary = null,
                sourceLabel = "Live Web (Wikipedia)",
                sourceUrl = null,
                searchedOnline = true,
            ),
            IngredientAnalysis(
                id = "2",
                displayName = "Titanium Dioxide",
                chemicalName = "TiO2",
                additiveCode = "E 171",
                percentage = null,
                tier = SafetyTier.DEEP_RED,
                whyGoodOrBad = "Genotoxicity concerns.",
                bodyBenefits = null,
                harmsAndRisks = "Potential DNA damage.",
                bans = listOf(
                    RegulatoryFinding(
                        category = RegulatoryCategory.BAN,
                        authority = "European Union (EFSA)",
                        detail = "Banned as a food additive in EU.",
                        sourceTitle = "EFSA Official Assessment",
                        sourceUrl = "https://www.efsa.europa.eu/en/news/titanium-dioxide-e171-no-longer-considered-safe-when-used-food-additive",
                    ),
                ),
                restrictions = emptyList(),
                recommendations = emptyList(),
                webSummary = null,
                sourceLabel = "Live Web (Wikipedia)",
                sourceUrl = null,
                searchedOnline = true,
            ),
        )

        val sampleResult = ScanResult(
            productHint = "Test Packet",
            rawOcrText = "INGREDIENTS: Potato (62%), Titanium Dioxide (E171)",
            ingredientsSectionText = "Potato (62%), Titanium Dioxide (E171)",
            ingredients = ingredients,
            timingRecommendation = MealTimingAnalyzer.evaluate(ingredients),
            hasAnyPercentage = true,
            onlineSearchSucceeded = true,
        )

        composeTestRule.setContent {
            ResultsScreen(
                scanResult = sampleResult,
                selectedIngredient = null,
                highlightUnlisted = false,
                onSelectIngredient = {},
                onUnlistedSliceTapped = {},
                onBackToHistory = {},
                onScanAgain = {},
            )
        }

        composeTestRule.onNodeWithText("Best Time of Day to Eat").assertExists()
        composeTestRule.onNodeWithText("Packet Composition Pie Chart").assertExists()
        composeTestRule.onNodeWithText("Potato").assertExists()
        composeTestRule.onNodeWithText("Titanium Dioxide").assertExists()
    }
}
