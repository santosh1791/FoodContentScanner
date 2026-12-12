package com.foodcontentscanner.app.domain

import com.foodcontentscanner.app.model.IngredientAnalysis
import com.foodcontentscanner.app.model.MealTimingRecommendation
import com.foodcontentscanner.app.model.SafetyTier
import com.foodcontentscanner.app.model.TimeSlotVerdict
import java.util.Locale

object MealTimingAnalyzer {

    fun evaluate(ingredients: List<IngredientAnalysis>): MealTimingRecommendation {
        if (ingredients.isEmpty()) {
            return MealTimingRecommendation(
                headline = "No Timing Data Available",
                morningVerdict = TimeSlotVerdict.OKAY,
                eveningVerdict = TimeSlotVerdict.OKAY,
                nightVerdict = TimeSlotVerdict.AVOID,
                whyExplanation = "No ingredients were detected to determine the best time of day.",
            )
        }

        val deepRedItems = ingredients.filter { it.tier == SafetyTier.DEEP_RED }
        val redItems = ingredients.filter { it.tier == SafetyTier.RED }
        val orangeItems = ingredients.filter { it.tier == SafetyTier.ORANGE }
        val yellowItems = ingredients.filter { it.tier == SafetyTier.YELLOW }

        val allNamesLower = ingredients.joinToString(" ") {
            "${it.displayName} ${it.chemicalName}".lowercase(Locale.ROOT)
        }

        val hasSugarsOrRefinedCarbs = listOf(
            "sugar", "sucrose", "dextrose", "glucose", "fructose", "hfcs",
            "syrup", "maltodextrin", "maida", "refined wheat", "starch", "potato",
        ).any { allNamesLower.contains(it) }

        val hasHeavyOilsOrFriedFat = listOf(
            "palm", "palmolein", "vegetable oil", "fried", "hydrogenated",
            "trans fat", "butter", "cream", "cheese",
        ).any { allNamesLower.contains(it) }

        val hasHighSodiumOrSpice = listOf(
            "salt", "sodium", "chilli", "chili", "pepper", "citric acid", "msg", "621",
        ).any { allNamesLower.contains(it) }

        val hasCaffeineOrStimulant = listOf(
            "caffeine", "cocoa", "cacao", "coffee", "green tea", "guarana",
        ).any { allNamesLower.contains(it) }

        // 1. Contains DEEP_RED banned/toxic substances -> Avoid anytime
        if (deepRedItems.isNotEmpty()) {
            val names = deepRedItems.joinToString(", ") { it.displayName }
            return MealTimingRecommendation(
                headline = "Avoid Eating at Any Time of Day",
                morningVerdict = TimeSlotVerdict.AVOID,
                eveningVerdict = TimeSlotVerdict.AVOID,
                nightVerdict = TimeSlotVerdict.AVOID,
                whyExplanation = "This food contains Deep Red banned or toxic ingredient(s) ($names). Regardless of whether you eat it in the morning, evening, or night, these additives carry documented regulatory bans or toxicity risks.",
            )
        }

        // 2. Heavy ultra-processed snacks (RED additives + sugars/oils/sodium)
        if (redItems.isNotEmpty() || (hasHeavyOilsOrFriedFat && hasSugarsOrRefinedCarbs)) {
            val reasons = buildList {
                if (hasSugarsOrRefinedCarbs) {
                    add("fast-absorbing carbs/sugars spike blood glucose less severely in the morning when insulin sensitivity and daily activity are highest")
                }
                if (hasHeavyOilsOrFriedFat) {
                    add("heavy fats/oils take 4–6 hours to digest and cause reflux or fat storage if eaten at night")
                }
                if (hasHighSodiumOrSpice) {
                    add("salt and spices increase thirst, water retention, and sleep disturbance late at night")
                }
                if (redItems.isNotEmpty()) {
                    add("synthetic additives (${redItems.take(2).joinToString(", ") { it.displayName }}) should be strictly limited and avoided before bedtime")
                }
                if (hasCaffeineOrStimulant) {
                    add("cocoa/stimulants can delay sleep if eaten in the evening or night")
                }
            }

            return MealTimingRecommendation(
                headline = "Best in Morning (Small Portion) • Avoid at Night",
                morningVerdict = TimeSlotVerdict.OKAY,
                eveningVerdict = if (hasCaffeineOrStimulant || redItems.size >= 2) TimeSlotVerdict.AVOID else TimeSlotVerdict.OKAY,
                nightVerdict = TimeSlotVerdict.AVOID,
                whyExplanation = "Eat only occasionally and preferably in the morning or early afternoon: ${reasons.joinToString("; ")}.",
            )
        }

        // 3. Perishable / Freshness-sensitive whole foods (YELLOW) or natural carbs
        if (yellowItems.isNotEmpty() || hasCaffeineOrStimulant || hasSugarsOrRefinedCarbs) {
            val reasons = buildList {
                if (yellowItems.isNotEmpty()) {
                    add("freshness-sensitive ingredients (${yellowItems.take(2).joinToString(", ") { it.displayName }}) deliver peak vitamins, probiotics, and unoxidized fats earlier in the day")
                }
                if (hasSugarsOrRefinedCarbs) {
                    add("natural starches/sugars are burned efficiently during daytime activity")
                }
                if (hasCaffeineOrStimulant) {
                    add("natural stimulants like cocoa/tea boost daytime focus but should be skipped at night")
                }
                if (orangeItems.isNotEmpty()) {
                    add("moderate oils/salt digest best before sunset rather than right before sleep")
                }
            }
            return MealTimingRecommendation(
                headline = "Best Eaten in Morning or Early Evening",
                morningVerdict = TimeSlotVerdict.BEST,
                eveningVerdict = if (hasCaffeineOrStimulant) TimeSlotVerdict.OKAY else TimeSlotVerdict.BEST,
                nightVerdict = if (hasHeavyOilsOrFriedFat || hasSugarsOrRefinedCarbs || hasCaffeineOrStimulant) {
                    TimeSlotVerdict.AVOID
                } else {
                    TimeSlotVerdict.OKAY
                },
                whyExplanation = reasons.joinToString("; ").replaceFirstChar { it.titlecase(Locale.ROOT) } + ".",
            )
        }

        // 4. Clean GREEN / light spices & herbs / pulses / water
        return MealTimingRecommendation(
            headline = "Safe in Morning & Evening (Light at Night)",
            morningVerdict = TimeSlotVerdict.BEST,
            eveningVerdict = TimeSlotVerdict.BEST,
            nightVerdict = if (hasHighSodiumOrSpice) TimeSlotVerdict.OKAY else TimeSlotVerdict.BEST,
            whyExplanation = if (hasHighSodiumOrSpice) {
                "Made of wholesome Green ingredients that support digestion and steady energy in the morning and evening; keep portions light at night due to spices or salt."
            } else {
                "Composed of clean, whole, low-risk ingredients without heavy oils, refined sugars, or banned additives—gentle to digest in the morning, evening, or night."
            },
        )
    }
}
