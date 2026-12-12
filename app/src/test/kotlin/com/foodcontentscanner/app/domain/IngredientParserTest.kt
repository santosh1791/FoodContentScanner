package com.foodcontentscanner.app.domain

import com.foodcontentscanner.app.data.IngredientKnowledgeBase
import com.foodcontentscanner.app.model.IngredientAnalysis
import com.foodcontentscanner.app.model.RegulatoryCategory
import com.foodcontentscanner.app.model.RegulatoryFinding
import com.foodcontentscanner.app.model.SafetyTier
import com.foodcontentscanner.app.model.TimeSlotVerdict
import com.foodcontentscanner.app.util.BitmapUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IngredientParserTest {

    @Test
    fun extractSection_isolatesIngredientsBetweenHeaderAndNutrition() {
        val raw = """
            LAY'S CLASSIC SALTED
            INGREDIENTS: Potato (90%), Edible Vegetable Oil (Palmolein Oil) (8%), Iodised Salt.
            NUTRITION INFORMATION per 100g: Energy 535 kcal, Protein 6.9g
        """.trimIndent()

        val section = IngredientParser.extractIngredientsSection(raw)
        assertTrue(section.startsWith("Potato (90%)"))
        assertTrue(!section.contains("NUTRITION"))
    }

    @Test
    fun parseIngredients_extractsExactPercentagesAndSubIngredients() {
        val section = "Potato (62%), Edible Vegetable Oil (Palmolein Oil) (28%), Seasoning 10% (Iodised Salt, Sugar, Flavour Enhancers (INS 621, 627), Titanium Dioxide E171)"
        val parsed = IngredientParser.parseIngredients(section)

        val potato = parsed.firstOrNull { it.displayName.contains("Potato", ignoreCase = true) }
        assertNotNull(potato)
        assertEquals(62.0, potato!!.percentage!!, 0.01)

        val oil = parsed.firstOrNull { it.displayName.contains("Vegetable Oil", ignoreCase = true) }
        assertNotNull(oil)
        assertEquals(28.0, oil!!.percentage!!, 0.01)

        val seasoning = parsed.firstOrNull { it.displayName.contains("Seasoning", ignoreCase = true) }
        assertNotNull(seasoning)
        assertEquals(10.0, seasoning!!.percentage!!, 0.01)

        val msg = parsed.firstOrNull { it.additiveCode == "INS 621" }
        assertNotNull(msg)
        assertNull(msg!!.percentage)

        val tdo = parsed.firstOrNull { it.additiveCode == "E 171" }
        assertNotNull(tdo)
    }

    @Test
    fun parseIngredients_handlesPacketWithNoPercentages() {
        val section = "Refined Wheat Flour (Maida), Sugar, Palm Oil, Raising Agents (INS 500, INS 503), Tartrazine (E102)"
        val parsed = IngredientParser.parseIngredients(section)

        assertTrue(parsed.size >= 5)
        assertTrue(parsed.all { it.percentage == null })
        assertTrue(parsed.any { it.additiveCode == "INS 500" })
        assertTrue(parsed.any { it.additiveCode == "E 102" })
    }

    @Test
    fun readabilityChecker_rejectsShortOrGarbledOcrText() {
        val tooShort = ReadabilityChecker.checkOcrTextReadability("abc")
        assertEquals(false, tooShort.isReadable)

        val garbled = ReadabilityChecker.checkOcrTextReadability("### $$$ 123456 @@@ *** !!!")
        assertEquals(false, garbled.isReadable)

        val valid = ReadabilityChecker.checkOcrTextReadability("INGREDIENTS: Potato (90%), Vegetable Oil (8%), Salt")
        assertEquals(true, valid.isReadable)
    }

    @Test
    fun knowledgeBase_separatesBansRestrictionsAndRecommendations() {
        assertEquals(SafetyTier.GREEN, IngredientKnowledgeBase.findMatch("Potato", null)?.tier)
        assertEquals(SafetyTier.YELLOW, IngredientKnowledgeBase.findMatch("Cold-Pressed Mustard Oil", null)?.tier)

        val sugar = IngredientKnowledgeBase.findMatch("Sugar", null)!!
        assertEquals(SafetyTier.ORANGE, sugar.tier)
        assertTrue(sugar.findings.none { it.category == RegulatoryCategory.BAN })
        assertTrue(sugar.findings.none { it.category == RegulatoryCategory.RESTRICTION })
        assertTrue(sugar.findings.any { it.category == RegulatoryCategory.RECOMMENDATION })

        val tbhq = IngredientKnowledgeBase.findMatch("TBHQ", "INS 319")!!
        assertEquals(SafetyTier.RED, tbhq.tier)
        assertTrue(tbhq.findings.any { it.category == RegulatoryCategory.BAN && it.authority.contains("Japan") })
        assertTrue(tbhq.findings.any { it.category == RegulatoryCategory.RESTRICTION && it.authority.contains("FDA") })
        assertTrue(tbhq.findings.any { it.category == RegulatoryCategory.RECOMMENDATION })

        val e171 = IngredientKnowledgeBase.findMatch("Titanium Dioxide", "E 171")!!
        assertEquals(SafetyTier.DEEP_RED, e171.tier)
        assertTrue(e171.findings.any { it.category == RegulatoryCategory.BAN && it.authority.contains("European Union") && it.sourceUrl.startsWith("https://") })
    }

    @Test
    fun mealTimingAnalyzer_recommendsCorrectTimeOfDayForAggregateFoods() {
        val deepRedFood = listOf(
            fakeAnalysis(
                "Titanium Dioxide",
                SafetyTier.DEEP_RED,
                bans = listOf(RegulatoryFinding(RegulatoryCategory.BAN, "EU", "Banned", "EFSA", "https://www.efsa.europa.eu")),
            ),
        )
        val deepRedTiming = MealTimingAnalyzer.evaluate(deepRedFood)
        assertEquals(TimeSlotVerdict.AVOID, deepRedTiming.morningVerdict)
        assertEquals(TimeSlotVerdict.AVOID, deepRedTiming.eveningVerdict)
        assertEquals(TimeSlotVerdict.AVOID, deepRedTiming.nightVerdict)

        val snackFood = listOf(
            fakeAnalysis("Potato", SafetyTier.GREEN),
            fakeAnalysis("Palmolein Oil", SafetyTier.ORANGE),
            fakeAnalysis("TBHQ", SafetyTier.RED),
        )
        val snackTiming = MealTimingAnalyzer.evaluate(snackFood)
        assertEquals(TimeSlotVerdict.OKAY, snackTiming.morningVerdict)
        assertEquals(TimeSlotVerdict.AVOID, snackTiming.nightVerdict)

        val cleanFood = listOf(
            fakeAnalysis("Oats", SafetyTier.GREEN),
            fakeAnalysis("Water", SafetyTier.GREEN),
        )
        val cleanTiming = MealTimingAnalyzer.evaluate(cleanFood)
        assertEquals(TimeSlotVerdict.BEST, cleanTiming.morningVerdict)
        assertEquals(TimeSlotVerdict.BEST, cleanTiming.eveningVerdict)
        assertEquals(TimeSlotVerdict.BEST, cleanTiming.nightVerdict)
    }

    @Test
    fun consensusEngine_turmericWithFssaiAdulterantSnippet_neverShowsBannedInIndia() {
        val turmericProfile = IngredientKnowledgeBase.findMatch("Turmeric", null)
        assertNotNull(turmericProfile)

        val noisyEvidence = MultiSourceEvidence(
            ingredientName = "Turmeric",
            additiveCode = null,
            wikipediaSummary = "Turmeric is a flowering plant and culinary spice rich in antioxidants.",
            pass1NutritionSnippet = "Turmeric nutrition contains curcuminoids and dietary minerals.",
            pass2RegulatorySnippet = "In India, FSSAI banned metanil yellow adulteration in turmeric powder.",
            sourcesConsulted = listOf("Wikipedia", "PubChem (NIH)", "Open Food Facts"),
        )

        val outcome = IngredientConsensusEngine.evaluate(turmericProfile, noisyEvidence)
        assertEquals(SafetyTier.GREEN, outcome.tier)
        assertTrue(outcome.bans.isEmpty())
        assertTrue(outcome.restrictions.isEmpty())
    }

    @Test
    fun consensusEngine_treeNuts_notClassifiedAsToxicOrBanned() {
        val treeNutsProfile = IngredientKnowledgeBase.findMatch("Tree nuts", null)
        assertNotNull(treeNutsProfile)
        assertEquals(SafetyTier.YELLOW, treeNutsProfile!!.tier)

        val noisyUnlistedNutEvidence = MultiSourceEvidence(
            ingredientName = "Brazil Nut Flour",
            additiveCode = null,
            wikipediaSummary = "Brazil nut is an edible tree nut seed rich in protein, healthy fats, selenium, and vitamins.",
            pass1NutritionSnippet = "Rich in dietary fiber, minerals, and antioxidants.",
            pass2RegulatorySnippet = "Tree nuts are banned in some schools due to severe allergy and anaphylaxis risks.",
            sourcesConsulted = listOf("Wikipedia", "Open Food Facts"),
        )
        val unlistedOutcome = IngredientConsensusEngine.evaluate(null, noisyUnlistedNutEvidence)
        assertEquals(SafetyTier.YELLOW, unlistedOutcome.tier)
        assertTrue(unlistedOutcome.bans.isEmpty())
        assertTrue(unlistedOutcome.restrictions.isEmpty())
    }

    @Test
    fun bitmapUtils_computeNormalizedCropBounds_producesAccurateClampedPixels() {
        val bounds = BitmapUtils.computeNormalizedCropBounds(
            bitmapWidth = 1000,
            bitmapHeight = 2000,
            normLeft = 0.10f,
            normTop = 0.25f,
            normRight = 0.90f,
            normBottom = 0.75f,
        )
        assertEquals(100, bounds.x)
        assertEquals(500, bounds.y)
        assertEquals(800, bounds.width)
        assertEquals(1000, bounds.height)

        val clamped = BitmapUtils.computeNormalizedCropBounds(
            bitmapWidth = 400,
            bitmapHeight = 400,
            normLeft = -0.2f,
            normTop = 0.99f,
            normRight = 1.4f,
            normBottom = 1.5f,
        )
        assertTrue(clamped.x >= 0 && clamped.y >= 0)
        assertTrue(clamped.x + clamped.width <= 400)
        assertTrue(clamped.y + clamped.height <= 400)
        assertTrue(clamped.width >= 1 && clamped.height >= 1)
    }

    @Test
    fun mergeAndDeduplicate_removesOverlappingIngredientsAcrossPhotosAndKeepsPercentages() {
        val photo1 = IngredientParser.parseIngredients(
            IngredientParser.extractIngredientsSection(
                "INGREDIENTS: Potato (62%), Edible Vegetable Oil (Palmolein Oil) (28%), Iodised Salt, Sugar",
            ),
        )
        val photo2 = IngredientParser.parseIngredients(
            "Sugar (5%), Iodised Salt, Turmeric, Flavour Enhancer (INS 621), Potatoes",
        )

        val dedup = IngredientParser.mergeAndDeduplicate(listOf(photo1, photo2))

        // Overlapping Iodised Salt, Sugar, and Potato/Potatoes should be deduplicated
        assertEquals(3, dedup.duplicatesRemoved)
        assertEquals(1, dedup.ingredients.count { it.displayName.contains("Salt", ignoreCase = true) })
        assertEquals(1, dedup.ingredients.count { it.displayName.contains("Sugar", ignoreCase = true) })
        assertEquals(1, dedup.ingredients.count { it.displayName.contains("Potato", ignoreCase = true) })

        // Sugar overlapped without % in photo1 and with 5% in photo2 -> keeps 5.0%
        val sugar = dedup.ingredients.first { it.displayName.contains("Sugar", ignoreCase = true) }
        assertEquals(5.0, sugar.percentage!!, 0.01)

        // Photo 2 unique items (Turmeric, INS 621) are preserved
        assertTrue(dedup.ingredients.any { it.displayName.contains("Turmeric", ignoreCase = true) })
        assertTrue(dedup.ingredients.any { it.additiveCode == "INS 621" })
    }

    @Test
    fun fromEditedEntry_parsesCorrectedNamesCodesAndPercentages() {
        val editedWithPct = IngredientParser.fromEditedEntry("Turmeric Powder", "12.5%")
        assertNotNull(editedWithPct)
        assertEquals("Turmeric Powder", editedWithPct!!.displayName)
        assertEquals(12.5, editedWithPct.percentage!!, 0.01)

        val editedWithCode = IngredientParser.fromEditedEntry("Flavour Enhancer (INS 621)", "")
        assertNotNull(editedWithCode)
        assertEquals("INS 621", editedWithCode!!.additiveCode)
        assertNull(editedWithCode.percentage)

        assertNull(IngredientParser.fromEditedEntry(" ", "50"))
    }

    private fun fakeAnalysis(
        name: String,
        tier: SafetyTier,
        bans: List<RegulatoryFinding> = emptyList(),
        restrictions: List<RegulatoryFinding> = emptyList(),
        recommendations: List<RegulatoryFinding> = emptyList(),
    ) = IngredientAnalysis(
        id = name,
        displayName = name,
        chemicalName = name,
        additiveCode = null,
        percentage = null,
        tier = tier,
        whyGoodOrBad = "Test",
        bodyBenefits = null,
        harmsAndRisks = null,
        bans = bans,
        restrictions = restrictions,
        recommendations = recommendations,
        webSummary = null,
        sourceLabel = "Test",
        sourceUrl = null,
        searchedOnline = false,
    )
}
