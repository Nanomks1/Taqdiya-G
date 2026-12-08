package az.pdr.taqdiya2.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import az.pdr.taqdiya2.data.local.DictionaryItemEntity
import az.pdr.taqdiya2.data.local.ShoppingItemEntity
import az.pdr.taqdiya2.data.local.VendorEntity
import az.pdr.taqdiya2.ui.components.CompactPrepItemRow
import az.pdr.taqdiya2.ui.components.VendorIconMapper
import az.pdr.taqdiya2.ui.theme.LocalIsDarkTheme
import az.pdr.taqdiya2.ui.theme.LocalReduceMotion
import az.pdr.taqdiya2.ui.theme.ambientCardBorder
import az.pdr.taqdiya2.ui.theme.heroPrimaryContainerColor
import az.pdr.taqdiya2.ui.theme.heroPrimaryContentColor
import az.pdr.taqdiya2.ui.theme.heroPrimaryDarkBorder
import az.pdr.taqdiya2.ui.theme.tactilePressScale
import az.pdr.taqdiya2.ui.viewmodel.HomePrepUiState
import az.pdr.taqdiya2.util.CurrencyFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomePrepScreen(
    uiState: HomePrepUiState,
    showSearchBar: Boolean = false,
    onDismissSearch: () -> Unit = {},
    onOpenQuickPadForVendor: (Long?) -> Unit,
    onQuickAddDictionaryItem: (DictionaryItemEntity) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onFilterVendorChanged: (Long?) -> Unit,
    onEditItemClick: (ShoppingItemEntity) -> Unit,
    onDeleteItemClick: (ShoppingItemEntity) -> Unit,
    onTogglePinItem: (ShoppingItemEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val reduceMotion = LocalReduceMotion.current

    val allRoundItems = remember(uiState.shoppingItems) {
        uiState.shoppingItems.filter { !it.isDeleted }
    }

    val activeItems = remember(allRoundItems, uiState.searchQuery, uiState.filterVendorId) {
        allRoundItems.filter { item ->
            (uiState.filterVendorId == null || item.vendorId == uiState.filterVendorId) &&
                (uiState.searchQuery.isBlank() ||
                    CurrencyFormatter.matchesArabicQuery(item.name, uiState.searchQuery) ||
                    CurrencyFormatter.matchesArabicQuery(item.note, uiState.searchQuery))
        }
    }

    val groupedByVendor = remember(activeItems) {
        activeItems.groupBy { it.vendorId }
    }

    val vendorsWithAnyItems = remember(uiState.vendors, allRoundItems) {
        val ids = allRoundItems.map { it.vendorId }.toSet()
        uiState.vendors.filter { it.id in ids }
    }

    val frequentLimit = uiState.appSettings.frequentChipsLimit.coerceIn(0, 18)
    val starterFrequentItems = remember(uiState.dictionaryItems, frequentLimit) {
        if (frequentLimit <= 0) emptyList() else uiState.dictionaryItems.take(frequentLimit)
    }

    val isSearchPanelOpen = showSearchBar || uiState.searchQuery.isNotBlank() || uiState.filterVendorId != null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. On-Demand Search & Filter Panel (hidden until tapped in TopPocketBar)
            if (isSearchPanelOpen) {
                item(key = "prep_search_filter_panel") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = onSearchQueryChanged,
                            placeholder = { Text("ابحث في النواقص…") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Search, contentDescription = "بحث")
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        onSearchQueryChanged("")
                                        onFilterVendorChanged(null)
                                        onDismissSearch()
                                    }
                                ) {
                                    Icon(Icons.Outlined.Clear, contentDescription = "إغلاق البحث")
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shopping_list_search_input")
                        )

                        if (vendorsWithAnyItems.size >= 2 || uiState.filterVendorId != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = uiState.filterVendorId == null,
                                    onClick = { onFilterVendorChanged(null) },
                                    label = { Text("الكل") }
                                )
                                vendorsWithAnyItems.forEach { vendor ->
                                    FilterChip(
                                        selected = uiState.filterVendorId == vendor.id,
                                        onClick = {
                                            val next = if (uiState.filterVendorId == vendor.id) null else vendor.id
                                            onFilterVendorChanged(next)
                                        },
                                        label = { Text(vendor.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Empty State: Either Truly Empty Round OR Empty Search/Filter Result
            if (allRoundItems.isEmpty()) {
                item(key = "instant_starter_grid") {
                    val starterShape = RoundedCornerShape(16.dp)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surface,
                        border = ambientCardBorder(),
                        shape = starterShape
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            Text(
                                text = if (starterFrequentItems.isEmpty()) {
                                    "القائمة فارغة — اضغط (+) لإضافة النواقص"
                                } else {
                                    "إضافة سريعة:"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            if (starterFrequentItems.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    maxItemsInEachRow = 3
                                ) {
                                    starterFrequentItems.forEach { dictItem ->
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 46.dp)
                                                .tactilePressScale()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onQuickAddDictionaryItem(dictItem)
                                                }
                                                .testTag("quick_chip_${dictItem.id}"),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "+ ${dictItem.name}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (activeItems.isEmpty()) {
                item(key = "empty_search_filter_state") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("empty_search_filter_card"),
                        color = MaterialTheme.colorScheme.surface,
                        border = ambientCardBorder(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "لا توجد نتائج مطابقة",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedButton(
                                onClick = {
                                    onSearchQueryChanged("")
                                    onFilterVendorChanged(null)
                                    onDismissSearch()
                                },
                                modifier = Modifier.testTag("clear_search_and_filter_button")
                            ) {
                                Text("إظهار الكل")
                            }
                        }
                    }
                }
            } else {
                // 3. Airy, Eye-Friendly Vendor Cards
                val vendorsToShow = uiState.vendors.filter { groupedByVendor.containsKey(it.id) }
                items(vendorsToShow, key = { "vendor_group_${it.id}" }) { vendor ->
                    val vendorItems = groupedByVendor[vendor.id].orEmpty()
                        .sortedWith(
                            compareByDescending<ShoppingItemEntity> { it.isPinned }
                                .thenByDescending { it.createdAt }
                        )
                    CompactVendorPrepCard(
                        vendor = vendor,
                        items = vendorItems,
                        animateChanges = !reduceMotion,
                        onOpenQuickPadForVendor = { onOpenQuickPadForVendor(vendor.id) },
                        onEditItem = onEditItemClick,
                        onDeleteItem = onDeleteItemClick,
                        onTogglePinItem = onTogglePinItem
                    )
                }
            }
        }

        // Compact Squircle '+' FAB in corner so it never overlaps card rows/menus
        val fabShape = RoundedCornerShape(16.dp)
        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .size(52.dp)
                .tactilePressScale()
                .clip(fabShape)
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onOpenQuickPadForVendor(uiState.selectedVendorIdForInput)
                }
                .testTag("open_quick_pad_main_button"),
            color = heroPrimaryContainerColor(),
            border = heroPrimaryDarkBorder(),
            shape = fabShape
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "إضافة سريعة",
                    tint = heroPrimaryContentColor(),
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactVendorPrepCard(
    vendor: VendorEntity,
    items: List<ShoppingItemEntity>,
    animateChanges: Boolean = true,
    onOpenQuickPadForVendor: () -> Unit,
    onEditItem: (ShoppingItemEntity) -> Unit,
    onDeleteItem: (ShoppingItemEntity) -> Unit,
    onTogglePinItem: (ShoppingItemEntity) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val cardShape = RoundedCornerShape(16.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (animateChanges) {
                    Modifier.animateContentSize()
                } else {
                    Modifier
                }
            )
            .testTag("vendor_card_${vendor.id}"),
        color = MaterialTheme.colorScheme.surface,
        border = ambientCardBorder(),
        shape = cardShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            // Single-Line Calm Vendor Header (Icon + Name + Count + Quiet '+' Icon)
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.09f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = VendorIconMapper.getIcon(vendor.iconKey, vendor.name),
                            contentDescription = vendor.name,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = vendor.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Text(
                                text = "(${items.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        if (kotlin.math.abs(vendor.pendingBalanceDirhams) > 0.009) {
                            val isVendorOwingMe = vendor.pendingBalanceDirhams > 0.0
                            val absPending = kotlin.math.abs(vendor.pendingBalanceDirhams)
                            Text(
                                text = if (isVendorOwingMe) {
                                    "↑ بقا ليا عندو: ${CurrencyFormatter.formatDirhams(absPending)}"
                                } else {
                                    "↓ بقا ليه عندي: ${CurrencyFormatter.formatDirhams(absPending)}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isVendorOwingMe) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.error
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    modifier = Modifier
                        .size(32.dp)
                        .tactilePressScale()
                        .clip(RoundedCornerShape(9.dp))
                        .clickable(onClick = onOpenQuickPadForVendor)
                        .testTag("vendor_card_add_${vendor.id}"),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.16f else 0.09f),
                    shape = RoundedCornerShape(9.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "إضافة غرض لـ ${vendor.name}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                thickness = 0.6.dp
            )

            // Clean, Uncluttered Item Rows with Single ⋮ Menu
            items.forEachIndexed { index, item ->
                if (index > 0) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f),
                        thickness = 0.5.dp
                    )
                }
                CompactPrepItemRow(
                    itemName = item.name,
                    itemNote = item.note,
                    isPinned = item.isPinned,
                    recurrenceRule = item.recurrenceRule,
                    onEditClick = { onEditItem(item) },
                    onDeleteClick = { onDeleteItem(item) },
                    onTogglePinClick = { onTogglePinItem(item) },
                    editContentDescription = "تعديل الغرض",
                    deleteContentDescription = "إزالة من القائمة",
                    menuTestTag = "item_menu_${item.id}",
                    editTestTag = "edit_item_${item.id}",
                    deleteTestTag = "delete_item_${item.id}",
                    modifier = Modifier
                        .clickable { onEditItem(item) }
                        .padding(vertical = 2.dp)
                )
            }
        }
    }
}
