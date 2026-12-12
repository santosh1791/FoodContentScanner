package com.foodcontentscanner.app.domain

import com.foodcontentscanner.app.data.CuratedIngredientProfile
import com.foodcontentscanner.app.model.RegulatoryCategory
import com.foodcontentscanner.app.model.RegulatoryFinding
import com.foodcontentscanner.app.model.SafetyTier
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

data class MultiSourceEvidence(
    val ingredientName: String,
    val additiveCode: String?,
    val wikipediaSummary: String? = null,
    val wikipediaUrl: String? = null,
    val pass1NutritionSnippet: String? = null,
    val pass2RegulatorySnippet: String? = null,
    val pass3RecommendationSnippet: String? = null,
    val pubChemDescription: String? = null,
    val pubChemRegulatoryText: String? = null,
    val duckDuckGoSummary: String? = null,
    val offAdditiveNote: String? = null,
    val offFoodMatchCount: Int = 0,
    val sourcesConsulted: List<String> = emptyList(),
)

data class ConsensusOutcome(
    val tier: SafetyTier,
    val whyGoodOrBad: String,
    val bodyBenefits: String?,
    val harmsAndRisks: String?,
    val bans: List<RegulatoryFinding>,
    val restrictions: List<RegulatoryFinding>,
    val recommendations: List<RegulatoryFinding>,
    val verificationNote: String,
)

object IngredientConsensusEngine {

    private data class AuthorityTemplate(
        val displayName: String,
        val keywords: List<String>,
        val sourceTitle: String,
        val searchUrlBuilder: (String) -> String,
    )

    private val authorities = listOf(
        AuthorityTemplate(
            "European Union (EFSA)",
            listOf("european union", "efsa", "eu "),
            "EFSA Official Portal",
        ) { q -> "https://www.efsa.europa.eu/en/search?s=$q" },
        AuthorityTemplate(
            "United States (FDA)",
            listOf("united states", "fda", "u.s."),
            "US FDA Official Search",
        ) { q -> "https://www.fda.gov/search?s=$q" },
        AuthorityTemplate(
            "United Kingdom (FSA)",
            listOf("united kingdom", "uk food", "food standards agency"),
            "UK Food Standards Agency",
        ) { q -> "https://www.food.gov.uk/search?keywords=$q" },
        AuthorityTemplate(
            "India (FSSAI)",
            listOf("fssai", "india"),
            "FSSAI Official Portal",
        ) { _ -> "https://www.fssai.gov.in/" },
        AuthorityTemplate(
            "Japan (MHLW)",
            listOf("japan", "mhlw"),
            "Japan MHLW Food Additives",
        ) { _ -> "https://www.mhlw.go.jp/english/topics/foodsafety/foodadditives/index.html" },
        AuthorityTemplate(
            "Canada (Health Canada)",
            listOf("health canada", "canada"),
            "Health Canada Food Additives",
        ) { _ -> "https://www.canada.ca/en/health-canada/services/food-nutrition/food-safety/food-additives/lists-permitted.html" },
        AuthorityTemplate(
            "Australia & New Zealand (FSANZ)",
            listOf("australia", "new zealand", "fsanz"),
            "FSANZ Food Standards",
        ) { _ -> "https://www.foodstandards.gov.au/consumer/additives" },
        AuthorityTemplate(
            "Switzerland (FSVO)",
            listOf("switzerland", "fsvo"),
            "Swiss FSVO Food Safety",
        ) { _ -> "https://www.blv.admin.ch/blv/en/home/lebensmittel-und-ernaehrung/lebensmittelsicherheit/stoffe-im-fokus/zusatzstoffe.html" },
        AuthorityTemplate(
            "Singapore (SFA)",
            listOf("singapore", "sfa"),
            "Singapore Food Agency",
        ) { _ -> "https://www.sfa.gov.sg/food-information/food-additives/food-additives-in-singapore" },
        AuthorityTemplate(
            "WHO / Health Guidance",
            listOf("world health organization", "who ", "iarc"),
            "WHO Official Portal",
        ) { q -> "https://www.who.int/home/search-results?query=$q" },
    )

    private val exclusionNoiseMarkers = listOf(
        "adulterat", "contaminat", "lead chromate", "metanil", "brick powder",
        "allerg", "anaphylaxis", "intoleran", "nut-free", "peanut-free", "school",
        "dogs", "cats", "pets", "livestock", "cattle", "veterinary",
        "banned in schools", "import ban", "trade ban", "export ban",
    )

    private val wholeFoodKeywords = listOf(
        "edible", "nut", "tree nut", "seed", "spice", "herb", "vegetable", "fruit",
        "legume", "bean", "lentil", "cereal", "grain", "flowering plant", "rhizome",
        "tuber", "culinary", "dietary fiber", "vitamins", "minerals", "antioxidant",
        "protein", "healthy fats", "omega-3", "polyphenol", "phytonutrient",
    )

    private val syntheticAdditiveKeywords = listOf(
        "food additive", "synthetic dye", "azo dye", "coal tar", "petroleum",
        "artificial sweetener", "synthetic antioxidant", "synthetic preservative",
        "dough conditioner", "flour treatment", "emulsifier", "flavor enhancer",
        "flavour enhancer", "e number", "ins ",
    )

    private val banKeywords = listOf(
        "banned as a food additive", "banned in food", "prohibited in food",
        "banned by", "prohibited by", "revoked authorization", "removed from",
        "withdrawn from the market", "not permitted as a food additive",
        "no longer considered safe", "carcinogenic to humans",
    )

    fun evaluate(
        curated: CuratedIngredientProfile?,
        evidence: MultiSourceEvidence,
    ): ConsensusOutcome {
        val sourcesDesc = if (evidence.sourcesConsulted.isNotEmpty()) {
            evidence.sourcesConsulted.joinToString(" + ")
        } else {
            "Built-in Food Safety Database"
        }

        val allWebSentences = splitSentences(
            listOfNotNull(
                evidence.wikipediaSummary,
                evidence.pass1NutritionSnippet,
                evidence.pass2RegulatorySnippet,
                evidence.pass3RecommendationSnippet,
                evidence.pubChemDescription,
                evidence.pubChemRegulatoryText,
                evidence.duckDuckGoSummary,
            ).joinToString(" "),
        )

        if (curated != null) {
            val isWholesomeCurated = curated.tier == SafetyTier.GREEN || curated.tier == SafetyTier.YELLOW
            val dynamicFindings = extractCategorizedWebFindings(
                sentences = allWebSentences,
                ingredientName = evidence.ingredientName,
                fallbackUrl = evidence.wikipediaUrl,
                allowBansAndRestrictions = !isWholesomeCurated,
            )

            val allMerged = mergeFindings(curated.findings, dynamicFindings)
            return ConsensusOutcome(
                tier = curated.tier,
                whyGoodOrBad = curated.whyGoodOrBad,
                bodyBenefits = curated.bodyBenefits,
                harmsAndRisks = curated.harmsAndRisks,
                bans = allMerged.filter { it.category == RegulatoryCategory.BAN },
                restrictions = allMerged.filter { it.category == RegulatoryCategory.RESTRICTION },
                recommendations = allMerged.filter { it.category == RegulatoryCategory.RECOMMENDATION },
                verificationNote = "2-Pass Verified ($sourcesDesc) • Confirmed against food-safety registry",
            )
        }

        // Unlisted / novel ingredient -> 2-Pass Multi-Source Consensus
        val pass1Text = listOfNotNull(
            evidence.wikipediaSummary,
            evidence.pass1NutritionSnippet,
            evidence.pubChemDescription,
            evidence.duckDuckGoSummary,
        ).joinToString(" ")

        val cleanPass2Sentences = filterNoiseSentences(allWebSentences)
        val cleanPass2Text = cleanPass2Sentences.joinToString(" ")

        val pass1Lower = pass1Text.lowercase(Locale.ROOT)
        val pass2Lower = cleanPass2Text.lowercase(Locale.ROOT)
        val nameLower = evidence.ingredientName.lowercase(Locale.ROOT)

        val wholeFoodHits = wholeFoodKeywords.count { pass1Lower.contains(it) || nameLower.contains(it) }
        val syntheticHits = syntheticAdditiveKeywords.count {
            pass1Lower.contains(it) || pass2Lower.contains(it)
        } + if (!evidence.additiveCode.isNullOrBlank()) 1 else 0

        val allowBans = !(wholeFoodHits >= 2 && syntheticHits == 0)
        val webFindings = extractCategorizedWebFindings(
            sentences = allWebSentences,
            ingredientName = evidence.ingredientName,
            fallbackUrl = evidence.wikipediaUrl,
            allowBansAndRestrictions = allowBans,
        )

        val bans = webFindings.filter { it.category == RegulatoryCategory.BAN }
        val restrictions = webFindings.filter { it.category == RegulatoryCategory.RESTRICTION }
        val recommendations = webFindings.filter { it.category == RegulatoryCategory.RECOMMENDATION }

        val banHits = banKeywords.count { pass2Lower.contains(it) } + bans.size
        val redRiskHits = listOf(
            "artificial sweetener", "synthetic dye", "azo dye", "hyperactivity",
            "carcinogen", "genotoxic", "mutagenic", "preservative", "nitrosamine",
            "endocrine disrupt",
        ).count { pass2Lower.contains(it) } + restrictions.size

        val perishableHits = listOf(
            "perishable", "rancid", "oxidize", "spoil", "ferment", "probiotic",
            "cold-pressed", "unrefined oil", "nut", "seed", "dairy",
        ).count { pass1Lower.contains(it) || nameLower.contains(it) }

        val moderationHits = listOf(
            "refined", "saturated fat", "added sugar", "syrup", "high glycemic",
            "sodium", "starch", "oil", "sugar", "salt",
        ).count { pass1Lower.contains(it) || nameLower.contains(it) }

        val finalTier = when {
            (bans.isNotEmpty() || banHits >= 2) && syntheticHits >= 1 && wholeFoodHits < 2 -> SafetyTier.DEEP_RED
            (redRiskHits >= 2 || (!evidence.additiveCode.isNullOrBlank() && redRiskHits >= 1)) && wholeFoodHits < 2 -> SafetyTier.RED
            wholeFoodHits >= 2 && perishableHits >= 1 && syntheticHits == 0 -> SafetyTier.YELLOW
            wholeFoodHits >= 2 && moderationHits == 0 && syntheticHits == 0 -> SafetyTier.GREEN
            moderationHits >= 1 || wholeFoodHits >= 1 -> SafetyTier.ORANGE
            !evidence.additiveCode.isNullOrBlank() -> SafetyTier.RED
            else -> SafetyTier.ORANGE
        }

        val whyGoodOrBad = when {
            !evidence.wikipediaSummary.isNullOrBlank() -> firstSentences(evidence.wikipediaSummary, 2)
            !evidence.pubChemDescription.isNullOrBlank() -> firstSentences(evidence.pubChemDescription, 2)
            else -> "Limited live web data found for '${evidence.ingredientName}'. Treated cautiously as an unverified packaged food ingredient."
        }

        val benefits = if (finalTier == SafetyTier.GREEN || finalTier == SafetyTier.YELLOW) {
            extractMatchingSentence(pass1Text, listOf("vitamin", "mineral", "antioxidant", "fiber", "fibre", "protein", "nutrient", "healthy", "fat"))
                ?: "Natural food component supplying baseline nutrients, fiber, or culinary benefits when minimally processed."
        } else {
            null
        }

        val harms = when (finalTier) {
            SafetyTier.GREEN -> null
            SafetyTier.YELLOW -> extractMatchingSentence(cleanPass2Text, listOf("rancid", "oxid", "spoil", "stale"))
                ?: "Good to eat when fresh; natural nutrients or fats degrade if stored too long or eaten late."
            SafetyTier.ORANGE -> extractMatchingSentence(cleanPass2Text, listOf("excess", "moderation", "sugar", "sodium", "fat", "glycemic", "risk"))
                ?: "Acceptable in small amounts, but frequent or high intake may negatively affect metabolic health."
            SafetyTier.RED -> extractMatchingSentence(cleanPass2Text, listOf("risk", "adverse", "hyperactiv", "carcinogen", "toxic", "restrict"))
                ?: "Synthetic additive or heavily processed substance flagged in food-safety references."
            SafetyTier.DEEP_RED -> extractMatchingSentence(cleanPass2Text, listOf("ban", "prohibit", "carcinogen", "genotoxic", "toxic"))
                ?: "Confirmed regulatory ban or severe toxicity concern across food-safety sources."
        }

        val passSummary = "2-Pass Consensus ($sourcesDesc) • Whole-food signals: $wholeFoodHits, Risk/ban signals: ${redRiskHits + banHits}"
        return ConsensusOutcome(
            tier = finalTier,
            whyGoodOrBad = whyGoodOrBad,
            bodyBenefits = benefits,
            harmsAndRisks = harms,
            bans = bans,
            restrictions = restrictions,
            recommendations = recommendations,
            verificationNote = passSummary,
        )
    }

    private fun mergeFindings(
        curated: List<RegulatoryFinding>,
        dynamic: List<RegulatoryFinding>,
    ): List<RegulatoryFinding> {
        val seenKeys = curated.map {
            "${it.category}|${it.authority.substringBefore(" (").lowercase(Locale.ROOT)}"
        }.toMutableSet()
        val combined = curated.toMutableList()
        for (item in dynamic) {
            val key = "${item.category}|${item.authority.substringBefore(" (").lowercase(Locale.ROOT)}"
            if (seenKeys.add(key)) {
                combined.add(item)
            }
        }
        return combined
    }

    private fun filterNoiseSentences(sentences: List<String>): List<String> {
        return sentences.filter { sentence ->
            val lower = sentence.lowercase(Locale.ROOT)
            exclusionNoiseMarkers.none { noise -> lower.contains(noise) }
        }
    }

    private fun extractCategorizedWebFindings(
        sentences: List<String>,
        ingredientName: String,
        fallbackUrl: String?,
        allowBansAndRestrictions: Boolean,
    ): List<RegulatoryFinding> {
        val encoded = URLEncoder.encode(ingredientName, StandardCharsets.UTF_8.name())
        val found = mutableListOf<RegulatoryFinding>()
        val seenKeys = mutableSetOf<String>()

        for (sentence in sentences) {
            val lower = sentence.lowercase(Locale.ROOT)
            val hasNoise = exclusionNoiseMarkers.any { lower.contains(it) }

            val hasFoodContext = lower.contains("food") ||
                lower.contains("additive") ||
                lower.contains("beverage") ||
                lower.contains("diet") ||
                lower.contains("intake") ||
                lower.contains("efsa") ||
                lower.contains("fda") ||
                lower.contains("fssai") ||
                lower.contains("who ")
            if (!hasFoodContext) continue

            val category: RegulatoryCategory? = when {
                allowBansAndRestrictions && !hasNoise && (
                    lower.contains("banned in") ||
                        lower.contains("banned as a food") ||
                        lower.contains("prohibited in all") ||
                        lower.contains("revoked authorization") ||
                        lower.contains("removed from") ||
                        lower.contains("withdrawn from")
                    ) -> RegulatoryCategory.BAN

                allowBansAndRestrictions && !hasNoise && (
                    lower.contains("restricted") ||
                        lower.contains("capped at") ||
                        lower.contains("maximum limit") ||
                        lower.contains("warning label") ||
                        lower.contains("infant") ||
                        lower.contains("prohibited in") ||
                        lower.contains("not permitted in")
                    ) -> RegulatoryCategory.RESTRICTION

                lower.contains("recommend") ||
                    lower.contains("advis") ||
                    lower.contains("should be limited") ||
                    lower.contains("keep") && lower.contains("low") ||
                    lower.contains("acceptable daily intake") ||
                    lower.contains("moderation") ||
                    lower.contains("avoid excess") -> RegulatoryCategory.RECOMMENDATION

                else -> null
            }

            if (category == null) continue

            for (template in authorities) {
                if (template.keywords.any { lower.contains(it) }) {
                    val key = "$category|${template.displayName}"
                    if (seenKeys.add(key)) {
                        found.add(
                            RegulatoryFinding(
                                category = category,
                                authority = template.displayName,
                                detail = sentence.trim().take(210),
                                sourceTitle = template.sourceTitle,
                                sourceUrl = template.searchUrlBuilder(encoded).ifBlank { fallbackUrl.orEmpty() },
                            ),
                        )
                    }
                }
            }
        }
        return found
    }

    private fun splitSentences(text: String): List<String> =
        text.split(Regex("""(?<=[.!?])\s+""")).map { it.trim() }.filter { it.isNotBlank() }

    private fun firstSentences(text: String, maxSentences: Int): String =
        splitSentences(text).take(maxSentences).joinToString(" ")

    private fun extractMatchingSentence(text: String, keywords: List<String>): String? {
        return splitSentences(text).firstOrNull { sentence ->
            val lower = sentence.lowercase(Locale.ROOT)
            exclusionNoiseMarkers.none { lower.contains(it) } &&
                keywords.any { lower.contains(it) }
        }
    }
}
