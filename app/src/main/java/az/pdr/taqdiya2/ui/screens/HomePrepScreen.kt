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
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ContentPasteGo
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import az.pdr.taqdiya2.ui.components.CalmOutlinedActionButton
import az.pdr.taqdiya2.ui.components.CompactPrepItemRow
import az.pdr.taqdiya2.ui.components.VendorIconMapper
import az.pdr.taqdiya2.ui.theme.LocalReduceMotion
import az.pdr.taqdiya2.ui.theme.ambientCardBorder
import az.pdr.taqdiya2.ui.theme.ambientCardShadow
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
    onOpenQuickPadForVendor: (Long?) -> Unit,
    onQuickAddDictionaryItem: (DictionaryItemEntity) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onFilterVendorChanged: (Long?) -> Unit,
    onEditItemClick: (ShoppingItemEntity) -> Unit,
    onDeleteItemClick: (ShoppingItemEntity) -> Unit,
    onOpenDictionaryClick: () -> Unit,
    onOpenVendorsClick: () -> Unit,
    onOpenPriceTrackerClick: () -> Unit,
    onOpenWhatsAppImportClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val reduceMotion = LocalReduceMotion.current
    var showSearchBar by rememberSaveable { mutableStateOf(false) }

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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Single Compact Action Strip (البائعون، القاموس، الأثمنة + بحث أيقوني)
            item(key = "prep_compact_action_strip") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val pillShape = RoundedCornerShape(10.dp)

                        Surface(
                            modifier = Modifier
                                .heightIn(min = 34.dp)
                                .tactilePressScale()
                                .clip(pillShape)
                                .clickable(onClick = onOpenVendorsClick)
                                .testTag("card_open_vendors_button"),
                            color = MaterialTheme.colorScheme.surface,
                            border = ambientCardBorder(),
                            shape = pillShape
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Storefront,
                                    contentDescription = "إدارة البائعين",
                                    modifier = Modifier.size(15.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "البائعون",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .heightIn(min = 34.dp)
                                .tactilePressScale()
                                .clip(pillShape)
                                .clickable(onClick = onOpenDictionaryClick)
                                .testTag("card_open_dictionary_button"),
                            color = MaterialTheme.colorScheme.surface,
                            border = ambientCardBorder(),
                            shape = pillShape
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MenuBook,
                                    contentDescription = "القاموس",
                                    modifier = Modifier.size(15.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "القاموس",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .heightIn(min = 34.dp)
                                .tactilePressScale()
                                .clip(pillShape)
                                .clickable(onClick = onOpenPriceTrackerClick)
                                .testTag("card_open_price_tracker_button"),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = pillShape
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.QueryStats,
                                    contentDescription = "كناش الأثمنة",
                                    modifier = Modifier.size(15.dp),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "الأثمنة",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .heightIn(min = 34.dp)
                                .tactilePressScale()
                                .clip(pillShape)
                                .clickable(onClick = onOpenWhatsAppImportClick)
                                .testTag("card_open_whatsapp_import_button"),
                            color = MaterialTheme.colorScheme.surface,
                            border = ambientCardBorder(),
                            shape = pillShape
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentPasteGo,
                                    contentDescription = "استيراد قائمة من نص",
                                    modifier = Modifier.size(15.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "استيراد",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .heightIn(min = 34.dp)
                                .tactilePressScale()
                                .clip(pillShape)
                                .clickable { showSearchBar = !showSearchBar },
                            color = if (showSearchBar || uiState.searchQuery.isNotBlank() || uiState.filterVendorId != null) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = ambientCardBorder(),
                            shape = pillShape
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = "بحث وتصفية النواقص",
                                    modifier = Modifier.size(16.dp),
                                    tint = if (showSearchBar || uiState.searchQuery.isNotBlank() || uiState.filterVendorId != null) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }

                    if (showSearchBar || uiState.searchQuery.isNotBlank() || uiState.filterVendorId != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = onSearchQueryChanged,
                            placeholder = { Text("ابحث في قائمة النواقص…") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Search, contentDescription = "بحث")
                            },
                            trailingIcon = {
                                if (uiState.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchQueryChanged("") }) {
                                        Icon(Icons.Outlined.Clear, contentDescription = "مسح")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(13.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shopping_list_search_input")
                        )
                        if (vendorsWithAnyItems.size >= 2 || uiState.filterVendorId != null) {
                            Spacer(modifier = Modifier.height(6.dp))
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

            // 1.5 Pre-Departure Pending Cost Estimate Strip (shown when enabled & estimated cost > 0)
            val estimate = uiState.pendingCostEstimate
            if (uiState.appSettings.showPreDepartureEstimateStrip && estimate.hasAnyEstimate) {
                item(key = "pending_cost_estimate_strip") {
                    val projectedTotal = CurrencyFormatter.roundMoney(
                        uiState.totalActualSpentDirhams + estimate.totalEstimatedDirhams
                    )
                    val overBudgetBy = if (uiState.initialPocketDirhams > 0.0) {
                        CurrencyFormatter.roundMoney(projectedTotal - uiState.initialPocketDirhams)
                    } else {
                        0.0
                    }
                    val isOverPocket = overBudgetBy > 0.5
                    val stripShape = RoundedCornerShape(12.dp)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pending_cost_estimate_strip"),
                        color = if (isOverPocket) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = if (isOverPocket) null else ambientCardBorder(),
                        shape = stripShape
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Calculate,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (isOverPocket) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                                val countNote = if (estimate.isPartial) {
                                    " (${estimate.pricedItemsCount} من ${estimate.totalPendingItemsCount})"
                                } else {
                                    ""
                                }
                                Text(
                                    text = "تقدير النواقص: ~${CurrencyFormatter.formatDirhams(estimate.totalEstimatedDirhams)}$countNote",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isOverPocket) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isOverPocket) {
                                Text(
                                    text = "يفوق الجيب بـ ${CurrencyFormatter.formatDirhams(overBudgetBy)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            } else if (uiState.appSettings.showRial) {
                                Text(
                                    text = "(${CurrencyFormatter.formatRials(estimate.totalEstimatedDirhams)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // 2. Empty State: Either Truly Empty Round OR Empty Search/Filter Result
            if (allRoundItems.isEmpty()) {
                item(key = "instant_starter_grid") {
                    val starterShape = RoundedCornerShape(18.dp)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .ambientCardShadow(shape = starterShape, elevation = 5.dp),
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
                                    "كناش النواقص جاهز. اضغط «+ إضافة سريعة» لبدء القائمة:"
                                } else {
                                    "كناش النواقص جاهز. اضغط على أي غرض لإضافته فوراً:"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            if (starterFrequentItems.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "بلمسة واحدة يتوزع كل غرض تلقائياً على البائع المخصص له:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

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
                                                .heightIn(min = 48.dp)
                                                .tactilePressScale()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onQuickAddDictionaryItem(dictItem)
                                                }
                                                .testTag("quick_chip_${dictItem.id}"),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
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
                                                    fontWeight = FontWeight.Bold,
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
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "لا توجد أغراض مطابقة للبحث أو التصفية الحالية",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedButton(
                                onClick = {
                                    onSearchQueryChanged("")
                                    onFilterVendorChanged(null)
                                    showSearchBar = false
                                },
                                modifier = Modifier.testTag("clear_search_and_filter_button")
                            ) {
                                Text("إظهار كل القائمة")
                            }
                        }
                    }
                }
            } else {
                // 3. Compact High-Density Vendor Ledger Cards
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
                        onDeleteItem = onDeleteItemClick
                    )
                }
            }
        }

        // Sleek Floating Pill FAB ("+ إضافة سريعة") in bottom-end (bottom-left in RTL)
        val fabShape = RoundedCornerShape(14.dp)
        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .heightIn(min = 48.dp)
                .tactilePressScale()
                .ambientCardShadow(shape = fabShape, elevation = 6.dp)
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
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.GridView,
                    contentDescription = "لوحة الإضافة السريعة",
                    tint = heroPrimaryContentColor(),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "+ إضافة سريعة",
                    style = MaterialTheme.typography.labelLarge,
                    color = heroPrimaryContentColor(),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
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
    onDeleteItem: (ShoppingItemEntity) -> Unit
) {
    val cardShape = RoundedCornerShape(18.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .ambientCardShadow(shape = cardShape, elevation = 4.dp)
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
            // Single-Line Compact Vendor Header (Icon + Name + Count + '+ أضف')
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
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = VendorIconMapper.getIcon(vendor.iconKey, vendor.name),
                            contentDescription = vendor.name,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        if (kotlin.math.abs(vendor.pendingBalanceDirhams) > 0.009) {
                            val isVendorOwingMe = vendor.pendingBalanceDirhams > 0.0
                            val absPending = kotlin.math.abs(vendor.pendingBalanceDirhams)
                            Surface(
                                color = if (isVendorOwingMe) {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.errorContainer
                                },
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (isVendorOwingMe) {
                                        "↑ بقا ليا عندو: ${CurrencyFormatter.formatDirhams(absPending)}"
                                    } else {
                                        "↓ بقا ليه عندي: ${CurrencyFormatter.formatDirhams(absPending)}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isVendorOwingMe) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    },
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                CalmOutlinedActionButton(
                    text = "أضف",
                    icon = Icons.Outlined.Add,
                    iconContentDescription = "إضافة",
                    minHeight = 32.dp,
                    horizontalPadding = 10.dp,
                    verticalPadding = 5.dp,
                    onClick = onOpenQuickPadForVendor,
                    modifier = Modifier.testTag("vendor_card_add_${vendor.id}")
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.32f),
                thickness = 0.7.dp
            )

            // High-Density Item Rows with Compact Edit & Delete Icons
            items.forEachIndexed { index, item ->
                if (index > 0) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f),
                        thickness = 0.6.dp
                    )
                }
                CompactPrepItemRow(
                    itemName = item.name,
                    itemNote = item.note,
                    isPinned = item.isPinned,
                    recurrenceRule = item.recurrenceRule,
                    onEditClick = { onEditItem(item) },
                    onDeleteClick = { onDeleteItem(item) },
                    editContentDescription = "تعديل الغرض",
                    deleteContentDescription = "إزالة من القائمة",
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
