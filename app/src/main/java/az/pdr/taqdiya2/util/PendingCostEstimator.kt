package az.pdr.taqdiya2.util

import az.pdr.taqdiya2.data.local.AppSettingsEntity
import az.pdr.taqdiya2.data.local.DictionaryItemEntity
import az.pdr.taqdiya2.data.local.PriceHistoryEntity
import az.pdr.taqdiya2.data.local.ShoppingItemEntity

enum class EstimateSource {
    EXPLICIT_NOTE,
    PRICE_HISTORY,
    DICTIONARY_LAST_PRICE,
    ITEM_UNIT_PRICE,
    NONE
}

data class ItemCostEstimate(
    val itemId: Long,
    val estimatedDirhams: Double?,
    val source: EstimateSource
)

data class PendingRoundEstimate(
    val totalEstimatedDirhams: Double,
    val pricedItemsCount: Int,
    val totalPendingItemsCount: Int,
    val itemEstimates: Map<Long, ItemCostEstimate>
) {
    val isPartial: Boolean
        get() = pricedItemsCount in 1 until totalPendingItemsCount

    val hasAnyEstimate: Boolean
        get() = pricedItemsCount > 0 && totalEstimatedDirhams > 0.0
}

object PendingCostEstimator {

    fun estimateItemCost(
        item: ShoppingItemEntity,
        priceHistoryByNorm: Map<String, List<PriceHistoryEntity>>,
        dictionaryByNorm: Map<String, DictionaryItemEntity>,
        settings: AppSettingsEntity = CurrencyFormatter.currentNoteMappingSettings
    ): ItemCostEstimate {
        val intent = CurrencyFormatter.parseShoppingNoteIntent(
            itemName = item.name,
            note = item.note,
            fallbackPurchaseMode = item.purchaseMode,
            settings = settings
        )

        // 1. Explicit money written in note ("5 دراهم", "100 ريال", "درهمين")
        val explicitMoney = intent.explicitMoneyDirhams
        if (explicitMoney != null && explicitMoney > 0.0) {
            return ItemCostEstimate(
                itemId = item.id,
                estimatedDirhams = CurrencyFormatter.roundMoney(explicitMoney),
                source = EstimateSource.EXPLICIT_NOTE
            )
        }

        val normName = CurrencyFormatter.normalizeArabicName(item.name)
        val historyForName = priceHistoryByNorm[normName].orEmpty()
            .filter { it.unitPriceDirhams > 0.0 }
            .sortedByDescending { it.recordedAt }

        val dictItem = dictionaryByNorm[normName]
        val hasExplicitQty = intent.explicitWeightKg != null || intent.explicitCount != null

        // 2. Price history matching inferred purchase mode (preferring same vendor)
        val comparableHistory = historyForName.filter { it.purchaseMode == intent.inferredMode }
        val preferredComparable = comparableHistory.firstOrNull { it.vendorId == item.vendorId }
            ?: comparableHistory.firstOrNull()

        if (preferredComparable != null) {
            val est = when (intent.inferredMode) {
                "FIXED" -> preferredComparable.totalPaidDirhams.takeIf { it > 0.0 }
                    ?: preferredComparable.unitPriceDirhams
                "WEIGHT" -> {
                    val kg = intent.explicitWeightKg ?: item.quantity.takeIf { it > 0.0 } ?: 1.0
                    kg * preferredComparable.unitPriceDirhams
                }
                "COUNT" -> {
                    val count = (intent.explicitCount?.toDouble()) ?: item.quantity.takeIf { it > 0.0 } ?: 1.0
                    count * preferredComparable.unitPriceDirhams
                }
                else -> preferredComparable.unitPriceDirhams
            }
            return ItemCostEstimate(
                itemId = item.id,
                estimatedDirhams = CurrencyFormatter.roundMoney(est),
                source = EstimateSource.PRICE_HISTORY
            )
        }

        // 3. Any price history record for this item (even if recorded in another mode)
        val latestAnyMode = historyForName.firstOrNull { it.vendorId == item.vendorId }
            ?: historyForName.firstOrNull()
        if (latestAnyMode != null) {
            val est = when {
                latestAnyMode.purchaseMode == "FIXED" && !hasExplicitQty ->
                    latestAnyMode.totalPaidDirhams.takeIf { it > 0.0 } ?: latestAnyMode.unitPriceDirhams
                latestAnyMode.purchaseMode == "WEIGHT" && intent.explicitWeightKg != null ->
                    intent.explicitWeightKg * latestAnyMode.unitPriceDirhams
                latestAnyMode.purchaseMode == "COUNT" && intent.explicitCount != null ->
                    intent.explicitCount.toDouble() * latestAnyMode.unitPriceDirhams
                else ->
                    latestAnyMode.totalPaidDirhams.takeIf { it > 0.0 } ?: latestAnyMode.unitPriceDirhams
            }
            return ItemCostEstimate(
                itemId = item.id,
                estimatedDirhams = CurrencyFormatter.roundMoney(est),
                source = EstimateSource.PRICE_HISTORY
            )
        }

        // 4. Item's own preset unit price or dictionary's remembered last price
        val itemPresetPrice = item.unitPriceDirhams.takeIf { it > 0.0 }
        val dictLastPrice = dictItem?.lastPriceDirhams?.takeIf { it > 0.0 }
        val fallbackRef = itemPresetPrice ?: dictLastPrice
        if (fallbackRef != null && fallbackRef > 0.0) {
            val est = when (intent.inferredMode) {
                "FIXED" -> fallbackRef
                "WEIGHT" -> {
                    val kg = intent.explicitWeightKg ?: item.quantity.takeIf { it > 0.0 } ?: 1.0
                    kg * fallbackRef
                }
                "COUNT" -> {
                    val count = (intent.explicitCount?.toDouble()) ?: item.quantity.takeIf { it > 0.0 } ?: 1.0
                    count * fallbackRef
                }
                else -> fallbackRef
            }
            return ItemCostEstimate(
                itemId = item.id,
                estimatedDirhams = CurrencyFormatter.roundMoney(est),
                source = if (itemPresetPrice != null) EstimateSource.ITEM_UNIT_PRICE else EstimateSource.DICTIONARY_LAST_PRICE
            )
        }

        return ItemCostEstimate(
            itemId = item.id,
            estimatedDirhams = null,
            source = EstimateSource.NONE
        )
    }

    fun estimatePendingRound(
        pendingItems: List<ShoppingItemEntity>,
        priceHistory: List<PriceHistoryEntity>,
        dictionaryItems: List<DictionaryItemEntity>,
        settings: AppSettingsEntity = CurrencyFormatter.currentNoteMappingSettings
    ): PendingRoundEstimate {
        if (pendingItems.isEmpty()) {
            return PendingRoundEstimate(
                totalEstimatedDirhams = 0.0,
                pricedItemsCount = 0,
                totalPendingItemsCount = 0,
                itemEstimates = emptyMap()
            )
        }

        val priceHistoryByNorm = priceHistory.groupBy {
            it.normalizedName.ifBlank { CurrencyFormatter.normalizeArabicName(it.itemName) }
        }
        val dictionaryByNorm = dictionaryItems.associateBy {
            it.normalizedName.ifBlank { CurrencyFormatter.normalizeArabicName(it.name) }
        }

        val estimatesMap = LinkedHashMap<Long, ItemCostEstimate>(pendingItems.size)
        var total = 0.0
        var pricedCount = 0

        for (item in pendingItems) {
            val estimate = estimateItemCost(
                item = item,
                priceHistoryByNorm = priceHistoryByNorm,
                dictionaryByNorm = dictionaryByNorm,
                settings = settings
            )
            estimatesMap[item.id] = estimate
            val valDh = estimate.estimatedDirhams
            if (valDh != null && valDh > 0.0) {
                total += valDh
                pricedCount++
            }
        }

        return PendingRoundEstimate(
            totalEstimatedDirhams = CurrencyFormatter.roundMoney(total),
            pricedItemsCount = pricedCount,
            totalPendingItemsCount = pendingItems.size,
            itemEstimates = estimatesMap
        )
    }
}
