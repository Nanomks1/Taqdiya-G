package az.pdr.taqdiya2.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import az.pdr.taqdiya2.ui.theme.LocalIsDarkTheme
import az.pdr.taqdiya2.ui.theme.ambientCardBorder
import az.pdr.taqdiya2.ui.theme.tactilePressScale
import az.pdr.taqdiya2.util.CurrencyFormatter
import az.pdr.taqdiya2.util.PendingRoundEstimate

@Composable
fun TopPocketBar(
    remainingPocketDirhams: Double,
    initialPocketDirhams: Double,
    totalActualSpentDirhams: Double = 0.0,
    totalMissingItemsCount: Int,
    purchasedItemsCount: Int = 0,
    privacyMaskAmounts: Boolean = CurrencyFormatter.privacyMaskState,
    showRial: Boolean = CurrencyFormatter.showRialState,
    showSearchAction: Boolean = false,
    isSearchActive: Boolean = false,
    onToggleSearchClick: () -> Unit = {},
    pendingCostEstimate: PendingRoundEstimate = PendingRoundEstimate(
        totalEstimatedDirhams = 0.0,
        pricedItemsCount = 0,
        totalPendingItemsCount = 0,
        itemEstimates = emptyMap()
    ),
    showPreDepartureEstimate: Boolean = false,
    onTogglePrivacyMask: () -> Unit = {},
    onOpenSettingsClick: () -> Unit = {},
    onEditBudgetClick: () -> Unit,
    onOpenToolsSheetClick: () -> Unit,
    onShareListClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Row 1: Clean Title + Quiet Count/Progress + Minimal Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        text = "التقدية",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )

                    val totalRoundItems = totalMissingItemsCount + purchasedItemsCount
                    val badgeLabel = when {
                        purchasedItemsCount > 0 && totalMissingItemsCount == 0 ->
                            "تم الكل ✓ ($purchasedItemsCount)"
                        purchasedItemsCount > 0 && totalRoundItems > 0 -> {
                            val pct = ((purchasedItemsCount * 100f) / totalRoundItems).toInt().coerceIn(0, 100)
                            "باقي $totalMissingItemsCount • تم $purchasedItemsCount ($pct%)"
                        }
                        else -> CurrencyFormatter.formatItemsCount(totalMissingItemsCount)
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.55f else 0.7f),
                        shape = RoundedCornerShape(7.dp),
                        modifier = Modifier.testTag("top_bar_missing_count_badge")
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val actionShape = RoundedCornerShape(9.dp)

                    if (showSearchAction) {
                        Surface(
                            modifier = Modifier
                                .size(32.dp)
                                .tactilePressScale()
                                .clip(actionShape)
                                .clickable(onClick = onToggleSearchClick)
                                .testTag("top_bar_search_button"),
                            color = if (isSearchActive) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.42f else 0.45f)
                            },
                            shape = actionShape
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = "بحث وتصفية",
                                    tint = if (isSearchActive) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(32.dp)
                            .tactilePressScale()
                            .clip(actionShape)
                            .clickable(onClick = onShareListClick)
                            .testTag("share_list_button"),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.42f else 0.45f),
                        shape = actionShape
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "مشاركة القائمة",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .heightIn(min = 32.dp)
                            .tactilePressScale()
                            .clip(actionShape)
                            .clickable(onClick = onOpenToolsSheetClick)
                            .testTag("open_tools_button"),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.42f else 0.45f),
                        shape = actionShape
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "أدوات الكناش",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "الأدوات",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(32.dp)
                            .tactilePressScale()
                            .clip(actionShape)
                            .clickable(onClick = onOpenSettingsClick)
                            .testTag("open_settings_button"),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.42f else 0.45f),
                        shape = actionShape
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "الإعدادات",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            // Row 2: Calm Integrated Pocket & Pre-Departure Estimate Strip
            val isPocketUnset = initialPocketDirhams <= 0.0 && totalActualSpentDirhams <= 0.0
            val projectedTotal = CurrencyFormatter.roundMoney(
                totalActualSpentDirhams + pendingCostEstimate.totalEstimatedDirhams
            )
            val overBudgetBy = if (initialPocketDirhams > 0.0 && pendingCostEstimate.hasAnyEstimate) {
                CurrencyFormatter.roundMoney(projectedTotal - initialPocketDirhams)
            } else {
                0.0
            }
            val isEstimateOverPocket = showPreDepartureEstimate && pendingCostEstimate.hasAnyEstimate && overBudgetBy > 0.5
            val stripShape = RoundedCornerShape(12.dp)

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .tactilePressScale(targetScale = 0.99f)
                    .clip(stripShape)
                    .clickable(onClick = onEditBudgetClick)
                    .testTag("edit_pocket_budget_button"),
                color = if (isEstimateOverPocket) {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = if (isDark) 0.55f else 0.72f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
                border = if (isEstimateOverPocket) {
                    BorderStroke(0.8.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
                } else {
                    ambientCardBorder()
                },
                shape = stripShape
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isEstimateOverPocket) {
                                        MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                                    } else {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AccountBalanceWallet,
                                contentDescription = "ميزانية الجيب",
                                tint = if (isEstimateOverPocket) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                val pocketTitle = when {
                                    privacyMaskAmounts -> "الجيب (مخفي):"
                                    isPocketUnset -> "مبلغ الجيب:"
                                    else -> "الباقي:"
                                }
                                Text(
                                    text = pocketTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isEstimateOverPocket) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = if (isPocketUnset && !privacyMaskAmounts) {
                                        "0 درهم"
                                    } else {
                                        CurrencyFormatter.formatPocketDirhams(remainingPocketDirhams)
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isEstimateOverPocket) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                if (showRial && (!isPocketUnset || privacyMaskAmounts)) {
                                    Text(
                                        text = "(${CurrencyFormatter.formatPocketRials(remainingPocketDirhams)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isEstimateOverPocket) {
                                            MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (showPreDepartureEstimate && pendingCostEstimate.hasAnyEstimate) {
                                val countNote = if (pendingCostEstimate.isPartial) {
                                    " (${pendingCostEstimate.pricedItemsCount}/${pendingCostEstimate.totalPendingItemsCount})"
                                } else {
                                    ""
                                }
                                val overNote = if (isEstimateOverPocket) {
                                    " • يفوق بـ ${CurrencyFormatter.formatDirhams(overBudgetBy)}"
                                } else {
                                    ""
                                }
                                Text(
                                    text = "تقدير النواقص: ~${CurrencyFormatter.formatDirhams(pendingCostEstimate.totalEstimatedDirhams)}$countNote$overNote",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isEstimateOverPocket) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    fontWeight = if (isEstimateOverPocket) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("pending_cost_estimate_strip")
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .tactilePressScale()
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (privacyMaskAmounts) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.45f else 0.5f)
                                    }
                                )
                                .clickable(onClick = onTogglePrivacyMask)
                                .testTag("privacy_eye_toggle_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (privacyMaskAmounts) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (privacyMaskAmounts) "إظهار المبالغ" else "إخفاء المبالغ",
                                tint = if (privacyMaskAmounts) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(15.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.45f else 0.5f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "تعديل مبلغ الجيب",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
        thickness = 0.6.dp
    )
}
