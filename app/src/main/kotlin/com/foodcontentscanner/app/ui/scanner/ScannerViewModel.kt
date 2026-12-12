package com.foodcontentscanner.app.ui.scanner

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.foodcontentscanner.app.data.IngredientResearchService
import com.foodcontentscanner.app.data.ScanHistoryRepository
import com.foodcontentscanner.app.domain.IngredientParser
import com.foodcontentscanner.app.domain.MealTimingAnalyzer
import com.foodcontentscanner.app.domain.ReadabilityChecker
import com.foodcontentscanner.app.model.IngredientAnalysis
import com.foodcontentscanner.app.model.ParsedIngredient
import com.foodcontentscanner.app.model.ReadabilityResult
import com.foodcontentscanner.app.model.SavedScanSummary
import com.foodcontentscanner.app.model.ScanResult
import com.foodcontentscanner.app.ui.components.NormalizedCropRect
import com.foodcontentscanner.app.util.BitmapUtils
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

enum class AppDestination {
    HISTORY_HOME,
    CAMERA_SCAN,
    RESULTS,
}

data class QueuedPhotoItem(
    val id: Long,
    val originalBitmap: Bitmap,
    val currentBitmap: Bitmap,
    val cropRect: NormalizedCropRect = NormalizedCropRect.DefaultIngredients,
    val cropAppliedCount: Int = 0,
)

data class EditableIngredientDraft(
    val key: String,
    val name: String,
    val percentageText: String,
)

data class ScannerUiState(
    val destination: AppDestination = AppDestination.HISTORY_HOME,
    val savedHistory: List<SavedScanSummary> = emptyList(),
    val isLoadingHistory: Boolean = true,
    val queuedPhotos: List<QueuedPhotoItem> = emptyList(),
    val activePhotoIndex: Int? = null,
    val isAnalyzing: Boolean = false,
    val analyzingStep: String = "",
    val readabilityPopup: ReadabilityResult? = null,
    val scanResult: ScanResult? = null,
    val selectedIngredient: IngredientAnalysis? = null,
    val highlightUnlistedSection: Boolean = false,
    val isEditingIngredients: Boolean = false,
    val focusEditIngredientId: String? = null,
) {
    val activePhoto: QueuedPhotoItem?
        get() = activePhotoIndex?.let { queuedPhotos.getOrNull(it) }
}

class ScannerViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val researchService = IngredientResearchService()
    private val historyRepository = ScanHistoryRepository(application)

    private val _uiState = MutableStateFlow(ScannerUiState())
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    init {
        refreshHistory()
    }

    fun refreshHistory() {
        viewModelScope.launch {
            val items = historyRepository.listHistory()
            _uiState.update {
                it.copy(
                    savedHistory = items,
                    isLoadingHistory = false,
                )
            }
        }
    }

    fun startNewScan() {
        _uiState.update {
            it.copy(
                destination = AppDestination.CAMERA_SCAN,
                queuedPhotos = emptyList(),
                activePhotoIndex = null,
                scanResult = null,
                selectedIngredient = null,
                highlightUnlistedSection = false,
                readabilityPopup = null,
            )
        }
    }

    fun openSavedScan(scanId: String) {
        viewModelScope.launch {
            val loaded = historyRepository.loadScan(scanId)
            if (loaded != null) {
                _uiState.update {
                    it.copy(
                        destination = AppDestination.RESULTS,
                        scanResult = loaded,
                        selectedIngredient = null,
                        highlightUnlistedSection = false,
                    )
                }
            }
        }
    }

    fun deleteSavedScan(scanId: String) {
        viewModelScope.launch {
            historyRepository.deleteScan(scanId)
            refreshHistory()
        }
    }

    fun backToHistoryHome() {
        _uiState.update {
            it.copy(
                destination = AppDestination.HISTORY_HOME,
                queuedPhotos = emptyList(),
                activePhotoIndex = null,
                scanResult = null,
                selectedIngredient = null,
                highlightUnlistedSection = false,
                readabilityPopup = null,
                isAnalyzing = false,
            )
        }
        refreshHistory()
    }

    /** Stops camera and opens crop/review screen for the newly captured or picked photo. */
    fun onPhotoCapturedForReview(bitmap: Bitmap) {
        _uiState.update { state ->
            val newItem = QueuedPhotoItem(
                id = System.nanoTime(),
                originalBitmap = bitmap,
                currentBitmap = bitmap,
            )
            val updated = state.queuedPhotos + newItem
            state.copy(
                destination = AppDestination.CAMERA_SCAN,
                queuedPhotos = updated,
                activePhotoIndex = updated.lastIndex,
                readabilityPopup = null,
                isAnalyzing = false,
            )
        }
    }

    fun selectQueuedPhoto(index: Int) {
        _uiState.update { state ->
            if (index in state.queuedPhotos.indices) {
                state.copy(activePhotoIndex = index)
            } else {
                state
            }
        }
    }

    fun removeQueuedPhoto(index: Int) {
        _uiState.update { state ->
            if (index !in state.queuedPhotos.indices) return@update state
            val updated = state.queuedPhotos.toMutableList().apply { removeAt(index) }
            val nextIndex = if (updated.isEmpty()) {
                null
            } else {
                (state.activePhotoIndex ?: 0).coerceAtMost(updated.lastIndex)
            }
            state.copy(
                queuedPhotos = updated,
                activePhotoIndex = nextIndex,
            )
        }
    }

    fun updateCropRect(rect: NormalizedCropRect) {
        _uiState.update { state ->
            val idx = state.activePhotoIndex ?: return@update state
            val current = state.queuedPhotos.getOrNull(idx) ?: return@update state
            val updated = state.queuedPhotos.toMutableList()
            updated[idx] = current.copy(cropRect = rect)
            state.copy(queuedPhotos = updated)
        }
    }

    /** Crops the currently selected photo to the green box so user can zoom/narrow further. */
    fun applyCropSelection() {
        _uiState.update { state ->
            val idx = state.activePhotoIndex ?: return@update state
            val item = state.queuedPhotos.getOrNull(idx) ?: return@update state
            if (item.cropRect.isFullImage) return@update state

            val cropped = BitmapUtils.cropNormalized(
                bitmap = item.currentBitmap,
                normLeft = item.cropRect.left,
                normTop = item.cropRect.top,
                normRight = item.cropRect.right,
                normBottom = item.cropRect.bottom,
            )
            val updated = state.queuedPhotos.toMutableList()
            updated[idx] = item.copy(
                currentBitmap = cropped,
                cropRect = NormalizedCropRect.Full,
                cropAppliedCount = item.cropAppliedCount + 1,
            )
            state.copy(queuedPhotos = updated)
        }
    }

    /** Restores the active photo back to its original uncropped state. */
    fun resetCropToOriginal() {
        _uiState.update { state ->
            val idx = state.activePhotoIndex ?: return@update state
            val item = state.queuedPhotos.getOrNull(idx) ?: return@update state
            val updated = state.queuedPhotos.toMutableList()
            updated[idx] = item.copy(
                currentBitmap = item.originalBitmap,
                cropRect = NormalizedCropRect.DefaultIngredients,
                cropAppliedCount = 0,
            )
            state.copy(queuedPhotos = updated)
        }
    }

    /** Saves current crop on active photo and reopens camera to capture additional ingredient photos. */
    fun addAnotherPhoto() {
        applyCropSelection()
        _uiState.update {
            it.copy(
                activePhotoIndex = null,
                readabilityPopup = null,
            )
        }
    }

    /** Returns from camera back to the queued photos review screen. */
    fun openQueuedPhotosReview() {
        _uiState.update { state ->
            if (state.queuedPhotos.isEmpty()) state
            else state.copy(activePhotoIndex = state.queuedPhotos.lastIndex)
        }
    }

    /** Discards the currently active photo and reopens the camera to retake it. */
    fun retakeActivePhoto() {
        _uiState.update { state ->
            val idx = state.activePhotoIndex
            val updated = if (idx != null && idx in state.queuedPhotos.indices) {
                state.queuedPhotos.toMutableList().apply { removeAt(idx) }
            } else {
                state.queuedPhotos
            }
            state.copy(
                queuedPhotos = updated,
                activePhotoIndex = null,
                readabilityPopup = null,
                isAnalyzing = false,
                analyzingStep = "",
            )
        }
    }

    /** Runs OCR-first across every queued photo, deduplicates overlapping ingredients, and researches live. */
    fun proceedWithQueuedPhotos() {
        applyCropSelection()
        val photos = _uiState.value.queuedPhotos
        if (photos.isEmpty()) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAnalyzing = true,
                    analyzingStep = "Reading ingredients from ${photos.size} photo(s)...",
                    readabilityPopup = null,
                )
            }

            val perPhotoSections = mutableListOf<String>()
            val perPhotoRawTexts = mutableListOf<String>()
            val perPhotoParsed = mutableListOf<List<ParsedIngredient>>()
            val croppedBitmaps = photos.map { it.currentBitmap }

            for ((index, item) in photos.withIndex()) {
                val photoLabel = if (photos.size > 1) "Photo ${index + 1} of ${photos.size}" else "image"
                _uiState.update {
                    it.copy(analyzingStep = "Reading ingredients from $photoLabel...")
                }

                val targetBitmap = item.currentBitmap
                val ocrBitmap = withContext(Dispatchers.Default) {
                    val minSide = minOf(targetBitmap.width, targetBitmap.height).coerceAtLeast(1)
                    when {
                        minSide < 48 -> {
                            val factor = (64f / minSide).coerceAtLeast(2f)
                            Bitmap.createScaledBitmap(
                                targetBitmap,
                                (targetBitmap.width * factor).toInt().coerceIn(48, 1920),
                                (targetBitmap.height * factor).toInt().coerceIn(48, 1920),
                                true,
                            )
                        }
                        targetBitmap.width <= 600 || targetBitmap.height <= 240 -> {
                            Bitmap.createScaledBitmap(
                                targetBitmap,
                                (targetBitmap.width * 2).coerceAtMost(1920),
                                (targetBitmap.height * 2).coerceAtMost(1920),
                                true,
                            )
                        }
                        else -> targetBitmap
                    }
                }

                val ocrText = try {
                    val image = InputImage.fromBitmap(ocrBitmap, 0)
                    recognizer.process(image).await().text
                } catch (e: Exception) {
                    val diagnostic = withContext(Dispatchers.Default) {
                        ReadabilityChecker.diagnoseUnreadableBitmap(targetBitmap)
                    }
                    _uiState.update {
                        it.copy(
                            activePhotoIndex = index,
                            isAnalyzing = false,
                            analyzingStep = "",
                            readabilityPopup = diagnostic ?: ReadabilityResult(
                                isReadable = false,
                                reasonTitle = "Could Not Read $photoLabel",
                                reasonMessage = "OCR failed on $photoLabel (${e.localizedMessage ?: "unknown error"}). Adjust crop or retake it.",
                            ),
                        )
                    }
                    return@launch
                } finally {
                    if (ocrBitmap !== targetBitmap) {
                        ocrBitmap.recycle()
                    }
                }

                val textCheck = ReadabilityChecker.checkOcrTextReadability(ocrText)
                if (!textCheck.isReadable) {
                    val diagnostic = withContext(Dispatchers.Default) {
                        ReadabilityChecker.diagnoseUnreadableBitmap(targetBitmap)
                    }
                    val base = diagnostic ?: textCheck
                    _uiState.update {
                        it.copy(
                            activePhotoIndex = index,
                            isAnalyzing = false,
                            analyzingStep = "",
                            readabilityPopup = base.copy(
                                reasonTitle = if (photos.size > 1) "Photo ${index + 1}: ${base.reasonTitle}" else base.reasonTitle,
                            ),
                        )
                    }
                    return@launch
                }

                val section = IngredientParser.extractIngredientsSection(ocrText)
                val parsed = IngredientParser.parseIngredients(section)
                if (parsed.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            activePhotoIndex = index,
                            isAnalyzing = false,
                            analyzingStep = "",
                            readabilityPopup = ReadabilityResult(
                                isReadable = false,
                                reasonTitle = if (photos.size > 1) "Photo ${index + 1}: Ingredients Not Clear" else "Ingredients Box Not Clear",
                                reasonMessage = "Couldn't isolate clear ingredients in $photoLabel. Adjust its crop box tightly around the text or retake it.",
                                extractedText = ocrText,
                            ),
                        )
                    }
                    return@launch
                }

                perPhotoRawTexts.add(ocrText)
                perPhotoSections.add(section)
                perPhotoParsed.add(parsed)
            }

            val dedup = IngredientParser.mergeAndDeduplicate(perPhotoParsed)
            val combinedSection = perPhotoSections.joinToString("\n\n---\n\n")
            val combinedRaw = perPhotoRawTexts.joinToString("\n\n---\n\n")

            analyzeAndSaveMergedIngredients(
                parsed = dedup.ingredients,
                duplicatesRemoved = dedup.duplicatesRemoved,
                photoCount = photos.size,
                croppedBitmaps = croppedBitmaps,
                rawOcrText = combinedRaw,
                section = combinedSection,
                productHint = if (photos.size > 1) "Scanned Food (${photos.size} Photos)" else "Scanned Food Packet",
            )
        }
    }

    fun runSampleScan() {
        val samplePacketText = """
            INGREDIENTS: Potato (62%), Edible Vegetable Oil (Palmolein Oil) (28%),
            Seasoning 10% (Iodised Salt, Sugar, Onion Powder, Chilli Powder, Turmeric,
            Maltodextrin, Flavour Enhancers (INS 621, INS 627, INS 631),
            Acidity Regulator (INS 330), Antioxidant (TBHQ / INS 319),
            Colours (Tartrazine E102, Titanium Dioxide E171)),
            Cold-Pressed Mustard Oil.
            NUTRITIONAL INFORMATION: Energy 535 kcal per 100g.
        """.trimIndent()
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    destination = AppDestination.CAMERA_SCAN,
                    queuedPhotos = emptyList(),
                    activePhotoIndex = null,
                    isAnalyzing = true,
                    analyzingStep = "Parsing sample chips packet...",
                    readabilityPopup = null,
                )
            }
            val section = IngredientParser.extractIngredientsSection(samplePacketText)
            val parsed = IngredientParser.parseIngredients(section)
            analyzeAndSaveMergedIngredients(
                parsed = parsed,
                duplicatesRemoved = 0,
                photoCount = 1,
                croppedBitmaps = emptyList(),
                rawOcrText = samplePacketText,
                section = section,
                productHint = "Sample Chips Packet",
            )
        }
    }

    private suspend fun analyzeAndSaveMergedIngredients(
        parsed: List<ParsedIngredient>,
        duplicatesRemoved: Int,
        photoCount: Int,
        croppedBitmaps: List<Bitmap>,
        rawOcrText: String,
        section: String,
        productHint: String,
    ) {
        _uiState.update {
            it.copy(
                analyzingStep = "Searching Wikipedia, PubChem (NIH), DuckDuckGo & Open Food Facts for ${parsed.size} unique ingredients...",
            )
        }

        val analyzed = researchService.researchAll(parsed)
        val timing = MealTimingAnalyzer.evaluate(analyzed)
        val hasAnyPct = analyzed.any { it.percentage != null }
        val onlineOk = analyzed.any { it.searchedOnline }

        val draftResult = ScanResult(
            productHint = productHint,
            rawOcrText = rawOcrText,
            ingredientsSectionText = section,
            ingredients = analyzed,
            timingRecommendation = timing,
            hasAnyPercentage = hasAnyPct,
            onlineSearchSucceeded = onlineOk,
            photoCount = photoCount,
            duplicatesRemoved = duplicatesRemoved,
        )

        val savedResult = historyRepository.saveScan(
            result = draftResult,
            croppedBitmaps = croppedBitmaps,
        )
        val updatedHistory = historyRepository.listHistory()

        _uiState.update {
            it.copy(
                destination = AppDestination.RESULTS,
                savedHistory = updatedHistory,
                queuedPhotos = emptyList(),
                activePhotoIndex = null,
                isAnalyzing = false,
                analyzingStep = "",
                scanResult = savedResult,
                selectedIngredient = null,
                highlightUnlistedSection = false,
            )
        }
    }

    fun dismissReadabilityPopupToAdjustCrop() {
        _uiState.update { it.copy(readabilityPopup = null) }
    }

    fun dismissReadabilityPopupAndRetake() {
        retakeActivePhoto()
    }

    fun selectIngredient(ingredient: IngredientAnalysis?) {
        _uiState.update {
            it.copy(
                selectedIngredient = ingredient,
                highlightUnlistedSection = false,
            )
        }
    }

    fun toggleHighlightUnlisted() {
        _uiState.update { it.copy(highlightUnlistedSection = true, selectedIngredient = null) }
    }

    fun openIngredientEditor(focusIngredientId: String? = null) {
        _uiState.update {
            it.copy(
                selectedIngredient = null,
                isEditingIngredients = true,
                focusEditIngredientId = focusIngredientId,
            )
        }
    }

    fun dismissIngredientEditor() {
        _uiState.update {
            it.copy(
                isEditingIngredients = false,
                focusEditIngredientId = null,
            )
        }
    }

    fun reanalyzeEditedIngredients(edits: List<EditableIngredientDraft>) {
        val currentScan = _uiState.value.scanResult ?: return
        val parsed = edits.mapNotNull { draft ->
            IngredientParser.fromEditedEntry(draft.name, draft.percentageText)
        }
        if (parsed.isEmpty()) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isEditingIngredients = false,
                    focusEditIngredientId = null,
                    selectedIngredient = null,
                    isAnalyzing = true,
                    analyzingStep = "Re-analyzing ${parsed.size} corrected ingredients across multiple public web sources...",
                )
            }

            val dedup = IngredientParser.mergeAndDeduplicate(listOf(parsed))
            val analyzed = researchService.researchAll(dedup.ingredients)
            val timing = MealTimingAnalyzer.evaluate(analyzed)
            val hasAnyPct = analyzed.any { it.percentage != null }
            val onlineOk = analyzed.any { it.searchedOnline }

            val editedSummaryText = dedup.ingredients.joinToString(", ") { item ->
                item.percentage?.let { pct ->
                    val pctLabel = if (pct % 1.0 == 0.0) "${pct.toInt()}%" else String.format("%.1f%%", pct)
                    "${item.displayName} ($pctLabel)"
                } ?: item.displayName
            }

            val updatedScan = currentScan.copy(
                ingredientsSectionText = editedSummaryText,
                ingredients = analyzed,
                timingRecommendation = timing,
                hasAnyPercentage = hasAnyPct,
                onlineSearchSucceeded = onlineOk,
                duplicatesRemoved = dedup.duplicatesRemoved,
            )

            val saved = historyRepository.saveScan(
                result = updatedScan,
                croppedBitmaps = emptyList(),
            )
            val updatedHistory = historyRepository.listHistory()

            _uiState.update {
                it.copy(
                    isAnalyzing = false,
                    analyzingStep = "",
                    scanResult = saved,
                    savedHistory = updatedHistory,
                )
            }
        }
    }
}
