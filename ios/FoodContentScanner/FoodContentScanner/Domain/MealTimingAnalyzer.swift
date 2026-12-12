import Foundation

enum MealTimingAnalyzer {

    static func evaluate(_ ingredients: [IngredientAnalysis]) -> MealTimingRecommendation {
        guard !ingredients.isEmpty else {
            return MealTimingRecommendation(
                headline: "No Timing Data Available",
                morningVerdict: .okay,
                eveningVerdict: .okay,
                nightVerdict: .avoid,
                whyExplanation: "No ingredients were detected to determine the best time of day."
            )
        }

        let deepRedItems = ingredients.filter { $0.tier == .deepRed }
        let redItems = ingredients.filter { $0.tier == .red }
        let orangeItems = ingredients.filter { $0.tier == .orange }
        let yellowItems = ingredients.filter { $0.tier == .yellow }

        let allNamesLower = ingredients.map { "\($0.displayName) \($0.chemicalName)".lowercased() }.joined(separator: " ")

        let hasSugarsOrRefinedCarbs = ["sugar", "sucrose", "dextrose", "glucose", "fructose", "hfcs", "syrup", "maltodextrin", "maida", "refined wheat", "starch", "potato"]
            .contains { allNamesLower.contains($0) }
        let hasHeavyOilsOrFriedFat = ["palm", "palmolein", "vegetable oil", "fried", "hydrogenated", "trans fat", "butter", "cream", "cheese"]
            .contains { allNamesLower.contains($0) }
        let hasHighSodiumOrSpice = ["salt", "sodium", "chilli", "chili", "pepper", "citric acid", "msg", "621"]
            .contains { allNamesLower.contains($0) }
        let hasCaffeineOrStimulant = ["caffeine", "cocoa", "cacao", "coffee", "green tea", "guarana"]
            .contains { allNamesLower.contains($0) }

        if !deepRedItems.isEmpty {
            let names = deepRedItems.map(\.displayName).joined(separator: ", ")
            return MealTimingRecommendation(
                headline: "Avoid Eating at Any Time of Day",
                morningVerdict: .avoid,
                eveningVerdict: .avoid,
                nightVerdict: .avoid,
                whyExplanation: "This food contains Deep Red banned or toxic ingredient(s) (\(names)). Regardless of whether you eat it in the morning, evening, or night, these additives carry documented regulatory bans or toxicity risks."
            )
        }

        if !redItems.isEmpty || (hasHeavyOilsOrFriedFat && hasSugarsOrRefinedCarbs) {
            var reasons: [String] = []
            if hasSugarsOrRefinedCarbs {
                reasons.append("fast-absorbing carbs/sugars spike blood glucose less severely in the morning when insulin sensitivity and daily activity are highest")
            }
            if hasHeavyOilsOrFriedFat {
                reasons.append("heavy fats/oils take 4–6 hours to digest and cause reflux or fat storage if eaten at night")
            }
            if hasHighSodiumOrSpice {
                reasons.append("salt and spices increase thirst, water retention, and sleep disturbance late at night")
            }
            if !redItems.isEmpty {
                let redNames = redItems.prefix(2).map(\.displayName).joined(separator: ", ")
                reasons.append("synthetic additives (\(redNames)) should be strictly limited and avoided before bedtime")
            }
            if hasCaffeineOrStimulant {
                reasons.append("cocoa/stimulants can delay sleep if eaten in the evening or night")
            }

            return MealTimingRecommendation(
                headline: "Best in Morning (Small Portion) • Avoid at Night",
                morningVerdict: .okay,
                eveningVerdict: (hasCaffeineOrStimulant || redItems.count >= 2) ? .avoid : .okay,
                nightVerdict: .avoid,
                whyExplanation: "Eat only occasionally and preferably in the morning or early afternoon: \(reasons.joined(separator: "; "))."
            )
        }

        if !yellowItems.isEmpty || hasCaffeineOrStimulant || hasSugarsOrRefinedCarbs {
            var reasons: [String] = []
            if !yellowItems.isEmpty {
                let yellowNames = yellowItems.prefix(2).map(\.displayName).joined(separator: ", ")
                reasons.append("freshness-sensitive ingredients (\(yellowNames)) deliver peak vitamins, probiotics, and unoxidized fats earlier in the day")
            }
            if hasSugarsOrRefinedCarbs {
                reasons.append("natural starches/sugars are burned efficiently during daytime activity")
            }
            if hasCaffeineOrStimulant {
                reasons.append("natural stimulants like cocoa/tea boost daytime focus but should be skipped at night")
            }
            if !orangeItems.isEmpty {
                reasons.append("moderate oils/salt digest best before sunset rather than right before sleep")
            }
            let joined = reasons.joined(separator: "; ")
            let capitalized = joined.prefix(1).uppercased() + joined.dropFirst()
            return MealTimingRecommendation(
                headline: "Best Eaten in Morning or Early Evening",
                morningVerdict: .best,
                eveningVerdict: hasCaffeineOrStimulant ? .okay : .best,
                nightVerdict: (hasHeavyOilsOrFriedFat || hasSugarsOrRefinedCarbs || hasCaffeineOrStimulant) ? .avoid : .okay,
                whyExplanation: "\(capitalized)."
            )
        }

        return MealTimingRecommendation(
            headline: "Safe in Morning & Evening (Light at Night)",
            morningVerdict: .best,
            eveningVerdict: .best,
            nightVerdict: hasHighSodiumOrSpice ? .okay : .best,
            whyExplanation: hasHighSodiumOrSpice
                ? "Made of wholesome Green ingredients that support digestion and steady energy in the morning and evening; keep portions light at night due to spices or salt."
                : "Composed of clean, whole, low-risk ingredients without heavy oils, refined sugars, or banned additives—gentle to digest in the morning, evening, or night."
        )
    }
}
