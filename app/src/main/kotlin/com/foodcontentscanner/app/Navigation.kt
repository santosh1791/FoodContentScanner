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
import com.foodcontentscanner.app.ui.results.ResultsScreen
import com.foodcontentscanner.app.ui.scanner.CameraScreen
import com.foodcontentscanner.app.ui.scanner.ScannerViewModel

@Composable
fun MainNavigation(
    viewModel: ScannerViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = uiState.scanResult != null || uiState.activePhoto != null) {
        if (uiState.scanResult != null) {
            viewModel.clearScanResult()
        } else {
            viewModel.retakeActivePhoto()
        }
    }

    AnimatedContent(
        targetState = uiState.scanResult,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "scannerScreenTransition",
    ) { result ->
        if (result == null) {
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
                onRunSampleScan = viewModel::runSampleScan,
            )
        } else {
            ResultsScreen(
                scanResult = result,
                selectedIngredient = uiState.selectedIngredient,
                highlightUnlisted = uiState.highlightUnlistedSection,
                onSelectIngredient = viewModel::selectIngredient,
                onUnlistedSliceTapped = viewModel::toggleHighlightUnlisted,
                onScanAgain = viewModel::clearScanResult,
            )
        }
    }
}
