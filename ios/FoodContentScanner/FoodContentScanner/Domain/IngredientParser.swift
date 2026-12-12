import Foundation

enum IngredientParser {

    private static let categoryPrefixes = [
        "flavour enhancers", "flavor enhancers", "flavour enhancer", "flavor enhancer",
        "acidity regulators", "acidity regulator", "anticaking agents", "anticaking agent",
        "anti-caking agents", "anti-caking agent", "raising agents", "raising agent",
        "emulsifiers", "emulsifier", "stabilizers", "stabilizer", "stabilisers", "stabiliser",
        "antioxidants", "antioxidant", "preservatives", "preservative",
        "permitted synthetic food colours", "permitted synthetic food colors",
        "synthetic food colours", "synthetic food colors", "food colours", "food colors",
        "colours", "colors", "colour", "color", "thickeners", "thickener",
        "sweeteners", "sweetener", "humectants", "humectant",
        "spices & condiments", "spices and condiments", "spices", "seasoning",
        "edible vegetable oil", "edible vegetable oils", "vegetable oil", "vegetable oils",
        "refined vegetable oil"
    ]

    static func extractIngredientsSection(_ rawOcrText: String) -> String {
        let normalized = rawOcrText
            .replacingOccurrences(of: "\r\n", with: "\n")
            .replacingOccurrences(of: "-\n", with: "")
            .replacingOccurrences(of: "\n", with: " ")
            .replacingOccurrences(of: #"\s+"#, with: " ", options: .regularExpression)
            .trimmingCharacters(in: .whitespacesAndNewlines)

        let startPattern = #"(?i)\b(?:ingredients?|contents?|composition|made\s+from|made\s+with)\s*[:\-]?\s*"#
        var afterStart = normalized
        if let startRange = normalized.range(of: startPattern, options: .regularExpression) {
            afterStart = String(normalized[startRange.upperBound...]).trimmingCharacters(in: .whitespacesAndNewlines)
        }

        let endPattern = #"(?i)\b(?:nutrition(?:al)?\s*(?:facts|information|value)|allergen(?:\s+advice|\s+information)?|contains\s+permitted|best\s+before|use\s+by|expiry|mfg\.?\s*date|mfd\.?\s*by|manufactured\s+by|marketed\s+by|packed\s+by|net\s*(?:wt|weight|qty|quantity)|storage\s+instructions?|keep\s+in\s+a\s+cool|fssai|lic\.?\s*no|mrp|batch\s*no|energy\s*\(?kcal|per\s+100\s*g)\b"#
        if let endRange = afterStart.range(of: endPattern, options: .regularExpression),
           afterStart.distance(from: afterStart.startIndex, to: endRange.lowerBound) > 10 {
            afterStart = String(afterStart[..<endRange.lowerBound]).trimmingCharacters(in: .whitespacesAndNewlines)
        }

        return afterStart.trimmingCharacters(in: CharacterSet(charactersIn: ".:; "))
    }

    static func parseIngredients(_ sectionText: String) -> [ParsedIngredient] {
        guard !sectionText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else { return [] }

        let cleaned = sectionText
            .replacingOccurrences(of: "*", with: "")
            .replacingOccurrences(of: "[", with: "(")
            .replacingOccurrences(of: "]", with: ")")
            .replacingOccurrences(of: "{", with: "(")
            .replacingOccurrences(of: "}", with: ")")
            .replacingOccurrences(of: #"\s+"#, with: " ", options: .regularExpression)
            .trimmingCharacters(in: .whitespacesAndNewlines)

        let topTokens = splitRespectingParens(cleaned)
        var results: [ParsedIngredient] = []
        var seenKeys: Set<String> = []

        func addUnique(_ item: ParsedIngredient) {
            let key = "\(item.displayName.lowercased())|\(item.additiveCode ?? "")"
            if item.displayName.count >= 2 && seenKeys.insert(key).inserted {
                results.append(item)
            }
        }

        func processToken(_ rawToken: String, parentAdditiveGroup: Bool = false) {
            var trimmed = rawToken.trimmingCharacters(in: CharacterSet(charactersIn: ".,; "))
            guard trimmed.count >= 2 else { return }

            if parentAdditiveGroup,
               trimmed.range(of: #"^\d{3,4}[a-z]?(?:\([ivx]+\))?$"#, options: [.regularExpression, .caseInsensitive]) != nil {
                trimmed = "INS \(trimmed)"
            }

            let outerTrailingPct = extractTrailingPercent(trimmed)
            let withoutTrailingPct = outerTrailingPct != nil
                ? trimmed.replacingOccurrences(of: #"(?i)\(?\s*(\d{1,3}(?:[.,]\d{1,2})?)\s*%\s*\)?\s*$"#, with: "", options: .regularExpression).trimmingCharacters(in: .whitespacesAndNewlines)
                : trimmed

            if let openIdx = withoutTrailingPct.firstIndex(of: "("),
               let closeIdx = findMatchingParen(in: withoutTrailingPct, openIndex: openIdx),
               openIdx > withoutTrailingPct.startIndex {
                let outerPart = String(withoutTrailingPct[..<openIdx]).trimmingCharacters(in: .whitespacesAndNewlines)
                let innerStart = withoutTrailingPct.index(after: openIdx)
                let innerPart = String(withoutTrailingPct[innerStart..<closeIdx]).trimmingCharacters(in: .whitespacesAndNewlines)
                let afterParen = String(withoutTrailingPct[withoutTrailingPct.index(after: closeIdx)...]).trimmingCharacters(in: .whitespacesAndNewlines)

                let innerIsJustPct = innerPart.range(of: #"^\d{1,3}(?:[.,]\d{1,2})?\s*%$"#, options: .regularExpression) != nil
                let innerTokens = splitRespectingParens(innerPart)
                let outerLower = outerPart.lowercased()
                let outerIsCategory = categoryPrefixes.contains { outerLower.contains($0) }
                let outerPct = outerTrailingPct ?? extractPercent(outerPart) ?? extractPercent(afterParen)

                if !innerIsJustPct && (innerTokens.count > 1 || outerIsCategory) {
                    if let outerPct {
                        let combined = (innerTokens.count == 1 && !innerPart.contains(",")) ? "\(outerPart) (\(innerPart))" : outerPart
                        let cleanOuter = stripPercentAndPunctuation(combined)
                        let code = extractAdditiveCode(cleanOuter)
                        let query = (outerIsCategory && innerTokens.count == 1)
                            ? stripPercentAndPunctuation(innerPart)
                            : cleanSearchQuery(cleanOuter, code: code)
                        addUnique(ParsedIngredient(
                            rawText: trimmed,
                            displayName: toTitleDisplay(cleanOuter),
                            searchQueryName: query,
                            additiveCode: code,
                            percentage: outerPct
                        ))
                        if innerTokens.count == 1 { return }
                    } else if !outerIsCategory && outerPart.count >= 3 && innerTokens.count == 1 {
                        if let single = parseSingleToken(trimmed) { addUnique(single) }
                        return
                    }

                    let isAdditiveGroup = ["enhancer", "regulator", "anticaking", "anti-caking", "raising", "emulsifier", "stabil", "antioxidant", "preservative", "colour", "color", "thickener", "sweetener"]
                        .contains { outerLower.contains($0) }

                    for sub in innerTokens {
                        processToken(sub, parentAdditiveGroup: isAdditiveGroup)
                    }
                    return
                }
            }

            if let single = parseSingleToken(trimmed) {
                addUnique(single)
            }
        }

        for token in topTokens {
            processToken(token)
        }
        return results
    }

    struct DeduplicationResult {
        let ingredients: [ParsedIngredient]
        let duplicatesRemoved: Int
    }

    static func mergeAndDeduplicate(_ perPhotoLists: [[ParsedIngredient]]) -> DeduplicationResult {
        var merged: [ParsedIngredient] = []
        var keyToIndex: [String: Int] = [:]
        var removedCount = 0

        for list in perPhotoLists {
            for item in list {
                let keys = buildCanonicalKeys(item)
                if let existingIndex = keys.compactMap({ keyToIndex[$0] }).first {
                    removedCount += 1
                    let existing = merged[existingIndex]
                    let shouldReplace =
                        (existing.percentage == nil && item.percentage != nil) ||
                        (existing.additiveCode == nil && item.additiveCode != nil) ||
                        (existing.percentage == item.percentage && item.displayName.count > existing.displayName.count)
                    if shouldReplace {
                        let updated = ParsedIngredient(
                            rawText: item.rawText,
                            displayName: item.displayName,
                            searchQueryName: item.searchQueryName,
                            additiveCode: item.additiveCode ?? existing.additiveCode,
                            percentage: item.percentage ?? existing.percentage
                        )
                        merged[existingIndex] = updated
                        buildCanonicalKeys(updated).forEach { keyToIndex[$0] = existingIndex }
                    }
                } else {
                    let idx = merged.count
                    merged.append(item)
                    keys.forEach { keyToIndex[$0] = idx }
                }
            }
        }

        return DeduplicationResult(ingredients: merged, duplicatesRemoved: removedCount)
    }

    static func fromEditedEntry(name: String, percentageText: String) -> ParsedIngredient? {
        let cleanName = name
            .replacingOccurrences(of: #"\s+"#, with: " ", options: .regularExpression)
            .trimmingCharacters(in: .whitespacesAndNewlines)
        guard cleanName.count >= 2 else { return nil }

        let pctString = percentageText
            .trimmingCharacters(in: .whitespacesAndNewlines)
            .replacingOccurrences(of: "%", with: "")
            .replacingOccurrences(of: ",", with: ".")
            .trimmingCharacters(in: .whitespacesAndNewlines)
        let parsedPct: Double? = Double(pctString).flatMap { ($0 >= 0.01 && $0 <= 100.0) ? $0 : nil }

        let code = extractAdditiveCode(cleanName)
        let query = cleanSearchQuery(cleanName, code: code)
        return ParsedIngredient(
            rawText: parsedPct != nil ? "\(cleanName) (\(parsedPct!)%)" : cleanName,
            displayName: cleanName,
            searchQueryName: query,
            additiveCode: code,
            percentage: parsedPct
        )
    }

    // MARK: - Helpers

    private static func buildCanonicalKeys(_ item: ParsedIngredient) -> [String] {
        var keys: [String] = []
        let normalizedName = item.displayName
            .lowercased()
            .replacingOccurrences(of: #"\([^)]*\)"#, with: " ", options: .regularExpression)
            .replacingOccurrences(of: #"[^a-z0-9\s]"#, with: " ", options: .regularExpression)
            .replacingOccurrences(of: #"\s+"#, with: " ", options: .regularExpression)
            .trimmingCharacters(in: .whitespacesAndNewlines)

        if !normalizedName.isEmpty {
            keys.append("name:\(normalizedName)")
            if normalizedName.hasSuffix("es") && normalizedName.count > 5 {
                keys.append("name:\(normalizedName.dropLast(2))")
            } else if normalizedName.hasSuffix("s") && normalizedName.count > 4 {
                keys.append("name:\(normalizedName.dropLast(1))")
            }
        }

        if let code = item.additiveCode {
            let digits = code.uppercased()
                .replacingOccurrences(of: "INS ", with: "")
                .replacingOccurrences(of: "E ", with: "")
                .trimmingCharacters(in: .whitespacesAndNewlines)
            if !digits.isEmpty {
                keys.append("code:\(digits)")
            }
        }
        return keys
    }

    private static func parseSingleToken(_ token: String) -> ParsedIngredient? {
        var working = token
            .replacingOccurrences(of: #"(?i)\b(?:ingredients?|contents?|composition|made\s+from|made\s+with)\s*[:\-]?\s*"#, with: "", options: .regularExpression)
            .trimmingCharacters(in: CharacterSet(charactersIn: "-:•·.,; "))
        guard working.count >= 2 else { return nil }

        let lower = working.lowercased()
        if ["and", "or", "contains", "may contain", "allergen", "allergens"].contains(lower) {
            return nil
        }

        let pct = extractPercent(working)
        working = stripPercentAndPunctuation(working)
        guard working.count >= 2 else { return nil }

        let code = extractAdditiveCode(working)
        let queryName = cleanSearchQuery(working, code: code)
        return ParsedIngredient(
            rawText: token,
            displayName: toTitleDisplay(working),
            searchQueryName: queryName,
            additiveCode: code,
            percentage: pct
        )
    }

    private static func findMatchingParen(in text: String, openIndex: String.Index) -> String.Index? {
        var depth = 0
        var idx = openIndex
        while idx < text.endIndex {
            let ch = text[idx]
            if ch == "(" { depth += 1 }
            else if ch == ")" {
                depth -= 1
                if depth == 0 { return idx }
            }
            idx = text.index(after: idx)
        }
        return nil
    }

    private static func extractTrailingPercent(_ text: String) -> Double? {
        extractFirstDouble(in: text, pattern: #"(?i)\(?\s*(\d{1,3}(?:[.,]\d{1,2})?)\s*%\s*\)?\s*$"#)
    }

    private static func extractPercent(_ text: String) -> Double? {
        extractFirstDouble(in: text, pattern: #"(?i)\(?\s*(\d{1,3}(?:[.,]\d{1,2})?)\s*%\s*\)?\s*$"#)
            ?? extractFirstDouble(in: text, pattern: #"(?i)^\s*(\d{1,3}(?:[.,]\d{1,2})?)\s*%\s*[-:]?\s*"#)
            ?? extractFirstDouble(in: text, pattern: #"(?i)\(\s*(\d{1,3}(?:[.,]\d{1,2})?)\s*%\s*\)"#)
    }

    private static func extractFirstDouble(in text: String, pattern: String) -> Double? {
        guard let regex = try? NSRegularExpression(pattern: pattern),
              let match = regex.firstMatch(in: text, range: NSRange(text.startIndex..., in: text)),
              match.numberOfRanges > 1,
              let range = Range(match.range(at: 1), in: text) else {
            return nil
        }
        let val = Double(text[range].replacingOccurrences(of: ",", with: "."))
        return val.flatMap { ($0 >= 0.01 && $0 <= 100.0) ? $0 : nil }
    }

    private static func stripPercentAndPunctuation(_ text: String) -> String {
        text
            .replacingOccurrences(of: #"(?i)\(?\s*(\d{1,3}(?:[.,]\d{1,2})?)\s*%\s*\)?\s*$"#, with: "", options: .regularExpression)
            .replacingOccurrences(of: #"(?i)\(\s*(\d{1,3}(?:[.,]\d{1,2})?)\s*%\s*\)"#, with: "", options: .regularExpression)
            .replacingOccurrences(of: #"(?i)^\s*(\d{1,3}(?:[.,]\d{1,2})?)\s*%\s*[-:]?\s*"#, with: "", options: .regularExpression)
            .replacingOccurrences(of: #"\(\s*\)"#, with: "", options: .regularExpression)
            .replacingOccurrences(of: #"\s+"#, with: " ", options: .regularExpression)
            .trimmingCharacters(in: CharacterSet(charactersIn: "-:,; "))
    }

    private static func extractAdditiveCode(_ text: String) -> String? {
        let pattern = #"(?i)\b(?:INS|E)\s*[-]?\s*(\d{3,4}[a-z]?(?:\([ivx]+\))?)"#
        guard let regex = try? NSRegularExpression(pattern: pattern),
              let match = regex.firstMatch(in: text, range: NSRange(text.startIndex..., in: text)),
              let fullRange = Range(match.range(at: 0), in: text),
              let numRange = Range(match.range(at: 1), in: text) else {
            return nil
        }
        let prefix = text[fullRange].trimmingCharacters(in: .whitespaces).uppercased().hasPrefix("INS") ? "INS" : "E"
        let numberPart = text[numRange].uppercased()
        return "\(prefix) \(numberPart)"
    }

    private static func cleanSearchQuery(_ name: String, code: String?) -> String {
        let withoutParens = name
            .replacingOccurrences(of: #"\([^)]*\)"#, with: " ", options: .regularExpression)
            .replacingOccurrences(of: #"\s+"#, with: " ", options: .regularExpression)
            .trimmingCharacters(in: .whitespacesAndNewlines)
        return withoutParens.count >= 3 ? withoutParens : (code ?? name)
    }

    private static func toTitleDisplay(_ text: String) -> String {
        if text.rangeOfCharacter(from: .lowercaseLetters) == nil && text.count > 4 {
            return text.lowercased().split(separator: " ").map { word in
                let w = String(word)
                if w.hasPrefix("ins") || w.range(of: #"^e\d+"#, options: .regularExpression) != nil {
                    return w.uppercased()
                }
                return w.prefix(1).uppercased() + w.dropFirst()
            }.joined(separator: " ")
        }
        return text.prefix(1).uppercased() + text.dropFirst()
    }

    private static func splitRespectingParens(_ input: String) -> [String] {
        var out: [String] = []
        var current = ""
        var depth = 0
        for ch in input {
            switch ch {
            case "(":
                depth += 1
                current.append(ch)
            case ")":
                if depth > 0 { depth -= 1 }
                current.append(ch)
            case ",", ";", "•", "·":
                if depth == 0 {
                    let part = current.trimmingCharacters(in: .whitespacesAndNewlines)
                    if !part.isEmpty { out.append(part) }
                    current = ""
                } else {
                    current.append(ch)
                }
            default:
                current.append(ch)
            }
        }
        let tail = current.trimmingCharacters(in: .whitespacesAndNewlines)
        if !tail.isEmpty { out.append(tail) }
        return out
    }
}
