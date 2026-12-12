import Foundation

final class IngredientResearchService {

    private let session: URLSession

    init() {
        let config = URLSessionConfiguration.default
        config.timeoutIntervalForRequest = 12
        config.timeoutIntervalForResource = 18
        config.httpAdditionalHeaders = [
            "User-Agent": "FoodContentScanner-iOS/2.2 (Educational Food Label Analyzer)",
            "Accept": "application/json"
        ]
        self.session = URLSession(configuration: config)
    }

    private struct WebResearchFindings {
        var wikipediaTitle: String?
        var wikipediaSummary: String?
        var wikipediaUrl: String?
        var pass1NutritionSnippet: String?
        var pass2RegulatorySnippet: String?
        var pass3RecommendationSnippet: String?
        var pubChemIupacName: String?
        var pubChemFormula: String?
        var pubChemDescription: String?
        var pubChemRegulatoryText: String?
        var duckDuckGoSummary: String?
        var duckDuckGoUrl: String?
        var offAdditiveNote: String?
        var offFoodMatchCount: Int = 0
        var sourcesConsulted: [String] = []
        var anyOnlineHit: Bool = false
    }

    func researchAll(_ ingredients: [ParsedIngredient]) async -> [IngredientAnalysis] {
        var results = Array<IngredientAnalysis?>(repeating: nil, count: ingredients.count)
        let batchSize = 3

        for start in stride(from: 0, to: ingredients.count, by: batchSize) {
            let end = min(start + batchSize, ingredients.count)
            await withTaskGroup(of: (Int, IngredientAnalysis).self) { group in
                for index in start..<end {
                    let ingredient = ingredients[index]
                    group.addTask {
                        let analyzed = await self.researchSingle(index: index, ingredient: ingredient)
                        return (index, analyzed)
                    }
                }
                for await (idx, analysis) in group {
                    results[idx] = analysis
                }
            }
        }
        return results.compactMap { $0 }
    }

    private func researchSingle(index: Int, ingredient: ParsedIngredient) async -> IngredientAnalysis {
        let curated = IngredientKnowledgeBase.findMatch(
            name: ingredient.searchQueryName,
            additiveCode: ingredient.additiveCode
        )

        let searchTerm: String
        if let canonical = curated?.canonicalName {
            searchTerm = String(canonical.split(separator: "(").first ?? Substring(canonical)).trimmingCharacters(in: .whitespaces)
        } else {
            searchTerm = ingredient.searchQueryName
        }

        let web = await fetchDeepMultiSourceInfo(query: searchTerm, additiveCode: ingredient.additiveCode)
        let chemicalName = buildChemicalName(curated: curated, additiveCode: ingredient.additiveCode, web: web, fallbackName: ingredient.displayName)

        let evidence = MultiSourceEvidence(
            ingredientName: ingredient.displayName,
            additiveCode: ingredient.additiveCode,
            wikipediaSummary: web.wikipediaSummary,
            wikipediaUrl: web.wikipediaUrl ?? web.duckDuckGoUrl,
            pass1NutritionSnippet: web.pass1NutritionSnippet,
            pass2RegulatorySnippet: web.pass2RegulatorySnippet,
            pass3RecommendationSnippet: web.pass3RecommendationSnippet,
            pubChemDescription: web.pubChemDescription,
            pubChemRegulatoryText: web.pubChemRegulatoryText,
            duckDuckGoSummary: web.duckDuckGoSummary,
            offAdditiveNote: web.offAdditiveNote,
            offFoodMatchCount: web.offFoodMatchCount,
            sourcesConsulted: web.sourcesConsulted
        )

        let consensus = IngredientConsensusEngine.evaluate(curated: curated, evidence: evidence)

        let combinedSummary = [
            web.wikipediaSummary,
            web.duckDuckGoSummary == web.wikipediaSummary ? nil : web.duckDuckGoSummary,
            web.pubChemDescription,
            web.pubChemRegulatoryText.map { String($0.prefix(260)) },
            web.offAdditiveNote
        ].compactMap { $0 }.joined(separator: " ")

        let sourceLabel = web.sourcesConsulted.isEmpty
            ? "Offline Food Safety Reference"
            : "Multi-Source Web (\(web.sourcesConsulted.joined(separator: " + ")))"

        return IngredientAnalysis(
            id: "\(index)_\(ingredient.displayName)",
            displayName: ingredient.displayName,
            chemicalName: chemicalName,
            additiveCode: ingredient.additiveCode,
            percentage: ingredient.percentage,
            tier: consensus.tier,
            whyGoodOrBad: consensus.whyGoodOrBad,
            bodyBenefits: consensus.bodyBenefits,
            harmsAndRisks: consensus.harmsAndRisks,
            bans: consensus.bans,
            restrictions: consensus.restrictions,
            recommendations: consensus.recommendations,
            webSummary: combinedSummary.isEmpty ? nil : combinedSummary,
            sourceLabel: sourceLabel,
            sourceUrl: web.wikipediaUrl ?? web.duckDuckGoUrl,
            searchedOnline: web.anyOnlineHit,
            verificationNote: consensus.verificationNote
        )
    }

    private func fetchDeepMultiSourceInfo(query: String, additiveCode: String?) async -> WebResearchFindings {
        var findings = WebResearchFindings()
        var consulted: [String] = []
        func addSource(_ name: String) {
            if !consulted.contains(name) { consulted.append(name) }
        }

        let encoded = encode(query)

        // Pass 1A: Wikipedia Search + REST Summary
        if let searchObj = await getJSON("https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch=\(encoded)&format=json&srlimit=2") as? [String: Any],
           let queryDict = searchObj["query"] as? [String: Any],
           let results = queryDict["search"] as? [[String: Any]],
           let title = results.first?["title"] as? String, !title.isEmpty {
            findings.anyOnlineHit = true
            addSource("Wikipedia")
            findings.wikipediaTitle = title
        }

        let targetTitle = (findings.wikipediaTitle ?? query).replacingOccurrences(of: " ", with: "_")
        if let sumObj = await getJSON("https://en.wikipedia.org/api/rest_v1/page/summary/\(encode(targetTitle))") as? [String: Any] {
            findings.anyOnlineHit = true
            addSource("Wikipedia")
            if (sumObj["type"] as? String) != "disambiguation" {
                findings.wikipediaSummary = (sumObj["extract"] as? String)?.nilIfBlank
                if let urls = sumObj["content_urls"] as? [String: Any],
                   let desktop = urls["desktop"] as? [String: Any] {
                    findings.wikipediaUrl = (desktop["page"] as? String)?.nilIfBlank
                }
            }
        }

        // Pass 1B: Wikipedia Nutrition & Benefits
        let p1q = encode("\"\(query)\" nutrition OR \"health benefits\" OR vitamins OR dietary")
        if let snippet = await fetchWikipediaSnippets(encodedQuery: p1q, limit: 3) {
            findings.anyOnlineHit = true
            findings.pass1NutritionSnippet = snippet
        }

        // DuckDuckGo Instant Answer
        if let ddgObj = await getJSON("https://api.duckduckgo.com/?q=\(encoded)&format=json&no_html=1&skip_disambig=1") as? [String: Any],
           let abs = (ddgObj["AbstractText"] as? String)?.nilIfBlank {
            findings.anyOnlineHit = true
            findings.duckDuckGoSummary = abs
            findings.duckDuckGoUrl = (ddgObj["AbstractURL"] as? String)?.nilIfBlank
            let src = (ddgObj["AbstractSource"] as? String)?.nilIfBlank ?? "Web"
            addSource("DuckDuckGo (\(src))")
        }

        // PubChem (NIH) Properties + CID + Description
        var pubChemCid: Int64?
        if let propObj = await getJSON("https://pubchem.ncbi.nlm.nih.gov/rest/pug/compound/name/\(encoded)/property/IUPACName,MolecularFormula/JSON") as? [String: Any],
           let table = propObj["PropertyTable"] as? [String: Any],
           let props = table["Properties"] as? [[String: Any]],
           let first = props.first {
            findings.anyOnlineHit = true
            addSource("PubChem (NIH)")
            if let cid = first["CID"] as? Int64, cid > 0 { pubChemCid = cid }
            else if let cidInt = first["CID"] as? Int, cidInt > 0 { pubChemCid = Int64(cidInt) }
            findings.pubChemIupacName = (first["IUPACName"] as? String)?.nilIfBlank
            findings.pubChemFormula = (first["MolecularFormula"] as? String)?.nilIfBlank
        }

        if let descObj = await getJSON("https://pubchem.ncbi.nlm.nih.gov/rest/pug/compound/name/\(encoded)/description/JSON") as? [String: Any],
           let list = descObj["InformationList"] as? [String: Any],
           let infos = list["Information"] as? [[String: Any]] {
            findings.anyOnlineHit = true
            addSource("PubChem (NIH)")
            for info in infos {
                if let desc = info["Description"] as? String, desc.count > 25 {
                    findings.pubChemDescription = desc
                    break
                }
            }
        }

        // Pass 2: Wikipedia Bans & Restrictions + PubChem PUG-View FDA/JECFA/Toxicity
        let p2q = encode("\"\(query)\" \"food additive\" (banned OR prohibited OR restricted OR revoked) (EFSA OR FDA OR FSSAI OR \"European Union\")")
        if let snippet = await fetchWikipediaSnippets(encodedQuery: p2q, limit: 3) {
            findings.anyOnlineHit = true
            findings.pass2RegulatorySnippet = snippet
        }

        if let cid = pubChemCid {
            var regTexts: [String] = []
            if let addJson = await getJSON("https://pubchem.ncbi.nlm.nih.gov/rest/pug_view/data/compound/\(cid)/JSON?heading=Food+Additives+and+Ingredients") {
                findings.anyOnlineHit = true
                addSource("PubChem Regulatory (FDA/JECFA)")
                regTexts.append(contentsOf: extractPubChemStrings(from: addJson, maxItems: 4))
            }
            if let toxJson = await getJSON("https://pubchem.ncbi.nlm.nih.gov/rest/pug_view/data/compound/\(cid)/JSON?heading=Toxicity") {
                findings.anyOnlineHit = true
                addSource("PubChem Toxicology")
                regTexts.append(contentsOf: extractPubChemStrings(from: toxJson, maxItems: 3))
            }
            let deduped = Array(NSOrderedSet(array: regTexts)) as? [String] ?? regTexts
            let joined = deduped.joined(separator: ". ")
            if !joined.isEmpty { findings.pubChemRegulatoryText = joined }
        }

        // Pass 3: Official Usage Recommendations & Open Food Facts
        let p3q = encode("\"\(query)\" (recommends OR guideline OR \"daily intake\" OR limit) (WHO OR EFSA OR FDA) food")
        if let snippet = await fetchWikipediaSnippets(encodedQuery: p3q, limit: 3) {
            findings.anyOnlineHit = true
            findings.pass3RecommendationSnippet = snippet
        }

        if let code = additiveCode, !code.isEmpty {
            let eTag = code.lowercased()
                .replacingOccurrences(of: "ins ", with: "e")
                .replacingOccurrences(of: "e ", with: "e")
                .replacingOccurrences(of: " ", with: "")
            if let offObj = await getJSON("https://world.openfoodfacts.org/additive/\(eTag).json") as? [String: Any] {
                findings.anyOnlineHit = true
                addSource("Open Food Facts")
                let count = offObj["count"] as? Int ?? 0
                findings.offFoodMatchCount = count
                if count > 0 {
                    findings.offAdditiveNote = "Tracked in Open Food Facts as additive \(eTag) (\(count) products)."
                }
            }
        } else {
            let slug = query.lowercased().replacingOccurrences(of: " ", with: "-")
            if let offObj = await getJSON("https://world.openfoodfacts.org/ingredient/\(encode(slug)).json") as? [String: Any] {
                findings.anyOnlineHit = true
                addSource("Open Food Facts")
                let count = offObj["count"] as? Int ?? 0
                findings.offFoodMatchCount = count
                if count > 0 {
                    findings.offAdditiveNote = "Found in \(count) real food products on Open Food Facts."
                }
            }
        }

        findings.sourcesConsulted = consulted
        return findings
    }

    private func fetchWikipediaSnippets(encodedQuery: String, limit: Int) async -> String? {
        guard let obj = await getJSON("https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch=\(encodedQuery)&format=json&srlimit=\(limit)") as? [String: Any],
              let queryDict = obj["query"] as? [String: Any],
              let results = queryDict["search"] as? [[String: Any]], !results.isEmpty else {
            return nil
        }
        let snippets = results.compactMap { item -> String? in
            guard let raw = item["snippet"] as? String else { return nil }
            let clean = raw.replacingOccurrences(of: "<[^>]+>", with: "", options: .regularExpression)
                .trimmingCharacters(in: .whitespacesAndNewlines)
            return clean.isEmpty ? nil : clean
        }
        return snippets.isEmpty ? nil : snippets.joined(separator: ". ")
    }

    private func extractPubChemStrings(from jsonObject: Any, maxItems: Int) -> [String] {
        var collected: [String] = []
        func walk(_ node: Any) {
            guard collected.count < maxItems else { return }
            if let dict = node as? [String: Any] {
                if let strVal = dict["String"] as? String, strVal.count > 35, !collected.contains(strVal) {
                    collected.append(strVal.trimmingCharacters(in: .whitespacesAndNewlines))
                }
                for value in dict.values where collected.count < maxItems {
                    walk(value)
                }
            } else if let array = node as? [Any] {
                for item in array where collected.count < maxItems {
                    walk(item)
                }
            }
        }
        walk(jsonObject)
        return collected
    }

    private func getJSON(_ urlString: String) async -> Any? {
        guard let url = URL(string: urlString) else { return nil }
        do {
            let (data, response) = try await session.data(from: url)
            guard let http = response as? HTTPURLResponse, (200..<300).contains(http.statusCode) else {
                return nil
            }
            return try JSONSerialization.jsonObject(with: data)
        } catch {
            return nil
        }
    }

    private func buildChemicalName(
        curated: CuratedIngredientProfile?,
        additiveCode: String?,
        web: WebResearchFindings,
        fallbackName: String
    ) -> String {
        var parts: [String] = []
        if let curated {
            parts.append(curated.chemicalName)
        } else if let iupac = web.pubChemIupacName, !iupac.isEmpty {
            let suffix = web.pubChemFormula.map { " (\($0))" } ?? ""
            parts.append("\(iupac)\(suffix)")
        } else if let title = web.wikipediaTitle, !title.isEmpty {
            parts.append(title)
        } else {
            parts.append(fallbackName)
        }

        if let code = additiveCode, !code.isEmpty,
           !parts.contains(where: { $0.localizedCaseInsensitiveContains(code) }) {
            parts.append(code)
        }
        return parts.joined(separator: " • ")
    }

    private func encode(_ value: String) -> String {
        value.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed) ?? value
    }
}

private extension String {
    var nilIfBlank: String? {
        let trimmed = trimmingCharacters(in: .whitespacesAndNewlines)
        return trimmed.isEmpty ? nil : trimmed
    }
}
