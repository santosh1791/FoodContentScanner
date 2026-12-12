package com.foodcontentscanner.app.domain

import com.foodcontentscanner.app.model.ParsedIngredient
import java.util.Locale

object IngredientParser {

    private val sectionStartRegex = Regex(
        """(?is)\b(?:ingredients?|contents?|composition|made\s+from|made\s+with)\s*[:\-]?\s*""",
    )

    private val sectionEndRegex = Regex(
        """(?is)\b(?:nutrition(?:al)?\s*(?:facts|information|value)|allergen(?:\s+advice|\s+information)?|contains\s+permitted|best\s+before|use\s+by|expiry|mfg\.?\s*date|mfd\.?\s*by|manufactured\s+by|marketed\s+by|packed\s+by|net\s*(?:wt|weight|qty|quantity)|storage\s+instructions?|keep\s+in\s+a\s+cool|fssai|lic\.?\s*no|mrp|batch\s*no|energy\s*\(?kcal|per\s+100\s*g)\b""",
    )

    private val trailingPercentRegex = Regex("""(?i)\(?\s*(\d{1,3}(?:[.,]\d{1,2})?)\s*%\s*\)?\s*$""")
    private val leadingPercentRegex = Regex("""(?i)^\s*(\d{1,3}(?:[.,]\d{1,2})?)\s*%\s*[-:]?\s*""")
    private val inlineParenPercentRegex = Regex("""(?i)\(\s*(\d{1,3}(?:[.,]\d{1,2})?)\s*%\s*\)""")
    private val insOrECodeRegex = Regex("""(?i)\b(?:INS|E)\s*[-]?\s*(\d{3,4}[a-z]?(?:\([ivx]+\))?)""")
    private val standaloneNumericCodeRegex = Regex("""^\d{3,4}[a-z]?(?:\([ivx]+\))?$""", RegexOption.IGNORE_CASE)

    private val categoryPrefixes = listOf(
        "flavour enhancers", "flavor enhancers", "flavour enhancer", "flavor enhancer",
        "acidity regulators", "acidity regulator", "anticaking agents", "anticaking agent",
        "anti-caking agents", "anti-caking agent", "raising agents", "raising agent",
        "emulsifiers", "emulsifier", "stabilizers", "stabilizer", "stabilisers", "stabiliser",
        "antioxidants", "antioxidant", "preservatives", "preservative",
        "permitted synthetic food colours", "permitted synthetic food colors",
        "synthetic food colours", "synthetic food colors", "food colours", "food colors",
        "colours", "colors", "colour", "color", "thickeners", "thickener",
        "sweeteners", "sweetener", "humectants", "humectant", "sequestrants", "sequestrant",
        "spices & condiments", "spices and condiments", "spices", "seasoning",
        "edible vegetable oil", "edible vegetable oils", "vegetable oil", "vegetable oils",
        "refined vegetable oil",
    )

    fun extractIngredientsSection(rawOcrText: String): String {
        val normalized = rawOcrText
            .replace("\r\n", "\n")
            .replace("-\n", "")
            .replace("\n", " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        val startMatch = sectionStartRegex.find(normalized)
        val afterStart = if (startMatch != null) {
            normalized.substring(startMatch.range.last + 1).trim()
        } else {
            normalized
        }

        val endMatch = sectionEndRegex.find(afterStart)
        val bounded = if (endMatch != null && endMatch.range.first > 10) {
            afterStart.substring(0, endMatch.range.first).trim()
        } else {
            afterStart
        }

        return bounded.trimEnd('.', ' ', ':', ';')
    }

    fun parseIngredients(sectionText: String): List<ParsedIngredient> {
        if (sectionText.isBlank()) return emptyList()

        val cleaned = sectionText
            .replace("*", "")
            .replace("[", "(")
            .replace("]", ")")
            .replace("{", "(")
            .replace("}", ")")
            .replace(Regex("""\s+"""), " ")
            .trim()

        val topTokens = splitRespectingParens(cleaned)
        val results = mutableListOf<ParsedIngredient>()
        val seenKeys = mutableSetOf<String>()

        fun addUnique(item: ParsedIngredient) {
            val key = "${item.displayName.lowercase(Locale.ROOT)}|${item.additiveCode ?: ""}"
            if (item.displayName.length >= 2 && seenKeys.add(key)) {
                results.add(item)
            }
        }

        fun processToken(rawToken: String, parentAdditiveGroup: Boolean = false) {
            var trimmed = rawToken.trim().trimEnd('.', ';', ',')
            if (trimmed.length < 2) return

            if (parentAdditiveGroup && standaloneNumericCodeRegex.matches(trimmed)) {
                trimmed = "INS $trimmed"
            }

            // Check if token ends with an outer percentage e.g. "Edible Vegetable Oil (Palmolein Oil) (28%)"
            val outerTrailingPct = extractTrailingPercent(trimmed)
            val withoutTrailingPct = if (outerTrailingPct != null) {
                trimmed.replace(trailingPercentRegex, "").trim()
            } else {
                trimmed
            }

            val openParen = withoutTrailingPct.indexOf('(')
            val matchingClose = if (openParen >= 0) findMatchingParen(withoutTrailingPct, openParen) else -1

            if (openParen >= 1 && matchingClose > openParen) {
                val outerPart = withoutTrailingPct.substring(0, openParen).trim()
                val innerPart = withoutTrailingPct.substring(openParen + 1, matchingClose).trim()
                val afterParen = withoutTrailingPct.substring(matchingClose + 1).trim()

                val innerIsJustPct = Regex("""^\d{1,3}(?:[.,]\d{1,2})?\s*%$""").matches(innerPart)
                val innerTokens = splitRespectingParens(innerPart)
                val outerLower = outerPart.lowercase(Locale.ROOT)
                val outerIsCategory = categoryPrefixes.any { outerLower.contains(it) }
                val outerPct = outerTrailingPct ?: extractPercent(outerPart) ?: extractPercent(afterParen)

                if (!innerIsJustPct && (innerTokens.size > 1 || outerIsCategory)) {
                    if (outerPct != null) {
                        val cleanOuter = stripPercentAndPunctuation(
                            if (innerTokens.size == 1 && !innerPart.contains(",")) {
                                "$outerPart (${innerPart})"
                            } else {
                                outerPart
                            },
                        )
                        addUnique(
                            ParsedIngredient(
                                rawText = trimmed,
                                displayName = toTitleDisplay(cleanOuter),
                                searchQueryName = if (outerIsCategory && innerTokens.size == 1) {
                                    stripPercentAndPunctuation(innerPart)
                                } else {
                                    cleanSearchQuery(cleanOuter, extractAdditiveCode(cleanOuter))
                                },
                                additiveCode = extractAdditiveCode(cleanOuter),
                                percentage = outerPct,
                            ),
                        )
                        if (innerTokens.size == 1) return
                    } else if (!outerIsCategory && outerPart.length >= 3 && innerTokens.size == 1) {
                        parseSingleToken(trimmed)?.let(::addUnique)
                        return
                    }

                    val isAdditiveGroup = outerLower.contains("enhancer") ||
                        outerLower.contains("regulator") ||
                        outerLower.contains("anticaking") ||
                        outerLower.contains("anti-caking") ||
                        outerLower.contains("raising") ||
                        outerLower.contains("emulsifier") ||
                        outerLower.contains("stabil") ||
                        outerLower.contains("antioxidant") ||
                        outerLower.contains("preservative") ||
                        outerLower.contains("colour") ||
                        outerLower.contains("color") ||
                        outerLower.contains("thickener") ||
                        outerLower.contains("sweetener")

                    for (sub in innerTokens) {
                        processToken(sub, parentAdditiveGroup = isAdditiveGroup)
                    }
                    return
                }
            }

            parseSingleToken(trimmed)?.let(::addUnique)
        }

        for (token in topTokens) {
            processToken(token)
        }

        return results
    }

    data class DeduplicationResult(
        val ingredients: List<ParsedIngredient>,
        val duplicatesRemoved: Int,
    )

    /**
     * Merges ingredients parsed across multiple cropped photos, removing overlapping duplicates
     * while preserving order and preferring entries that include an explicit percentage or additive code.
     */
    fun mergeAndDeduplicate(perPhotoLists: List<List<ParsedIngredient>>): DeduplicationResult {
        val merged = mutableListOf<ParsedIngredient>()
        val keyToIndex = mutableMapOf<String, Int>()
        var removedCount = 0

        for (list in perPhotoLists) {
            for (item in list) {
                val keys = buildCanonicalKeys(item)
                val existingIndex = keys.firstNotNullOfOrNull { keyToIndex[it] }
                if (existingIndex == null) {
                    val idx = merged.size
                    merged.add(item)
                    keys.forEach { keyToIndex[it] = idx }
                } else {
                    removedCount++
                    val existing = merged[existingIndex]
                    // Upgrade existing entry if the duplicate has a printed percentage or fuller details
                    val shouldReplace =
                        (existing.percentage == null && item.percentage != null) ||
                            (existing.additiveCode == null && item.additiveCode != null) ||
                            (existing.percentage == item.percentage && item.displayName.length > existing.displayName.length)
                    if (shouldReplace) {
                        val combinedPct = item.percentage ?: existing.percentage
                        val combinedCode = item.additiveCode ?: existing.additiveCode
                        val updated = item.copy(percentage = combinedPct, additiveCode = combinedCode)
                        merged[existingIndex] = updated
                        buildCanonicalKeys(updated).forEach { keyToIndex[it] = existingIndex }
                    }
                }
            }
        }

        return DeduplicationResult(
            ingredients = merged,
            duplicatesRemoved = removedCount,
        )
    }

    private fun buildCanonicalKeys(item: ParsedIngredient): List<String> {
        val keys = mutableListOf<String>()
        val normalizedName = item.displayName
            .lowercase(Locale.ROOT)
            .replace(Regex("""\([^)]*\)"""), " ")
            .replace(Regex("""[^a-z0-9\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        if (normalizedName.isNotEmpty()) {
            keys.add("name:$normalizedName")
            if (normalizedName.endsWith("es") && normalizedName.length > 5) {
                keys.add("name:${normalizedName.dropLast(2)}")
            } else if (normalizedName.endsWith("s") && normalizedName.length > 4) {
                keys.add("name:${normalizedName.dropLast(1)}")
            }
        }
        item.additiveCode?.let { code ->
            val digits = code.uppercase(Locale.ROOT)
                .removePrefix("INS ")
                .removePrefix("E ")
                .trim()
            if (digits.isNotEmpty()) {
                keys.add("code:$digits")
            }
        }
        return keys
    }

    private fun findMatchingParen(text: String, openIndex: Int): Int {
        var depth = 0
        for (i in openIndex until text.length) {
            when (text[i]) {
                '(' -> depth++
                ')' -> {
                    depth--
                    if (depth == 0) return i
                }
            }
        }
        return -1
    }

    private fun extractTrailingPercent(text: String): Double? {
        val candidate = trailingPercentRegex.find(text)?.groupValues?.get(1) ?: return null
        val value = candidate.replace(',', '.').toDoubleOrNull() ?: return null
        return value.takeIf { it in 0.01..100.0 }
    }

    private fun parseSingleToken(token: String): ParsedIngredient? {
        var working = token.trim()
            .replace(sectionStartRegex, "")
            .trimStart('-', ':', '•', '·')
            .trimEnd('.', ';', ',', ':')
            .trim()
        if (working.length < 2) return null

        val lower = working.lowercase(Locale.ROOT)
        if (lower in setOf("and", "or", "contains", "may contain", "allergen", "allergens")) {
            return null
        }

        val pct = extractPercent(working)
        working = stripPercentAndPunctuation(working)
        if (working.length < 2) return null

        val code = extractAdditiveCode(working)
        val queryName = cleanSearchQuery(working, code)

        return ParsedIngredient(
            rawText = token,
            displayName = toTitleDisplay(working),
            searchQueryName = queryName,
            additiveCode = code,
            percentage = pct,
        )
    }

    /**
     * Parses a user-edited ingredient name and optional percentage text (e.g. "62", "62.5", or "62%")
     * into a clean [ParsedIngredient] for re-analysis.
     */
    fun fromEditedEntry(name: String, percentageText: String): ParsedIngredient? {
        val cleanName = name.trim().replace(Regex("""\s+"""), " ")
        if (cleanName.length < 2) return null

        val parsedPct = percentageText
            .trim()
            .removeSuffix("%")
            .trim()
            .replace(',', '.')
            .toDoubleOrNull()
            ?.takeIf { it in 0.01..100.0 }

        val code = extractAdditiveCode(cleanName)
        val queryName = cleanSearchQuery(cleanName, code)

        return ParsedIngredient(
            rawText = if (parsedPct != null) "$cleanName ($parsedPct%)" else cleanName,
            displayName = cleanName,
            searchQueryName = queryName,
            additiveCode = code,
            percentage = parsedPct,
        )
    }

    private fun extractPercent(text: String): Double? {
        val candidate = trailingPercentRegex.find(text)?.groupValues?.get(1)
            ?: leadingPercentRegex.find(text)?.groupValues?.get(1)
            ?: inlineParenPercentRegex.find(text)?.groupValues?.get(1)
            ?: return null

        val value = candidate.replace(',', '.').toDoubleOrNull() ?: return null
        return value.takeIf { it in 0.01..100.0 }
    }

    private fun stripPercentAndPunctuation(text: String): String {
        return text
            .replace(trailingPercentRegex, "")
            .replace(inlineParenPercentRegex, "")
            .replace(leadingPercentRegex, "")
            .replace(Regex("""\(\s*\)"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .trimEnd('-', ':', ',', ';')
            .trim()
    }

    private fun extractAdditiveCode(text: String): String? {
        val match = insOrECodeRegex.find(text) ?: return null
        val prefix = if (match.value.trim().uppercase(Locale.ROOT).startsWith("INS")) "INS" else "E"
        val numberPart = match.groupValues[1].uppercase(Locale.ROOT)
        return "$prefix $numberPart"
    }

    private fun cleanSearchQuery(name: String, code: String?): String {
        val withoutParens = name.replace(Regex("""\([^)]*\)"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        return if (withoutParens.length >= 3) withoutParens else (code ?: name)
    }

    private fun toTitleDisplay(text: String): String {
        if (text.none { it.isLowerCase() } && text.length > 4) {
            return text.lowercase(Locale.ROOT).split(" ").joinToString(" ") { word ->
                if (word.startsWith("ins") || word.matches(Regex("""e\d+.*"""))) {
                    word.uppercase(Locale.ROOT)
                } else {
                    word.replaceFirstChar { c -> c.titlecase(Locale.ROOT) }
                }
            }
        }
        return text.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
    }

    private fun splitRespectingParens(input: String): List<String> {
        val out = mutableListOf<String>()
        val current = StringBuilder()
        var depth = 0
        for (ch in input) {
            when (ch) {
                '(' -> {
                    depth++
                    current.append(ch)
                }
                ')' -> {
                    if (depth > 0) depth--
                    current.append(ch)
                }
                ',', ';', '•', '·' -> {
                    if (depth == 0) {
                        val part = current.toString().trim()
                        if (part.isNotEmpty()) out.add(part)
                        current.clear()
                    } else {
                        current.append(ch)
                    }
                }
                else -> current.append(ch)
            }
        }
        val tail = current.toString().trim()
        if (tail.isNotEmpty()) out.add(tail)
        return out
    }
}
