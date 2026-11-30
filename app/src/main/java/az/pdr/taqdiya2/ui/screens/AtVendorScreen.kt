package az.pdr.taqdiya2.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import az.pdr.taqdiya2.ui.components.PriceTrendBadge
import az.pdr.taqdiya2.ui.components.VendorIconMapper
import az.pdr.taqdiya2.ui.components.VendorItemPricingSheet
import az.pdr.taqdiya2.ui.components.VendorPendingBalanceSheet
import az.pdr.taqdiya2.ui.theme.LocalIsDarkTheme
import az.pdr.taqdiya2.ui.theme.ambientCardBorder
import az.pdr.taqdiya2.ui.theme.ambientCardShadow
import az.pdr.taqdiya2.ui.theme.heroPrimaryContainerColor
import az.pdr.taqdiya2.ui.theme.heroPrimaryContentColor
import az.pdr.taqdiya2.ui.theme.heroPrimaryDarkBorder
import az.pdr.taqdiya2.ui.viewmodel.HomePrepUiState
import az.pdr.taqdiya2.util.CurrencyFormatter
import az.pdr.taqdiya2.util.PriceEvaluation
import az.pdr.taqdiya2.util.PriceTrendAnalyzer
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
    var showConfirmVendorPayment by remember { mutableStateOf(false) }
    var showVendorPendingBalanceSheet by remember { mutableStateOf(false) }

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

    val currentVendorItems = remember(activeRoundItems, selectedVendor) {
        if (selectedVendor == null) emptyList()
        else activeRoundItems.filter { it.vendorId == selectedVendor.id }
    }

    // Waiting (unpurchased) items on top, Purchased items on bottom
    val waitingItems = remember(currentVendorItems) {
        currentVendorItems.filter { !it.isPurchased }
    }
    val purchasedItems = remember(currentVendorItems) {
        currentVendorItems.filter { it.isPurchased }
    }

    val currentVendorCalculatedTotalDirhams = remember(purchasedItems) {
        purchasedItems.sumOf { it.totalDirhams }
    }

    val currentVendorConfirmedPayment = remember(uiState.vendorPayments, selectedVendor) {
        if (selectedVendor == null) null
        else uiState.vendorPayments.firstOrNull { it.vendorId == selectedVendor.id }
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
                        Text("+ تسجيل مصروف عابر (خبز، طاكسي...)", style = MaterialTheme.typography.labelLarge)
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
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Main Scrollable Market Area
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Compact Market Header + Horizontal Text-Pill Vendor Tabs (D style)
                item(key = "market_vendor_selector") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "بائعو الجولة (${vendorsWithItems.size}):",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )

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
                                        .heightIn(min = 30.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = onToggleKeepScreenAwake)
                                        .testTag("toggle_keep_screen_awake_button"),
                                    color = if (uiState.keepScreenAwakeInMarket) {
                                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    border = if (uiState.keepScreenAwakeInMarket) null else ambientCardBorder(),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.LightMode,
                                            contentDescription = "إضاءة الشاشة",
                                            tint = if (uiState.keepScreenAwakeInMarket) {
                                                MaterialTheme.colorScheme.onTertiaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (uiState.keepScreenAwakeInMarket) "مضاءة" else "عادية",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (uiState.keepScreenAwakeInMarket) {
                                                MaterialTheme.colorScheme.onTertiaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Compact Horizontal Text-Pill Vendor Tabs (D style)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            vendorsWithItems.forEach { vendor ->
                                val isSelected = selectedVendor?.id == vendor.id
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
                                        .ambientCardShadow(
                                            shape = pillShape,
                                            elevation = if (isSelected) 3.dp else 1.dp
                                        )
                                        .clip(pillShape)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectMarketVendor(vendor.id)
                                        }
                                        .testTag("market_vendor_tab_${vendor.id}"),
                                    color = when {
                                        isSelected -> selectedContainer
                                        vAllDone -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f)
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
                }

                // 2. Compact Pending Change Reminder Banner ("بقا ليا عندو / بقا ليه عندي") if non-zero
                if (selectedVendor != null && abs(selectedVendor.pendingBalanceDirhams) > 0.009) {
                    item(key = "vendor_pending_balance_banner") {
                        val isVendorOwingMe = selectedVendor.pendingBalanceDirhams > 0.0
                        val absPending = abs(selectedVendor.pendingBalanceDirhams)
                        val rialPendingSuffix = if (uiState.appSettings.showRial) {
                            " (${CurrencyFormatter.formatRials(absPending)})"
                        } else {
                            ""
                        }
                        val bannerShape = RoundedCornerShape(13.dp)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .ambientCardShadow(shape = bannerShape, elevation = 3.dp)
                                .clip(bannerShape)
                                .clickable { showVendorPendingBalanceSheet = true }
                                .testTag("vendor_pending_balance_banner"),
                            color = if (isVendorOwingMe) {
                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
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
                                            "تذكير: بقا ليا عندو ${CurrencyFormatter.formatDirhams(absPending)}$rialPendingSuffix"
                                        } else {
                                            "تذكير: بقا ليه عندي ${CurrencyFormatter.formatDirhams(absPending)}$rialPendingSuffix"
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

                // 3. Unified Vendor Workspace Card (Waiting Items inside ONE sleek card)
                if (selectedVendor != null) {
                    item(key = "vendor_unified_waiting_card") {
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
                                // Unified Vendor Header + Compact "صرف عالق" & "+ غرض"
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
                                                    selectedVendor.iconKey,
                                                    selectedVendor.name
                                                ),
                                                contentDescription = selectedVendor.name,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(7.dp))
                                        Text(
                                            text = if (waitingItems.isNotEmpty()) {
                                                "${selectedVendor.name} (${waitingItems.size})"
                                            } else {
                                                "اكتملت أغراض ${selectedVendor.name}!"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (waitingItems.isNotEmpty()) {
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
                                        CalmOutlinedActionButton(
                                            text = "صرف عالق",
                                            icon = Icons.Outlined.Handshake,
                                            iconContentDescription = "الصرف العالق",
                                            iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            minHeight = 30.dp,
                                            horizontalPadding = 7.dp,
                                            verticalPadding = 4.dp,
                                            onClick = { showVendorPendingBalanceSheet = true },
                                            modifier = Modifier.testTag("market_vendor_pending_balance_button")
                                        )

                                        CalmOutlinedActionButton(
                                            text = "غرض",
                                            icon = Icons.Outlined.Add,
                                            iconContentDescription = "إضافة غرض",
                                            iconTint = MaterialTheme.colorScheme.primary,
                                            minHeight = 30.dp,
                                            horizontalPadding = 8.dp,
                                            verticalPadding = 4.dp,
                                            onClick = { onOpenQuickPadForVendor(selectedVendor.id) },
                                            modifier = Modifier.testTag("market_add_extra_item_button")
                                        )
                                    }
                                }

                                if (waitingItems.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.30f),
                                        thickness = 0.7.dp
                                    )

                                    waitingItems.forEachIndexed { index, item ->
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
                                            unitSuffixOverride = if (noteIntent.inferredMode == "COUNT") noteIntent.unitSuffix else null
                                        )

                                        WaitingMarketItemRow(
                                            item = item,
                                            usualPriceEvaluation = usualEval,
                                            explicitMoneyDirhams = if (uiState.appSettings.enableQuickFixedBuyButton) noteIntent.explicitMoneyDirhams else null,
                                            showRial = uiState.appSettings.showRial,
                                            showPriceTrendBadge = uiState.appSettings.showPriceTrendBadges,
                                            onOpenPricing = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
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

                    // 4. Unified Purchased Items ("في القفة") Card
                    if (purchasedItems.isNotEmpty()) {
                        item(key = "vendor_unified_purchased_card") {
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
                                            text = "في القفة عند ${selectedVendor.name} (${CurrencyFormatter.formatItemsCount(purchasedItems.size)}):",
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

                                    purchasedItems.forEachIndexed { index, item ->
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
                                            unitSuffixOverride = if (item.purchaseMode == "COUNT") noteIntent.unitSuffix else null
                                        )

                                        PurchasedMarketItemRow(
                                            item = item,
                                            priceEvaluation = paidEvaluation,
                                            showRial = uiState.appSettings.showRial,
                                            showPriceTrendBadge = uiState.appSettings.showPriceTrendBadges,
                                            onEditPricing = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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

            // 5. Slimmer Floating Bottom Vendor Payment Bar
            if (selectedVendor != null && (purchasedItems.isNotEmpty() || currentVendorConfirmedPayment != null)) {
                val isConfirmedPaymentOutOfSync = currentVendorConfirmedPayment != null &&
                    abs(currentVendorConfirmedPayment.calculatedTotalDirhams - currentVendorCalculatedTotalDirhams) > 0.009
                val displayedTotalDirhams = if (isConfirmedPaymentOutOfSync) {
                    currentVendorCalculatedTotalDirhams
                } else {
                    currentVendorConfirmedPayment?.actualPaidDirhams ?: currentVendorCalculatedTotalDirhams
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
                            if (isConfirmedPaymentOutOfSync && currentVendorConfirmedPayment != null) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(9.dp))
                                        .clickable { showConfirmVendorPayment = true }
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
                                            text = "تغير مجموع القفة إلى ${CurrencyFormatter.formatDirhams(currentVendorCalculatedTotalDirhams)} بعد تأكيد (${CurrencyFormatter.formatDirhams(currentVendorConfirmedPayment.actualPaidDirhams)})",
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
                                            text = "في القفة: ${purchasedItems.size} من ${CurrencyFormatter.formatItemsCount(currentVendorItems.size)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.testTag("vendor_basket_counter_text")
                                        )
                                        Text(
                                            text = when {
                                                isConfirmedPaymentOutOfSync -> "تغيرت القفة — حدّث الدفع المؤكد"
                                                currentVendorConfirmedPayment != null -> {
                                                    if (currentVendorConfirmedPayment.forgivenDiscountDirhams > 0.0) {
                                                        "تم تأكيد الدفع (وفّرت ${CurrencyFormatter.formatDirhams(currentVendorConfirmedPayment.forgivenDiscountDirhams)})"
                                                    } else {
                                                        "تم تأكيد الدفع لهذا البائع"
                                                    }
                                                }
                                                waitingItems.isEmpty() -> "تأكد من أخذ جميع أكياسك (${purchasedItems.size})"
                                                waitingItems.size == 1 -> "بقي غرض واحد لم يُوزن بعد"
                                                else -> "بقي ${CurrencyFormatter.formatItemsCount(waitingItems.size)} لم تُوزن بعد"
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
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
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
                                        showConfirmVendorPayment = true
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 38.dp)
                                        .testTag("open_confirm_vendor_payment_button"),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = when {
                                            isConfirmedPaymentOutOfSync -> MaterialTheme.colorScheme.secondary
                                            currentVendorConfirmedPayment != null -> MaterialTheme.colorScheme.primaryContainer
                                            else -> heroPrimaryContainerColor()
                                        },
                                        contentColor = when {
                                            isConfirmedPaymentOutOfSync -> MaterialTheme.colorScheme.onSecondary
                                            currentVendorConfirmedPayment != null -> MaterialTheme.colorScheme.onPrimaryContainer
                                            else -> heroPrimaryContentColor()
                                        }
                                    ),
                                    border = if (!isConfirmedPaymentOutOfSync && currentVendorConfirmedPayment == null) {
                                        heroPrimaryDarkBorder()
                                    } else {
                                        null
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (currentVendorConfirmedPayment != null && !isConfirmedPaymentOutOfSync) {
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
                                            currentVendorConfirmedPayment != null -> "تعديل الدفع المؤكد"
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
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onResetVendorPaymentAndBasket(selectedVendor, true)
                                        }
                                        .testTag("reset_vendor_payment_bar_button"),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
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
    if (activePricingItem != null && selectedVendor != null) {
        val normalized = CurrencyFormatter.normalizeArabicName(activePricingItem.name)
        val itemHistory = uiState.priceHistory.filter { it.normalizedName == normalized }
        VendorItemPricingSheet(
            item = activePricingItem,
            vendorName = selectedVendor.name,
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

    if (showConfirmVendorPayment && selectedVendor != null) {
        ConfirmVendorPaymentSheet(
            vendor = selectedVendor,
            calculatedItemsTotalDirhams = currentVendorCalculatedTotalDirhams,
            existingPayment = currentVendorConfirmedPayment,
            onConfirmPayment = { calcTotal, actualPaid, forgiven, newPending ->
                onConfirmVendorPayment(
                    selectedVendor,
                    calcTotal,
                    actualPaid,
                    forgiven,
                    newPending
                )
            },
            onResetVendorPayment = {
                onResetVendorPaymentAndBasket(selectedVendor, true)
            },
            onDismiss = { showConfirmVendorPayment = false }
        )
    }

    if (showVendorPendingBalanceSheet && selectedVendor != null) {
        VendorPendingBalanceSheet(
            vendor = selectedVendor,
            onSavePendingBalance = { newPending ->
                onUpdateVendorPendingBalance(selectedVendor, newPending)
            },
            onDismiss = { showVendorPendingBalanceSheet = false }
        )
    }
}

@Composable
private fun WaitingMarketItemRow(
    item: ShoppingItemEntity,
    usualPriceEvaluation: PriceEvaluation,
    explicitMoneyDirhams: Double? = null,
    showRial: Boolean = true,
    showPriceTrendBadge: Boolean = true,
    onOpenPricing: () -> Unit,
    onQuickBuyFixed: (Double) -> Unit = {},
    onEditItem: () -> Unit = {},
    onOpenPriceHistory: () -> Unit,
    onDeleteItem: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val hasQuickBuy = explicitMoneyDirhams != null && explicitMoneyDirhams > 0.0
    val mutedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    val hasUsualPrice = showPriceTrendBadge && usualPriceEvaluation.referenceUsualDirhams > 0.0

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenPricing)
            .padding(vertical = 7.dp)
            .testTag("market_waiting_item_${item.id}"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Right (RTL start): Ring + Item Name + Note / Usual Price Link
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .border(
                        width = 1.8.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape
                    )
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.note.isNotBlank() || hasUsualPrice) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (item.note.isNotBlank()) {
                            Text(
                                text = item.note,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        if (hasUsualPrice) {
                            val rialShort = if (showRial) {
                                " (${CurrencyFormatter.formatRials(usualPriceEvaluation.referenceUsualDirhams)})"
                            } else {
                                ""
                            }
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable(onClick = onOpenPriceHistory)
                                    .testTag("open_item_price_history_${item.id}"),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(
                                    alpha = if (isDark) 0.55f else 0.72f
                                ),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.History,
                                        contentDescription = "سجل الأثمنة",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "${usualPriceEvaluation.badgeLabel}$rialShort",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Left (RTL end): Inline Quick Buy / Calculate + Compact Edit & Delete Icons
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (hasQuickBuy && explicitMoneyDirhams != null) {
                Surface(
                    modifier = Modifier
                        .heightIn(min = 34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onQuickBuyFixed(explicitMoneyDirhams) }
                        .testTag("market_quick_buy_fixed_${item.id}"),
                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = if (isDark) 0.22f else 0.14f),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.tertiary.copy(alpha = if (isDark) 0.45f else 0.35f)
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = "شراء سريع بـ ${CurrencyFormatter.formatDirhams(explicitMoneyDirhams)}",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${CurrencyFormatter.formatAmountPlain(explicitMoneyDirhams)} د.م",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable(onClick = onOpenPricing),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.45f else 0.55f),
                    shape = RoundedCornerShape(9.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Calculate,
                            contentDescription = "احسب الثمن",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            } else {
                Surface(
                    modifier = Modifier
                        .heightIn(min = 34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenPricing),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.18f else 0.09f),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.40f else 0.28f)
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Calculate,
                            contentDescription = "احسب الثمن",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "احسب",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            IconButton(
                onClick = onEditItem,
                modifier = Modifier
                    .size(32.dp)
                    .testTag("market_edit_waiting_item_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "تعديل ${item.name} أو نقله لبائع آخر",
                    tint = mutedIconColor,
                    modifier = Modifier.size(16.dp)
                )
            }

            IconButton(
                onClick = onDeleteItem,
                modifier = Modifier
                    .size(32.dp)
                    .testTag("market_delete_waiting_item_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.RemoveCircleOutline,
                    contentDescription = "إزالة ${item.name} من القائمة",
                    tint = mutedIconColor,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PurchasedMarketItemRow(
    item: ShoppingItemEntity,
    priceEvaluation: PriceEvaluation,
    showRial: Boolean = true,
    showPriceTrendBadge: Boolean = true,
    onEditPricing: () -> Unit,
    onEditItemDetails: () -> Unit = {},
    onOpenPriceHistory: () -> Unit,
    onUnmarkPurchased: () -> Unit
) {
    val calmChipBorder = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.72f))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEditPricing)
            .padding(vertical = 8.dp)
            .testTag("market_purchased_item_${item.id}"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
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
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "تم الشراء",
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        if (showPriceTrendBadge) {
                            Box(modifier = Modifier.align(Alignment.CenterVertically)) {
                                PriceTrendBadge(
                                    evaluation = priceEvaluation,
                                    onClick = onOpenPriceHistory
                                )
                            }
                        }
                    }
                    Text(
                        text = CurrencyFormatter.formatPurchaseDetails(item),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = CurrencyFormatter.formatDirhams(item.totalDirhams),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
                if (showRial) {
                    Text(
                        text = CurrencyFormatter.formatRials(item.totalDirhams),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                modifier = Modifier
                    .heightIn(min = 28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenPriceHistory),
                color = MaterialTheme.colorScheme.surface,
                border = calmChipBorder,
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = "سجل الأثمنة",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "السجل",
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
                    .heightIn(min = 28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onEditItemDetails),
                color = MaterialTheme.colorScheme.surface,
                border = calmChipBorder,
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Storefront,
                        contentDescription = "تعديل الغرض أو البائع",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "نقل/تعديل",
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
                    .heightIn(min = 28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onEditPricing),
                color = MaterialTheme.colorScheme.surface,
                border = calmChipBorder,
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "تعديل السعر",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "تعديل الحساب",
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
                    .heightIn(min = 28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onUnmarkPurchased)
                    .testTag("unmark_purchased_${item.id}"),
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.06f),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.28f)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Replay,
                        contentDescription = "إرجاع للانتظار",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "إرجاع للانتظار",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}
