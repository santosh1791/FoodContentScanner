package com.foodcontentscanner.app.ui.results

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Dangerous
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Recommend
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.foodcontentscanner.app.model.IngredientAnalysis
import com.foodcontentscanner.app.model.MealTimingRecommendation
import com.foodcontentscanner.app.model.SafetyTier
import com.foodcontentscanner.app.model.ScanResult
import com.foodcontentscanner.app.model.TimeSlotVerdict
import com.foodcontentscanner.app.ui.components.EditIngredientsSheet
import com.foodcontentscanner.app.ui.components.IngredientDetailSheet
import com.foodcontentscanner.app.ui.components.IngredientPieChart
import com.foodcontentscanner.app.ui.scanner.EditableIngredientDraft

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ResultsScreen(
    scanResult: ScanResult,
    selectedIngredient: IngredientAnalysis?,
    highlightUnlisted: Boolean,
    isEditingIngredients: Boolean = false,
    focusEditIngredientId: String? = null,
    isReanalyzing: Boolean = false,
    reanalyzingStep: String = "",
    onSelectIngredient: (IngredientAnalysis?) -> Unit,
    onUnlistedSliceTapped: () -> Unit,
    onOpenIngredientEditor: (String?) -> Unit = {},
    onDismissIngredientEditor: () -> Unit = {},
    onReanalyzeEdited: (List<EditableIngredientDraft>) -> Unit = {},
    onBackToHistory: () -> Unit,
    onScanAgain: () -> Unit,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    fun openUrlInBrowser(url: String) {
        if (url.isBlank()) return
        val opened = runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.isSuccess
        if (!opened) {
            runCatching { uriHandler.openUri(url) }
        }
    }

    val percentageItems = remember(scanResult) {
        scanResult.ingredients.filter { it.percentage != null }
    }
    val nonPercentageItems = remember(scanResult) {
        scanResult.ingredients.filter { it.percentage == null }
    }
    val deepRedCount = remember(scanResult) {
        scanResult.ingredients.count { it.tier == SafetyTier.DEEP_RED }
    }
    val listState = rememberLazyListState()
    var showRawOcr by remember { mutableStateOf(false) }
    var zoomedPhotoPath by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(highlightUnlisted) {
        if (highlightUnlisted && nonPercentageItems.isNotEmpty()) {
            listState.animateScrollToItem(index = 4)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Ingredient Analysis",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = if (scanResult.photoCount > 1) {
                                "${scanResult.ingredients.size} unique ingredients • ${scanResult.photoCount} photos (${scanResult.duplicatesRemoved} duplicates removed)"
                            } else {
                                "${scanResult.ingredients.size} ingredients identified"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackToHistory) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Saved Scans",
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { onOpenIngredientEditor(null) }) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit Ingredients & Re-Analyze",
                        )
                    }
                    FilledTonalButton(
                        onClick = onScanAgain,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Scan")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Critical Deep Red Alert or Status Summary
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (deepRedCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SafetyTier.DEEP_RED.containerColor,
                            border = BorderStroke(1.5.dp, SafetyTier.DEEP_RED.sliceColor),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Dangerous,
                                    contentDescription = null,
                                    tint = SafetyTier.DEEP_RED.sliceColor,
                                    modifier = Modifier.size(28.dp),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "DO NOT EAT ALERT ($deepRedCount Banned/Toxic)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = SafetyTier.DEEP_RED.onContainerColor,
                                    )
                                    Text(
                                        text = "Contains ingredient(s) rated Deep Red due to government bans or severe toxicity.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SafetyTier.DEEP_RED.onContainerColor,
                                    )
                                }
                            }
                        }
                    }

                    // Live web search indicator + tier count chips
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = if (scanResult.onlineSearchSucceeded) Color(0xFF16A34A) else Color(0xFFD97706),
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (scanResult.onlineSearchSucceeded) {
                                        "2-pass multi-source internet verification completed"
                                    } else {
                                        "Offline mode — using built-in food safety database"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                SafetyTier.entries.forEach { tier ->
                                    val count = scanResult.ingredients.count { it.tier == tier }
                                    if (count > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = tier.containerColor,
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(9.dp)
                                                        .clip(CircleShape)
                                                        .background(tier.sliceColor),
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "$count ${tierLabelShort(tier)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = tier.onContainerColor,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Cropped Label Photos captured for this scan (shown for both fresh & old scans!)
            if (scanResult.croppedImagePaths.isNotEmpty()) {
                item {
                    CroppedPhotosCard(
                        imagePaths = scanResult.croppedImagePaths,
                        onPhotoClick = { zoomedPhotoPath = it },
                    )
                }
            }

            // 3. Level 2: Aggregate Best Time of Day Card (Morning / Evening / Night + Why)
            item {
                MealTimingCard(timing = scanResult.timingRecommendation)
            }

            // 3. Pie Chart Section (only for ingredients with printed %)
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Packet Composition Pie Chart",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )

                        if (scanResult.hasAnyPercentage && percentageItems.isNotEmpty()) {
                            IngredientPieChart(
                                percentageIngredients = percentageItems,
                                selectedIngredientId = selectedIngredient?.id,
                                onSliceTapped = { onSelectIngredient(it) },
                                onUnlistedSliceTapped = onUnlistedSliceTapped,
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "No printed % values were found on this label. All detected ingredients are listed below—tap any item for full health & ban details.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        ColorLegendBlock()
                    }
                }
            }

            // 4. Ingredients WITH printed %
            if (percentageItems.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Ingredients with Printed Percentage (${percentageItems.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { onOpenIngredientEditor(null) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit / Fix")
                        }
                    }
                }
                items(percentageItems, key = { "pct_${it.id}" }) { item ->
                    IngredientRowCard(
                        ingredient = item,
                        highlighted = false,
                        onClick = { onSelectIngredient(item) },
                        onEditClick = { onOpenIngredientEditor(item.id) },
                        onRestrictionClick = { url -> openUrlInBrowser(url) },
                    )
                }
            }

            // 5. Ingredients WITHOUT printed %
            if (nonPercentageItems.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (percentageItems.isNotEmpty()) {
                                    "Other Ingredients Without Printed % (${nonPercentageItems.size})"
                                } else {
                                    "Detected Ingredients (${nonPercentageItems.size})"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            if (percentageItems.isNotEmpty()) {
                                Text(
                                    text = "Packet didn't print exact % for these items. Tap any card to inspect safety & bans.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (percentageItems.isEmpty()) {
                            TextButton(onClick = { onOpenIngredientEditor(null) }) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Edit / Fix")
                            }
                        }
                    }
                }
                items(nonPercentageItems, key = { "nopct_${it.id}" }) { item ->
                    IngredientRowCard(
                        ingredient = item,
                        highlighted = highlightUnlisted,
                        onClick = { onSelectIngredient(item) },
                        onEditClick = { onOpenIngredientEditor(item.id) },
                        onRestrictionClick = { url -> openUrlInBrowser(url) },
                    )
                }
            }

            // 6. Collapsible OCR Source Text
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        TextButton(
                            onClick = { showRawOcr = !showRawOcr },
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = if (showRawOcr) "Hide Scanned Label Text" else "View Scanned Label Text",
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = if (showRawOcr) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                            )
                        }
                        AnimatedVisibility(visible = showRawOcr) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = if (scanResult.editedIngredientsText != null) {
                                            "Original Scanned Label Text:"
                                        } else {
                                            "Scanned Label Text:"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = scanResult.ingredientsSectionText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                scanResult.editedIngredientsText?.let { editedText ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Text(
                                                text = "Edited Text (Used for Re-Analysis):",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            Text(
                                                text = editedText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedIngredient?.let { ingredient ->
        IngredientDetailSheet(
            ingredient = ingredient,
            onEditClick = { onOpenIngredientEditor(ingredient.id) },
            onDismiss = { onSelectIngredient(null) },
        )
    }

    if (isEditingIngredients) {
        EditIngredientsSheet(
            ingredients = scanResult.ingredients,
            focusIngredientId = focusEditIngredientId,
            onDismiss = onDismissIngredientEditor,
            onReanalyze = onReanalyzeEdited,
        )
    }

    if (isReanalyzing) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f)),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .padding(horizontal = 32.dp)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(48.dp),
                        strokeWidth = 4.dp,
                    )
                    Text(
                        text = "Re-Analyzing Ingredients",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = reanalyzingStep,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }

    zoomedPhotoPath?.let { path ->
        CroppedPhotoZoomDialog(
            imagePath = path,
            onDismiss = { zoomedPhotoPath = null },
        )
    }
}

@Composable
private fun CroppedPhotosCard(
    imagePaths: List<String>,
    onPhotoClick: (String) -> Unit,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Crop,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Cropped Label Photo${if (imagePaths.size > 1) "s (${imagePaths.size})" else ""}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Tap any cropped photo to view full size",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(imagePaths) { idx, path ->
                    val bmp = remember(path) {
                        runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
                    }
                    if (bmp != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .height(104.dp)
                                .width(180.dp)
                                .clickable { onPhotoClick(path) },
                        ) {
                            Box {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = "Cropped Photo ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.Black.copy(alpha = 0.65f),
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(6.dp),
                                ) {
                                    Text(
                                        text = "Crop ${idx + 1}",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CroppedPhotoZoomDialog(
    imagePath: String,
    onDismiss: () -> Unit,
) {
    val bmp = remember(imagePath) {
        runCatching { BitmapFactory.decodeFile(imagePath)?.asImageBitmap() }.getOrNull()
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
                .padding(16.dp),
        ) {
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = "Zoomed Cropped Label",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .align(Alignment.Center),
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 16.dp)
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f)),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = Color.White,
                )
            }
        }
    }
}

@Composable
private fun MealTimingCard(
    timing: MealTimingRecommendation,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Best Time of Day to Eat",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = timing.headline,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TimeSlotPill(
                    label = "Morning",
                    icon = Icons.Rounded.WbSunny,
                    verdict = timing.morningVerdict,
                    modifier = Modifier.weight(1f),
                )
                TimeSlotPill(
                    label = "Evening",
                    icon = Icons.Rounded.WbTwilight,
                    verdict = timing.eveningVerdict,
                    modifier = Modifier.weight(1f),
                )
                TimeSlotPill(
                    label = "Night",
                    icon = Icons.Rounded.Bedtime,
                    verdict = timing.nightVerdict,
                    modifier = Modifier.weight(1f),
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Why: ${timing.whyExplanation}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
    }
}

@Composable
private fun TimeSlotPill(
    label: String,
    icon: ImageVector,
    verdict: TimeSlotVerdict,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = verdict.bgColor,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = verdict.textColor,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = verdict.textColor,
            )
            Text(
                text = verdict.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = verdict.textColor.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ColorLegendBlock() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "5-Tier Safety Color Guide",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
        )
        LegendItem(SafetyTier.GREEN, "Green: Good to eat (nutritious & safe)")
        LegendItem(SafetyTier.YELLOW, "Yellow: Good to eat, but as early as possible (freshness/oxidation sensitive)")
        LegendItem(SafetyTier.ORANGE, "Orange: Good to eat, but bad to eat more (moderation)")
        LegendItem(SafetyTier.RED, "Red: Bad to eat (harmful additive / risk)")
        LegendItem(SafetyTier.DEEP_RED, "Deep Red: Very very bad — DO NOT EAT AT ALL")
    }
}

@Composable
private fun LegendItem(tier: SafetyTier, description: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(tier.sliceColor),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IngredientRowCard(
    ingredient: IngredientAnalysis,
    highlighted: Boolean,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onRestrictionClick: (String) -> Unit,
) {
    val tier = ingredient.tier
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        border = BorderStroke(
            width = if (tier == SafetyTier.DEEP_RED || highlighted) 1.5.dp else 1.dp,
            color = if (tier == SafetyTier.DEEP_RED) {
                SafetyTier.DEEP_RED.sliceColor.copy(alpha = 0.6f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(8.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(tier.sliceColor),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = ingredient.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    ingredient.percentage?.let { pct ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = tier.containerColor,
                        ) {
                            Text(
                                text = if (pct % 1.0 == 0.0) "${pct.toInt()}%" else String.format("%.1f%%", pct),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = tier.onContainerColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = "${tier.title} • ${ingredient.chemicalName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (ingredient.bans.isNotEmpty() || ingredient.restrictions.isNotEmpty() || ingredient.recommendations.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        ingredient.bans.forEach { ban ->
                            FindingChip(
                                label = "Banned: ${ban.authority}",
                                icon = Icons.Rounded.Block,
                                bgColor = Color(0xFFFECDD3),
                                contentColor = Color(0xFF7F1D1D),
                                onClick = { onRestrictionClick(ban.sourceUrl) },
                            )
                        }
                        ingredient.restrictions.forEach { restriction ->
                            FindingChip(
                                label = "Restricted: ${restriction.authority}",
                                icon = Icons.Rounded.Gavel,
                                bgColor = Color(0xFFFFEDD5),
                                contentColor = Color(0xFF9A3412),
                                onClick = { onRestrictionClick(restriction.sourceUrl) },
                            )
                        }
                        ingredient.recommendations.forEach { rec ->
                            FindingChip(
                                label = "Advised: ${rec.authority}",
                                icon = Icons.Rounded.Recommend,
                                bgColor = Color(0xFFE0F2FE),
                                contentColor = Color(0xFF075985),
                                onClick = { onRestrictionClick(rec.sourceUrl) },
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(onClick = onEditClick) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Edit Ingredient",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Inspect",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FindingChip(
    label: String,
    icon: ImageVector,
    bgColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(0.8.dp, contentColor.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(11.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.width(3.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Open source",
                tint = contentColor,
                modifier = Modifier.size(11.dp),
            )
        }
    }
}

private fun tierLabelShort(tier: SafetyTier): String = when (tier) {
    SafetyTier.GREEN -> "Good"
    SafetyTier.YELLOW -> "Eat Early"
    SafetyTier.ORANGE -> "Moderation"
    SafetyTier.RED -> "Bad"
    SafetyTier.DEEP_RED -> "DO NOT EAT"
}
