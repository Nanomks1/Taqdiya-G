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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import az.pdr.taqdiya2.ui.theme.ambientCardBorder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolsMenuDialog(
    vendorsCount: Int,
    dictionaryCount: Int,
    priceHistoryCount: Int,
    totalTrashCount: Int,
    onDismiss: () -> Unit,
    onOpenPriceTracker: () -> Unit,
    onOpenPassingExpense: () -> Unit,
    onOpenDictionary: () -> Unit,
    onOpenVendors: () -> Unit,
    onOpenShare: () -> Unit,
    onOpenTrashBin: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "الأدوات",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_tools_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "إغلاق الأدوات"
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

            ToolsSectionLabel(title = "بيانات الكناش")

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ToolMenuItemCard(
                    title = "إدارة البائعين",
                    icon = Icons.Outlined.Storefront,
                    iconTint = MaterialTheme.colorScheme.primary,
                    iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    countBadge = vendorsCount,
                    testTag = "menu_open_vendors_card",
                    onClick = onOpenVendors
                )

                ToolMenuItemCard(
                    title = "قاموس الأغراض",
                    icon = Icons.Outlined.MenuBook,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    countBadge = dictionaryCount,
                    testTag = "menu_open_dictionary_card",
                    onClick = onOpenDictionary
                )

                ToolMenuItemCard(
                    title = "كناش الأثمنة",
                    icon = Icons.Outlined.QueryStats,
                    iconTint = MaterialTheme.colorScheme.tertiary,
                    iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    countBadge = priceHistoryCount,
                    testTag = "menu_open_price_tracker_card",
                    onClick = onOpenPriceTracker
                )

                val hasTrash = totalTrashCount > 0
                ToolMenuItemCard(
                    title = "سلة المحذوفات",
                    icon = Icons.Outlined.DeleteSweep,
                    iconTint = if (hasTrash) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    iconContainerColor = if (hasTrash) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    },
                    countBadge = totalTrashCount,
                    highlightErrorBadge = hasTrash,
                    testTag = "menu_open_trash_bin_card",
                    onClick = onOpenTrashBin
                )
            }

            Spacer(modifier = Modifier.height(2.dp))
            ToolsSectionLabel(title = "عمليات الجولة")

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ToolMenuItemCard(
                    title = "استيراد ومشاركة قائمة",
                    icon = Icons.Outlined.Share,
                    iconTint = MaterialTheme.colorScheme.primary,
                    iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    countBadge = null,
                    testTag = "menu_open_share_card",
                    onClick = onOpenShare
                )

                ToolMenuItemCard(
                    title = "مصروف عابر",
                    icon = Icons.Outlined.ReceiptLong,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    countBadge = null,
                    testTag = "menu_open_passing_expense_card",
                    onClick = onOpenPassingExpense
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun ToolsSectionLabel(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
    )
}

@Composable
private fun ToolMenuItemCard(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    iconContainerColor: Color,
    countBadge: Int?,
    highlightErrorBadge: Boolean = false,
    testTag: String,
    onClick: () -> Unit
) {
    val cardShape = RoundedCornerShape(14.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(cardShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = MaterialTheme.colorScheme.surface,
        border = ambientCardBorder(),
        shape = cardShape
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(iconContainerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (countBadge != null) {
                Surface(
                    color = if (highlightErrorBadge) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    },
                    border = if (highlightErrorBadge) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
                    } else {
                        null
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = countBadge.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (highlightErrorBadge) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}
