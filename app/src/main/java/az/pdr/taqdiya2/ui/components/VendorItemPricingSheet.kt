package az.pdr.taqdiya2.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import az.pdr.taqdiya2.data.local.AppSettingsEntity
import az.pdr.taqdiya2.data.local.PriceHistoryEntity
import az.pdr.taqdiya2.data.local.ShoppingItemEntity
import az.pdr.taqdiya2.ui.theme.LocalIsDarkTheme
import az.pdr.taqdiya2.ui.theme.LocalReduceMotion
import az.pdr.taqdiya2.ui.theme.ambientCardBorder
import az.pdr.taqdiya2.ui.theme.heroPrimaryContainerColor
import az.pdr.taqdiya2.ui.theme.heroPrimaryContentColor
import az.pdr.taqdiya2.ui.theme.tactilePressScale
import az.pdr.taqdiya2.util.CurrencyFormatter
import az.pdr.taqdiya2.util.PriceTrendAnalyzer
import kotlin.math.abs
import kotlin.math.roundToLong

private enum class ActiveNumpadField {
    PRICE,
    FREE_WEIGHT,
    COUNT_QTY
}

internal fun shouldShowCleaningFee(vendorName: String, itemName: String): Boolean {
    val combined = "${CurrencyFormatter.normalizeArabicName(vendorName)} ${CurrencyFormatter.normalizeArabicName(itemName)}"
    val fishAndPoultryKeywords = listOf(
        "سمك", "حوت", "سردين", "شطون", "ميرنا", "صول", "كروفيت", "كلمار", "قمرون", "فرخ", "بواجو", "شرغو", "كابايلا", "درعي", "باجو",
        "دجاج", "بيبي", "ديك رومي", "لداند", "حمام", "سمان", "ارنب", "قنيه", "قنية"
    )
    return fishAndPoultryKeywords.any { keyword -> combined.contains(keyword) }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VendorItemPricingSheet(
    item: ShoppingItemEntity,
    vendorName: String,
    itemPriceHistory: List<PriceHistoryEntity>,
    fallbackLastPriceDirhams: Double,
    appSettings: AppSettingsEntity = AppSettingsEntity(),
    onOpenPriceHistory: () -> Unit,
    onOpenMarketCalculatorSettings: (() -> Unit)? = null,
    onOpenMoveVendor: (() -> Unit)? = null,
    onConfirmPurchase: (
        purchaseMode: String,
        unitPriceDirhams: Double,
        quantity: Double,
        cleaningFeeDirhams: Double,
        totalDirhams: Double
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptic = LocalHapticFeedback.current
    val isDark = LocalIsDarkTheme.current
    val reduceMotion = LocalReduceMotion.current

    val fallbackMode = appSettings.defaultPricingTab.let {
        if (it == "WEIGHT" || it == "FIXED" || it == "COUNT") it else "WEIGHT"
    }
    val noteIntent = remember(item, appSettings) {
        CurrencyFormatter.parseShoppingNoteIntent(
            itemName = item.name,
            note = item.note,
            fallbackPurchaseMode = item.purchaseMode.ifBlank { fallbackMode },
            settings = appSettings
        )
    }

    val initialMode = remember(item, noteIntent, itemPriceHistory, fallbackMode) {
        when {
            item.isPurchased -> item.purchaseMode
            noteIntent.explicitMoneyDirhams != null -> "FIXED"
            noteIntent.explicitCount != null -> "COUNT"
            noteIntent.explicitWeightKg != null -> "WEIGHT"
            item.note.isNotBlank() -> noteIntent.inferredMode
            itemPriceHistory.isNotEmpty() -> itemPriceHistory.maxByOrNull { it.recordedAt }?.purchaseMode ?: fallbackMode
            else -> fallbackMode
        }
    }

    val initialQuantity = remember(item, initialMode, noteIntent) {
        if (item.isPurchased && item.quantity > 0.0) {
            item.quantity
        } else if (initialMode == "COUNT") {
            (noteIntent.explicitCount ?: 1).toDouble()
        } else if (initialMode == "WEIGHT") {
            noteIntent.explicitWeightKg ?: 1.0
        } else {
            1.0
        }
    }

    var selectedMode by remember { mutableStateOf(initialMode) }
    var inputInRials by remember { mutableStateOf(appSettings.defaultPricingCurrencyInRials) }

    val initialPriceDirhams = remember(item, initialMode, noteIntent, itemPriceHistory) {
        if (item.isPurchased && item.totalDirhams > 0.0) {
            if (item.purchaseMode == "FIXED") item.totalDirhams else item.unitPriceDirhams
        } else if (initialMode == "FIXED" && noteIntent.explicitMoneyDirhams != null) {
            noteIntent.explicitMoneyDirhams
        } else {
            val modeHistoryPrice = itemPriceHistory
                .filter { it.purchaseMode == initialMode && it.unitPriceDirhams > 0.0 }
                .maxByOrNull { it.recordedAt }
                ?.unitPriceDirhams
            modeHistoryPrice ?: item.unitPriceDirhams
        }
    }

    var priceText by remember {
        mutableStateOf(
            if (initialPriceDirhams > 0.0) {
                if (appSettings.defaultPricingCurrencyInRials) {
                    CurrencyFormatter.dirhamsToRials(initialPriceDirhams).toString()
                } else {
                    CurrencyFormatter.formatAmountPlain(initialPriceDirhams)
                }
            } else {
                "0"
            }
        )
    }
    var replacePriceOnNextTap by remember { mutableStateOf(true) }

    var weightKg by remember { mutableDoubleStateOf(initialQuantity) }
    var freeWeightInGrams by remember { mutableStateOf(false) }
    var freeWeightText by remember {
        mutableStateOf(CurrencyFormatter.formatAmountPlain(initialQuantity))
    }
    var replaceWeightOnNextTap by remember { mutableStateOf(true) }

    var countText by remember {
        mutableStateOf(initialQuantity.roundToLong().coerceAtLeast(1L).toString())
    }
    var replaceCountOnNextTap by remember { mutableStateOf(true) }

    val canHaveCleaningFee = remember(vendorName, item.name, appSettings.showCleaningFeeOption) {
        appSettings.showCleaningFeeOption && shouldShowCleaningFee(vendorName, item.name)
    }

    var cleaningFeeDirhams by remember(canHaveCleaningFee) {
        mutableDoubleStateOf(if (item.isPurchased && canHaveCleaningFee) item.cleaningFeeDirhams else 0.0)
    }

    var activeNumpadField by remember { mutableStateOf(ActiveNumpadField.PRICE) }

    val rawEnteredPrice = priceText.replace(',', '.').toDoubleOrNull() ?: 0.0
    val unitOrFixedPriceDirhams = if (inputInRials) {
        CurrencyFormatter.rialsToDirhams(rawEnteredPrice)
    } else {
        rawEnteredPrice
    }

    val effectiveQuantity = when (selectedMode) {
        "WEIGHT" -> weightKg.coerceAtLeast(0.0)
        "COUNT" -> (countText.toDoubleOrNull() ?: 1.0).coerceAtLeast(1.0)
        else -> 1.0
    }

    val effectiveCleaningFee = if (selectedMode == "WEIGHT" && canHaveCleaningFee) cleaningFeeDirhams else 0.0

    val calculatedTotalDirhams = when (selectedMode) {
        "WEIGHT" -> CurrencyFormatter.roundMoney((unitOrFixedPriceDirhams * effectiveQuantity) + effectiveCleaningFee)
        "FIXED" -> CurrencyFormatter.roundMoney(unitOrFixedPriceDirhams)
        "COUNT" -> CurrencyFormatter.roundMoney(unitOrFixedPriceDirhams * effectiveQuantity)
        else -> 0.0
    }

    fun onNumpadKey(key: String) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        when (activeNumpadField) {
            ActiveNumpadField.PRICE -> {
                if (key == "BACK") {
                    priceText = if (priceText.length <= 1) "0" else priceText.dropLast(1)
                    replacePriceOnNextTap = false
                } else if (key == ".") {
                    if (replacePriceOnNextTap) {
                        priceText = "0."
                        replacePriceOnNextTap = false
                    } else if (!priceText.contains(".")) {
                        priceText += "."
                    }
                } else {
                    if (replacePriceOnNextTap || priceText == "0") {
                        priceText = key
                        replacePriceOnNextTap = false
                    } else if (priceText.length < 7) {
                        priceText += key
                    }
                }
            }

            ActiveNumpadField.FREE_WEIGHT -> {
                if (key == "BACK") {
                    freeWeightText = if (freeWeightText.length <= 1) "0" else freeWeightText.dropLast(1)
                    replaceWeightOnNextTap = false
                } else if (key == ".") {
                    if (!freeWeightInGrams) {
                        if (replaceWeightOnNextTap) {
                            freeWeightText = "0."
                            replaceWeightOnNextTap = false
                        } else if (!freeWeightText.contains(".")) {
                            freeWeightText += "."
                        }
                    }
                } else {
                    if (replaceWeightOnNextTap || freeWeightText == "0") {
                        freeWeightText = key
                        replaceWeightOnNextTap = false
                    } else if (freeWeightText.length < 6) {
                        freeWeightText += key
                    }
                }
                val parsed = freeWeightText.replace(',', '.').toDoubleOrNull() ?: 0.0
                weightKg = if (freeWeightInGrams) parsed / 1000.0 else parsed
            }

            ActiveNumpadField.COUNT_QTY -> {
                if (key == "BACK") {
                    countText = if (countText.length <= 1) "1" else countText.dropLast(1)
                    replaceCountOnNextTap = false
                } else if (key != ".") {
                    if (replaceCountOnNextTap || countText == "0") {
                        countText = key
                        replaceCountOnNextTap = false
                    } else if (countText.length < 4) {
                        countText += key
                    }
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // 1. Clean Two-Part Header (no cramped wrapping)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = if (item.note.isNotBlank()) {
                        "$vendorName • ${item.note}"
                    } else {
                        vendorName
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onOpenMarketCalculatorSettings != null) {
                        IconButton(
                            onClick = onOpenMarketCalculatorSettings,
                            modifier = Modifier
                                .size(40.dp)
                                .tactilePressScale()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.55f else 0.75f))
                                .testTag("open_calculator_settings_from_sheet_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "إعدادات الحاسبة",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(40.dp)
                            .tactilePressScale()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.55f else 0.75f))
                            .testTag("close_pricing_sheet_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "إغلاق",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Quick Utility Strip: Currency Switch + Move Vendor
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .tactilePressScale()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            val currentVal = priceText.replace(',', '.').toDoubleOrNull() ?: 0.0
                            if (!inputInRials) {
                                val rials = CurrencyFormatter.dirhamsToRials(currentVal)
                                priceText = rials.toString()
                                inputInRials = true
                            } else {
                                val dh = CurrencyFormatter.rialsToDirhams(currentVal)
                                priceText = CurrencyFormatter.formatAmountPlain(dh)
                                inputInRials = false
                            }
                            replacePriceOnNextTap = true
                        }
                        .testTag("pricing_currency_toggle"),
                    color = if (inputInRials) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.75f else 0.85f)
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SwapHoriz,
                            contentDescription = "تبديل العملة",
                            tint = if (inputInRials) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (inputInRials) "بالريال" else "بالدرهم",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (inputInRials) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (onOpenMoveVendor != null) {
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .tactilePressScale()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenMoveVendor)
                            .testTag("pricing_sheet_move_vendor_button"),
                        color = MaterialTheme.colorScheme.surface,
                        border = ambientCardBorder(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DriveFileMove,
                                contentDescription = "نقل لبائع آخر",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "نقل لبائع آخر",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2. Calm Segmented Mode Track (WEIGHT | FIXED | COUNT)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.45f else 0.65f),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val modes = listOf(
                        "WEIGHT" to "بالوزن",
                        "FIXED" to "مبلغ مقطوع",
                        "COUNT" to "بالعدد"
                    )
                    modes.forEach { (modeKey, label) ->
                        val isSelected = selectedMode == modeKey
                        val pillBg by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.surface
                            } else {
                                Color.Transparent
                            },
                            animationSpec = tween(durationMillis = if (reduceMotion) 0 else 180),
                            label = "mode_tab_bg_$modeKey"
                        )
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedMode = modeKey
                                    activeNumpadField = ActiveNumpadField.PRICE
                                    replacePriceOnNextTap = true
                                }
                                .testTag("mode_tab_$modeKey"),
                            color = pillBg,
                            border = if (isSelected) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                            } else {
                                null
                            },
                            shadowElevation = if (isSelected) 1.dp else 0.dp,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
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

            Spacer(modifier = Modifier.height(10.dp))

            // 3. Mode-Specific Interactive Controls with smooth mode switch
            val renderModeContent: @Composable (String) -> Unit = { mode ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    when (mode) {
                        "WEIGHT" -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val isPriceFocused = activeNumpadField == ActiveNumpadField.PRICE
                                val priceBoxBg by animateColorAsState(
                                    targetValue = if (isPriceFocused) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.55f else 0.45f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    animationSpec = tween(durationMillis = if (reduceMotion) 0 else 160),
                                    label = "price_box_bg"
                                )
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .tactilePressScale(targetScale = 0.98f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            activeNumpadField = ActiveNumpadField.PRICE
                                            replacePriceOnNextTap = true
                                        }
                                        .testTag("focus_price_per_kilo_box"),
                                    color = priceBoxBg,
                                    border = if (isPriceFocused) {
                                        BorderStroke(1.6.dp, MaterialTheme.colorScheme.primary)
                                    } else {
                                        ambientCardBorder()
                                    },
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "ثمن الكيلو",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = if (inputInRials) "$priceText ريال" else "$priceText درهم",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        if (inputInRials || CurrencyFormatter.showRialState) {
                                            Text(
                                                text = if (inputInRials) {
                                                    "= ${CurrencyFormatter.formatDirhams(unitOrFixedPriceDirhams)}"
                                                } else {
                                                    "= ${CurrencyFormatter.formatRials(unitOrFixedPriceDirhams)}"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                val isWeightFocused = activeNumpadField == ActiveNumpadField.FREE_WEIGHT
                                val weightBoxBg by animateColorAsState(
                                    targetValue = if (isWeightFocused) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.55f else 0.45f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    animationSpec = tween(durationMillis = if (reduceMotion) 0 else 160),
                                    label = "weight_box_bg"
                                )
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .tactilePressScale(targetScale = 0.98f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            activeNumpadField = ActiveNumpadField.FREE_WEIGHT
                                            replaceWeightOnNextTap = true
                                        }
                                        .testTag("focus_free_weight_box"),
                                    color = weightBoxBg,
                                    border = if (isWeightFocused) {
                                        BorderStroke(1.6.dp, MaterialTheme.colorScheme.primary)
                                    } else {
                                        ambientCardBorder()
                                    },
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "الوزن",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = CurrencyFormatter.formatMoroccanWeightLabel(weightKg),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    freeWeightInGrams = !freeWeightInGrams
                                                    activeNumpadField = ActiveNumpadField.FREE_WEIGHT
                                                    freeWeightText = if (freeWeightInGrams) {
                                                        (weightKg * 1000).roundToLong().toString()
                                                    } else {
                                                        CurrencyFormatter.formatAmountPlain(weightKg)
                                                    }
                                                    replaceWeightOnNextTap = true
                                                },
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.6f else 0.75f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.SwapHoriz,
                                                    contentDescription = "تبديل وحدة الوزن",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = if (freeWeightInGrams) "بالغرام" else "بالكيلو",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            val moroccanWeights = listOf(
                                1.0 to "1 كيلو",
                                0.5 to "نص كيلو",
                                0.75 to "3 رابعات",
                                0.25 to "رابعة",
                                0.125 to "نص رابعة",
                                2.0 to "2 كيلو"
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                maxItemsInEachRow = 3
                            ) {
                                moroccanWeights.forEach { (kgVal, label) ->
                                    val isSelected = abs(weightKg - kgVal) < 0.001
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .tactilePressScale()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                weightKg = kgVal
                                                freeWeightInGrams = false
                                                freeWeightText = CurrencyFormatter.formatAmountPlain(kgVal)
                                            }
                                            .testTag("weight_preset_$kgVal"),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.tertiary
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        border = if (isSelected) null else ambientCardBorder(),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.onTertiary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            if (canHaveCleaningFee) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "التنقية:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    val cleaningOptions = remember(appSettings.cleaningFeePresetsCsv) {
                                        listOf(0.0) + CurrencyFormatter.parseMoneyPresetsCsv(
                                            appSettings.cleaningFeePresetsCsv,
                                            listOf(2.0, 3.0, 4.0, 5.0)
                                        )
                                    }
                                    cleaningOptions.forEach { fee ->
                                        val isFeeSelected = abs(cleaningFeeDirhams - fee) < 0.01
                                        Surface(
                                            modifier = Modifier
                                                .height(34.dp)
                                                .tactilePressScale()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    cleaningFeeDirhams = fee
                                                },
                                            color = if (isFeeSelected) {
                                                MaterialTheme.colorScheme.secondary
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                            },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (fee == 0.0) "بدون تنقية" else "+${CurrencyFormatter.formatAmountPlain(fee)} درهم",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (isFeeSelected) {
                                                        MaterialTheme.colorScheme.onSecondary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        "FIXED" -> {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.55f else 0.45f),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "المبلغ المقطوع",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (inputInRials) "$priceText ريال" else "$priceText درهم",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (inputInRials || CurrencyFormatter.showRialState) {
                                        Text(
                                            text = if (inputInRials) {
                                                "= ${CurrencyFormatter.formatDirhams(unitOrFixedPriceDirhams)}"
                                            } else {
                                                "= ${CurrencyFormatter.formatRials(unitOrFixedPriceDirhams)}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            val fixedPresetsDh = remember(appSettings.fixedAmountPresetsCsv) {
                                CurrencyFormatter.parseMoneyPresetsCsv(
                                    appSettings.fixedAmountPresetsCsv,
                                    listOf(1.0, 2.0, 3.0, 5.0, 10.0, 15.0, 20.0, 30.0)
                                )
                            }
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                maxItemsInEachRow = 4
                            ) {
                                fixedPresetsDh.forEach { dhVal ->
                                    val isSelected = abs(unitOrFixedPriceDirhams - dhVal) < 0.01
                                    val dhPlain = CurrencyFormatter.formatAmountPlain(dhVal)
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .tactilePressScale()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                priceText = if (inputInRials) CurrencyFormatter.dirhamsToRials(dhVal).toString() else dhPlain
                                                replacePriceOnNextTap = true
                                            }
                                            .testTag("fixed_preset_$dhPlain"),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.tertiary
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        border = if (isSelected) null else ambientCardBorder(),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = CurrencyFormatter.formatDirhams(dhVal),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.onTertiary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        "COUNT" -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val isPriceFocused = activeNumpadField == ActiveNumpadField.PRICE
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .tactilePressScale(targetScale = 0.98f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            activeNumpadField = ActiveNumpadField.PRICE
                                            replacePriceOnNextTap = true
                                        },
                                    color = if (isPriceFocused) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.55f else 0.45f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    border = if (isPriceFocused) {
                                        BorderStroke(1.6.dp, MaterialTheme.colorScheme.primary)
                                    } else {
                                        ambientCardBorder()
                                    },
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "ثمن ${noteIntent.unitNoun}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (inputInRials) "$priceText ريال" else "$priceText درهم",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                val isCountFocused = activeNumpadField == ActiveNumpadField.COUNT_QTY
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .tactilePressScale(targetScale = 0.98f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            activeNumpadField = ActiveNumpadField.COUNT_QTY
                                            replaceCountOnNextTap = true
                                        },
                                    color = if (isCountFocused) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.55f else 0.45f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    border = if (isCountFocused) {
                                        BorderStroke(1.6.dp, MaterialTheme.colorScheme.primary)
                                    } else {
                                        ambientCardBorder()
                                    },
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 6.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = {
                                                val cur = (countText.toIntOrNull() ?: 1).coerceAtLeast(1)
                                                countText = (cur + 1).toString()
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(Icons.Outlined.Add, contentDescription = "زيادة")
                                        }

                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "العدد",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = countText,
                                                style = MaterialTheme.typography.headlineSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                val cur = (countText.toIntOrNull() ?: 1)
                                                if (cur > 1) countText = (cur - 1).toString()
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(Icons.Outlined.Remove, contentDescription = "نقصان")
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            val isEggLike = item.name.contains("بيض") || item.note.contains("بلاطو") || item.note.contains("بيض")
                            val singularUnit = noteIntent.unitNoun.removePrefix("ال").let {
                                if (it == "حبة/القطعة" || it.isBlank()) "قطعة" else it
                            }
                            val countPresets = if (isEggLike) {
                                listOf(
                                    1 to "بيضة (1)",
                                    2 to "بيضتان (2)",
                                    6 to "6 بيضات",
                                    10 to "10 بيضات",
                                    15 to "15 بيضة",
                                    30 to "بلاطو (30)"
                                )
                            } else {
                                listOf(
                                    1 to "1 $singularUnit",
                                    2 to "2 $singularUnit",
                                    3 to "3 ${noteIntent.unitPluralLabel}",
                                    4 to "4 ${noteIntent.unitPluralLabel}",
                                    6 to "6 ${noteIntent.unitPluralLabel}",
                                    10 to "10 ${noteIntent.unitPluralLabel}"
                                )
                            }
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                maxItemsInEachRow = 3
                            ) {
                                countPresets.forEach { (cnt, label) ->
                                    val isSelected = (countText.toIntOrNull() ?: 0) == cnt
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .tactilePressScale()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                countText = cnt.toString()
                                                replaceCountOnNextTap = true
                                            }
                                            .testTag("count_preset_$cnt"),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.tertiary
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        border = if (isSelected) null else ambientCardBorder(),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.onTertiary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (reduceMotion) {
                renderModeContent(selectedMode)
            } else {
                AnimatedContent(
                    targetState = selectedMode,
                    transitionSpec = {
                        (fadeIn(tween(170, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(170, easing = FastOutSlowInEasing)) { it / 18 }) togetherWith
                            fadeOut(tween(110))
                    },
                    label = "pricing_mode_content"
                ) { targetMode ->
                    renderModeContent(targetMode)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 3.5 Live Price Trend Indicator Banner (only when user has history or enabled)
            val livePriceEvaluation = remember(
                unitOrFixedPriceDirhams,
                selectedMode,
                itemPriceHistory,
                item.id,
                fallbackLastPriceDirhams,
                noteIntent,
                appSettings.priceTrendThresholdPercent,
                appSettings.priceTrendUseLastAsBaseline
            ) {
                PriceTrendAnalyzer.evaluateItemPrice(
                    currentUnitPriceDirhams = unitOrFixedPriceDirhams,
                    purchaseMode = selectedMode,
                    itemHistory = itemPriceHistory,
                    excludeShoppingItemId = if (item.isPurchased) item.id else null,
                    fallbackLastPriceDirhams = fallbackLastPriceDirhams,
                    unitSuffixOverride = if (selectedMode == "COUNT") noteIntent.unitSuffix else null,
                    thresholdPercent = appSettings.priceTrendThresholdPercent,
                    useLastAsBaseline = appSettings.priceTrendUseLastAsBaseline
                )
            }

            if (appSettings.showPriceTrendBadges) {
                PriceIndicatorBanner(
                    evaluation = livePriceEvaluation,
                    onOpenHistoryClick = onOpenPriceHistory
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            // 4. Built-in Calm Tactile Numpad
            val numpadRows = listOf(
                listOf("7", "8", "9"),
                listOf("4", "5", "6"),
                listOf("1", "2", "3"),
                listOf(".", "0", "BACK")
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                numpadRows.forEach { rowKeys ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowKeys.forEach { key ->
                            val isBackKey = key == "BACK"
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .tactilePressScale(targetScale = 0.94f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onNumpadKey(key) }
                                    .testTag("pricing_numpad_$key"),
                                color = if (isBackKey) {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.7f else 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = if (isBackKey) null else ambientCardBorder(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isBackKey) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.Backspace,
                                            contentDescription = "مسح",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        Text(
                                            text = key,
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 5. Clean Summary + Confirm CTA
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.75f else 0.85f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "المجموع",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = CurrencyFormatter.formatDirhams(calculatedTotalDirhams),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (CurrencyFormatter.showRialState || inputInRials) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = CurrencyFormatter.formatRials(calculatedTotalDirhams),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onConfirmPurchase(
                                selectedMode,
                                unitOrFixedPriceDirhams,
                                effectiveQuantity,
                                effectiveCleaningFee,
                                calculatedTotalDirhams
                            )
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = heroPrimaryContainerColor(),
                            contentColor = heroPrimaryContentColor()
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tactilePressScale()
                            .testTag("confirm_item_purchase_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = "تأكيد الشراء",
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "وضع في القفة",
                            style = MaterialTheme.typography.titleSmall,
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
