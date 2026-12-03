package az.pdr.taqdiya2.widget

import android.content.Context
import az.pdr.taqdiya2.data.local.AppDatabase
import az.pdr.taqdiya2.data.local.AppSettingsEntity
import az.pdr.taqdiya2.data.local.DictionaryItemEntity
import az.pdr.taqdiya2.data.local.ShoppingItemEntity
import az.pdr.taqdiya2.data.local.VendorEntity
import az.pdr.taqdiya2.data.repository.TaqdiyaRepository
import az.pdr.taqdiya2.util.CurrencyFormatter

data class WidgetMissingItem(
    val id: Long,
    val name: String,
    val note: String,
    val vendorId: Long,
    val vendorName: String
)

data class WidgetQuickDictChip(
    val dictId: Long,
    val name: String,
    val isInActiveMissingList: Boolean
)

data class WidgetSnapshot(
    val settings: AppSettingsEntity,
    val initialPocketDirhams: Double,
    val totalSpentDirhams: Double,
    val remainingDirhams: Double,
    val spentRatio: Float,
    val missingItems: List<WidgetMissingItem>,
    val purchasedCount: Int,
    val quickDictChips: List<WidgetQuickDictChip>,
    val vendorsWithPendingBalance: List<VendorEntity>,
    val netVendorBalanceDirhams: Double
)

object WidgetDataHelper {

    suspend fun loadSnapshot(context: Context): WidgetSnapshot {
        val dao = AppDatabase.getInstance(context.applicationContext).taqdiyaDao()
        val settings = dao.getAppSettingsOnce() ?: AppSettingsEntity()
        val activeRound = dao.getActiveRoundOnce()
        val vendors = dao.getActiveVendorsOnce()
        val vendorMap = vendors.associateBy { it.id }

        val initialPocket = CurrencyFormatter.roundMoney(activeRound?.initialPocketDirhams ?: 0.0)
        val roundItems = if (activeRound != null) {
            dao.getItemsForRoundOnce(activeRound.id)
        } else {
            emptyList()
        }
        val allPayments = if (activeRound != null) {
            dao.getAllVendorPaymentsForBackup().filter { it.roundId == activeRound.id }
        } else {
            emptyList()
        }
        val allExpenses = if (activeRound != null) {
            dao.getAllPassingExpensesForBackup().filter { it.roundId == activeRound.id && !it.isDeleted }
        } else {
            emptyList()
        }

        val activeItems = roundItems.filter { !it.isDeleted }
        val purchasedItems = activeItems.filter { it.isPurchased }
        val paymentsByVendor = allPayments.associateBy { it.vendorId }
        val involvedVendorIds = (purchasedItems.map { it.vendorId } + paymentsByVendor.keys).toSet()
        val vendorSpent = involvedVendorIds.sumOf { vId ->
            paymentsByVendor[vId]?.actualPaidDirhams
                ?: purchasedItems.filter { it.vendorId == vId }.sumOf { it.totalDirhams }
        }
        val passingSpent = allExpenses.sumOf { it.amountDirhams }
        val totalSpent = CurrencyFormatter.roundMoney(vendorSpent + passingSpent)
        val remainingDirhams = CurrencyFormatter.roundMoney((initialPocket - totalSpent).coerceAtLeast(0.0))
        val spentRatio = if (initialPocket > 0.0) {
            (totalSpent / initialPocket).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }

        val missingItems = activeItems
            .filter { !it.isPurchased }
            .sortedByDescending { it.createdAt }
            .map { item ->
                WidgetMissingItem(
                    id = item.id,
                    name = item.name,
                    note = item.note,
                    vendorId = item.vendorId,
                    vendorName = vendorMap[item.vendorId]?.name ?: "البائع"
                )
            }

        val activeMissingNormNames = missingItems
            .map { CurrencyFormatter.normalizeArabicName(it.name) }
            .toSet()

        val topDictItems: List<DictionaryItemEntity> = dao.getDictionaryItemsOnce().take(6)
        val quickChips = topDictItems.map { dict ->
            WidgetQuickDictChip(
                dictId = dict.id,
                name = dict.name,
                isInActiveMissingList = dict.normalizedName in activeMissingNormNames
            )
        }

        val vendorsPending = vendors
            .filter { kotlin.math.abs(it.pendingBalanceDirhams) >= 0.01 }
            .sortedByDescending { kotlin.math.abs(it.pendingBalanceDirhams) }
        val netVendorBalance = CurrencyFormatter.roundMoney(vendorsPending.sumOf { it.pendingBalanceDirhams })

        return WidgetSnapshot(
            settings = settings,
            initialPocketDirhams = initialPocket,
            totalSpentDirhams = totalSpent,
            remainingDirhams = remainingDirhams,
            spentRatio = spentRatio,
            missingItems = missingItems,
            purchasedCount = purchasedItems.size,
            quickDictChips = quickChips,
            vendorsWithPendingBalance = vendorsPending,
            netVendorBalanceDirhams = netVendorBalance
        )
    }

    fun formatPocketPrimary(snapshot: WidgetSnapshot): String {
        val settings = snapshot.settings
        if (settings.privacyMaskAmounts) {
            return "*** درهم"
        }
        if (snapshot.initialPocketDirhams <= 0.0 && snapshot.totalSpentDirhams <= 0.0) {
            return "0 درهم"
        }
        return "${CurrencyFormatter.formatAmountPlain(snapshot.remainingDirhams)} درهم"
    }

    fun formatPocketRialOrHint(snapshot: WidgetSnapshot): String {
        val settings = snapshot.settings
        if (settings.privacyMaskAmounts) {
            return if (settings.showRial) "(*** ريال)" else "مخفي للخصوصية"
        }
        if (snapshot.initialPocketDirhams <= 0.0 && snapshot.totalSpentDirhams <= 0.0) {
            return "اضغط لتحديد ميزانية الجيب"
        }
        return if (settings.showRial) {
            val rials = CurrencyFormatter.dirhamsToRials(snapshot.remainingDirhams)
            "$rials ريال"
        } else {
            val spentStr = CurrencyFormatter.formatAmountPlain(snapshot.totalSpentDirhams)
            "المصروف: $spentStr درهم"
        }
    }

    suspend fun togglePrivacyMaskFromWidget(context: Context) {
        val appContext = context.applicationContext
        val dao = AppDatabase.getInstance(appContext).taqdiyaDao()
        val repo = TaqdiyaRepository(dao)
        val current = dao.getAppSettingsOnce() ?: AppSettingsEntity()
        // Security: if PIN is enabled and amounts are currently masked, require opening the app to unmask
        if (current.pinCode.isNotBlank() && current.privacyMaskAmounts) {
            val openIntent = WidgetContracts.createOpenAppIntent(appContext, WidgetContracts.DEST_HOME_PREP)
            appContext.startActivity(openIntent)
            return
        }
        val updated = repo.updateAppSettings { it.copy(privacyMaskAmounts = !it.privacyMaskAmounts) }
        CurrencyFormatter.privacyMaskState = updated.privacyMaskAmounts
        CurrencyFormatter.privacyMaskPocketOnlyState = updated.privacyMaskPocketOnly
        appContext.getSharedPreferences("taqdiya_boot_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("privacyMaskAmounts", updated.privacyMaskAmounts)
            .apply()
        WidgetContracts.requestAllWidgetsUpdate(appContext)
    }

    suspend fun toggleDictItemFromWidget(context: Context, dictItemId: Long) {
        if (dictItemId <= 0L) return
        val appContext = context.applicationContext
        val dao = AppDatabase.getInstance(appContext).taqdiyaDao()
        val repo = TaqdiyaRepository(dao)
        repo.ensureInitialized()

        val activeRound = dao.getActiveRoundOnce() ?: return
        val dictItem = dao.getDictionaryItemById(dictItemId) ?: return
        val vendors = dao.getActiveVendorsOnce()
        val itemsInRound: List<ShoppingItemEntity> = dao.getItemsForRoundOnce(activeRound.id)
        val matchingMissing = itemsInRound.filter {
            !it.isDeleted && !it.isPurchased &&
                CurrencyFormatter.normalizeArabicName(it.name) == dictItem.normalizedName
        }

        if (matchingMissing.isNotEmpty()) {
            matchingMissing.forEach { repo.permanentlyDeleteShoppingItem(it.id) }
        } else {
            val targetVendorId = vendors.firstOrNull { it.id == dictItem.defaultVendorId }?.id
                ?: vendors.firstOrNull()?.id
                ?: return
            repo.addShoppingItemAndLearn(
                roundId = activeRound.id,
                name = dictItem.name,
                note = dictItem.defaultNote,
                vendorId = targetVendorId
            )
        }
        WidgetContracts.requestAllWidgetsUpdate(appContext)
    }
}
