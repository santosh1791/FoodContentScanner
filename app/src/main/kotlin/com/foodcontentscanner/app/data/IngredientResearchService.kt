package com.foodcontentscanner.app.data

import com.foodcontentscanner.app.domain.IngredientConsensusEngine
import com.foodcontentscanner.app.domain.MultiSourceEvidence
import com.foodcontentscanner.app.model.IngredientAnalysis
import com.foodcontentscanner.app.model.ParsedIngredient
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

class IngredientResearchService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build(),
) {

    private data class WebResearchFindings(
        val wikipediaTitle: String? = null,
        val wikipediaSummary: String? = null,
        val wikipediaUrl: String? = null,
        val pass1NutritionSnippet: String? = null,
        val pass2RegulatorySnippet: String? = null,
        val pass3RecommendationSnippet: String? = null,
        val pubChemIupacName: String? = null,
        val pubChemFormula: String? = null,
        val pubChemDescription: String? = null,
        val pubChemRegulatoryText: String? = null,
        val duckDuckGoSummary: String? = null,
        val duckDuckGoUrl: String? = null,
        val offAdditiveNote: String? = null,
        val offFoodMatchCount: Int = 0,
        val sourcesConsulted: List<String> = emptyList(),
        val anyOnlineHit: Boolean = false,
    )

    suspend fun researchAll(
        ingredients: List<ParsedIngredient>,
    ): List<IngredientAnalysis> = withContext(Dispatchers.IO) {
        val semaphore = Semaphore(permits = 3)
        coroutineScope {
            ingredients.mapIndexed { index, ingredient ->
                async {
                    semaphore.withPermit {
                        researchSingle(index, ingredient)
                    }
                }
            }.awaitAll()
        }
    }

    private fun researchSingle(
        index: Int,
        ingredient: ParsedIngredient,
    ): IngredientAnalysis {
        val curated = IngredientKnowledgeBase.findMatch(
            name = ingredient.searchQueryName,
            additiveCode = ingredient.additiveCode,
        )

        val searchTerm = curated?.canonicalName?.substringBefore(" (")
            ?: ingredient.searchQueryName

        val web = fetchDeepMultiSourceInfo(
            query = searchTerm,
            additiveCode = ingredient.additiveCode,
        )

        val chemicalName = buildChemicalName(
            curated = curated,
            additiveCode = ingredient.additiveCode,
            web = web,
            fallbackName = ingredient.displayName,
        )

        val evidence = MultiSourceEvidence(
            ingredientName = ingredient.displayName,
            additiveCode = ingredient.additiveCode,
            wikipediaSummary = web.wikipediaSummary,
            wikipediaUrl = web.wikipediaUrl ?: web.duckDuckGoUrl,
            pass1NutritionSnippet = web.pass1NutritionSnippet,
            pass2RegulatorySnippet = web.pass2RegulatorySnippet,
            pass3RecommendationSnippet = web.pass3RecommendationSnippet,
            pubChemDescription = web.pubChemDescription,
            pubChemRegulatoryText = web.pubChemRegulatoryText,
            duckDuckGoSummary = web.duckDuckGoSummary,
            offAdditiveNote = web.offAdditiveNote,
            offFoodMatchCount = web.offFoodMatchCount,
            sourcesConsulted = web.sourcesConsulted,
        )

        val consensus = IngredientConsensusEngine.evaluate(curated, evidence)

        val combinedWebSummary = listOfNotNull(
            web.wikipediaSummary,
            web.duckDuckGoSummary?.takeIf { it != web.wikipediaSummary },
            web.pubChemDescription,
            web.pubChemRegulatoryText?.take(260),
            web.offAdditiveNote,
        ).joinToString(" ").ifBlank { null }

        return IngredientAnalysis(
            id = "${index}_${ingredient.displayName}",
            displayName = ingredient.displayName,
            chemicalName = chemicalName,
            additiveCode = ingredient.additiveCode,
            percentage = ingredient.percentage,
            tier = consensus.tier,
            whyGoodOrBad = consensus.whyGoodOrBad,
            bodyBenefits = consensus.bodyBenefits,
            harmsAndRisks = consensus.harmsAndRisks,
            bans = consensus.bans,
            restrictions = consensus.restrictions,
            recommendations = consensus.recommendations,
            webSummary = combinedWebSummary,
            sourceLabel = buildSourceLabel(web),
            sourceUrl = web.wikipediaUrl ?: web.duckDuckGoUrl,
            searchedOnline = web.anyOnlineHit,
            verificationNote = consensus.verificationNote,
        )
    }

    private fun fetchDeepMultiSourceInfo(
        query: String,
        additiveCode: String?,
    ): WebResearchFindings {
        var wikiTitle: String? = null
        var wikiSummary: String? = null
        var wikiUrl: String? = null
        var pass1NutritionSnippet: String? = null
        var pass2RegulatorySnippet: String? = null
        var pass3RecommendationSnippet: String? = null
        var pubChemCid: Long? = null
        var pubChemIupac: String? = null
        var pubChemFormula: String? = null
        var pubChemDescription: String? = null
        var pubChemRegulatoryText: String? = null
        var ddgSummary: String? = null
        var ddgUrl: String? = null
        var offAdditiveNote: String? = null
        var offFoodCount = 0
        var anyOnline = false
        val consulted = linkedSetOf<String>()

        val encodedQuery = encode(query)

        // ==================== PASS 1: IDENTITY & NUTRITION / BENEFITS ====================
        // Source 1A: Wikipedia Search + REST Summary
        val searchUrl =
            "https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch=$encodedQuery&format=json&srlimit=2"
        executeGet(searchUrl)?.let { body ->
            anyOnline = true
            consulted.add("Wikipedia")
            runCatching {
                val results = JSONObject(body).optJSONObject("query")?.optJSONArray("search")
                if (results != null && results.length() > 0) {
                    wikiTitle = results.getJSONObject(0).optString("title").takeIf { it.isNotBlank() }
                }
            }
        }

        val targetTitle = wikiTitle ?: query
        val summaryUrl =
            "https://en.wikipedia.org/api/rest_v1/page/summary/${encode(targetTitle.replace(' ', '_'))}"
        executeGet(summaryUrl)?.let { body ->
            anyOnline = true
            consulted.add("Wikipedia")
            runCatching {
                val json = JSONObject(body)
                if (json.optString("type") != "disambiguation") {
                    wikiSummary = json.optString("extract").takeIf { it.isNotBlank() }
                    wikiUrl = json.optJSONObject("content_urls")
                        ?.optJSONObject("desktop")
                        ?.optString("page")
                        ?.takeIf { it.isNotBlank() }
                }
            }
        }

        // Source 1B: Wikipedia Nutrition & Dietary Benefits Search (srlimit=3)
        val pass1Query = encode("\"$query\" nutrition OR \"health benefits\" OR vitamins OR dietary")
        pass1NutritionSnippet = fetchWikipediaSnippets(pass1Query, limit = 3)
        if (pass1NutritionSnippet != null) anyOnline = true

        // Source 2: DuckDuckGo Public Web Instant Answer API
        val ddgUrlReq = "https://api.duckduckgo.com/?q=$encodedQuery&format=json&no_html=1&skip_disambig=1"
        executeGet(ddgUrlReq)?.let { body ->
            anyOnline = true
            runCatching {
                val json = JSONObject(body)
                val abs = json.optString("AbstractText").takeIf { it.isNotBlank() }
                val absUrl = json.optString("AbstractURL").takeIf { it.isNotBlank() }
                if (abs != null) {
                    ddgSummary = abs
                    ddgUrl = absUrl
                    val src = json.optString("AbstractSource").takeIf { it.isNotBlank() } ?: "Web"
                    consulted.add("DuckDuckGo ($src)")
                }
            }
        }

        // Source 3: PubChem (NIH) Properties, CID, Description & PUG-View FDA/JECFA/Toxicity
        val pubChemPropUrl =
            "https://pubchem.ncbi.nlm.nih.gov/rest/pug/compound/name/$encodedQuery/property/IUPACName,MolecularFormula/JSON"
        executeGet(pubChemPropUrl)?.let { body ->
            anyOnline = true
            consulted.add("PubChem (NIH)")
            runCatching {
                val props = JSONObject(body).optJSONObject("PropertyTable")?.optJSONArray("Properties")
                if (props != null && props.length() > 0) {
                    val first = props.getJSONObject(0)
                    pubChemCid = first.optLong("CID").takeIf { it > 0L }
                    pubChemIupac = first.optString("IUPACName").takeIf { it.isNotBlank() }
                    pubChemFormula = first.optString("MolecularFormula").takeIf { it.isNotBlank() }
                }
            }
        }

        val pubChemDescUrl =
            "https://pubchem.ncbi.nlm.nih.gov/rest/pug/compound/name/$encodedQuery/description/JSON"
        executeGet(pubChemDescUrl)?.let { body ->
            anyOnline = true
            consulted.add("PubChem (NIH)")
            runCatching {
                val infos = JSONObject(body).optJSONObject("InformationList")?.optJSONArray("Information")
                if (infos != null) {
                    for (i in 0 until infos.length()) {
                        val desc = infos.getJSONObject(i).optString("Description")
                        if (desc.length > 25) {
                            pubChemDescription = desc
                            break
                        }
                    }
                }
            }
        }

        // ==================== PASS 2: AUTHENTIC BANS, RESTRICTIONS & TOXICITY ====================
        val pass2Query = encode("\"$query\" \"food additive\" (banned OR prohibited OR restricted OR revoked) (EFSA OR FDA OR FSSAI OR \"European Union\")")
        pass2RegulatorySnippet = fetchWikipediaSnippets(pass2Query, limit = 3)
        if (pass2RegulatorySnippet != null) anyOnline = true

        // PubChem PUG-View FDA/JECFA Food Additive Status & Toxicity Sections
        pubChemCid?.let { cid ->
            val foodRegTexts = mutableListOf<String>()
            val additiveHeadingUrl =
                "https://pubchem.ncbi.nlm.nih.gov/rest/pug_view/data/compound/$cid/JSON?heading=Food+Additives+and+Ingredients"
            executeGet(additiveHeadingUrl)?.let { body ->
                anyOnline = true
                consulted.add("PubChem Regulatory (FDA/JECFA)")
                extractPubChemViewStrings(body, maxItems = 4).let { foodRegTexts.addAll(it) }
            }

            val toxHeadingUrl =
                "https://pubchem.ncbi.nlm.nih.gov/rest/pug_view/data/compound/$cid/JSON?heading=Toxicity"
            executeGet(toxHeadingUrl)?.let { body ->
                anyOnline = true
                consulted.add("PubChem Toxicology")
                extractPubChemViewStrings(body, maxItems = 3).let { foodRegTexts.addAll(it) }
            }

            pubChemRegulatoryText = foodRegTexts.distinct().joinToString(". ").takeIf { it.isNotBlank() }
        }

        // ==================== PASS 3: OFFICIAL USAGE RECOMMENDATIONS & OPEN FOOD FACTS ====================
        val pass3Query = encode("\"$query\" (recommends OR guideline OR \"daily intake\" OR limit) (WHO OR EFSA OR FDA) food")
        pass3RecommendationSnippet = fetchWikipediaSnippets(pass3Query, limit = 3)
        if (pass3RecommendationSnippet != null) anyOnline = true

        if (!additiveCode.isNullOrBlank()) {
            val eTag = additiveCode.lowercase(Locale.ROOT)
                .replace("ins ", "e")
                .replace("e ", "e")
                .replace(" ", "")
            val offUrl = "https://world.openfoodfacts.org/additive/$eTag.json"
            executeGet(offUrl)?.let { body ->
                anyOnline = true
                consulted.add("Open Food Facts")
                runCatching {
                    val count = JSONObject(body).optInt("count", 0)
                    offFoodCount = count
                    if (count > 0) {
                        offAdditiveNote = "Tracked in Open Food Facts as additive $eTag ($count products)."
                    }
                }
            }
        } else {
            val offIngUrl = "https://world.openfoodfacts.org/ingredient/${encode(query.lowercase(Locale.ROOT).replace(' ', '-'))}.json"
            executeGet(offIngUrl)?.let { body ->
                anyOnline = true
                consulted.add("Open Food Facts")
                runCatching {
                    val count = JSONObject(body).optInt("count", 0)
                    offFoodCount = count
                    if (count > 0) {
                        offAdditiveNote = "Found in $count real food products on Open Food Facts."
                    }
                }
            }
        }

        return WebResearchFindings(
            wikipediaTitle = wikiTitle,
            wikipediaSummary = wikiSummary,
            wikipediaUrl = wikiUrl,
            pass1NutritionSnippet = pass1NutritionSnippet,
            pass2RegulatorySnippet = pass2RegulatorySnippet,
            pass3RecommendationSnippet = pass3RecommendationSnippet,
            pubChemIupacName = pubChemIupac,
            pubChemFormula = pubChemFormula,
            pubChemDescription = pubChemDescription,
            pubChemRegulatoryText = pubChemRegulatoryText,
            duckDuckGoSummary = ddgSummary,
            duckDuckGoUrl = ddgUrl,
            offAdditiveNote = offAdditiveNote,
            offFoodMatchCount = offFoodCount,
            sourcesConsulted = consulted.toList(),
            anyOnlineHit = anyOnline,
        )
    }

    private fun fetchWikipediaSnippets(encodedQuery: String, limit: Int): String? {
        val url =
            "https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch=$encodedQuery&format=json&srlimit=$limit"
        val body = executeGet(url) ?: return null
        return runCatching {
            val results = JSONObject(body).optJSONObject("query")?.optJSONArray("search")
            if (results != null && results.length() > 0) {
                buildList {
                    for (i in 0 until results.length()) {
                        val clean = results.getJSONObject(i).optString("snippet")
                            .replace(Regex("<[^>]+>"), "").trim()
                        if (clean.isNotBlank()) add(clean)
                    }
                }.joinToString(". ").takeIf { it.isNotBlank() }
            } else {
                null
            }
        }.getOrNull()
    }

    private fun extractPubChemViewStrings(jsonBody: String, maxItems: Int): List<String> {
        val collected = mutableListOf<String>()
        fun walk(node: Any?) {
            if (collected.size >= maxItems) return
            when (node) {
                is JSONObject -> {
                    val strVal = node.optString("String").takeIf { it.length > 35 }
                    if (strVal != null && collected.none { it == strVal }) {
                        collected.add(strVal.trim())
                    }
                    val keys = node.keys()
                    while (keys.hasNext() && collected.size < maxItems) {
                        val k = keys.next()
                        walk(node.opt(k))
                    }
                }
                is JSONArray -> {
                    for (i in 0 until node.length()) {
                        if (collected.size >= maxItems) break
                        walk(node.opt(i))
                    }
                }
            }
        }
        runCatching { walk(JSONObject(jsonBody)) }
        return collected
    }

    private fun executeGet(url: String): String? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "FoodContentScanner/2.2 (Android; Multi-Source Food Label Analyzer)")
            .header("Accept", "application/json")
            .get()
            .build()

        return runCatching {
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) response.body?.string() else null
            }
        }.getOrNull()
    }

    private fun buildChemicalName(
        curated: CuratedIngredientProfile?,
        additiveCode: String?,
        web: WebResearchFindings,
        fallbackName: String,
    ): String {
        val parts = mutableListOf<String>()
        if (curated != null) {
            parts.add(curated.chemicalName)
        } else if (!web.pubChemIupacName.isNullOrBlank()) {
            val formulaSuffix = web.pubChemFormula?.let { " ($it)" } ?: ""
            parts.add("${web.pubChemIupacName}$formulaSuffix")
        } else if (!web.wikipediaTitle.isNullOrBlank()) {
            parts.add(web.wikipediaTitle)
        } else {
            parts.add(fallbackName)
        }
        if (!additiveCode.isNullOrBlank() && parts.none { it.contains(additiveCode, ignoreCase = true) }) {
            parts.add(additiveCode)
        }
        return parts.joinToString(" • ")
    }

    private fun buildSourceLabel(web: WebResearchFindings): String {
        return if (web.sourcesConsulted.isNotEmpty()) {
            "Multi-Source Web (${web.sourcesConsulted.joinToString(" + ")})"
        } else {
            "Offline Food Safety Reference"
        }
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name())
}
