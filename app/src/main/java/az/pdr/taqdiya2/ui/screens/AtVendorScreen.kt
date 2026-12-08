package az.pdr.taqdiya2.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import az.pdr.taqdiya2.data.local.ShoppingItemEntity
import az.pdr.taqdiya2.data.local.VendorEntity
import az.pdr.taqdiya2.ui.components.CalmOutlinedActionButton
import az.pdr.taqdiya2.ui.components.ConfirmVendorPaymentSheet
import az.pdr.taqdiya2.ui.components.MarketVendorReorderDialog
import az.pdr.taqdiya2.ui.components.MoveItemVendorDialog
import az.pdr.taqdiya2.ui.components.PurchasedMarketItemRow
import az.pdr.taqdiya2.ui.components.VendorIconMapper
import az.pdr.taqdiya2.ui.components.VendorItemPricingSheet
import az.pdr.taqdiya2.ui.components.VendorPendingBalanceSheet
import az.pdr.taqdiya2.ui.components.WaitingMarketItemRow
import az.pdr.taqdiya2.ui.theme.LocalIsDarkTheme
import az.pdr.taqdiya2.ui.theme.LocalReduceMotion
import az.pdr.taqdiya2.ui.theme.ambientCardBorder
import az.pdr.taqdiya2.ui.theme.ambientCardShadow
import az.pdr.taqdiya2.ui.theme.heroPrimaryContainerColor
import az.pdr.taqdiya2.ui.theme.heroPrimaryContentColor
import az.pdr.taqdiya2.ui.theme.heroPrimaryDarkBorder
import az.pdr.taqdiya2.ui.theme.tactilePressScale
import az.pdr.taqdiya2.ui.viewmodel.HomePrepUiState
import az.pdr.taqdiya2.util.CurrencyFormatter
import az.pdr.taqdiya2.util.PriceTrendAnalyzer
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun AtVendorScreen(
    uiState: HomePrepUiState,
    onSelectMarketVendor: (Long) -> Unit,
    onToggleKeepScreenAwake: () -> Unit,
    onConfirmItemPurchase: (
        item: ShoppingItemEntity,
        purchaseMode: String,
        unitPriceDirhams: Double,
        quantity: Double,
        cleaningFeeDirhams: Double,
        totalDirhams: Double
    ) -> Unit,
    onUnmarkItemPurchased: (ShoppingItemEntity) -> Unit,
    onDeleteItemClick: (ShoppingItemEntity) -> Unit,
    onEditItemClick: (ShoppingItemEntity) -> Unit = {},
    onConfirmVendorPayment: (
        vendor: VendorEntity,
        calculatedTotalDirhams: Double,
        actualPaidDirhams: Double,
        forgivenDiscountDirhams: Double,
        newVendorPendingBalanceDirhams: Double
    ) -> Unit,
    onResetVendorPaymentAndBasket: (VendorEntity, Boolean) -> Unit = { _, _ -> },
    onUpdateVendorPendingBalance: (VendorEntity, Double) -> Unit,
    onOpenPassingExpenseClick: () -> Unit,
    onOpenItemPriceHistory: (itemName: String, vendorId: Long, fallbackPriceDh: Double) -> Unit,
    onOpenQuickPadForVendor: (Long?) -> Unit,
    onOpenMarketCalculatorSettings: (() -> Unit)? = null,
    onMoveMarketVendorOrder: (vendorId: Long, moveUp: Boolean, scopedVendorIds: List<Long>) -> Unit = { _, _, _ -> },
    onMoveShoppingItemToVendor: (item: ShoppingItemEntity, newVendorId: Long, alsoSetAsDefault: Boolean) -> Unit = { _, _, _ -> },
    onReturnToHomePrep: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current

    // Keep screen awake while standing in the market if enabled
    DisposableEffect(uiState.keepScreenAwakeInMarket) {
        view.keepScreenOn = uiState.keepScreenAwakeInMarket
        onDispose {
            view.keepScreenOn = false
        }
    }

    var pricingItem by remember { mutableStateOf<ShoppingItemEntity?>(null) }
    var movingVendorItem by remember { mutableStateOf<ShoppingItemEntity?>(null) }
    var showReorderVendorsDialog by remember { mutableStateOf(false) }
    var confirmPaymentVendorId by remember { mutableStateOf<Long?>(null) }
    var pendingBalanceVendorId by remember { mutableStateOf<Long?>(null) }

    // Filter only vendors who have items in today's round
    val activeRoundItems = remember(uiState.shoppingItems) {
        uiState.shoppingItems.filter { !it.isDeleted }
    }

    val vendorsWithItems = remember(uiState.vendors, activeRoundItems) {
        val vendorIds = activeRoundItems.map { it.vendorId }.toSet()
        uiState.vendors.filter { vendorIds.contains(it.id) }
    }

    val selectedVendor: VendorEntity? = remember(vendorsWithItems, uiState.selectedMarketVendorId) {
        vendorsWithItems.firstOrNull { it.id == uiState.selectedMarketVendorId }
            ?: vendorsWithItems.firstOrNull()
    }

    if (vendorsWithItems.isEmpty()) {
        // Empty State when no items have been added to today's round yet
        val emptyShape = RoundedCornerShape(22.dp)
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .ambientCardShadow(shape = emptyShape, elevation = 6.dp),
                color = MaterialTheme.colorScheme.surface,
                border = ambientCardBorder(),
                shape = emptyShape
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.11f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "لا توجد أغراض مسجلة للتسوق بعد",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "سجّل النواقص أولاً من شاشة التحضير في البيت أو افتح لوحة الإضافة اللمسية الآن ليظهر لك البائعون وأغراضهم هنا.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = { onOpenQuickPadForVendor(null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = heroPrimaryContainerColor(),
                            contentColor = heroPrimaryContentColor()
                        ),
                        border = heroPrimaryDarkBorder(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("فتح لوحة الإضافة السريعة باللمس", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onOpenPassingExpenseClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Outlined.ReceiptLong, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("+ تسجيل مصروف عابر (خبز، طاكسي…)", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onReturnToHomePrep,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("العودة لشاشة التحضير في البيت", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    } else {
        val selectedIndex = remember(vendorsWithItems, selectedVendor) {
            vendorsWithItems.indexOfFirst { it.id == selectedVendor?.id }.coerceAtLeast(0)
        }
        val pagerState = rememberPagerState(
            initialPage = selectedIndex,
            pageCount = { vendorsWithItems.size }
        )
        val tabsListState = rememberLazyListState()
        val coroutineScope = rememberCoroutineScope()
        val reduceMotion = LocalReduceMotion.current
        var programmaticTargetPage by remember { mutableStateOf<Int?>(null) }

        // Sync pager swipe -> ViewModel selected vendor once settled
        LaunchedEffect(pagerState, vendorsWithItems) {
            snapshotFlow { pagerState.settledPage }
                .distinctUntilChanged()
                .collect { page ->
                    val pageVendor = vendorsWithItems.getOrNull(page)
                    if (programmaticTargetPage == null &&
                        pageVendor != null &&
                        pageVendor.id != uiState.selectedMarketVendorId
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectMarketVendor(pageVendor.id)
                    }
                }
        }

        // Auto-scroll pinned vendor tab strip whenever current page changes
        LaunchedEffect(pagerState.currentPage, vendorsWithItems.size, reduceMotion) {
            if (pagerState.currentPage in vendorsWithItems.indices) {
                if (reduceMotion) {
                    tabsListState.scrollToItem(pagerState.currentPage)
                } else {
                    tabsListState.animateScrollToItem(pagerState.currentPage)
                }
            }
        }

        // Sync external selectedVendor changes -> pager page
        LaunchedEffect(selectedIndex, vendorsWithItems.size, reduceMotion) {
            if (selectedIndex in vendorsWithItems.indices &&
                pagerState.currentPage != selectedIndex &&
                !pagerState.isScrollInProgress &&
                programmaticTargetPage == null
            ) {
                if (reduceMotion) {
                    pagerState.scrollToPage(selectedIndex)
                    tabsListState.scrollToItem(selectedIndex)
                } else {
                    pagerState.animateScrollToPage(selectedIndex)
                    tabsListState.animateScrollToItem(selectedIndex)
                }
            }
        }

        val activeBarVendor = vendorsWithItems.getOrNull(pagerState.currentPage) ?: selectedVendor
        val activeBarVendorItems = remember(activeRoundItems, activeBarVendor) {
            if (activeBarVendor == null) emptyList()
            else activeRoundItems.filter { it.vendorId == activeBarVendor.id }
        }
        val activeBarWaitingItems = remember(activeBarVendorItems) {
            activeBarVendorItems.filter { !it.isPurchased }
        }
        val activeBarPurchasedItems = remember(activeBarVendorItems) {
            activeBarVendorItems.filter { it.isPurchased }
        }
        val activeBarCalcTotal = remember(activeBarPurchasedItems) {
            activeBarPurchasedItems.sumOf { it.totalDirhams }
        }
        val activeBarConfirmedPayment = remember(uiState.vendorPayments, activeBarVendor) {
            if (activeBarVendor == null) null
            else uiState.vendorPayments.firstOrNull { it.vendorId == activeBarVendor.id }
        }

        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // 1. Pinned Compact Market Header + Auto-Scrolling Horizontal Vendor Tabs (D style)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "بائعو الجولة (${vendorsWithItems.size}):",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (vendorsWithItems.size >= 2) {
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 28.dp)
                                    .tactilePressScale()
                                    .clip(RoundedCornerShape(9.dp))
                                    .clickable { showReorderVendorsDialog = true }
                                    .testTag("market_reorder_vendors_button"),
                                color = MaterialTheme.colorScheme.surface,
                                border = ambientCardBorder(),
                                shape = RoundedCornerShape(9.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.SwapVert,
                                        contentDescription = "تعديل ترتيب البائعين في السوق",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "ترتيب",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CalmOutlinedActionButton(
                            text = "مصروف عابر",
                            icon = Icons.Outlined.Add,
                            iconContentDescription = "مصروف عابر",
                            iconTint = MaterialTheme.colorScheme.primary,
                            minHeight = 30.dp,
                            horizontalPadding = 8.dp,
                            verticalPadding = 4.dp,
                            onClick = onOpenPassingExpenseClick,
                            modifier = Modifier.testTag("market_passing_expense_button")
                        )

                        Surface(
                            modifier = Modifier
                                .size(32.dp)
                                .tactilePressScale()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onToggleKeepScreenAwake)
                                .testTag("toggle_keep_screen_awake_button"),
                            color = if (uiState.keepScreenAwakeInMarket) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = if (uiState.keepScreenAwakeInMarket) null else ambientCardBorder(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (uiState.keepScreenAwakeInMarket) {
                                        Icons.Filled.LightMode
                                    } else {
                                        Icons.Outlined.LightMode
                                    },
                                    contentDescription = if (uiState.keepScreenAwakeInMarket) {
                                        "إبقاء الشاشة مضاءة مفعّل"
                                    } else {
                                        "تفعيل إبقاء الشاشة مضاءة"
                                    },
                                    tint = if (uiState.keepScreenAwakeInMarket) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                LazyRow(
                    state = tabsListState,
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsIndexed(vendorsWithItems, key = { _, v -> "tab_${v.id}" }) { index, vendor ->
                        val isSelected = activeBarVendor?.id == vendor.id
                        val vItems = activeRoundItems.filter { it.vendorId == vendor.id }
                        val vBought = vItems.count { it.isPurchased }
                        val vTotalCount = vItems.size
                        val vAllDone = vBought == vTotalCount && vTotalCount > 0
                        val pillShape = RoundedCornerShape(12.dp)
                        val selectedContainer = heroPrimaryContainerColor()
                        val selectedContent = heroPrimaryContentColor()
                        val countLabel = if (vBought == 0) "($vTotalCount)" else "($vBought/$vTotalCount)"

                        Surface(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .tactilePressScale()
                                .then(
                                    if (isSelected) {
                                        Modifier.ambientCardShadow(shape = pillShape, elevation = 3.dp)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clip(pillShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectMarketVendor(vendor.id)
                                    programmaticTargetPage = index
                                    coroutineScope.launch {
                                        try {
                                            if (reduceMotion) {
                                                pagerState.scrollToPage(index)
                                            } else {
                                                pagerState.animateScrollToPage(index)
                                            }
                                        } finally {
                                            programmaticTargetPage = null
                                        }
                                    }
                                }
                                .testTag("market_vendor_tab_${vendor.id}"),
                            color = when {
                                isSelected -> selectedContainer
                                vAllDone -> MaterialTheme.colorScheme.tertiaryContainer
                                else -> MaterialTheme.colorScheme.surface
                            },
                            border = if (isSelected) heroPrimaryDarkBorder() else ambientCardBorder(),
                            shape = pillShape
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (vAllDone) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        tint = if (isSelected) selectedContent else MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = vendor.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = when {
                                        isSelected -> selectedContent
                                        vAllDone -> MaterialTheme.colorScheme.onTertiaryContainer
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 138.dp)
                                )
                                Text(
                                    text = countLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = when {
                                        isSelected -> selectedContent.copy(alpha = 0.90f)
                                        vAllDone -> MaterialTheme.colorScheme.tertiary
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f),
                thickness = 0.6.dp
            )

            // 2. Horizontal Swipeable Vendor Pages (RTL-native HorizontalPager)
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                beyondViewportPageCount = 1,
                key = { page -> vendorsWithItems.getOrNull(page)?.id ?: page }
            ) { page ->
                val pageVendor = vendorsWithItems.getOrNull(page) ?: return@HorizontalPager
                val pageItems = remember(activeRoundItems, pageVendor.id) {
                    activeRoundItems.filter { it.vendorId == pageVendor.id }
                }
                val pageWaiting = remember(pageItems) {
                    pageItems.filter { !it.isPurchased }
                        .sortedWith(
                            compareByDescending<ShoppingItemEntity> { it.isPinned }
                                .thenByDescending { it.createdAt }
                        )
                }
                val pagePurchased = remember(pageItems) {
                    pageItems.filter { it.isPurchased }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Pending Change Reminder Banner ("بقا ليا عندو / بقا ليه عندي") if non-zero
                    if (abs(pageVendor.pendingBalanceDirhams) > 0.009) {
                        item(key = "vendor_pending_balance_banner_${pageVendor.id}") {
                            val isVendorOwingMe = pageVendor.pendingBalanceDirhams > 0.0
                            val absPending = abs(pageVendor.pendingBalanceDirhams)
                            val rialPendingSuffix = if (uiState.appSettings.showRial) {
                                " (${CurrencyFormatter.formatRials(absPending)})"
                            } else {
                                ""
                            }
                            val bannerShape = RoundedCornerShape(13.dp)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tactilePressScale(targetScale = 0.985f)
                                    .clip(bannerShape)
                                    .clickable {
                                        onSelectMarketVendor(pageVendor.id)
                                        pendingBalanceVendorId = pageVendor.id
                                    }
                                    .testTag("vendor_pending_balance_banner"),
                                color = if (isVendorOwingMe) {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.errorContainer
                                },
                                shape = bannerShape
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Handshake,
                                            contentDescription = null,
                                            tint = if (isVendorOwingMe) {
                                                MaterialTheme.colorScheme.onTertiaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onErrorContainer
                                            },
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (isVendorOwingMe) {
                                                "↑ تذكير: بقا ليا عندو ${CurrencyFormatter.formatDirhams(absPending)}$rialPendingSuffix"
                                            } else {
                                                "↓ تذكير: بقا ليه عندي ${CurrencyFormatter.formatDirhams(absPending)}$rialPendingSuffix"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isVendorOwingMe) {
                                                MaterialTheme.colorScheme.onTertiaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onErrorContainer
                                            },
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))

                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "تصفية",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Unified Vendor Workspace Card (Waiting Items inside ONE sleek card)
                    item(key = "vendor_unified_waiting_card_${pageVendor.id}") {
                        val cardShape = RoundedCornerShape(18.dp)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .ambientCardShadow(shape = cardShape, elevation = 4.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = ambientCardBorder(),
                            shape = cardShape
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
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
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = VendorIconMapper.getIcon(
                                                    pageVendor.iconKey,
                                                    pageVendor.name
                                                ),
                                                contentDescription = pageVendor.name,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(7.dp))
                                        Text(
                                            text = if (pageWaiting.isNotEmpty()) {
                                                "${pageVendor.name} (${pageWaiting.size})"
                                            } else {
                                                "اكتملت أغراض ${pageVendor.name}!"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (pageWaiting.isNotEmpty()) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.tertiary
                                            },
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val hasPendingBal = abs(pageVendor.pendingBalanceDirhams) > 0.009
                                        Surface(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .tactilePressScale()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    onSelectMarketVendor(pageVendor.id)
                                                    pendingBalanceVendorId = pageVendor.id
                                                }
                                                .testTag("market_vendor_pending_balance_button"),
                                            color = if (hasPendingBal) {
                                                MaterialTheme.colorScheme.tertiaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                                            },
                                            border = if (hasPendingBal) null else ambientCardBorder(),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Handshake,
                                                    contentDescription = "الصرف العالق",
                                                    tint = if (hasPendingBal) {
                                                        MaterialTheme.colorScheme.onTertiaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }

                                        CalmOutlinedActionButton(
                                            text = "غرض",
                                            icon = Icons.Outlined.Add,
                                            iconContentDescription = "إضافة غرض",
                                            iconTint = MaterialTheme.colorScheme.primary,
                                            minHeight = 30.dp,
                                            horizontalPadding = 8.dp,
                                            verticalPadding = 4.dp,
                                            onClick = { onOpenQuickPadForVendor(pageVendor.id) },
                                            modifier = Modifier.testTag("market_add_extra_item_button")
                                        )
                                    }
                                }

                                if (pageWaiting.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.30f),
                                        thickness = 0.7.dp
                                    )

                                    pageWaiting.forEachIndexed { index, item ->
                                        if (index > 0) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f),
                                                thickness = 0.6.dp
                                            )
                                        }
                                        val normalized = CurrencyFormatter.normalizeArabicName(item.name)
                                        val itemHistory = uiState.priceHistory.filter { it.normalizedName == normalized }
                                        val noteIntent = CurrencyFormatter.parseShoppingNoteIntent(
                                            itemName = item.name,
                                            note = item.note,
                                            fallbackPurchaseMode = item.purchaseMode.ifBlank { uiState.appSettings.defaultPricingTab },
                                            settings = uiState.appSettings
                                        )
                                        val usualEval = PriceTrendAnalyzer.evaluateItemPrice(
                                            currentUnitPriceDirhams = 0.0,
                                            purchaseMode = noteIntent.inferredMode,
                                            itemHistory = itemHistory,
                                            fallbackLastPriceDirhams = item.unitPriceDirhams,
                                            unitSuffixOverride = if (noteIntent.inferredMode == "COUNT") noteIntent.unitSuffix else null,
                                            thresholdPercent = uiState.appSettings.priceTrendThresholdPercent,
                                            useLastAsBaseline = uiState.appSettings.priceTrendUseLastAsBaseline
                                        )

                                        WaitingMarketItemRow(
                                            item = item,
                                            usualPriceEvaluation = usualEval,
                                            explicitMoneyDirhams = if (uiState.appSettings.enableQuickFixedBuyButton) noteIntent.explicitMoneyDirhams else null,
                                            showRial = uiState.appSettings.showRial,
                                            showPriceTrendBadge = uiState.appSettings.showPriceTrendBadges,
                                            onOpenPricing = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onSelectMarketVendor(pageVendor.id)
                                                pricingItem = item
                                            },
                                            onQuickBuyFixed = { fixedAmountDh ->
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onConfirmItemPurchase(
                                                    item,
                                                    "FIXED",
                                                    fixedAmountDh,
                                                    1.0,
                                                    0.0,
                                                    fixedAmountDh
                                                )
                                            },
                                            onEditItem = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onEditItemClick(item)
                                            },
                                            onOpenMoveVendor = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                movingVendorItem = item
                                            },
                                            onOpenPriceHistory = {
                                                onOpenItemPriceHistory(item.name, item.vendorId, item.unitPriceDirhams)
                                            },
                                            onDeleteItem = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onDeleteItemClick(item)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Unified Purchased Items ("في القفة") Card
                    if (pagePurchased.isNotEmpty()) {
                        item(key = "vendor_unified_purchased_card_${pageVendor.id}") {
                            val purchasedShape = RoundedCornerShape(18.dp)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .ambientCardShadow(shape = purchasedShape, elevation = 4.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = ambientCardBorder(),
                                shape = purchasedShape
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "في القفة عند ${pageVendor.name} (${CurrencyFormatter.formatItemsCount(pagePurchased.size)}):",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.tertiary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                                        thickness = 0.7.dp
                                    )

                                    pagePurchased.forEachIndexed { index, item ->
                                        if (index > 0) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f),
                                                thickness = 0.6.dp
                                            )
                                        }
                                        val normalized = CurrencyFormatter.normalizeArabicName(item.name)
                                        val itemHistory = uiState.priceHistory.filter { it.normalizedName == normalized }
                                        val noteIntent = CurrencyFormatter.parseShoppingNoteIntent(
                                            itemName = item.name,
                                            note = item.note,
                                            fallbackPurchaseMode = item.purchaseMode,
                                            settings = uiState.appSettings
                                        )
                                        val paidCompareUnit = if (item.purchaseMode == "FIXED") item.totalDirhams else item.unitPriceDirhams
                                        val paidEvaluation = PriceTrendAnalyzer.evaluateItemPrice(
                                            currentUnitPriceDirhams = paidCompareUnit,
                                            purchaseMode = item.purchaseMode,
                                            itemHistory = itemHistory,
                                            excludeShoppingItemId = item.id,
                                            fallbackLastPriceDirhams = 0.0,
                                            unitSuffixOverride = if (item.purchaseMode == "COUNT") noteIntent.unitSuffix else null,
                                            thresholdPercent = uiState.appSettings.priceTrendThresholdPercent,
                                            useLastAsBaseline = uiState.appSettings.priceTrendUseLastAsBaseline
                                        )

                                        PurchasedMarketItemRow(
                                            item = item,
                                            priceEvaluation = paidEvaluation,
                                            showRial = uiState.appSettings.showRial,
                                            showPriceTrendBadge = uiState.appSettings.showPriceTrendBadges,
                                            onEditPricing = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSelectMarketVendor(pageVendor.id)
                                                pricingItem = item
                                            },
                                            onEditItemDetails = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onEditItemClick(item)
                                            },
                                            onOpenPriceHistory = {
                                                onOpenItemPriceHistory(item.name, item.vendorId, paidCompareUnit)
                                            },
                                            onUnmarkPurchased = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onUnmarkItemPurchased(item)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Slimmer Floating Bottom Vendor Payment Bar (Synced with active swiped vendor)
            if (activeBarVendor != null && (activeBarPurchasedItems.isNotEmpty() || activeBarConfirmedPayment != null)) {
                val isConfirmedPaymentOutOfSync = activeBarConfirmedPayment != null &&
                    abs(activeBarConfirmedPayment.calculatedTotalDirhams - activeBarCalcTotal) > 0.009
                val displayedTotalDirhams = if (isConfirmedPaymentOutOfSync) {
                    activeBarCalcTotal
                } else {
                    activeBarConfirmedPayment?.actualPaidDirhams ?: activeBarCalcTotal
                }
                val bottomBarShape = RoundedCornerShape(16.dp)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = if (isConfirmedPaymentOutOfSync) {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
                        } else {
                            ambientCardBorder()
                        },
                        shape = bottomBarShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .ambientCardShadow(shape = bottomBarShape, elevation = 6.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isConfirmedPaymentOutOfSync && activeBarConfirmedPayment != null) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(9.dp))
                                        .clickable {
                                            onSelectMarketVendor(activeBarVendor.id)
                                            confirmPaymentVendorId = activeBarVendor.id
                                        }
                                        .testTag("vendor_payment_drift_warning_banner"),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(9.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "تغير مجموع القفة إلى ${CurrencyFormatter.formatDirhams(activeBarCalcTotal)} بعد تأكيد (${CurrencyFormatter.formatDirhams(activeBarConfirmedPayment.actualPaidDirhams)})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "تحديث",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.11f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ShoppingBag,
                                            contentDescription = "عداد القفة",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "في القفة: ${activeBarPurchasedItems.size} من ${CurrencyFormatter.formatItemsCount(activeBarVendorItems.size)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.testTag("vendor_basket_counter_text")
                                        )
                                        Text(
                                            text = when {
                                                isConfirmedPaymentOutOfSync -> "تغيرت القفة: حدّث الدفع المؤكد"
                                                activeBarConfirmedPayment != null -> {
                                                    if (activeBarConfirmedPayment.forgivenDiscountDirhams > 0.0) {
                                                        "تم تأكيد الدفع (وفّرت ${CurrencyFormatter.formatDirhams(activeBarConfirmedPayment.forgivenDiscountDirhams)})"
                                                    } else {
                                                        "تم تأكيد الدفع لهذا البائع"
                                                    }
                                                }
                                                activeBarWaitingItems.isEmpty() -> "تأكد من أخذ جميع أكياسك (${activeBarPurchasedItems.size})"
                                                activeBarWaitingItems.size == 1 -> "بقي غرض واحد لم يُوزن بعد"
                                                else -> "بقي ${CurrencyFormatter.formatItemsCount(activeBarWaitingItems.size)} لم تُوزن بعد"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isConfirmedPaymentOutOfSync) {
                                                MaterialTheme.colorScheme.secondary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        horizontalAlignment = Alignment.End
                                    ) {
                                        Text(
                                            text = CurrencyFormatter.formatDirhams(displayedTotalDirhams),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.testTag("vendor_total_dirhams_text")
                                        )
                                        if (uiState.appSettings.showRial) {
                                            Text(
                                                text = CurrencyFormatter.formatRials(displayedTotalDirhams),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onSelectMarketVendor(activeBarVendor.id)
                                        confirmPaymentVendorId = activeBarVendor.id
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 38.dp)
                                        .tactilePressScale()
                                        .testTag("open_confirm_vendor_payment_button"),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = when {
                                            isConfirmedPaymentOutOfSync -> MaterialTheme.colorScheme.secondary
                                            activeBarConfirmedPayment != null -> MaterialTheme.colorScheme.primaryContainer
                                            else -> heroPrimaryContainerColor()
                                        },
                                        contentColor = when {
                                            isConfirmedPaymentOutOfSync -> MaterialTheme.colorScheme.onSecondary
                                            activeBarConfirmedPayment != null -> MaterialTheme.colorScheme.onPrimaryContainer
                                            else -> heroPrimaryContentColor()
                                        }
                                    ),
                                    border = if (!isConfirmedPaymentOutOfSync && activeBarConfirmedPayment == null) {
                                        heroPrimaryDarkBorder()
                                    } else {
                                        null
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (activeBarConfirmedPayment != null && !isConfirmedPaymentOutOfSync) {
                                            Icons.Filled.CheckCircle
                                        } else {
                                            Icons.Outlined.Payments
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = when {
                                            isConfirmedPaymentOutOfSync -> "تحديث الدفع المؤكد"
                                            activeBarConfirmedPayment != null -> "تعديل الدفع المؤكد"
                                            else -> "تأكيد الدفع للبائع"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .tactilePressScale()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onResetVendorPaymentAndBasket(activeBarVendor, true)
                                        }
                                        .testTag("reset_vendor_payment_bar_button"),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Replay,
                                            contentDescription = "إلغاء وتصفير الدفع",
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "إلغاء / تصفير",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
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

    val activePricingItem = pricingItem
    val activePricingVendor = remember(activePricingItem, vendorsWithItems, selectedVendor) {
        if (activePricingItem == null) null
        else vendorsWithItems.firstOrNull { it.id == activePricingItem.vendorId } ?: selectedVendor
    }
    if (activePricingItem != null && activePricingVendor != null) {
        val normalized = CurrencyFormatter.normalizeArabicName(activePricingItem.name)
        val itemHistory = uiState.priceHistory.filter { it.normalizedName == normalized }
        VendorItemPricingSheet(
            item = activePricingItem,
            vendorName = activePricingVendor.name,
            itemPriceHistory = itemHistory,
            fallbackLastPriceDirhams = activePricingItem.unitPriceDirhams,
            appSettings = uiState.appSettings,
            onOpenPriceHistory = {
                onOpenItemPriceHistory(
                    activePricingItem.name,
                    activePricingItem.vendorId,
                    activePricingItem.unitPriceDirhams
                )
            },
            onOpenMarketCalculatorSettings = onOpenMarketCalculatorSettings,
            onOpenMoveVendor = {
                val target = activePricingItem
                pricingItem = null
                movingVendorItem = target
            },
            onConfirmPurchase = { mode, unitPriceDh, qty, cleaningDh, totalDh ->
                onConfirmItemPurchase(
                    activePricingItem,
                    mode,
                    unitPriceDh,
                    qty,
                    cleaningDh,
                    totalDh
                )
            },
            onDismiss = { pricingItem = null }
        )
    }

    val itemToMove = movingVendorItem
    if (itemToMove != null) {
        MoveItemVendorDialog(
            item = itemToMove,
            vendors = uiState.vendors,
            onMoveToVendor = { targetVendorId, setAsDefault ->
                onMoveShoppingItemToVendor(itemToMove, targetVendorId, setAsDefault)
                onSelectMarketVendor(targetVendorId)
                movingVendorItem = null
            },
            onDismiss = { movingVendorItem = null }
        )
    }

    if (showReorderVendorsDialog && vendorsWithItems.size >= 2) {
        MarketVendorReorderDialog(
            marketVendors = vendorsWithItems,
            activeRoundItems = activeRoundItems,
            onMoveVendor = { vendorId, moveUp ->
                onMoveMarketVendorOrder(vendorId, moveUp, vendorsWithItems.map { it.id })
            },
            onDismiss = { showReorderVendorsDialog = false }
        )
    }

    val confirmPaymentVendor = remember(confirmPaymentVendorId, vendorsWithItems) {
        confirmPaymentVendorId?.let { id -> vendorsWithItems.firstOrNull { it.id == id } }
    }
    if (confirmPaymentVendor != null) {
        val vPurchased = remember(activeRoundItems, confirmPaymentVendor.id) {
            activeRoundItems.filter { it.vendorId == confirmPaymentVendor.id && it.isPurchased }
        }
        val vCalcTotal = remember(vPurchased) { vPurchased.sumOf { it.totalDirhams } }
        val vExistingPayment = remember(uiState.vendorPayments, confirmPaymentVendor.id) {
            uiState.vendorPayments.firstOrNull { it.vendorId == confirmPaymentVendor.id }
        }
        ConfirmVendorPaymentSheet(
            vendor = confirmPaymentVendor,
            calculatedItemsTotalDirhams = vCalcTotal,
            existingPayment = vExistingPayment,
            autoSettlePendingBalance = uiState.appSettings.autoSettleVendorPendingBalance,
            onConfirmPayment = { calcTotal, actualPaid, forgiven, newPending ->
                onConfirmVendorPayment(
                    confirmPaymentVendor,
                    calcTotal,
                    actualPaid,
                    forgiven,
                    newPending
                )
            },
            onResetVendorPayment = {
                onResetVendorPaymentAndBasket(confirmPaymentVendor, true)
            },
            onDismiss = { confirmPaymentVendorId = null }
        )
    }

    val pendingBalanceVendor = remember(pendingBalanceVendorId, vendorsWithItems) {
        pendingBalanceVendorId?.let { id -> vendorsWithItems.firstOrNull { it.id == id } }
    }
    if (pendingBalanceVendor != null) {
        VendorPendingBalanceSheet(
            vendor = pendingBalanceVendor,
            onSavePendingBalance = { newPending ->
                onUpdateVendorPendingBalance(pendingBalanceVendor, newPending)
            },
            onDismiss = { pendingBalanceVendorId = null }
        )
    }
}
