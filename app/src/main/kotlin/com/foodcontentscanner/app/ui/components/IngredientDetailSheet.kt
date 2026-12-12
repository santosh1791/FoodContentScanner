package com.foodcontentscanner.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dangerous
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Recommend
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.foodcontentscanner.app.model.IngredientAnalysis
import com.foodcontentscanner.app.model.RegulatoryFinding
import com.foodcontentscanner.app.model.SafetyTier

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IngredientDetailSheet(
    ingredient: IngredientAnalysis,
    onEditClick: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val tier = ingredient.tier

    fun openInDefaultBrowser(url: String) {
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Tier Banner Header
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = tier.containerColor,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(tier.sliceColor),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = tierIcon(tier),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tier.shortBadge,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = tier.onContainerColor,
                        )
                        Text(
                            text = tier.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tier.onContainerColor,
                        )
                        Text(
                            text = tier.guidance,
                            style = MaterialTheme.typography.bodySmall,
                            color = tier.onContainerColor.copy(alpha = 0.88f),
                        )
                    }
                }
            }

            // Ingredient Title + Percentage + Chemical Name
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = ingredient.displayName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    ingredient.percentage?.let { pct ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = tier.sliceColor,
                        ) {
                            Text(
                                text = if (pct % 1.0 == 0.0) "${pct.toInt()}%" else String.format("%.1f%%", pct),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                    }
                    IconButton(onClick = onEditClick) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit Name or Percentage",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Science,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Chemical / Scientific Name: ${ingredient.chemicalName}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            HorizontalDivider()

            // Why good or bad (theme-aware surface & text colors for crisp contrast in both light and dark modes)
            DetailSectionCard(
                title = if (tier == SafetyTier.GREEN || tier == SafetyTier.YELLOW) {
                    "Why It Is Good to Eat"
                } else {
                    "Why It Is Good / Bad to Eat"
                },
                body = ingredient.whyGoodOrBad,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                titleColor = MaterialTheme.colorScheme.onSurface,
                bodyColor = MaterialTheme.colorScheme.onSurface,
            )

            // How it helps the body
            ingredient.bodyBenefits?.let { benefits ->
                DetailSectionCard(
                    title = "How It Helps Your Body",
                    body = benefits,
                    containerColor = Color(0xFFECFDF5),
                    titleColor = Color(0xFF065F46),
                    bodyColor = Color(0xFF064E3B),
                )
            }

            // Why it is bad / risks
            ingredient.harmsAndRisks?.let { harms ->
                DetailSectionCard(
                    title = if (tier == SafetyTier.YELLOW) {
                        "Why Eating Late / Old Stock Is Risky"
                    } else {
                        "Why It Is Bad / Health Risks"
                    },
                    body = harms,
                    containerColor = if (tier == SafetyTier.DEEP_RED || tier == SafetyTier.RED) {
                        Color(0xFFFEF2F2)
                    } else {
                        Color(0xFFFFF7ED)
                    },
                    titleColor = if (tier == SafetyTier.DEEP_RED || tier == SafetyTier.RED) {
                        Color(0xFF991B1B)
                    } else {
                        Color(0xFF9A3412)
                    },
                    bodyColor = Color(0xFF1F2937),
                )
            }

            // 1. BANS (Total / Legal Food Bans)
            if (ingredient.bans.isNotEmpty()) {
                RegulatoryGroupCard(
                    title = "Government Bans (${ingredient.bans.size})",
                    subtitle = "Legally banned in food by these authorities. Tap any item to open the official source.",
                    icon = Icons.Rounded.Block,
                    containerColor = Color(0xFFFECDD3),
                    accentColor = Color(0xFF7F1D1D),
                    findings = ingredient.bans,
                    onFindingClick = { openInDefaultBrowser(it.sourceUrl) },
                )
            }

            // 2. RESTRICTIONS (Legal Caps, Infant Exclusions, Mandatory Warning Labels)
            if (ingredient.restrictions.isNotEmpty()) {
                RegulatoryGroupCard(
                    title = "Legal Restrictions & Limits (${ingredient.restrictions.size})",
                    subtitle = "Permitted only under legal caps, age exclusions, or mandatory warning labels. Tap to view source.",
                    icon = Icons.Rounded.Gavel,
                    containerColor = Color(0xFFFFEDD5),
                    accentColor = Color(0xFF9A3412),
                    findings = ingredient.restrictions,
                    onFindingClick = { openInDefaultBrowser(it.sourceUrl) },
                )
            }

            // 3. RECOMMENDATIONS (Less-Usage & Health Guidance)
            if (ingredient.recommendations.isNotEmpty()) {
                RegulatoryGroupCard(
                    title = "Usage Recommendations (${ingredient.recommendations.size})",
                    subtitle = "Health-agency guidance on moderation or reducing intake (not a legal ban). Tap to view source.",
                    icon = Icons.Rounded.Recommend,
                    containerColor = Color(0xFFE0F2FE),
                    accentColor = Color(0xFF075985),
                    findings = ingredient.recommendations,
                    onFindingClick = { openInDefaultBrowser(it.sourceUrl) },
                )
            }

            // Live runtime internet search card
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = ingredient.sourceLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(
                        text = ingredient.webSummary
                            ?: if (ingredient.searchedOnline) {
                                "Checked live multi-source databases on your device; matched against food-safety knowledge base."
                            } else {
                                "Device was offline or remote lookup timed out; showing built-in food safety reference."
                            },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (ingredient.verificationNote.isNotBlank()) {
                        Text(
                            text = ingredient.verificationNote,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    ingredient.sourceUrl?.let { url ->
                        Spacer(modifier = Modifier.height(2.dp))
                        OutlinedButton(
                            onClick = { openInDefaultBrowser(url) },
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Web Reference in Browser")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RegulatoryGroupCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    accentColor: Color,
    findings: List<RegulatoryFinding>,
    onFindingClick: (RegulatoryFinding) -> Unit,
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor.copy(alpha = 0.88f),
                    )
                }
            }

            findings.forEach { finding ->
                RegulatoryFindingCard(
                    finding = finding,
                    accentColor = accentColor,
                    onClick = { onFindingClick(finding) },
                )
            }
        }
    }
}

@Composable
private fun RegulatoryFindingCard(
    finding: RegulatoryFinding,
    accentColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = finding.authority,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                )
                Text(
                    text = finding.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF1F2937),
                )
                Text(
                    text = "Source: ${finding.sourceTitle}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accentColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "Open Official Source",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun DetailSectionCard(
    title: String,
    body: String,
    containerColor: Color,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    bodyColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = titleColor,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = bodyColor,
            )
        }
    }
}

private fun tierIcon(tier: SafetyTier): ImageVector = when (tier) {
    SafetyTier.GREEN -> Icons.Rounded.CheckCircle
    SafetyTier.YELLOW -> Icons.Rounded.Schedule
    SafetyTier.ORANGE -> Icons.Rounded.Warning
    SafetyTier.RED -> Icons.Rounded.Warning
    SafetyTier.DEEP_RED -> Icons.Rounded.Dangerous
}
