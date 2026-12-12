package com.foodcontentscanner.app.data

import android.content.Context
import android.graphics.Bitmap
import com.foodcontentscanner.app.model.IngredientAnalysis
import com.foodcontentscanner.app.model.MealTimingRecommendation
import com.foodcontentscanner.app.model.RegulatoryCategory
import com.foodcontentscanner.app.model.RegulatoryFinding
import com.foodcontentscanner.app.model.SafetyTier
import com.foodcontentscanner.app.model.SavedScanSummary
import com.foodcontentscanner.app.model.ScanResult
import com.foodcontentscanner.app.model.TimeSlotVerdict
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class ScanHistoryRepository(context: Context) {

    private val historyRoot = File(context.filesDir, "scan_history").apply { mkdirs() }

    suspend fun saveScan(
        result: ScanResult,
        croppedBitmaps: List<Bitmap>,
    ): ScanResult = withContext(Dispatchers.IO) {
        val scanId = result.id.ifBlank {
            "${result.scanTimestampMs}_${UUID.randomUUID().toString().take(8)}"
        }
        val scanDir = File(historyRoot, scanId).apply { mkdirs() }

        val savedPaths = if (croppedBitmaps.isNotEmpty()) {
            croppedBitmaps.mapIndexedNotNull { idx, bitmap ->
                val file = File(scanDir, "crop_$idx.jpg")
                runCatching {
                    FileOutputStream(file).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                    }
                    file.absolutePath
                }.getOrNull()
            }
        } else {
            result.croppedImagePaths
        }

        val finalResult = result.copy(
            id = scanId,
            croppedImagePaths = savedPaths,
        )

        val jsonFile = File(scanDir, "report.json")
        jsonFile.writeText(serializeScanResult(finalResult).toString(2))
        finalResult
    }

    suspend fun listHistory(): List<SavedScanSummary> = withContext(Dispatchers.IO) {
        val dirs = historyRoot.listFiles { f -> f.isDirectory } ?: return@withContext emptyList()
        dirs.mapNotNull { dir ->
            val reportFile = File(dir, "report.json")
            if (!reportFile.exists()) return@mapNotNull null
            runCatching {
                val result = deserializeScanResult(JSONObject(reportFile.readText()))
                val topNames = result.ingredients.take(3).joinToString(", ") { it.displayName }
                val remainder = (result.ingredients.size - 3).coerceAtLeast(0)
                val smartTitle = when {
                    topNames.isBlank() -> result.productHint
                    remainder > 0 -> "$topNames +$remainder more"
                    else -> topNames
                }
                SavedScanSummary(
                    id = result.id,
                    title = smartTitle,
                    ingredientCount = result.ingredients.size,
                    deepRedCount = result.ingredients.count { it.tier == SafetyTier.DEEP_RED },
                    redCount = result.ingredients.count { it.tier == SafetyTier.RED },
                    greenCount = result.ingredients.count { it.tier == SafetyTier.GREEN },
                    timingHeadline = result.timingRecommendation.headline,
                    photoCount = result.photoCount,
                    croppedImagePaths = result.croppedImagePaths.filter { File(it).exists() },
                    scanTimestampMs = result.scanTimestampMs,
                )
            }.getOrNull()
        }.sortedByDescending { it.scanTimestampMs }
    }

    suspend fun loadScan(scanId: String): ScanResult? = withContext(Dispatchers.IO) {
        val reportFile = File(File(historyRoot, scanId), "report.json")
        if (!reportFile.exists()) return@withContext null
        runCatching {
            val loaded = deserializeScanResult(JSONObject(reportFile.readText()))
            loaded.copy(croppedImagePaths = loaded.croppedImagePaths.filter { File(it).exists() })
        }.getOrNull()
    }

    suspend fun deleteScan(scanId: String) = withContext(Dispatchers.IO) {
        File(historyRoot, scanId).deleteRecursively()
    }

    private fun serializeScanResult(result: ScanResult): JSONObject {
        return JSONObject().apply {
            put("id", result.id)
            put("productHint", result.productHint)
            put("rawOcrText", result.rawOcrText)
            put("ingredientsSectionText", result.ingredientsSectionText)
            put("editedIngredientsText", result.editedIngredientsText ?: JSONObject.NULL)
            put("hasAnyPercentage", result.hasAnyPercentage)
            put("onlineSearchSucceeded", result.onlineSearchSucceeded)
            put("photoCount", result.photoCount)
            put("duplicatesRemoved", result.duplicatesRemoved)
            put("scanTimestampMs", result.scanTimestampMs)
            put("croppedImagePaths", JSONArray(result.croppedImagePaths))
            put("timingRecommendation", JSONObject().apply {
                put("headline", result.timingRecommendation.headline)
                put("morningVerdict", result.timingRecommendation.morningVerdict.name)
                put("eveningVerdict", result.timingRecommendation.eveningVerdict.name)
                put("nightVerdict", result.timingRecommendation.nightVerdict.name)
                put("whyExplanation", result.timingRecommendation.whyExplanation)
            })
            put("ingredients", JSONArray().apply {
                result.ingredients.forEach { ing ->
                    put(serializeIngredient(ing))
                }
            })
        }
    }

    private fun serializeIngredient(ing: IngredientAnalysis): JSONObject {
        return JSONObject().apply {
            put("id", ing.id)
            put("displayName", ing.displayName)
            put("chemicalName", ing.chemicalName)
            put("additiveCode", ing.additiveCode ?: JSONObject.NULL)
            put("percentage", ing.percentage ?: JSONObject.NULL)
            put("tier", ing.tier.name)
            put("whyGoodOrBad", ing.whyGoodOrBad)
            put("bodyBenefits", ing.bodyBenefits ?: JSONObject.NULL)
            put("harmsAndRisks", ing.harmsAndRisks ?: JSONObject.NULL)
            put("bans", serializeFindings(ing.bans))
            put("restrictions", serializeFindings(ing.restrictions))
            put("recommendations", serializeFindings(ing.recommendations))
            put("webSummary", ing.webSummary ?: JSONObject.NULL)
            put("sourceLabel", ing.sourceLabel)
            put("sourceUrl", ing.sourceUrl ?: JSONObject.NULL)
            put("searchedOnline", ing.searchedOnline)
            put("verificationNote", ing.verificationNote)
        }
    }

    private fun serializeFindings(findings: List<RegulatoryFinding>): JSONArray {
        return JSONArray().apply {
            findings.forEach { f ->
                put(JSONObject().apply {
                    put("category", f.category.name)
                    put("authority", f.authority)
                    put("detail", f.detail)
                    put("sourceTitle", f.sourceTitle)
                    put("sourceUrl", f.sourceUrl)
                })
            }
        }
    }

    private fun deserializeScanResult(json: JSONObject): ScanResult {
        val pathsArray = json.optJSONArray("croppedImagePaths") ?: JSONArray()
        val paths = buildList {
            for (i in 0 until pathsArray.length()) {
                val p = pathsArray.optString(i)
                if (p.isNotBlank()) add(p)
            }
        }

        val timingObj = json.getJSONObject("timingRecommendation")
        val timing = MealTimingRecommendation(
            headline = timingObj.getString("headline"),
            morningVerdict = TimeSlotVerdict.valueOf(timingObj.getString("morningVerdict")),
            eveningVerdict = TimeSlotVerdict.valueOf(timingObj.getString("eveningVerdict")),
            nightVerdict = TimeSlotVerdict.valueOf(timingObj.getString("nightVerdict")),
            whyExplanation = timingObj.getString("whyExplanation"),
        )

        val ingArray = json.getJSONArray("ingredients")
        val ingredients = buildList {
            for (i in 0 until ingArray.length()) {
                add(deserializeIngredient(ingArray.getJSONObject(i)))
            }
        }

        return ScanResult(
            id = json.getString("id"),
            productHint = json.getString("productHint"),
            rawOcrText = json.getString("rawOcrText"),
            ingredientsSectionText = json.getString("ingredientsSectionText"),
            editedIngredientsText = json.optString("editedIngredientsText").takeIf { it.isNotBlank() && it != "null" },
            ingredients = ingredients,
            timingRecommendation = timing,
            hasAnyPercentage = json.getBoolean("hasAnyPercentage"),
            onlineSearchSucceeded = json.getBoolean("onlineSearchSucceeded"),
            photoCount = json.optInt("photoCount", 1),
            duplicatesRemoved = json.optInt("duplicatesRemoved", 0),
            croppedImagePaths = paths,
            scanTimestampMs = json.getLong("scanTimestampMs"),
        )
    }

    private fun deserializeIngredient(json: JSONObject): IngredientAnalysis {
        return IngredientAnalysis(
            id = json.getString("id"),
            displayName = json.getString("displayName"),
            chemicalName = json.getString("chemicalName"),
            additiveCode = json.optString("additiveCode").takeIf { it.isNotBlank() && it != "null" },
            percentage = if (json.isNull("percentage")) null else json.optDouble("percentage"),
            tier = SafetyTier.valueOf(json.getString("tier")),
            whyGoodOrBad = json.getString("whyGoodOrBad"),
            bodyBenefits = json.optString("bodyBenefits").takeIf { it.isNotBlank() && it != "null" },
            harmsAndRisks = json.optString("harmsAndRisks").takeIf { it.isNotBlank() && it != "null" },
            bans = deserializeFindings(json.optJSONArray("bans"), RegulatoryCategory.BAN),
            restrictions = deserializeFindings(json.optJSONArray("restrictions"), RegulatoryCategory.RESTRICTION),
            recommendations = deserializeFindings(json.optJSONArray("recommendations"), RegulatoryCategory.RECOMMENDATION),
            webSummary = json.optString("webSummary").takeIf { it.isNotBlank() && it != "null" },
            sourceLabel = json.optString("sourceLabel", "Food Safety Reference"),
            sourceUrl = json.optString("sourceUrl").takeIf { it.isNotBlank() && it != "null" },
            searchedOnline = json.optBoolean("searchedOnline", false),
            verificationNote = json.optString("verificationNote", ""),
        )
    }

    private fun deserializeFindings(
        array: JSONArray?,
        fallbackCategory: RegulatoryCategory,
    ): List<RegulatoryFinding> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                val cat = runCatching {
                    RegulatoryCategory.valueOf(o.optString("category", fallbackCategory.name))
                }.getOrDefault(fallbackCategory)
                add(
                    RegulatoryFinding(
                        category = cat,
                        authority = o.getString("authority"),
                        detail = o.getString("detail"),
                        sourceTitle = o.getString("sourceTitle"),
                        sourceUrl = o.getString("sourceUrl"),
                    ),
                )
            }
        }
    }
}
