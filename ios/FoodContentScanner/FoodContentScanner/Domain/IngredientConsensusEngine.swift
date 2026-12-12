import Foundation

struct MultiSourceEvidence {
    let ingredientName: String
    let additiveCode: String?
    var wikipediaSummary: String? = nil
    var wikipediaUrl: String? = nil
    var pass1NutritionSnippet: String? = nil
    var pass2RegulatorySnippet: String? = nil
    var pass3RecommendationSnippet: String? = nil
    var pubChemDescription: String? = nil
    var pubChemRegulatoryText: String? = nil
    var duckDuckGoSummary: String? = nil
    var offAdditiveNote: String? = nil
    var offFoodMatchCount: Int = 0
    var sourcesConsulted: [String] = []
}

struct ConsensusOutcome {
    let tier: SafetyTier
    let whyGoodOrBad: String
    let bodyBenefits: String?
    let harmsAndRisks: String?
    let bans: [RegulatoryFinding]
    let restrictions: [RegulatoryFinding]
    let recommendations: [RegulatoryFinding]
    let verificationNote: String
}

enum IngredientConsensusEngine {

    private struct AuthorityTemplate {
        let displayName: String
        let keywords: [String]
        let sourceTitle: String
        let searchUrlBuilder: (String) -> String
    }

    private static let authorities: [AuthorityTemplate] = [
        AuthorityTemplate(displayName: "European Union (EFSA)", keywords: ["european union", "efsa", "eu "], sourceTitle: "EFSA Official Portal") { "https://www.efsa.europa.eu/en/search?s=\($0)" },
        AuthorityTemplate(displayName: "United States (FDA)", keywords: ["united states", "fda", "u.s."], sourceTitle: "US FDA Official Search") { "https://www.fda.gov/search?s=\($0)" },
        AuthorityTemplate(displayName: "United Kingdom (FSA)", keywords: ["united kingdom", "uk food", "food standards agency"], sourceTitle: "UK Food Standards Agency") { "https://www.food.gov.uk/search?keywords=\($0)" },
        AuthorityTemplate(displayName: "India (FSSAI)", keywords: ["fssai", "india"], sourceTitle: "FSSAI Official Portal") { _ in "https://www.fssai.gov.in/" },
        AuthorityTemplate(displayName: "Japan (MHLW)", keywords: ["japan", "mhlw"], sourceTitle: "Japan MHLW Food Additives") { _ in "https://www.mhlw.go.jp/english/topics/foodsafety/foodadditives/index.html" },
        AuthorityTemplate(displayName: "Canada (Health Canada)", keywords: ["health canada", "canada"], sourceTitle: "Health Canada Food Additives") { _ in "https://www.canada.ca/en/health-canada/services/food-nutrition/food-safety/food-additives/lists-permitted.html" },
        AuthorityTemplate(displayName: "Australia & New Zealand (FSANZ)", keywords: ["australia", "new zealand", "fsanz"], sourceTitle: "FSANZ Food Standards") { _ in "https://www.foodstandards.gov.au/consumer/additives" },
        AuthorityTemplate(displayName: "Switzerland (FSVO)", keywords: ["switzerland", "fsvo"], sourceTitle: "Swiss FSVO Food Safety") { _ in "https://www.blv.admin.ch/blv/en/home/lebensmittel-und-ernaehrung/lebensmittelsicherheit/stoffe-im-fokus/zusatzstoffe.html" },
        AuthorityTemplate(displayName: "Singapore (SFA)", keywords: ["singapore", "sfa"], sourceTitle: "Singapore Food Agency") { _ in "https://www.sfa.gov.sg/food-information/food-additives/food-additives-in-singapore" },
        AuthorityTemplate(displayName: "WHO / Health Guidance", keywords: ["world health organization", "who ", "iarc"], sourceTitle: "WHO Official Portal") { "https://www.who.int/home/search-results?query=\($0)" }
    ]

    private static let exclusionNoiseMarkers = [
        "adulterat", "contaminat", "lead chromate", "metanil", "brick powder",
        "allerg", "anaphylaxis", "intoleran", "nut-free", "peanut-free", "school",
        "dogs", "cats", "pets", "livestock", "cattle", "veterinary",
        "banned in schools", "import ban", "trade ban", "export ban"
    ]

    private static let wholeFoodKeywords = [
        "edible", "nut", "tree nut", "seed", "spice", "herb", "vegetable", "fruit",
        "legume", "bean", "lentil", "cereal", "grain", "flowering plant", "rhizome",
        "tuber", "culinary", "dietary fiber", "vitamins", "minerals", "antioxidant",
        "protein", "healthy fats", "omega-3", "polyphenol", "phytonutrient"
    ]

    private static let syntheticAdditiveKeywords = [
        "food additive", "synthetic dye", "azo dye", "coal tar", "petroleum",
        "artificial sweetener", "synthetic antioxidant", "synthetic preservative",
        "dough conditioner", "flour treatment", "emulsifier", "flavor enhancer",
        "flavour enhancer", "e number", "ins "
    ]

    private static let banKeywords = [
        "banned as a food additive", "banned in food", "prohibited in food",
        "banned by", "prohibited by", "revoked authorization", "removed from",
        "withdrawn from the market", "not permitted as a food additive",
        "no longer considered safe", "carcinogenic to humans"
    ]

    static func evaluate(curated: CuratedIngredientProfile?, evidence: MultiSourceEvidence) -> ConsensusOutcome {
        let sourcesDesc = evidence.sourcesConsulted.isEmpty
            ? "Built-in Food Safety Database"
            : evidence.sourcesConsulted.joined(separator: " + ")

        let allWebSentences = splitSentences([
            evidence.wikipediaSummary,
            evidence.pass1NutritionSnippet,
            evidence.pass2RegulatorySnippet,
            evidence.pass3RecommendationSnippet,
            evidence.pubChemDescription,
            evidence.pubChemRegulatoryText,
            evidence.duckDuckGoSummary
        ].compactMap { $0 }.joined(separator: " "))

        if let curated {
            let isWholesomeCurated = (curated.tier == .green || curated.tier == .yellow)
            let dynamicFindings = extractCategorizedWebFindings(
                sentences: allWebSentences,
                ingredientName: evidence.ingredientName,
                fallbackUrl: evidence.wikipediaUrl,
                allowBansAndRestrictions: !isWholesomeCurated
            )
            let allMerged = mergeFindings(curated.findings, dynamic: dynamicFindings)
            return ConsensusOutcome(
                tier: curated.tier,
                whyGoodOrBad: curated.whyGoodOrBad,
                bodyBenefits: curated.bodyBenefits,
                harmsAndRisks: curated.harmsAndRisks,
                bans: allMerged.filter { $0.category == .ban },
                restrictions: allMerged.filter { $0.category == .restriction },
                recommendations: allMerged.filter { $0.category == .recommendation },
                verificationNote: "2-Pass Verified (\(sourcesDesc)) • Confirmed against food-safety registry"
            )
        }

        let pass1Text = [
            evidence.wikipediaSummary,
            evidence.pass1NutritionSnippet,
            evidence.pubChemDescription,
            evidence.duckDuckGoSummary
        ].compactMap { $0 }.joined(separator: " ")

        let cleanPass2Sentences = filterNoiseSentences(allWebSentences)
        let cleanPass2Text = cleanPass2Sentences.joined(separator: " ")

        let pass1Lower = pass1Text.lowercased()
        let pass2Lower = cleanPass2Text.lowercased()
        let nameLower = evidence.ingredientName.lowercased()

        let wholeFoodHits = wholeFoodKeywords.filter { pass1Lower.contains($0) || nameLower.contains($0) }.count
        let syntheticHits = syntheticAdditiveKeywords.filter { pass1Lower.contains($0) || pass2Lower.contains($0) }.count
            + (evidence.additiveCode?.isEmpty == false ? 1 : 0)

        let allowBans = !(wholeFoodHits >= 2 && syntheticHits == 0)
        let webFindings = extractCategorizedWebFindings(
            sentences: allWebSentences,
            ingredientName: evidence.ingredientName,
            fallbackUrl: evidence.wikipediaUrl,
            allowBansAndRestrictions: allowBans
        )

        let bans = webFindings.filter { $0.category == .ban }
        let restrictions = webFindings.filter { $0.category == .restriction }
        let recommendations = webFindings.filter { $0.category == .recommendation }

        let banHits = banKeywords.filter { pass2Lower.contains($0) }.count + bans.count
        let redRiskHits = ["artificial sweetener", "synthetic dye", "azo dye", "hyperactivity", "carcinogen", "genotoxic", "mutagenic", "preservative", "nitrosamine", "endocrine disrupt"]
            .filter { pass2Lower.contains($0) }.count + restrictions.count
        let perishableHits = ["perishable", "rancid", "oxidize", "spoil", "ferment", "probiotic", "cold-pressed", "unrefined oil", "nut", "seed", "dairy"]
            .filter { pass1Lower.contains($0) || nameLower.contains($0) }.count
        let moderationHits = ["refined", "saturated fat", "added sugar", "syrup", "high glycemic", "sodium", "starch", "oil", "sugar", "salt"]
            .filter { pass1Lower.contains($0) || nameLower.contains($0) }.count

        let finalTier: SafetyTier
        if (!bans.isEmpty || banHits >= 2) && syntheticHits >= 1 && wholeFoodHits < 2 {
            finalTier = .deepRed
        } else if (redRiskHits >= 2 || (evidence.additiveCode?.isEmpty == false && redRiskHits >= 1)) && wholeFoodHits < 2 {
            finalTier = .red
        } else if wholeFoodHits >= 2 && perishableHits >= 1 && syntheticHits == 0 {
            finalTier = .yellow
        } else if wholeFoodHits >= 2 && moderationHits == 0 && syntheticHits == 0 {
            finalTier = .green
        } else if moderationHits >= 1 || wholeFoodHits >= 1 {
            finalTier = .orange
        } else if evidence.additiveCode?.isEmpty == false {
            finalTier = .red
        } else {
            finalTier = .orange
        }

        let whyGoodOrBad: String
        if let summary = evidence.wikipediaSummary, !summary.isEmpty {
            whyGoodOrBad = firstSentences(summary, max: 2)
        } else if let desc = evidence.pubChemDescription, !desc.isEmpty {
            whyGoodOrBad = firstSentences(desc, max: 2)
        } else {
            whyGoodOrBad = "Limited live web data found for '\(evidence.ingredientName)'. Treated cautiously as an unverified packaged food ingredient."
        }

        let benefits: String? = (finalTier == .green || finalTier == .yellow)
            ? (extractMatchingSentence(pass1Text, keywords: ["vitamin", "mineral", "antioxidant", "fiber", "fibre", "protein", "nutrient", "healthy", "fat"])
                ?? "Natural food component supplying baseline nutrients, fiber, or culinary benefits when minimally processed.")
            : nil

        let harms: String?
        switch finalTier {
        case .green:
            harms = nil
        case .yellow:
            harms = extractMatchingSentence(cleanPass2Text, keywords: ["rancid", "oxid", "spoil", "stale"])
                ?? "Good to eat when fresh; natural nutrients or fats degrade if stored too long or eaten late."
        case .orange:
            harms = extractMatchingSentence(cleanPass2Text, keywords: ["excess", "moderation", "sugar", "sodium", "fat", "glycemic", "risk"])
                ?? "Acceptable in small amounts, but frequent or high intake may negatively affect metabolic health."
        case .red:
            harms = extractMatchingSentence(cleanPass2Text, keywords: ["risk", "adverse", "hyperactiv", "carcinogen", "toxic", "restrict"])
                ?? "Synthetic additive or heavily processed substance flagged in food-safety references."
        case .deepRed:
            harms = extractMatchingSentence(cleanPass2Text, keywords: ["ban", "prohibit", "carcinogen", "genotoxic", "toxic"])
                ?? "Confirmed regulatory ban or severe toxicity concern across food-safety sources."
        }

        return ConsensusOutcome(
            tier: finalTier,
            whyGoodOrBad: whyGoodOrBad,
            bodyBenefits: benefits,
            harmsAndRisks: harms,
            bans: bans,
            restrictions: restrictions,
            recommendations: recommendations,
            verificationNote: "2-Pass Consensus (\(sourcesDesc)) • Whole-food signals: \(wholeFoodHits), Risk/ban signals: \(redRiskHits + banHits)"
        )
    }

    private static func mergeFindings(_ curated: [RegulatoryFinding], dynamic: [RegulatoryFinding]) -> [RegulatoryFinding] {
        var seen: Set<String> = Set(curated.map {
            "\($0.category.rawValue)|\(String($0.authority.split(separator: "(").first ?? "").trimmingCharacters(in: .whitespaces).lowercased())"
        })
        var combined = curated
        for item in dynamic {
            let authKey = String(item.authority.split(separator: "(").first ?? "").trimmingCharacters(in: .whitespaces).lowercased()
            if seen.insert("\(item.category.rawValue)|\(authKey)").inserted {
                combined.append(item)
            }
        }
        return combined
    }

    private static func filterNoiseSentences(_ sentences: [String]) -> [String] {
        sentences.filter { sentence in
            let lower = sentence.lowercased()
            return !exclusionNoiseMarkers.contains { lower.contains($0) }
        }
    }

    private static func extractCategorizedWebFindings(
        sentences: [String],
        ingredientName: String,
        fallbackUrl: String?,
        allowBansAndRestrictions: BooleanAlias
    ) -> [RegulatoryFinding] {
        let encoded = ingredientName.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed) ?? ingredientName
        var found: [RegulatoryFinding] = []
        var seenKeys: Set<String> = []

        for sentence in sentences {
            let lower = sentence.lowercased()
            let hasNoise = exclusionNoiseMarkers.contains { lower.contains($0) }
            let hasFoodContext = ["food", "additive", "beverage", "diet", "intake", "efsa", "fda", "fssai", "who "]
                .contains { lower.contains($0) }
            guard hasFoodContext else { continue }

            let category: RegulatoryCategory?
            if allowBansAndRestrictions && !hasNoise && (
                lower.contains("banned in") || lower.contains("banned as a food") ||
                lower.contains("prohibited in all") || lower.contains("revoked authorization") ||
                lower.contains("removed from") || lower.contains("withdrawn from")
            ) {
                category = .ban
            } else if allowBansAndRestrictions && !hasNoise && (
                lower.contains("restricted") || lower.contains("capped at") ||
                lower.contains("maximum limit") || lower.contains("warning label") ||
                lower.contains("infant") || lower.contains("prohibited in") ||
                lower.contains("not permitted in")
            ) {
                category = .restriction
            } else if lower.contains("recommend") || lower.contains("advis") ||
                lower.contains("should be limited") || (lower.contains("keep") && lower.contains("low")) ||
                lower.contains("acceptable daily intake") || lower.contains("moderation") ||
                lower.contains("avoid excess") {
                category = .recommendation
            } else {
                category = nil
            }

            guard let cat = category else { continue }

            for template in authorities where template.keywords.contains(where: { lower.contains($0) }) {
                let key = "\(cat.rawValue)|\(template.displayName)"
                if seenKeys.insert(key).inserted {
                    let built = template.searchUrlBuilder(encoded)
                    found.append(RegulatoryFinding(
                        category: cat,
                        authority: template.displayName,
                        detail: String(sentence.trimmingCharacters(in: .whitespacesAndNewlines).prefix(210)),
                        sourceTitle: template.sourceTitle,
                        sourceUrl: built.isEmpty ? (fallbackUrl ?? "") : built
                    ))
                }
            }
        }
        return found
    }

    private typealias BooleanAlias = Bool

    private static func splitSentences(_ text: String) -> [String] {
        text.replacingOccurrences(of: #"(?<=[.!?])\s+"#, with: "\n", options: .regularExpression)
            .split(separator: "\n")
            .map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }
            .filter { !$0.isEmpty }
    }

    private static func firstSentences(_ text: String, max: Int) -> String {
        splitSentences(text).prefix(max).joined(separator: " ")
    }

    private static func extractMatchingSentence(_ text: String, keywords: [String]) -> String? {
        splitSentences(text).first { sentence in
            let lower = sentence.lowercased()
            return !exclusionNoiseMarkers.contains { lower.contains($0) } &&
                keywords.contains { lower.contains($0) }
        }
    }
}
