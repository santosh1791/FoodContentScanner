package com.foodcontentscanner.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.foodcontentscanner.app.model.IngredientAnalysis
import com.foodcontentscanner.app.ui.scanner.EditableIngredientDraft

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditIngredientsSheet(
    ingredients: List<IngredientAnalysis>,
    focusIngredientId: String?,
    onDismiss: () -> Unit,
    onReanalyze: (List<EditableIngredientDraft>) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var nextKeyId by remember { mutableIntStateOf(ingredients.size + 1) }

    val drafts = remember(ingredients) {
        mutableStateListOf<EditableIngredientDraft>().apply {
            ingredients.forEach { ing ->
                val pctStr = ing.percentage?.let { pct ->
                    if (pct % 1.0 == 0.0) pct.toInt().toString() else String.format("%.1f", pct)
                } ?: ""
                add(
                    EditableIngredientDraft(
                        key = ing.id,
                        name = ing.displayName,
                        percentageText = pctStr,
                    ),
                )
            }
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(focusIngredientId) {
        if (focusIngredientId != null) {
            val idx = drafts.indexOfFirst { it.key == focusIngredientId }
            if (idx >= 0) {
                listState.animateScrollToItem(idx)
            }
        }
    }

    val validCount = drafts.count { it.name.trim().length >= 2 }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Edit Ingredients & Percentages",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Fix any OCR typos, update or add % values, remove wrong lines, or add missing ingredients, then tap Re-Analyze.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            HorizontalDivider()

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp, max = 380.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(drafts, key = { _, item -> item.key }) { index, item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = item.name,
                            onValueChange = { updatedName ->
                                drafts[index] = item.copy(name = updatedName)
                            },
                            label = { Text("Ingredient ${index + 1}") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )

                        OutlinedTextField(
                            value = item.percentageText,
                            onValueChange = { updatedPct ->
                                val filtered = updatedPct.filter { it.isDigit() || it == '.' || it == ',' }
                                drafts[index] = item.copy(percentageText = filtered)
                            },
                            label = { Text("%") },
                            placeholder = { Text("—") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.width(84.dp),
                        )

                        IconButton(
                            onClick = { drafts.removeAt(index) },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove Ingredient",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }

                item {
                    FilledTonalButton(
                        onClick = {
                            drafts.add(
                                EditableIngredientDraft(
                                    key = "added_${nextKeyId++}",
                                    name = "",
                                    percentageText = "",
                                ),
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Missing Ingredient")
                    }
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .height(50.dp),
                ) {
                    Text("Cancel")
                }

                Button(
                    onClick = { onReanalyze(drafts.toList()) },
                    enabled = validCount > 0,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Re-Analyze ($validCount)", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
