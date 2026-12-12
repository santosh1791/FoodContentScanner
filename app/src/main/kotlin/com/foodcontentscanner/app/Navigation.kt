package com.foodcontentscanner.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.foodcontentscanner.app.ui.home.HistoryHomeScreen
import com.foodcontentscanner.app.ui.results.ResultsScreen
import com.foodcontentscanner.app.ui.scanner.AppDestination
import com.foodcontentscanner.app.ui.scanner.CameraScreen
import com.foodcontentscanner.app.ui.scanner.ScannerViewModel

@Composable
fun MainNavigation(
    viewModel: ScannerViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = uiState.destination != AppDestination.HISTORY_HOME) {
        when (uiState.destination) {
            AppDestination.RESULTS -> viewModel.backToHistoryHome()
            AppDestination.CAMERA_SCAN -> {
                if (uiState.activePhoto != null) {
                    viewModel.retakeActivePhoto()
                } else {
                    viewModel.backToHistoryHome()
                }
            }
            AppDestination.HISTORY_HOME -> Unit
        }
    }

    AnimatedContent(
        targetState = uiState.destination,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "appDestinationTransition",
    ) { destination ->
        when (destination) {
            AppDestination.HISTORY_HOME -> {
                HistoryHomeScreen(
                    history = uiState.savedHistory,
                    isLoading = uiState.isLoadingHistory,
                    onStartNewScan = viewModel::startNewScan,
                    onRunSampleScan = viewModel::runSampleScan,
                    onOpenSavedScan = viewModel::openSavedScan,
                    onDeleteSavedScan = viewModel::deleteSavedScan,
                )
            }

            AppDestination.CAMERA_SCAN -> {
                CameraScreen(
                    uiState = uiState,
                    onPhotoCapturedForReview = viewModel::onPhotoCapturedForReview,
                    onSelectQueuedPhoto = viewModel::selectQueuedPhoto,
                    onRemoveQueuedPhoto = viewModel::removeQueuedPhoto,
                    onCropRectChange = viewModel::updateCropRect,
                    onApplyCrop = viewModel::applyCropSelection,
                    onResetCrop = viewModel::resetCropToOriginal,
                    onAddAnotherPhoto = viewModel::addAnotherPhoto,
                    onOpenQueuedReview = viewModel::openQueuedPhotosReview,
                    onProceedWithPhotos = viewModel::proceedWithQueuedPhotos,
                    onRetakePhoto = viewModel::retakeActivePhoto,
                    onAdjustCropAfterError = viewModel::dismissReadabilityPopupToAdjustCrop,
                    onDismissReadabilityPopup = viewModel::dismissReadabilityPopupAndRetake,
                    onBackToHistory = viewModel::backToHistoryHome,
                    onRunSampleScan = viewModel::runSampleScan,
                )
            }

            AppDestination.RESULTS -> {
                val result = uiState.scanResult
                if (result != null) {
                    ResultsScreen(
                        scanResult = result,
                        selectedIngredient = uiState.selectedIngredient,
                        highlightUnlisted = uiState.highlightUnlistedSection,
                        isEditingIngredients = uiState.isEditingIngredients,
                        focusEditIngredientId = uiState.focusEditIngredientId,
                        isReanalyzing = uiState.isAnalyzing,
                        reanalyzingStep = uiState.analyzingStep,
                        onSelectIngredient = viewModel::selectIngredient,
                        onUnlistedSliceTapped = viewModel::toggleHighlightUnlisted,
                        onOpenIngredientEditor = viewModel::openIngredientEditor,
                        onDismissIngredientEditor = viewModel::dismissIngredientEditor,
                        onReanalyzeEdited = viewModel::reanalyzeEditedIngredients,
                        onBackToHistory = viewModel::backToHistoryHome,
                        onScanAgain = viewModel::startNewScan,
                    )
                }
            }
        }
    }
}
