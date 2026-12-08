package az.pdr.taqdiya2.data.repository

import az.pdr.taqdiya2.data.local.AppSettingsEntity
import az.pdr.taqdiya2.data.local.DictionaryItemEntity
import az.pdr.taqdiya2.data.local.PassingExpenseEntity
import az.pdr.taqdiya2.data.local.PriceHistoryEntity
import az.pdr.taqdiya2.data.local.RecurringItemEntity
import az.pdr.taqdiya2.data.local.ShoppingItemEntity
import az.pdr.taqdiya2.data.local.ShoppingRoundEntity
import az.pdr.taqdiya2.data.local.TaqdiyaDao
import az.pdr.taqdiya2.data.local.VendorEntity
import az.pdr.taqdiya2.data.local.VendorPaymentEntity
import az.pdr.taqdiya2.util.AppThemeCatalog
import az.pdr.taqdiya2.util.BackupManager
import az.pdr.taqdiya2.util.CurrencyFormatter
import az.pdr.taqdiya2.util.FullBackupPayload
import az.pdr.taqdiya2.util.PinSecurityUtil
import az.pdr.taqdiya2.util.RecurrenceHelper
import kotlinx.coroutines.flow.Flow

data class AddOrMergeItemResult(
    val item: ShoppingItemEntity,
    val wasMergedWithExisting: Boolean,
    val previousSnapshot: ShoppingItemEntity? = null
)

data class BatchImportEntry(
    val name: String,
    val note: String,
    val vendorId: Long,
    val fallbackPurchaseMode: String = "WEIGHT"
)

data class BatchImportResult(
    val createdItems: List<ShoppingItemEntity>,
    val updatedPreviousSnapshots: List<ShoppingItemEntity>,
    val skippedDuplicatesCount: Int
)

class TaqdiyaRepository(
    private val dao: TaqdiyaDao,
    private val onAutoBackupSnapshot: (suspend (String) -> Unit)? = null
) {

    val activeVendors: Flow<List<VendorEntity>> = dao.observeActiveVendors()
    val activeRound: Flow<ShoppingRoundEntity?> = dao.observeActiveRound()
    val archivedRounds: Flow<List<ShoppingRoundEntity>> = dao.observeArchivedRounds()
    val allActiveItems: Flow<List<ShoppingItemEntity>> = dao.observeAllActiveItems()
    val allVendorPayments: Flow<List<VendorPaymentEntity>> = dao.observeAllVendorPayments()
    val allPassingExpenses: Flow<List<PassingExpenseEntity>> = dao.observeAllActivePassingExpenses()
    val dictionaryItems: Flow<List<DictionaryItemEntity>> = dao.observeDictionaryItems()
    val allPriceHistory: Flow<List<PriceHistoryEntity>> = dao.observeAllPriceHistory()
    val appSettings: Flow<AppSettingsEntity?> = dao.observeAppSettings()
    val deletedShoppingItems: Flow<List<ShoppingItemEntity>> = dao.observeDeletedShoppingItems()
    val deletedPassingExpenses: Flow<List<PassingExpenseEntity>> = dao.observeDeletedPassingExpenses()
    val deletedVendors: Flow<List<VendorEntity>> = dao.observeDeletedVendors()
    val recurringItems: Flow<List<RecurringItemEntity>> = dao.observeRecurringItems()

    private data class SeedDictEntry(
        val name: String,
        val vendorId: Long,
        val usageCount: Int,
        val referencePriceDh: Double,
        val mode: String = "WEIGHT",
        val secondaryVendorIds: List<Long> = emptyList()
    )

    suspend fun ensureInitialized() {
        // Initialize default AppSettings if not present, and migrate any plain-text PIN or legacy CUSTOM font key
        val existingSettings = dao.getAppSettingsOnce()
        if (existingSettings == null) {
            dao.upsertAppSettings(AppSettingsEntity())
        } else {
            val normalizedPin = PinSecurityUtil.normalizeForStorage(existingSettings.pinCode)
            val normalizedFont = if (existingSettings.fontFamilyKey == "CUSTOM") "IBM_PLEX" else existingSettings.fontFamilyKey
            val normalizedPalette = AppThemeCatalog.normalizePalette(existingSettings.colorPalette)
            val normalizedAnim = if (existingSettings.animationMode == "OFF") "OFF" else "LIGHT"
            if (
                normalizedPin != existingSettings.pinCode ||
                normalizedFont != existingSettings.fontFamilyKey ||
                normalizedPalette != existingSettings.colorPalette ||
                normalizedAnim != existingSettings.animationMode
            ) {
                dao.upsertAppSettings(
                    existingSettings.copy(
                        pinCode = normalizedPin,
                        fontFamilyKey = normalizedFont,
                        colorPalette = normalizedPalette,
                        animationMode = normalizedAnim,
                        customFontRegularName = "",
                        customFontMediumName = "",
                        customFontBoldName = ""
                    )
                )
            }
        }

        val retentionDays = (dao.getAppSettingsOnce()?.trashRetentionDays ?: 30).coerceIn(7, 90).toLong()
        purgeExpiredTrashOlderThanDays(retentionDays.toInt())
        val count = dao.getVendorCount()
        if (count == 0) {
            val defaultVendors = listOf(
                VendorEntity(
                    name = "العطار / مول الحانوت",
                    specialty = "القطاني كاللوبيا والعدس، التوابل، وأغراض المائدة",
                    iconKey = "store",
                    sortOrder = 1
                ),
                VendorEntity(
                    name = "مول الخضرة",
                    specialty = "الخضر، الربيع، النعناع، والطماطم",
                    iconKey = "eco",
                    sortOrder = 2
                ),
                VendorEntity(
                    name = "مول الفواكه",
                    specialty = "الديسير والفواكه الموسمية",
                    iconKey = "nutrition",
                    sortOrder = 3
                ),
                VendorEntity(
                    name = "الكزار ومول الدجاج والبيض",
                    specialty = "اللحوم، الدجاج، والبيض",
                    iconKey = "set_meal",
                    sortOrder = 4
                ),
                VendorEntity(
                    name = "الدروݣري ومواد النظافة",
                    specialty = "مواد التنظيف ومستلزمات الصيانة المنزلية",
                    iconKey = "cleaning",
                    sortOrder = 5
                ),
                VendorEntity(
                    name = "مول الدوزان",
                    specialty = "البراغي، المقص، الأدوات، ولوازم السوق الأسبوعي",
                    iconKey = "handyman",
                    sortOrder = 6
                ),
                VendorEntity(
                    name = "مول المواعن",
                    specialty = "أواني ومستلزمات المطبخ",
                    iconKey = "kitchen",
                    sortOrder = 7
                ),
                VendorEntity(
                    name = "مول الحوايج",
                    specialty = "الملابس والأنسجة في السوق",
                    iconKey = "checkroom",
                    sortOrder = 8
                )
            )
            val insertedIds = dao.insertVendors(defaultVendors)
            val attarId = insertedIds.getOrElse(0) { 1L }
            val khodraId = insertedIds.getOrElse(1) { 2L }
            val fawakihId = insertedIds.getOrElse(2) { 3L }
            val gazzarId = insertedIds.getOrElse(3) { 4L }
            val drogriId = insertedIds.getOrElse(4) { 5L }
            val dozanId = insertedIds.getOrElse(5) { 6L }
            val mwaenId = insertedIds.getOrElse(6) { 7L }

            val seedEntries = listOf(
                // الخضرة
                SeedDictEntry("مطيشة", khodraId, 12, 6.0, "WEIGHT"),
                SeedDictEntry("بطاطا", khodraId, 12, 5.0, "WEIGHT"),
                SeedDictEntry("بصلة", khodraId, 11, 5.0, "WEIGHT"),
                SeedDictEntry("ربيع ونعناع", khodraId, 10, 3.0, "FIXED"),
                SeedDictEntry("خيزو", khodraId, 8, 5.0, "WEIGHT"),
                SeedDictEntry("فلفلة", khodraId, 7, 7.0, "WEIGHT"),
                SeedDictEntry("قرعة خضراء", khodraId, 6, 6.0, "WEIGHT"),
                // العطار / مول الحانوت
                SeedDictEntry("لوبيا", attarId, 10, 18.0, "WEIGHT"),
                SeedDictEntry("لوبيا بيضاء", attarId, 4, 18.0, "WEIGHT"),
                SeedDictEntry("عدس", attarId, 9, 16.0, "WEIGHT"),
                SeedDictEntry("حمص", attarId, 8, 20.0, "WEIGHT"),
                SeedDictEntry("كمون", attarId, 9, 5.0, "FIXED"),
                SeedDictEntry("إبزار", attarId, 7, 5.0, "FIXED"),
                SeedDictEntry("زيت المائدة", attarId, 10, 18.0, "COUNT"),
                SeedDictEntry("أتاي", attarId, 11, 15.0, "COUNT"),
                SeedDictEntry("سكر", attarId, 10, 10.0, "WEIGHT"),
                SeedDictEntry("دقيق", attarId, 8, 6.0, "WEIGHT"),
                // الكزار والدجاج والبيض
                SeedDictEntry("دجاج", gazzarId, 11, 20.0, "WEIGHT"),
                SeedDictEntry("بيض", gazzarId, 12, 1.5, "COUNT"),
                SeedDictEntry("لحم غنمي", gazzarId, 7, 100.0, "WEIGHT"),
                SeedDictEntry("كفتة", gazzarId, 8, 90.0, "WEIGHT"),
                // الفواكه
                SeedDictEntry("بنان", fawakihId, 9, 12.0, "WEIGHT"),
                SeedDictEntry("تفاح", fawakihId, 8, 14.0, "WEIGHT"),
                SeedDictEntry("ليمون", fawakihId, 8, 7.0, "WEIGHT"),
                // الدروݣري والدوزان والمواعن (مع ربط جافيل والصابون والمسحوق أيضاً بالعطار/مول الحانوت)
                SeedDictEntry("جافيل", drogriId, 8, 6.0, "COUNT", listOf(attarId)),
                SeedDictEntry("مسحوق الغسيل", drogriId, 7, 15.0, "COUNT", listOf(attarId)),
                SeedDictEntry("صابون", drogriId, 6, 5.0, "COUNT", listOf(attarId)),
                SeedDictEntry("براغي", dozanId, 4, 5.0, "FIXED"),
                SeedDictEntry("كيسان أتاي", mwaenId, 3, 25.0, "COUNT")
            )

            val seedDictionary = seedEntries.map { entry ->
                DictionaryItemEntity(
                    name = entry.name,
                    normalizedName = CurrencyFormatter.normalizeArabicName(entry.name),
                    defaultVendorId = entry.vendorId,
                    usageCount = entry.usageCount,
                    lastPriceDirhams = entry.referencePriceDh,
                    secondaryVendorIdsCsv = CurrencyFormatter.encodeVendorIdsCsv(entry.secondaryVendorIds, entry.vendorId)
                )
            }
            dao.insertDictionaryItems(seedDictionary)
        } else {
            // Auto-upgrade any existing vendor that still had default "store" iconKey for specialized names (e.g. "مول البيض")
            val activeVendorsList = dao.getActiveVendorsOnce()
            for (v in activeVendorsList) {
                if (v.iconKey == "store") {
                    val inferred = when {
                        v.name.contains("بيض") -> "egg"
                        v.name.contains("حوت") || v.name.contains("سمك") -> "fish"
                        v.name.contains("فواكه") || v.name.contains("ديسير") -> "nutrition"
                        v.name.contains("خضر") -> "eco"
                        v.name.contains("كزار") || v.name.contains("دجاج") -> "set_meal"
                        v.name.contains("درو") || v.name.contains("نظاف") -> "cleaning"
                        v.name.contains("دوزان") -> "handyman"
                        v.name.contains("مواعن") -> "kitchen"
                        v.name.contains("حوايج") -> "checkroom"
                        v.name.contains("خبز") || v.name.contains("مخبز") -> "bakery"
                        else -> "store"
                    }
                    if (inferred != "store") {
                        dao.updateVendor(v.copy(iconKey = inferred))
                    }
                }
            }

            // Ensure shared items like جافيل / صابون / مسحوق الغسيل / بيض link both vendors if secondaryVendorIdsCsv is empty
            val attarVendor = activeVendorsList.firstOrNull { it.name.contains("العطار") || it.name.contains("الحانوت") }
            val drogriVendor = activeVendorsList.firstOrNull { it.name.contains("درو") || it.name.contains("نظاف") }
            val baydVendor = activeVendorsList.firstOrNull { it.name.contains("بيض") && !it.name.contains("الكزار") }
            if (attarVendor != null && drogriVendor != null) {
                for (sharedName in listOf("جافيل", "صابون", "مسحوق الغسيل")) {
                    val dictItem = dao.getDictionaryItemByNormalizedName(CurrencyFormatter.normalizeArabicName(sharedName))
                    if (dictItem != null && dictItem.secondaryVendorIdsCsv.isBlank()) {
                        val allIds = listOf(dictItem.defaultVendorId, attarVendor.id, drogriVendor.id)
                        dao.updateDictionaryItem(
                            dictItem.copy(
                                secondaryVendorIdsCsv = CurrencyFormatter.encodeVendorIdsCsv(allIds, dictItem.defaultVendorId)
                            )
                        )
                    }
                }
            }
            if (baydVendor != null) {
                val eggDict = dao.getDictionaryItemByNormalizedName(CurrencyFormatter.normalizeArabicName("بيض"))
                if (eggDict != null) {
                    val allIds = CurrencyFormatter.getAllVendorIdsForDictItem(
                        eggDict.defaultVendorId,
                        eggDict.secondaryVendorIdsCsv
                    ) + listOfNotNull(baydVendor.id, attarVendor?.id)
                    val newCsv = CurrencyFormatter.encodeVendorIdsCsv(allIds, eggDict.defaultVendorId)
                    if (newCsv != eggDict.secondaryVendorIdsCsv) {
                        dao.updateDictionaryItem(eggDict.copy(secondaryVendorIdsCsv = newCsv))
                    }
                }
            }
        }

        // Ensure initial price history records exist so price indicator works immediately
        if (dao.getPriceHistoryCount() == 0) {
            val vendors = dao.getActiveVendorsOnce()
            val khodra = vendors.firstOrNull { it.name.contains("الخضرة") } ?: vendors.firstOrNull()
            val attar = vendors.firstOrNull { it.name.contains("العطار") } ?: vendors.firstOrNull()
            val gazzar = vendors.firstOrNull { it.name.contains("الكزار") } ?: vendors.firstOrNull()
            val fawakih = vendors.firstOrNull { it.name.contains("الفواكه") } ?: vendors.firstOrNull()

            val now = System.currentTimeMillis()
            val dayMs = 86_400_000L
            val initialHistory = buildList {
                if (khodra != null) {
                    // مطيشة: 7 DH (2 weeks ago), 6 DH (1 week ago), 5.5 DH (3 days ago)
                    add(
                        PriceHistoryEntity(
                            itemName = "مطيشة",
                            normalizedName = CurrencyFormatter.normalizeArabicName("مطيشة"),
                            vendorId = khodra.id,
                            vendorName = khodra.name,
                            purchaseMode = "WEIGHT",
                            unitPriceDirhams = 7.0,
                            quantity = 1.0,
                            totalPaidDirhams = 7.0,
                            recordedAt = now - 14 * dayMs
                        )
                    )
                    add(
                        PriceHistoryEntity(
                            itemName = "مطيشة",
                            normalizedName = CurrencyFormatter.normalizeArabicName("مطيشة"),
                            vendorId = khodra.id,
                            vendorName = khodra.name,
                            purchaseMode = "WEIGHT",
                            unitPriceDirhams = 6.0,
                            quantity = 1.0,
                            totalPaidDirhams = 6.0,
                            recordedAt = now - 7 * dayMs
                        )
                    )
                    // بطاطا: 5.5 DH, 5.0 DH
                    add(
                        PriceHistoryEntity(
                            itemName = "بطاطا",
                            normalizedName = CurrencyFormatter.normalizeArabicName("بطاطا"),
                            vendorId = khodra.id,
                            vendorName = khodra.name,
                            purchaseMode = "WEIGHT",
                            unitPriceDirhams = 5.5,
                            quantity = 1.0,
                            totalPaidDirhams = 5.5,
                            recordedAt = now - 12 * dayMs
                        )
                    )
                    add(
                        PriceHistoryEntity(
                            itemName = "بطاطا",
                            normalizedName = CurrencyFormatter.normalizeArabicName("بطاطا"),
                            vendorId = khodra.id,
                            vendorName = khodra.name,
                            purchaseMode = "WEIGHT",
                            unitPriceDirhams = 5.0,
                            quantity = 1.0,
                            totalPaidDirhams = 5.0,
                            recordedAt = now - 5 * dayMs
                        )
                    )
                    // بصلة: 5.0 DH
                    add(
                        PriceHistoryEntity(
                            itemName = "بصلة",
                            normalizedName = CurrencyFormatter.normalizeArabicName("بصلة"),
                            vendorId = khodra.id,
                            vendorName = khodra.name,
                            purchaseMode = "WEIGHT",
                            unitPriceDirhams = 5.0,
                            quantity = 1.0,
                            totalPaidDirhams = 5.0,
                            recordedAt = now - 6 * dayMs
                        )
                    )
                }
                if (gazzar != null) {
                    // دجاج: 21 DH, 19 DH
                    add(
                        PriceHistoryEntity(
                            itemName = "دجاج",
                            normalizedName = CurrencyFormatter.normalizeArabicName("دجاج"),
                            vendorId = gazzar.id,
                            vendorName = gazzar.name,
                            purchaseMode = "WEIGHT",
                            unitPriceDirhams = 21.0,
                            quantity = 2.0,
                            totalPaidDirhams = 45.0,
                            recordedAt = now - 10 * dayMs
                        )
                    )
                    add(
                        PriceHistoryEntity(
                            itemName = "دجاج",
                            normalizedName = CurrencyFormatter.normalizeArabicName("دجاج"),
                            vendorId = gazzar.id,
                            vendorName = gazzar.name,
                            purchaseMode = "WEIGHT",
                            unitPriceDirhams = 19.0,
                            quantity = 2.0,
                            totalPaidDirhams = 41.0,
                            recordedAt = now - 4 * dayMs
                        )
                    )
                    // بيض: 1.5 DH per egg
                    add(
                        PriceHistoryEntity(
                            itemName = "بيض",
                            normalizedName = CurrencyFormatter.normalizeArabicName("بيض"),
                            vendorId = gazzar.id,
                            vendorName = gazzar.name,
                            purchaseMode = "COUNT",
                            unitPriceDirhams = 1.5,
                            quantity = 30.0,
                            totalPaidDirhams = 45.0,
                            recordedAt = now - 8 * dayMs
                        )
                    )
                }
                if (attar != null) {
                    // لوبيا: 18 DH
                    add(
                        PriceHistoryEntity(
                            itemName = "لوبيا",
                            normalizedName = CurrencyFormatter.normalizeArabicName("لوبيا"),
                            vendorId = attar.id,
                            vendorName = attar.name,
                            purchaseMode = "WEIGHT",
                            unitPriceDirhams = 18.0,
                            quantity = 1.0,
                            totalPaidDirhams = 18.0,
                            recordedAt = now - 9 * dayMs
                        )
                    )
                    // عدس: 16 DH
                    add(
                        PriceHistoryEntity(
                            itemName = "عدس",
                            normalizedName = CurrencyFormatter.normalizeArabicName("عدس"),
                            vendorId = attar.id,
                            vendorName = attar.name,
                            purchaseMode = "WEIGHT",
                            unitPriceDirhams = 16.0,
                            quantity = 1.0,
                            totalPaidDirhams = 16.0,
                            recordedAt = now - 9 * dayMs
                        )
                    )
                }
                if (fawakih != null) {
                    // بنان: 12 DH
                    add(
                        PriceHistoryEntity(
                            itemName = "بنان",
                            normalizedName = CurrencyFormatter.normalizeArabicName("بنان"),
                            vendorId = fawakih.id,
                            vendorName = fawakih.name,
                            purchaseMode = "WEIGHT",
                            unitPriceDirhams = 12.0,
                            quantity = 1.0,
                            totalPaidDirhams = 12.0,
                            recordedAt = now - 6 * dayMs
                        )
                    )
                }
            }
            if (initialHistory.isNotEmpty()) {
                dao.insertPriceHistoryList(initialHistory)
            }
        }

        val currentRound = dao.getActiveRoundOnce()
        if (currentRound == null) {
            val currentSettings = dao.getAppSettingsOnce() ?: AppSettingsEntity()
            dao.insertRound(
                ShoppingRoundEntity(
                    title = CurrencyFormatter.resolveDefaultRoundTitle(
                        baseTitle = currentSettings.defaultRoundTitle,
                        autoDate = currentSettings.autoDateRoundTitle
                    ),
                    initialPocketDirhams = 0.0,
                    isActive = true,
                    isArchived = false
                )
            )
        } else {
            // Clean up any existing duplicate unpurchased items in the active round (e.g. duplicate "لوبيا")
            val activeRoundItems = dao.getItemsForRoundOnce(currentRound.id)
            val seenUnpurchasedByNorm = mutableMapOf<String, ShoppingItemEntity>()
            for (item in activeRoundItems) {
                if (!item.isPurchased && !item.isDeleted) {
                    val norm = CurrencyFormatter.normalizeArabicName(item.name)
                    val firstSeen = seenUnpurchasedByNorm[norm]
                    if (firstSeen == null) {
                        seenUnpurchasedByNorm[norm] = item
                    } else {
                        // Merge note if firstSeen had no note and duplicate had a note, then remove duplicate row
                        if (firstSeen.note.isBlank() && item.note.isNotBlank()) {
                            val updatedFirst = firstSeen.copy(note = item.note)
                            dao.updateShoppingItem(updatedFirst)
                            seenUnpurchasedByNorm[norm] = updatedFirst
                        }
                        dao.permanentlyDeleteShoppingItem(item.id)
                    }
                }
            }
        }
        processDueRecurringItems()
        triggerSilentAutoBackup()
    }

    private suspend fun triggerSilentAutoBackup() {
        val hook = onAutoBackupSnapshot ?: return
        runCatching {
            val json = exportFullBackupJson()
            hook(json)
        }
    }

    suspend fun updateInitialPocket(roundId: Long, pocketDirhams: Double) {
        dao.updateInitialPocket(roundId, CurrencyFormatter.roundMoney(pocketDirhams.coerceAtLeast(0.0)))
        triggerSilentAutoBackup()
    }

    suspend fun addShoppingItemAndLearn(
        roundId: Long,
        name: String,
        note: String,
        vendorId: Long,
        isPinned: Boolean = false,
        recurrenceRule: String = ""
    ): ShoppingItemEntity {
        return addOrMergeShoppingItemAndLearn(roundId, name, note, vendorId, isPinned, recurrenceRule).item
    }

    suspend fun addOrMergeShoppingItemAndLearn(
        roundId: Long,
        name: String,
        note: String,
        vendorId: Long,
        isPinned: Boolean = false,
        recurrenceRule: String = ""
    ): AddOrMergeItemResult {
        val cleanName = name.trim()
        val cleanNote = note.trim()
        val normalized = CurrencyFormatter.normalizeArabicName(cleanName)

        val existingDict = dao.getDictionaryItemByNormalizedName(normalized)
        if (existingDict != null) {
            val allVendorIds = CurrencyFormatter.getAllVendorIdsForDictItem(
                existingDict.defaultVendorId,
                existingDict.secondaryVendorIdsCsv
            ) + vendorId
            dao.updateDictionaryItem(
                existingDict.copy(
                    defaultVendorId = vendorId,
                    secondaryVendorIdsCsv = CurrencyFormatter.encodeVendorIdsCsv(allVendorIds, vendorId),
                    defaultNote = if (cleanNote.isNotBlank()) cleanNote else existingDict.defaultNote,
                    usageCount = existingDict.usageCount + 1,
                    lastUpdated = System.currentTimeMillis()
                )
            )
        } else {
            dao.insertDictionaryItem(
                DictionaryItemEntity(
                    name = cleanName,
                    normalizedName = normalized,
                    defaultVendorId = vendorId,
                    defaultNote = cleanNote,
                    usageCount = 1
                )
            )
        }

        val noteIntent = CurrencyFormatter.parseShoppingNoteIntent(
            itemName = cleanName,
            note = cleanNote,
            fallbackPurchaseMode = "WEIGHT"
        )
        val initialQty = when (noteIntent.inferredMode) {
            "COUNT" -> (noteIntent.explicitCount ?: 1).toDouble()
            "WEIGHT" -> noteIntent.explicitWeightKg ?: 1.0
            else -> 1.0
        }

        // Prevent duplicate unpurchased items with the same normalized name in the active round
        val existingUnpurchased = dao.getItemsForRoundOnce(roundId).firstOrNull {
            !it.isDeleted && !it.isPurchased &&
                CurrencyFormatter.normalizeArabicName(it.name) == normalized
        }
        if (existingUnpurchased != null) {
            val previousSnapshot = existingUnpurchased.copy()
            val effectiveNote = if (cleanNote.isNotBlank()) cleanNote else existingUnpurchased.note
            val mergedIntent = CurrencyFormatter.parseShoppingNoteIntent(
                itemName = cleanName,
                note = effectiveNote,
                fallbackPurchaseMode = existingUnpurchased.purchaseMode
            )
            val mergedQty = when (mergedIntent.inferredMode) {
                "COUNT" -> (mergedIntent.explicitCount ?: 1).toDouble()
                "WEIGHT" -> mergedIntent.explicitWeightKg ?: existingUnpurchased.quantity.takeIf { it > 0.0 } ?: 1.0
                else -> 1.0
            }
            val normalizedRule = RecurrenceHelper.normalizeRule(recurrenceRule).ifBlank { existingUnpurchased.recurrenceRule }
            val updatedExisting = existingUnpurchased.copy(
                vendorId = vendorId,
                note = effectiveNote,
                isPinned = isPinned || existingUnpurchased.isPinned,
                recurrenceRule = normalizedRule,
                purchaseMode = mergedIntent.inferredMode,
                quantity = mergedQty,
                unitPriceDirhams = mergedIntent.explicitMoneyDirhams
                    ?: if (existingUnpurchased.unitPriceDirhams > 0.0) {
                        existingUnpurchased.unitPriceDirhams
                    } else {
                        existingDict?.lastPriceDirhams ?: 0.0
                    }
            )
            dao.updateShoppingItem(updatedExisting)
            if (normalizedRule.isNotBlank()) {
                upsertRecurringTemplate(
                    name = cleanName,
                    note = effectiveNote,
                    vendorId = vendorId,
                    recurrenceRule = normalizedRule,
                    isPinned = updatedExisting.isPinned
                )
            }
            triggerSilentAutoBackup()
            return AddOrMergeItemResult(
                item = updatedExisting,
                wasMergedWithExisting = true,
                previousSnapshot = previousSnapshot
            )
        }

        val normalizedRule = RecurrenceHelper.normalizeRule(recurrenceRule)
        val item = ShoppingItemEntity(
            roundId = roundId,
            vendorId = vendorId,
            name = cleanName,
            note = cleanNote,
            purchaseMode = noteIntent.inferredMode,
            quantity = initialQty,
            unitPriceDirhams = noteIntent.explicitMoneyDirhams ?: existingDict?.lastPriceDirhams ?: 0.0,
            isPinned = isPinned,
            recurrenceRule = normalizedRule
        )
        val newId = dao.insertShoppingItem(item)
        if (normalizedRule.isNotBlank()) {
            upsertRecurringTemplate(
                name = cleanName,
                note = cleanNote,
                vendorId = vendorId,
                recurrenceRule = normalizedRule,
                isPinned = isPinned
            )
        }
        triggerSilentAutoBackup()
        return AddOrMergeItemResult(
            item = item.copy(id = newId),
            wasMergedWithExisting = false,
            previousSnapshot = null
        )
    }

    suspend fun importItemsBatch(
        roundId: Long,
        entries: List<BatchImportEntry>,
        updateEmptyNotesOnDuplicate: Boolean = true
    ): BatchImportResult {
        if (entries.isEmpty()) {
            return BatchImportResult(emptyList(), emptyList(), 0)
        }

        val existingItems = dao.getItemsForRoundOnce(roundId)
            .filter { !it.isDeleted && !it.isPurchased }
        val activeByNorm = existingItems.associateBy {
            CurrencyFormatter.normalizeArabicName(it.name)
        }.toMutableMap()

        val createdItems = mutableListOf<ShoppingItemEntity>()
        val updatedPreviousSnapshots = mutableListOf<ShoppingItemEntity>()
        var skippedDuplicates = 0

        for (entry in entries) {
            val cleanName = entry.name.trim()
            if (cleanName.isEmpty()) continue
            val cleanNote = entry.note.trim()
            val normalized = CurrencyFormatter.normalizeArabicName(cleanName)
            val existingDict = dao.getDictionaryItemByNormalizedName(normalized)

            val existing = activeByNorm[normalized]
            if (existing != null) {
                if (updateEmptyNotesOnDuplicate && cleanNote.isNotBlank() && existing.note.isBlank()) {
                    updatedPreviousSnapshots.add(existing.copy())
                    val mergedIntent = CurrencyFormatter.parseShoppingNoteIntent(
                        itemName = existing.name,
                        note = cleanNote,
                        fallbackPurchaseMode = existing.purchaseMode
                    )
                    val mergedQty = when (mergedIntent.inferredMode) {
                        "COUNT" -> (mergedIntent.explicitCount ?: 1).toDouble()
                        "WEIGHT" -> mergedIntent.explicitWeightKg ?: existing.quantity.takeIf { it > 0.0 } ?: 1.0
                        else -> 1.0
                    }
                    val updated = existing.copy(
                        note = cleanNote,
                        purchaseMode = mergedIntent.inferredMode,
                        quantity = mergedQty,
                        unitPriceDirhams = mergedIntent.explicitMoneyDirhams ?: existing.unitPriceDirhams
                    )
                    dao.updateShoppingItem(updated)
                    activeByNorm[normalized] = updated
                } else {
                    skippedDuplicates++
                }
                continue
            }

            if (existingDict == null) {
                dao.insertDictionaryItem(
                    DictionaryItemEntity(
                        name = cleanName,
                        normalizedName = normalized,
                        defaultVendorId = entry.vendorId,
                        defaultNote = cleanNote,
                        usageCount = 1
                    )
                )
            }

            val noteIntent = CurrencyFormatter.parseShoppingNoteIntent(
                itemName = cleanName,
                note = cleanNote,
                fallbackPurchaseMode = entry.fallbackPurchaseMode
            )
            val initialQty = when (noteIntent.inferredMode) {
                "COUNT" -> (noteIntent.explicitCount ?: 1).toDouble()
                "WEIGHT" -> noteIntent.explicitWeightKg ?: 1.0
                else -> 1.0
            }
            val newItem = ShoppingItemEntity(
                roundId = roundId,
                vendorId = entry.vendorId,
                name = cleanName,
                note = cleanNote,
                purchaseMode = noteIntent.inferredMode,
                quantity = initialQty,
                unitPriceDirhams = noteIntent.explicitMoneyDirhams ?: existingDict?.lastPriceDirhams ?: 0.0
            )
            val newId = dao.insertShoppingItem(newItem)
            val savedItem = newItem.copy(id = newId)
            createdItems.add(savedItem)
            activeByNorm[normalized] = savedItem
        }

        if (createdItems.isNotEmpty() || updatedPreviousSnapshots.isNotEmpty()) {
            triggerSilentAutoBackup()
        }
        return BatchImportResult(
            createdItems = createdItems,
            updatedPreviousSnapshots = updatedPreviousSnapshots,
            skippedDuplicatesCount = skippedDuplicates
        )
    }

    suspend fun moveShoppingItemToVendor(
        item: ShoppingItemEntity,
        newVendorId: Long,
        alsoSetAsDefaultVendor: Boolean = false
    ) {
        if (item.vendorId == newVendorId) return
        val updated = item.copy(vendorId = newVendorId)
        dao.updateShoppingItem(updated)

        val normalized = CurrencyFormatter.normalizeArabicName(item.name)
        val existingDict = dao.getDictionaryItemByNormalizedName(normalized)
        if (existingDict != null) {
            val primaryId = if (alsoSetAsDefaultVendor) newVendorId else existingDict.defaultVendorId
            val allVendorIds = CurrencyFormatter.getAllVendorIdsForDictItem(
                existingDict.defaultVendorId,
                existingDict.secondaryVendorIdsCsv
            ) + newVendorId
            dao.updateDictionaryItem(
                existingDict.copy(
                    defaultVendorId = primaryId,
                    secondaryVendorIdsCsv = CurrencyFormatter.encodeVendorIdsCsv(allVendorIds, primaryId),
                    lastUpdated = System.currentTimeMillis()
                )
            )
        }
        triggerSilentAutoBackup()
    }

    suspend fun reinsertShoppingItem(item: ShoppingItemEntity): Long {
        return dao.insertShoppingItem(item.copy(isDeleted = false, deletedAt = null))
    }

    suspend fun confirmItemPurchase(
        item: ShoppingItemEntity,
        purchaseMode: String,
        unitPriceDirhams: Double,
        quantity: Double,
        cleaningFeeDirhams: Double,
        totalDirhams: Double
    ) {
        val roundedUnit = CurrencyFormatter.roundMoney(unitPriceDirhams)
        val roundedCleaning = CurrencyFormatter.roundMoney(cleaningFeeDirhams)
        val roundedTotal = CurrencyFormatter.roundMoney(totalDirhams)

        val updatedItem = item.copy(
            isPurchased = true,
            purchaseMode = purchaseMode,
            unitPriceDirhams = roundedUnit,
            quantity = quantity,
            cleaningFeeDirhams = roundedCleaning,
            totalDirhams = roundedTotal
        )
        dao.updateShoppingItem(updatedItem)

        val normalized = CurrencyFormatter.normalizeArabicName(item.name)
        val existingDict = dao.getDictionaryItemByNormalizedName(normalized)
        val priceToRemember = if (purchaseMode == "FIXED") roundedTotal else roundedUnit
        if (existingDict != null && priceToRemember > 0.0) {
            dao.updateDictionaryItem(
                existingDict.copy(
                    lastPriceDirhams = priceToRemember,
                    lastUpdated = System.currentTimeMillis()
                )
            )
        }

        // Record in PriceHistoryEntity (replacing any previous record for the same shoppingItemId)
        if (priceToRemember > 0.0) {
            dao.deletePriceHistoryForShoppingItem(item.id)
            val vendorName = dao.getVendorById(item.vendorId)?.name ?: "البائع"
            dao.insertPriceHistory(
                PriceHistoryEntity(
                    itemName = item.name.trim(),
                    normalizedName = normalized,
                    vendorId = item.vendorId,
                    vendorName = vendorName,
                    purchaseMode = purchaseMode,
                    unitPriceDirhams = priceToRemember,
                    quantity = quantity,
                    totalPaidDirhams = roundedTotal,
                    shoppingItemId = item.id,
                    recordedAt = System.currentTimeMillis()
                )
            )
        }
        triggerSilentAutoBackup()
    }

    suspend fun unmarkItemPurchased(item: ShoppingItemEntity) {
        dao.updateShoppingItem(
            item.copy(
                isPurchased = false,
                totalDirhams = 0.0
            )
        )
        dao.deletePriceHistoryForShoppingItem(item.id)
    }

    suspend fun revertConfirmedPurchase(previousSnapshot: ShoppingItemEntity) {
        dao.updateShoppingItem(previousSnapshot)
        if (!previousSnapshot.isPurchased) {
            dao.deletePriceHistoryForShoppingItem(previousSnapshot.id)
        }
    }

    // --- Price History Manual Management ---
    suspend fun addManualPriceRecord(
        itemName: String,
        vendorId: Long,
        vendorName: String,
        purchaseMode: String,
        unitPriceDirhams: Double
    ): PriceHistoryEntity {
        val cleanName = itemName.trim()
        val normalized = CurrencyFormatter.normalizeArabicName(cleanName)
        val roundedPrice = CurrencyFormatter.roundMoney(unitPriceDirhams)

        val existingDict = dao.getDictionaryItemByNormalizedName(normalized)
        if (existingDict != null) {
            dao.updateDictionaryItem(
                existingDict.copy(
                    lastPriceDirhams = roundedPrice,
                    lastUpdated = System.currentTimeMillis()
                )
            )
        }

        val record = PriceHistoryEntity(
            itemName = cleanName,
            normalizedName = normalized,
            vendorId = vendorId,
            vendorName = vendorName,
            purchaseMode = purchaseMode,
            unitPriceDirhams = roundedPrice,
            quantity = 1.0,
            totalPaidDirhams = roundedPrice,
            shoppingItemId = null,
            recordedAt = System.currentTimeMillis()
        )
        val id = dao.insertPriceHistory(record)
        return record.copy(id = id)
    }

    suspend fun deletePriceHistoryRecord(recordId: Long) {
        dao.deletePriceHistoryById(recordId)
    }

    suspend fun restorePriceHistoryRecord(record: PriceHistoryEntity) {
        dao.insertPriceHistory(record)
    }

    suspend fun updateShoppingItem(item: ShoppingItemEntity) {
        val syncedItem = if (!item.isPurchased) {
            val intent = CurrencyFormatter.parseShoppingNoteIntent(
                itemName = item.name,
                note = item.note,
                fallbackPurchaseMode = item.purchaseMode
            )
            val syncedQty = when (intent.inferredMode) {
                "COUNT" -> (intent.explicitCount ?: 1).toDouble()
                "WEIGHT" -> intent.explicitWeightKg ?: item.quantity.takeIf { it > 0.0 } ?: 1.0
                else -> 1.0
            }
            item.copy(
                purchaseMode = intent.inferredMode,
                quantity = syncedQty,
                unitPriceDirhams = intent.explicitMoneyDirhams ?: item.unitPriceDirhams
            )
        } else {
            item
        }
        dao.updateShoppingItem(syncedItem)
        val normalized = CurrencyFormatter.normalizeArabicName(syncedItem.name)
        val existingDict = dao.getDictionaryItemByNormalizedName(normalized)
        if (existingDict != null) {
            val allVendorIds = CurrencyFormatter.getAllVendorIdsForDictItem(
                existingDict.defaultVendorId,
                existingDict.secondaryVendorIdsCsv
            ) + syncedItem.vendorId
            dao.updateDictionaryItem(
                existingDict.copy(
                    defaultVendorId = syncedItem.vendorId,
                    secondaryVendorIdsCsv = CurrencyFormatter.encodeVendorIdsCsv(allVendorIds, syncedItem.vendorId),
                    defaultNote = if (syncedItem.note.isNotBlank()) syncedItem.note.trim() else existingDict.defaultNote,
                    lastUpdated = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun softDeleteShoppingItem(itemId: Long) {
        dao.softDeleteShoppingItem(itemId)
    }

    suspend fun restoreShoppingItem(itemId: Long) {
        dao.restoreShoppingItem(itemId)
    }

    suspend fun setItemPinned(item: ShoppingItemEntity, pinned: Boolean) {
        val updated = item.copy(isPinned = pinned)
        dao.updateShoppingItem(updated)
        val normalized = CurrencyFormatter.normalizeArabicName(item.name)
        val existingRecurring = dao.getRecurringItemByNormalizedName(normalized)
        if (existingRecurring != null && existingRecurring.isPinned != pinned) {
            dao.updateRecurringItem(existingRecurring.copy(isPinned = pinned))
        }
        triggerSilentAutoBackup()
    }

    suspend fun upsertRecurringTemplate(
        name: String,
        note: String,
        vendorId: Long,
        recurrenceRule: String,
        isPinned: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val cleanName = name.trim()
        val rule = RecurrenceHelper.normalizeRule(recurrenceRule)
        if (cleanName.isEmpty() || rule.isBlank()) return
        val normalized = CurrencyFormatter.normalizeArabicName(cleanName)
        val nextDue = RecurrenceHelper.computeNextDueAt(nowMillis, rule)
        val existing = dao.getRecurringItemByNormalizedName(normalized)
        if (existing != null) {
            dao.updateRecurringItem(
                existing.copy(
                    name = cleanName,
                    note = note.trim(),
                    vendorId = vendorId,
                    recurrenceRule = rule,
                    isPinned = isPinned,
                    isEnabled = true,
                    lastTriggeredAt = nowMillis,
                    nextDueAt = nextDue
                )
            )
        } else {
            dao.insertRecurringItem(
                RecurringItemEntity(
                    name = cleanName,
                    normalizedName = normalized,
                    note = note.trim(),
                    vendorId = vendorId,
                    recurrenceRule = rule,
                    isPinned = isPinned,
                    isEnabled = true,
                    lastTriggeredAt = nowMillis,
                    nextDueAt = nextDue
                )
            )
        }
    }

    suspend fun removeRecurringTemplateByName(name: String) {
        val normalized = CurrencyFormatter.normalizeArabicName(name.trim())
        if (normalized.isNotEmpty()) {
            dao.deleteRecurringItemByNormalizedName(normalized)
        }
    }

    suspend fun deleteRecurringTemplate(id: Long) {
        dao.deleteRecurringItemById(id)
    }

    suspend fun processDueRecurringItems(nowMillis: Long = System.currentTimeMillis()): Int {
        val templates = dao.getRecurringItemsOnce().filter {
            it.isEnabled && RecurrenceHelper.normalizeRule(it.recurrenceRule).isNotBlank() && it.nextDueAt <= nowMillis
        }
        if (templates.isEmpty()) return 0

        val activeRound = dao.getActiveRoundOnce() ?: return 0
        val activeVendors = dao.getActiveVendorsOnce()
        val fallbackVendorId = activeVendors.firstOrNull()?.id ?: return 0
        val activeVendorIds = activeVendors.map { it.id }.toSet()

        val existingUnpurchasedByNorm = dao.getItemsForRoundOnce(activeRound.id)
            .filter { !it.isDeleted && !it.isPurchased }
            .associateBy { CurrencyFormatter.normalizeArabicName(it.name) }
            .toMutableMap()

        var insertedCount = 0
        for (template in templates) {
            val rule = RecurrenceHelper.normalizeRule(template.recurrenceRule)
            val resolvedVendorId = if (template.vendorId in activeVendorIds) template.vendorId else fallbackVendorId
            if (!existingUnpurchasedByNorm.containsKey(template.normalizedName)) {
                val dict = dao.getDictionaryItemByNormalizedName(template.normalizedName)
                val intent = CurrencyFormatter.parseShoppingNoteIntent(
                    itemName = template.name,
                    note = template.note,
                    fallbackPurchaseMode = "WEIGHT"
                )
                val qty = when (intent.inferredMode) {
                    "COUNT" -> (intent.explicitCount ?: 1).toDouble()
                    "WEIGHT" -> intent.explicitWeightKg ?: 1.0
                    else -> 1.0
                }
                val newItem = ShoppingItemEntity(
                    roundId = activeRound.id,
                    vendorId = resolvedVendorId,
                    name = template.name,
                    note = template.note,
                    purchaseMode = intent.inferredMode,
                    quantity = qty,
                    unitPriceDirhams = intent.explicitMoneyDirhams ?: dict?.lastPriceDirhams ?: 0.0,
                    createdAt = nowMillis,
                    isPinned = template.isPinned,
                    recurrenceRule = rule
                )
                val newId = dao.insertShoppingItem(newItem)
                existingUnpurchasedByNorm[template.normalizedName] = newItem.copy(id = newId)
                insertedCount++
            }
            val nextDue = RecurrenceHelper.computeNextDueAt(nowMillis, rule)
            dao.updateRecurringItem(
                template.copy(
                    vendorId = resolvedVendorId,
                    lastTriggeredAt = nowMillis,
                    nextDueAt = nextDue
                )
            )
        }
        return insertedCount
    }

    // --- Vendor Payment & Pending Change (تأكيد الدفع للبائع والصرف العالق) ---
    suspend fun confirmVendorPayment(
        roundId: Long,
        vendorId: Long,
        calculatedTotalDirhams: Double,
        actualPaidDirhams: Double,
        forgivenDiscountDirhams: Double,
        newVendorPendingBalanceDirhams: Double
    ): VendorPaymentEntity {
        val existing = dao.getVendorPayment(roundId, vendorId)
        val payment = VendorPaymentEntity(
            id = existing?.id ?: 0L,
            roundId = roundId,
            vendorId = vendorId,
            calculatedTotalDirhams = CurrencyFormatter.roundMoney(calculatedTotalDirhams),
            actualPaidDirhams = CurrencyFormatter.roundMoney(actualPaidDirhams),
            forgivenDiscountDirhams = CurrencyFormatter.roundMoney(forgivenDiscountDirhams),
            recordedPendingChangeDirhams = CurrencyFormatter.roundMoney(newVendorPendingBalanceDirhams),
            paidAt = System.currentTimeMillis()
        )
        val id = dao.upsertVendorPayment(payment)
        dao.updateVendorPendingBalance(
            vendorId = vendorId,
            pendingBalanceDirhams = CurrencyFormatter.roundMoney(newVendorPendingBalanceDirhams)
        )
        triggerSilentAutoBackup()
        return payment.copy(id = id)
    }

    suspend fun revertVendorPayment(
        roundId: Long,
        vendorId: Long,
        previousPayment: VendorPaymentEntity?,
        previousVendorPendingBalanceDirhams: Double
    ) {
        if (previousPayment != null) {
            dao.upsertVendorPayment(previousPayment)
        } else {
            dao.deleteVendorPayment(roundId, vendorId)
        }
        dao.updateVendorPendingBalance(vendorId, previousVendorPendingBalanceDirhams)
    }

    suspend fun updateVendorPendingBalance(vendorId: Long, pendingBalanceDirhams: Double) {
        dao.updateVendorPendingBalance(
            vendorId = vendorId,
            pendingBalanceDirhams = CurrencyFormatter.roundMoney(pendingBalanceDirhams)
        )
    }

    // --- Passing Expenses (مصاريف عابرة خارج البائعين) ---
    suspend fun addPassingExpense(roundId: Long, title: String, amountDirhams: Double): PassingExpenseEntity {
        val expense = PassingExpenseEntity(
            roundId = roundId,
            title = title.trim().ifEmpty { "مصروف عابر" },
            amountDirhams = CurrencyFormatter.roundMoney(amountDirhams)
        )
        val id = dao.insertPassingExpense(expense)
        triggerSilentAutoBackup()
        return expense.copy(id = id)
    }

    suspend fun softDeletePassingExpense(expenseId: Long) {
        dao.softDeletePassingExpense(expenseId)
    }

    suspend fun restorePassingExpense(expenseId: Long) {
        dao.restorePassingExpense(expenseId)
    }

    // --- Archive Round & Rollover Unpurchased Items ---
    suspend fun finishAndArchiveCurrentRound(
        currentRound: ShoppingRoundEntity,
        newPocketDirhams: Double,
        newRoundTitle: String,
        rolloverUnpurchasedItems: Boolean,
        unpurchasedItems: List<ShoppingItemEntity>,
        totalSpentDirhams: Double,
        totalSavingsDirhams: Double,
        purchasedItemsCount: Int
    ): ShoppingRoundEntity {
        val now = System.currentTimeMillis()
        val archivedRound = currentRound.copy(
            isActive = false,
            isArchived = true,
            completedAt = now,
            archivedTotalSpentDirhams = CurrencyFormatter.roundMoney(totalSpentDirhams),
            archivedSavingsDirhams = CurrencyFormatter.roundMoney(totalSavingsDirhams),
            archivedItemsCount = purchasedItemsCount
        )
        dao.updateRound(archivedRound)

        val currentSettings = dao.getAppSettingsOnce() ?: AppSettingsEntity()
        val resolvedFallbackTitle = CurrencyFormatter.resolveDefaultRoundTitle(
            baseTitle = currentSettings.defaultRoundTitle,
            autoDate = currentSettings.autoDateRoundTitle,
            nowMillis = now
        )
        val nextRound = ShoppingRoundEntity(
            title = newRoundTitle.trim().ifEmpty { resolvedFallbackTitle },
            initialPocketDirhams = CurrencyFormatter.roundMoney(newPocketDirhams),
            createdAt = now,
            isActive = true,
            isArchived = false
        )
        val newRoundId = dao.insertRound(nextRound)

        if (rolloverUnpurchasedItems && unpurchasedItems.isNotEmpty()) {
            val rolledOverItems = unpurchasedItems.map { oldItem ->
                oldItem.copy(
                    id = 0L,
                    roundId = newRoundId,
                    isPurchased = false,
                    totalDirhams = 0.0,
                    createdAt = now,
                    isDeleted = false,
                    deletedAt = null
                )
            }
            dao.insertShoppingItems(rolledOverItems)
        }
        processDueRecurringItems(now)
        triggerSilentAutoBackup()
        return nextRound.copy(id = newRoundId)
    }

    suspend fun getItemsForRoundOnce(roundId: Long): List<ShoppingItemEntity> {
        return dao.getItemsForRoundOnce(roundId)
    }

    suspend fun deleteArchivedRound(roundId: Long) {
        dao.deleteRoundById(roundId)
    }

    suspend fun restoreArchivedRound(round: ShoppingRoundEntity) {
        dao.insertRound(round)
    }

    suspend fun addVendor(name: String, specialty: String, iconKey: String): VendorEntity {
        val currentVendors = dao.getActiveVendorsOnce()
        val nextSortOrder = (currentVendors.maxOfOrNull { it.sortOrder } ?: 0) + 1
        val vendor = VendorEntity(
            name = name.trim(),
            specialty = specialty.trim(),
            iconKey = iconKey,
            sortOrder = nextSortOrder
        )
        val id = dao.insertVendor(vendor)
        return vendor.copy(id = id)
    }

    suspend fun updateVendor(vendor: VendorEntity) {
        dao.updateVendor(vendor)
    }

    suspend fun moveVendorOrder(
        vendorId: Long,
        moveUp: Boolean,
        scopedVendorIds: List<Long>? = null
    ) {
        val vendors = dao.getActiveVendorsOnce()
            .sortedWith(compareBy<VendorEntity> { it.sortOrder }.thenBy { it.id })
        if (vendors.size < 2) return

        val mutableOrder = vendors.map { it.id }.toMutableList()
        if (scopedVendorIds == null) {
            val index = mutableOrder.indexOf(vendorId)
            if (index == -1) return
            val targetIndex = if (moveUp) index - 1 else index + 1
            if (targetIndex !in mutableOrder.indices) return
            val tmp = mutableOrder[index]
            mutableOrder[index] = mutableOrder[targetIndex]
            mutableOrder[targetIndex] = tmp
        } else {
            val scopedSet = scopedVendorIds.toSet()
            val visibleOrdered = mutableOrder.filter { it in scopedSet }
            val visIndex = visibleOrdered.indexOf(vendorId)
            if (visIndex == -1) return
            val targetVisIndex = if (moveUp) visIndex - 1 else visIndex + 1
            if (targetVisIndex !in visibleOrdered.indices) return
            val neighborId = visibleOrdered[targetVisIndex]
            val idxA = mutableOrder.indexOf(vendorId)
            val idxB = mutableOrder.indexOf(neighborId)
            if (idxA == -1 || idxB == -1) return
            mutableOrder[idxA] = neighborId
            mutableOrder[idxB] = vendorId
        }

        val vendorMap = vendors.associateBy { it.id }
        mutableOrder.forEachIndexed { idx, id ->
            val v = vendorMap[id] ?: return@forEachIndexed
            val desiredOrder = idx + 1
            if (v.sortOrder != desiredOrder) {
                dao.updateVendor(v.copy(sortOrder = desiredOrder))
            }
        }
        triggerSilentAutoBackup()
    }

    suspend fun softDeleteVendor(vendorId: Long) {
        dao.softDeleteVendor(vendorId)
    }

    suspend fun restoreVendor(vendorId: Long) {
        dao.restoreVendor(vendorId)
    }

    suspend fun addOrUpdateDictionaryEntry(
        name: String,
        vendorId: Long,
        defaultNote: String,
        secondaryVendorIds: List<Long> = emptyList()
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val normalized = CurrencyFormatter.normalizeArabicName(cleanName)
        val existing = dao.getDictionaryItemByNormalizedName(normalized)
        val secondaryCsv = CurrencyFormatter.encodeVendorIdsCsv(secondaryVendorIds, vendorId)
        if (existing != null) {
            dao.updateDictionaryItem(
                existing.copy(
                    name = cleanName,
                    defaultVendorId = vendorId,
                    defaultNote = defaultNote.trim(),
                    secondaryVendorIdsCsv = secondaryCsv,
                    lastUpdated = System.currentTimeMillis()
                )
            )
        } else {
            dao.insertDictionaryItem(
                DictionaryItemEntity(
                    name = cleanName,
                    normalizedName = normalized,
                    defaultVendorId = vendorId,
                    defaultNote = defaultNote.trim(),
                    secondaryVendorIdsCsv = secondaryCsv,
                    usageCount = 1
                )
            )
        }
        triggerSilentAutoBackup()
    }

    suspend fun renameDictionaryEntry(
        itemId: Long,
        newName: String,
        newVendorId: Long,
        newDefaultNote: String,
        newSecondaryVendorIds: List<Long> = emptyList()
    ) {
        val cleanName = newName.trim()
        if (cleanName.isEmpty()) return
        val normalized = CurrencyFormatter.normalizeArabicName(cleanName)
        val secondaryCsv = CurrencyFormatter.encodeVendorIdsCsv(newSecondaryVendorIds, newVendorId)
        dao.renameOrUpdateDictionaryItem(
            itemId = itemId,
            newName = cleanName,
            newNormalizedName = normalized,
            newVendorId = newVendorId,
            newDefaultNote = newDefaultNote,
            newSecondaryVendorIdsCsv = secondaryCsv
        )
        triggerSilentAutoBackup()
    }

    suspend fun mergeDictionaryEntries(sourceId: Long, targetId: Long) {
        dao.mergeDictionaryItems(sourceId = sourceId, targetId = targetId)
    }

    suspend fun deleteDictionaryEntry(item: DictionaryItemEntity) {
        dao.deleteDictionaryItemById(item.id)
    }

    suspend fun restoreDictionaryEntry(item: DictionaryItemEntity) {
        dao.insertDictionaryItem(item)
    }

    // --- Custom Units per Item (مقادير خاصة لكل سلعة) ---
    suspend fun addCustomUnitForItem(
        itemName: String,
        vendorId: Long,
        customUnit: String,
        targetPricingTab: String? = null
    ) {
        val cleanName = itemName.trim()
        val cleanUnit = customUnit.trim()
        if (cleanName.isEmpty() || cleanUnit.isEmpty()) return
        val normalized = CurrencyFormatter.normalizeArabicName(cleanName)
        val existing = dao.getDictionaryItemByNormalizedName(normalized)
        if (existing != null) {
            val updatedUnits = CurrencyFormatter.parseCustomUnits(existing.customUnitsCsv) + cleanUnit
            dao.updateDictionaryItem(
                existing.copy(
                    customUnitsCsv = CurrencyFormatter.encodeCustomUnits(updatedUnits),
                    lastUpdated = System.currentTimeMillis()
                )
            )
        } else {
            dao.insertDictionaryItem(
                DictionaryItemEntity(
                    name = cleanName,
                    normalizedName = normalized,
                    defaultVendorId = vendorId,
                    defaultNote = cleanUnit,
                    customUnitsCsv = CurrencyFormatter.encodeCustomUnits(listOf(cleanUnit)),
                    usageCount = 1
                )
            )
        }

        if (!targetPricingTab.isNullOrBlank()) {
            addUnitToPricingTab(cleanUnit, targetPricingTab)
        }
    }

    suspend fun addUnitToPricingTab(unit: String, tabMode: String): AppSettingsEntity {
        val cleanUnit = unit.trim().replace("|", "")
        if (cleanUnit.isEmpty()) return getAppSettingsOnce()
        val normTarget = CurrencyFormatter.normalizeArabicName(cleanUnit)
        return updateAppSettings { s ->
            val wList = CurrencyFormatter.parseCustomUnits(s.weightUnitsCsv)
                .filterNot { CurrencyFormatter.normalizeArabicName(it) == normTarget }
            val fList = CurrencyFormatter.parseCustomUnits(s.fixedUnitsCsv)
                .filterNot { CurrencyFormatter.normalizeArabicName(it) == normTarget }
            val cList = CurrencyFormatter.parseCustomUnits(s.countUnitsCsv)
                .filterNot { CurrencyFormatter.normalizeArabicName(it) == normTarget }

            when (tabMode) {
                "WEIGHT" -> s.copy(
                    weightUnitsCsv = CurrencyFormatter.encodeCustomUnits(wList + cleanUnit),
                    fixedUnitsCsv = CurrencyFormatter.encodeCustomUnits(fList),
                    countUnitsCsv = CurrencyFormatter.encodeCustomUnits(cList)
                )
                "FIXED" -> s.copy(
                    weightUnitsCsv = CurrencyFormatter.encodeCustomUnits(wList),
                    fixedUnitsCsv = CurrencyFormatter.encodeCustomUnits(fList + cleanUnit),
                    countUnitsCsv = CurrencyFormatter.encodeCustomUnits(cList)
                )
                else -> s.copy(
                    weightUnitsCsv = CurrencyFormatter.encodeCustomUnits(wList),
                    fixedUnitsCsv = CurrencyFormatter.encodeCustomUnits(fList),
                    countUnitsCsv = CurrencyFormatter.encodeCustomUnits(cList + cleanUnit)
                )
            }
        }
    }

    suspend fun removeUnitFromPricingTab(unit: String, tabMode: String): AppSettingsEntity {
        val normTarget = CurrencyFormatter.normalizeArabicName(unit.trim())
        if (normTarget.isEmpty()) return getAppSettingsOnce()
        return updateAppSettings { s ->
            when (tabMode) {
                "WEIGHT" -> {
                    val wList = CurrencyFormatter.parseCustomUnits(s.weightUnitsCsv)
                        .filterNot { CurrencyFormatter.normalizeArabicName(it) == normTarget }
                    s.copy(weightUnitsCsv = CurrencyFormatter.encodeCustomUnits(wList))
                }
                "FIXED" -> {
                    val fList = CurrencyFormatter.parseCustomUnits(s.fixedUnitsCsv)
                        .filterNot { CurrencyFormatter.normalizeArabicName(it) == normTarget }
                    s.copy(fixedUnitsCsv = CurrencyFormatter.encodeCustomUnits(fList))
                }
                else -> {
                    val cList = CurrencyFormatter.parseCustomUnits(s.countUnitsCsv)
                        .filterNot { CurrencyFormatter.normalizeArabicName(it) == normTarget }
                    s.copy(countUnitsCsv = CurrencyFormatter.encodeCustomUnits(cList))
                }
            }
        }
    }

    suspend fun resetPricingTabUnitsToDefaults(): AppSettingsEntity {
        return updateAppSettings { s ->
            s.copy(
                weightUnitsCsv = AppSettingsEntity.DEFAULT_WEIGHT_UNITS_CSV,
                fixedUnitsCsv = AppSettingsEntity.DEFAULT_FIXED_UNITS_CSV,
                countUnitsCsv = AppSettingsEntity.DEFAULT_COUNT_UNITS_CSV
            )
        }
    }

    suspend fun removeCustomUnitForItem(
        itemName: String,
        customUnit: String
    ) {
        val cleanName = itemName.trim()
        val cleanUnit = customUnit.trim()
        if (cleanName.isEmpty() || cleanUnit.isEmpty()) return
        val normalized = CurrencyFormatter.normalizeArabicName(cleanName)
        val existing = dao.getDictionaryItemByNormalizedName(normalized) ?: return
        val updatedUnits = CurrencyFormatter.parseCustomUnits(existing.customUnitsCsv)
            .filterNot { it == cleanUnit }
        dao.updateDictionaryItem(
            existing.copy(
                customUnitsCsv = CurrencyFormatter.encodeCustomUnits(updatedUnits),
                lastUpdated = System.currentTimeMillis()
            )
        )
    }

    suspend fun cancelVendorPaymentAndOptionallyResetBasket(
        roundId: Long,
        vendorId: Long,
        itemsToUnmark: List<ShoppingItemEntity>
    ) {
        dao.deleteVendorPayment(roundId, vendorId)
        for (item in itemsToUnmark) {
            if (item.isPurchased) {
                unmarkItemPurchased(item)
            }
        }
    }

    // --- Batch 5: App Settings & Privacy Preferences ---
    suspend fun getAppSettingsOnce(): AppSettingsEntity {
        val loaded = dao.getAppSettingsOnce() ?: AppSettingsEntity().also { dao.upsertAppSettings(it) }
        CurrencyFormatter.currentNoteMappingSettings = loaded
        return loaded
    }

    suspend fun updateAppSettings(transform: (AppSettingsEntity) -> AppSettingsEntity): AppSettingsEntity {
        val current = getAppSettingsOnce()
        val transformed = transform(current)
        val updated = transformed.copy(
            id = 1,
            pinCode = PinSecurityUtil.normalizeForStorage(transformed.pinCode),
            fontFamilyKey = if (transformed.fontFamilyKey == "CUSTOM") "IBM_PLEX" else transformed.fontFamilyKey
        )
        dao.upsertAppSettings(updated)
        CurrencyFormatter.currentNoteMappingSettings = updated
        triggerSilentAutoBackup()
        return updated
    }

    // --- Batch 5: Trash Bin (سلة المحذوفات) ---
    suspend fun permanentlyDeleteShoppingItem(itemId: Long) {
        dao.deletePriceHistoryForShoppingItem(itemId)
        dao.permanentlyDeleteShoppingItem(itemId)
    }

    suspend fun permanentlyDeletePassingExpense(expenseId: Long) {
        dao.permanentlyDeletePassingExpense(expenseId)
    }

    suspend fun permanentlyDeleteVendor(vendorId: Long) {
        dao.permanentlyDeleteVendor(vendorId)
    }

    suspend fun purgeExpiredTrashOlderThanDays(days: Int) {
        val safeDays = days.coerceIn(7, 90).toLong()
        val cutoff = System.currentTimeMillis() - (safeDays * 24L * 60L * 60L * 1000L)
        dao.purgeExpiredTrashShoppingItems(cutoff)
        dao.purgeExpiredTrashPassingExpenses(cutoff)
        dao.purgeExpiredTrashVendors(cutoff)
    }

    suspend fun emptyAllTrash() {
        dao.emptyTrashShoppingItems()
        dao.emptyTrashPassingExpenses()
        dao.emptyTrashVendors()
    }

    // --- Batch 6: Full Backup & Restore (تصدير واستيراد نسخة احتياطية شاملة) ---
    suspend fun exportFullBackupJson(): String {
        val payload = FullBackupPayload(
            exportedAt = System.currentTimeMillis(),
            vendors = dao.getAllVendorsForBackup(),
            rounds = dao.getAllRoundsForBackup(),
            shoppingItems = dao.getAllShoppingItemsForBackup(),
            vendorPayments = dao.getAllVendorPaymentsForBackup(),
            passingExpenses = dao.getAllPassingExpensesForBackup(),
            dictionaryItems = dao.getAllDictionaryItemsForBackup(),
            priceHistory = dao.getAllPriceHistoryForBackup(),
            appSettings = getAppSettingsOnce(),
            recurringItems = dao.getAllRecurringItemsForBackup()
        )
        return BackupManager.encodeToJson(payload)
    }

    suspend fun importFullBackupJson(rawJson: String): Result<FullBackupPayload> {
        val parsedResult = BackupManager.decodeFromJson(rawJson)
        return parsedResult.onSuccess { payload ->
            dao.restoreFullDatabaseBackup(
                vendors = payload.vendors,
                rounds = payload.rounds,
                shoppingItems = payload.shoppingItems,
                vendorPayments = payload.vendorPayments,
                passingExpenses = payload.passingExpenses,
                dictionaryItems = payload.dictionaryItems,
                priceHistory = payload.priceHistory,
                appSettings = payload.appSettings,
                recurringItems = payload.recurringItems
            )
            // Ensure an active round exists if backup didn't contain one
            ensureInitialized()
        }
    }
}


