package az.pdr.taqdiya2.ui.components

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
import az.pdr.taqdiya2.ui.theme.ambientCardBorder
import az.pdr.taqdiya2.ui.theme.ambientCardShadow
import az.pdr.taqdiya2.ui.theme.heroPrimaryContainerColor
import az.pdr.taqdiya2.ui.theme.heroPrimaryContentColor
import az.pdr.taqdiya2.ui.theme.heroPrimaryDarkBorder
import az.pdr.taqdiya2.ui.theme.tactilePressScale
import az.pdr.taqdiya2.util.CurrencyFormatter

@Composable
fun TopPocketBar(
    remainingPocketDirhams: Double,
    initialPocketDirhams: Double,
    totalActualSpentDirhams: Double = 0.0,
    totalMissingItemsCount: Int,
    purchasedItemsCount: Int = 0,
    privacyMaskAmounts: Boolean = CurrencyFormatter.privacyMaskState,
    showRial: Boolean = CurrencyFormatter.showRialState,
    onTogglePrivacyMask: () -> Unit = {},
    onOpenSettingsClick: () -> Unit = {},
    onEditBudgetClick: () -> Unit,
    onOpenToolsSheetClick: () -> Unit,
    onShareListClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 4.dp)
        ) {
            // Row 1: Compact App Title + Item Count Badge + Compact Action Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(7.dp),
                        modifier = Modifier.testTag("top_bar_missing_count_badge")
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val pillShape = RoundedCornerShape(9.dp)
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 30.dp)
                            .tactilePressScale()
                            .clip(pillShape)
                            .clickable(onClick = onShareListClick)
                            .testTag("share_list_button"),
                        color = MaterialTheme.colorScheme.surface,
                        border = ambientCardBorder(),
                        shape = pillShape
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "مشاركة القائمة",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "واتساب",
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
                            .heightIn(min = 30.dp)
                            .tactilePressScale()
                            .clip(pillShape)
                            .clickable(onClick = onOpenToolsSheetClick)
                            .testTag("open_tools_button"),
                        color = MaterialTheme.colorScheme.surface,
                        border = ambientCardBorder(),
                        shape = pillShape
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "أدوات الكناش",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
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
                            .size(30.dp)
                            .tactilePressScale()
                            .clip(pillShape)
                            .clickable(onClick = onOpenSettingsClick)
                            .testTag("open_settings_button"),
                        color = MaterialTheme.colorScheme.surface,
                        border = ambientCardBorder(),
                        shape = pillShape
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "الإعدادات والخصوصية",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Slim Pocket Hero Strip ("الباقي في الجيب الآن") — concentric 15.dp = 9.dp inner + 6.dp pad
            val heroShape = RoundedCornerShape(15.dp)
            val heroContainer = heroPrimaryContainerColor()
            val heroContent = heroPrimaryContentColor()
            val isPocketUnset = initialPocketDirhams <= 0.0 && totalActualSpentDirhams <= 0.0

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .tactilePressScale(targetScale = 0.985f)
                    .ambientCardShadow(shape = heroShape, elevation = 4.dp)
                    .clip(heroShape)
                    .clickable(onClick = onEditBudgetClick)
                    .testTag("edit_pocket_budget_button"),
                color = heroContainer,
                border = heroPrimaryDarkBorder(),
                shape = heroShape
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Right side (RTL start): Compact Wallet Icon + Label + Dirham & Rial amounts
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(heroContent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AccountBalanceWallet,
                                contentDescription = "ميزانية الجيب",
                                tint = heroContent,
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = when {
                                    privacyMaskAmounts -> "الباقي في الجيب (مخفي)"
                                    isPocketUnset -> "مبلغ الجيب"
                                    else -> "الباقي في الجيب الآن"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = heroContent.copy(alpha = 0.94f),
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (isPocketUnset && !privacyMaskAmounts) {
                                        "0 درهم"
                                    } else {
                                        CurrencyFormatter.formatPocketDirhams(remainingPocketDirhams)
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = heroContent,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )

                                if (showRial && (!isPocketUnset || privacyMaskAmounts)) {
                                    Surface(
                                        color = heroContent.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(7.dp)
                                    ) {
                                        Text(
                                            text = CurrencyFormatter.formatPocketRials(remainingPocketDirhams),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = heroContent,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Left side (RTL end): Privacy Eye + Set/Edit Budget Action
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .tactilePressScale()
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (privacyMaskAmounts) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        heroContent.copy(alpha = 0.18f)
                                    }
                                )
                                .clickable(onClick = onTogglePrivacyMask)
                                .testTag("privacy_eye_toggle_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (privacyMaskAmounts) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (privacyMaskAmounts) "إظهار المبالغ" else "إخفاء المبالغ بعين الخصوصية",
                                tint = if (privacyMaskAmounts) {
                                    MaterialTheme.colorScheme.onSecondary
                                } else {
                                    heroContent
                                },
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        if (isPocketUnset && !privacyMaskAmounts) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondary,
                                shape = RoundedCornerShape(9.dp)
                            ) {
                                Text(
                                    text = "حدد المبلغ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(heroContent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "تعديل ميزانية الجيب",
                                    tint = heroContent,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.36f),
        thickness = 0.6.dp
    )
}
