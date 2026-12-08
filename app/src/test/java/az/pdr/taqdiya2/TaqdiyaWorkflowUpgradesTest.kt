package az.pdr.taqdiya2

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import az.pdr.taqdiya2.data.local.AppDatabase
import az.pdr.taqdiya2.data.local.AppSettingsEntity
import az.pdr.taqdiya2.data.local.DictionaryItemEntity
import az.pdr.taqdiya2.data.local.PriceHistoryEntity
import az.pdr.taqdiya2.data.local.RecurringItemEntity
import az.pdr.taqdiya2.data.local.ShoppingItemEntity
import az.pdr.taqdiya2.data.local.VendorEntity
import az.pdr.taqdiya2.data.repository.BatchImportEntry
import az.pdr.taqdiya2.data.repository.TaqdiyaRepository
import az.pdr.taqdiya2.util.AppThemeCatalog
import az.pdr.taqdiya2.util.BackupManager
import az.pdr.taqdiya2.util.CurrencyFormatter
import az.pdr.taqdiya2.util.EstimateSource
import az.pdr.taqdiya2.util.FullBackupPayload
import az.pdr.taqdiya2.util.PendingCostEstimator
import az.pdr.taqdiya2.util.PriceTrendAnalyzer
import az.pdr.taqdiya2.util.PriceTrendStatus
import az.pdr.taqdiya2.util.RecurrenceHelper
import az.pdr.taqdiya2.util.WhatsAppListParser
import az.pdr.taqdiya2.util.WidgetSortHelper
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TaqdiyaWorkflowUpgradesTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: TaqdiyaRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = TaqdiyaRepository(dao = db.taqdiyaDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `pending cost estimator handles weight count fixed explicit note and partial coverage`() {
        val pending = listOf(
            // 1. Explicit monetary note -> 5.0 DH
            ShoppingItemEntity(id = 1L, roundId = 1L, vendorId = 1L, name = "نعناع", note = "5 دراهم"),
            // 2. Weight with price history (same vendor preferred: 6 DH/kg * 2 = 12 DH)
            ShoppingItemEntity(id = 2L, roundId = 1L, vendorId = 2L, name = "بطاطا", note = "2 كيلو"),
            // 3. Count with "بلاطو" (30 eggs * 1.5 DH = 45 DH)
            ShoppingItemEntity(id = 3L, roundId = 1L, vendorId = 3L, name = "بيض", note = "بلاطو"),
            // 4. Fixed history lump sum -> 22.0 DH
            ShoppingItemEntity(id = 4L, roundId = 1L, vendorId = 1L, name = "زيتون", note = ""),
            // 5. Unknown item with no price anywhere -> NONE (triggers partial coverage)
            ShoppingItemEntity(id = 5L, roundId = 1L, vendorId = 1L, name = "حاجة جديدة", note = "")
        )

        val history = listOf(
            // Older or different vendor potato price (10 DH/kg) vs matching vendor (6 DH/kg)
            PriceHistoryEntity(
                id = 10L,
                itemName = "بطاطا",
                normalizedName = CurrencyFormatter.normalizeArabicName("بطاطا"),
                vendorId = 99L,
                vendorName = "بائع آخر",
                purchaseMode = "WEIGHT",
                unitPriceDirhams = 10.0,
                quantity = 1.0,
                totalPaidDirhams = 10.0,
                recordedAt = 2000L
            ),
            PriceHistoryEntity(
                id = 11L,
                itemName = "بطاطا",
                normalizedName = CurrencyFormatter.normalizeArabicName("بطاطا"),
                vendorId = 2L,
                vendorName = "مول الخضرة",
                purchaseMode = "WEIGHT",
                unitPriceDirhams = 6.0,
                quantity = 1.0,
                totalPaidDirhams = 6.0,
                recordedAt = 1000L
            ),
            PriceHistoryEntity(
                id = 12L,
                itemName = "بيض",
                normalizedName = CurrencyFormatter.normalizeArabicName("بيض"),
                vendorId = 3L,
                vendorName = "مول البيض",
                purchaseMode = "COUNT",
                unitPriceDirhams = 1.5,
                quantity = 30.0,
                totalPaidDirhams = 45.0,
                recordedAt = 1500L
            ),
            PriceHistoryEntity(
                id = 13L,
                itemName = "زيتون",
                normalizedName = CurrencyFormatter.normalizeArabicName("زيتون"),
                vendorId = 1L,
                vendorName = "العطار",
                purchaseMode = "FIXED",
                unitPriceDirhams = 22.0,
                quantity = 1.0,
                totalPaidDirhams = 22.0,
                recordedAt = 1500L
            )
        )

        val estimate = PendingCostEstimator.estimatePendingRound(
            pendingItems = pending,
            priceHistory = history,
            dictionaryItems = emptyList()
        )

        assertEquals(84.0, estimate.totalEstimatedDirhams, 0.001)
        assertEquals(4, estimate.pricedItemsCount)
        assertEquals(5, estimate.totalPendingItemsCount)
        assertTrue(estimate.isPartial)
        assertEquals(EstimateSource.EXPLICIT_NOTE, estimate.itemEstimates[1L]?.source)
        assertEquals(12.0, estimate.itemEstimates[2L]?.estimatedDirhams ?: 0.0, 0.001)
        assertEquals(45.0, estimate.itemEstimates[3L]?.estimatedDirhams ?: 0.0, 0.001)
        assertEquals(22.0, estimate.itemEstimates[4L]?.estimatedDirhams ?: 0.0, 0.001)
        assertEquals(EstimateSource.NONE, estimate.itemEstimates[5L]?.source)
        assertNull(estimate.itemEstimates[5L]?.estimatedDirhams)
    }

    @Test
    fun `whatsapp list parser supports exported format casual darija and duplicate detection`() {
        val vendors = listOf(
            VendorEntity(id = 1L, name = "العطار / مول الحانوت", iconKey = "store", sortOrder = 1),
            VendorEntity(id = 2L, name = "مول الخضرة", iconKey = "eco", sortOrder = 2),
            VendorEntity(id = 3L, name = "الدروݣري ومواد النظافة", iconKey = "cleaning", sortOrder = 3)
        )
        val dict = listOf(
            DictionaryItemEntity(
                id = 1L,
                name = "عدس",
                normalizedName = CurrencyFormatter.normalizeArabicName("عدس"),
                defaultVendorId = 1L
            )
        )
        val existing = listOf(
            ShoppingItemEntity(id = 50L, roundId = 1L, vendorId = 2L, name = "مطيشة", note = "كيلو")
        )

        // 1. Exported ShareText roundtrip
        val exportedText = CurrencyFormatter.buildShareText(
            vendors = vendors,
            items = listOf(
                ShoppingItemEntity(id = 51L, roundId = 1L, vendorId = 2L, name = "مطيشة", note = "نص كيلو"),
                ShoppingItemEntity(id = 52L, roundId = 1L, vendorId = 3L, name = "جافيل", note = "قرعة")
            )
        )
        val parsedExport = WhatsAppListParser.parse(
            rawText = exportedText,
            vendors = vendors,
            dictionaryItems = dict,
            existingActiveItems = existing,
            fallbackVendorId = 1L
        )
        assertEquals(2, parsedExport.size)
        val tomatoExport = parsedExport.first { it.name == "مطيشة" }
        assertEquals("نص كيلو", tomatoExport.note)
        assertEquals(2L, tomatoExport.suggestedVendorId)
        assertTrue(tomatoExport.alreadyInRound)
        val javelExport = parsedExport.first { it.name == "جافيل" }
        assertEquals("قرعة", javelExport.note)
        assertEquals(3L, javelExport.suggestedVendorId)
        assertFalse(javelExport.alreadyInRound)

        // 2. Casual Darija input (comma-separated, prefix/suffix qty, pumpkin guard)
        val casualText = """
            السلام عليكم
            2 كيلو بطاطا، نص كيلو عدس، نعناع 5 دراهم
            - قرعة خضراء (نص كيلو)
            مطيشة 2 كيلو
        """.trimIndent()
        val parsedCasual = WhatsAppListParser.parse(
            rawText = casualText,
            vendors = vendors,
            dictionaryItems = dict,
            existingActiveItems = existing,
            fallbackVendorId = 1L
        )
        assertEquals(5, parsedCasual.size)

        val batata = parsedCasual[0]
        assertEquals("بطاطا", batata.name)
        assertEquals("2 كيلو", batata.note)
        assertEquals(2L, batata.suggestedVendorId)

        val adas = parsedCasual[1]
        assertEquals("عدس", adas.name)
        assertEquals("نص كيلو", adas.note)
        assertEquals(1L, adas.suggestedVendorId)

        val naana = parsedCasual[2]
        assertEquals("نعناع", naana.name)
        assertEquals("5 دراهم", naana.note)
        assertEquals(2L, naana.suggestedVendorId)

        val pumpkin = parsedCasual[3]
        assertEquals("قرعة خضراء", pumpkin.name)
        assertEquals("نص كيلو", pumpkin.note)

        val tomatoCasual = parsedCasual[4]
        assertEquals("مطيشة", tomatoCasual.name)
        assertTrue(tomatoCasual.alreadyInRound)
    }

    @Test
    fun `repository prevents duplicates supports batch import move vendor and scoped market reorder`() = runBlocking {
        repository.ensureInitialized()
        val dao = db.taqdiyaDao()
        val round = dao.getActiveRoundOnce()
        assertNotNull(round)
        val roundId = round!!.id
        val vendors = dao.getActiveVendorsOnce()
            .sortedWith(compareBy<VendorEntity> { it.sortOrder }.thenBy { it.id })
        assertTrue(vendors.size >= 4)

        val v1 = vendors[0]
        val v2 = vendors[1]
        val v3 = vendors[2]
        val v4 = vendors[3]

        // 1. Add item then add duplicate with new note -> merges instead of creating 2 rows
        val firstAdd = repository.addOrMergeShoppingItemAndLearn(roundId, "بطاطا", "", v2.id)
        assertFalse(firstAdd.wasMergedWithExisting)

        val mergedAdd = repository.addOrMergeShoppingItemAndLearn(roundId, "بطاطا", "2 كيلو", v2.id)
        assertTrue(mergedAdd.wasMergedWithExisting)
        assertEquals(firstAdd.item.id, mergedAdd.item.id)
        assertEquals("2 كيلو", mergedAdd.item.note)
        assertEquals("", mergedAdd.previousSnapshot?.note)

        val roundItemsAfterMerge = dao.getItemsForRoundOnce(roundId).filter { !it.isDeleted }
        assertEquals(1, roundItemsAfterMerge.count { it.name == "بطاطا" })

        // 2. Batch import: adds new item, updates empty note on existing item, skips duplicate with existing note
        repository.addOrMergeShoppingItemAndLearn(roundId, "بصلة", "", v2.id)
        val batchResult = repository.importItemsBatch(
            roundId = roundId,
            entries = listOf(
                BatchImportEntry(name = "بطاطا", note = "3 كيلو", vendorId = v2.id), // skipped (already has note)
                BatchImportEntry(name = "بصلة", note = "كيلو", vendorId = v2.id),    // note updated
                BatchImportEntry(name = "تفاح", note = "نص كيلو", vendorId = v3.id)  // newly created
            ),
            updateEmptyNotesOnDuplicate = true
        )
        assertEquals(1, batchResult.createdItems.size)
        assertEquals("تفاح", batchResult.createdItems.first().name)
        assertEquals(1, batchResult.updatedPreviousSnapshots.size)
        assertEquals(1, batchResult.skippedDuplicatesCount)

        // 3. Move item to another vendor & set as default in dictionary
        val appleItem = batchResult.createdItems.first()
        repository.moveShoppingItemToVendor(appleItem, newVendorId = v1.id, alsoSetAsDefaultVendor = true)
        val movedApple = dao.getItemsForRoundOnce(roundId).first { it.id == appleItem.id }
        assertEquals(v1.id, movedApple.vendorId)
        val appleDict = dao.getDictionaryItemByNormalizedName(CurrencyFormatter.normalizeArabicName("تفاح"))
        assertEquals(v1.id, appleDict?.defaultVendorId)

        // 4. Scoped market reorder skips hidden empty vendors (e.g. v3 has no items, market has [v1, v2, v4])
        val scopedMarketIds = listOf(v1.id, v2.id, v4.id)
        repository.moveVendorOrder(vendorId = v4.id, moveUp = true, scopedVendorIds = scopedMarketIds)
        val reordered = dao.getActiveVendorsOnce()
            .sortedWith(compareBy<VendorEntity> { it.sortOrder }.thenBy { it.id })
        val marketOrderAfter = reordered.filter { it.id in scopedMarketIds }.map { it.id }
        assertEquals(listOf(v1.id, v4.id, v2.id), marketOrderAfter)
    }

    @Test
    fun `price trend analyzer respects configurable threshold sensitivity and baseline mode`() {
        val history = listOf(
            PriceHistoryEntity(
                id = 1L,
                itemName = "مطيشة",
                normalizedName = "مطيشه",
                vendorId = 1L,
                vendorName = "مول الخضرة",
                purchaseMode = "WEIGHT",
                unitPriceDirhams = 10.0, // latest
                quantity = 1.0,
                totalPaidDirhams = 10.0,
                recordedAt = 3000L
            ),
            PriceHistoryEntity(
                id = 2L,
                itemName = "مطيشة",
                normalizedName = "مطيشه",
                vendorId = 1L,
                vendorName = "مول الخضرة",
                purchaseMode = "WEIGHT",
                unitPriceDirhams = 6.0,
                quantity = 1.0,
                totalPaidDirhams = 6.0,
                recordedAt = 2000L
            )
        )
        // Average is 8.0 DH, last is 10.0 DH. Current price = 9.0 DH:
        // vs Avg (8.0): +12.5% -> EXPENSIVE at 5% and 10%, STABLE at 15%
        val evalAt5 = PriceTrendAnalyzer.evaluateItemPrice(
            currentUnitPriceDirhams = 9.0,
            purchaseMode = "WEIGHT",
            itemHistory = history,
            thresholdPercent = 5,
            useLastAsBaseline = false
        )
        assertEquals(PriceTrendStatus.EXPENSIVE, evalAt5.status)
        assertEquals(8.0, evalAt5.referenceUsualDirhams, 0.001)

        val evalAt15 = PriceTrendAnalyzer.evaluateItemPrice(
            currentUnitPriceDirhams = 9.0,
            purchaseMode = "WEIGHT",
            itemHistory = history,
            thresholdPercent = 15,
            useLastAsBaseline = false
        )
        assertEquals(PriceTrendStatus.STABLE, evalAt15.status)

        // vs Last (10.0): -10.0% -> CHEAPER at 10%
        val evalLastBaseline = PriceTrendAnalyzer.evaluateItemPrice(
            currentUnitPriceDirhams = 9.0,
            purchaseMode = "WEIGHT",
            itemHistory = history,
            thresholdPercent = 10,
            useLastAsBaseline = true
        )
        assertEquals(PriceTrendStatus.CHEAPER, evalLastBaseline.status)
        assertEquals(10.0, evalLastBaseline.referenceUsualDirhams, 0.001)
    }

    @Test
    fun `money presets csv, default round title, share bullet styles and estimated prices roundtrip cleanly`() {
        val parsed = CurrencyFormatter.parseMoneyPresetsCsv("300, 50, 50, -5, 100.5, abc", listOf(50.0, 100.0))
        assertEquals(listOf(50.0, 100.5, 300.0), parsed)
        assertEquals("50,100.5,300", CurrencyFormatter.formatMoneyPresetsCsv(parsed))

        val staticTitle = CurrencyFormatter.resolveDefaultRoundTitle("تقدية الأسبوع", autoDate = false)
        assertEquals("تقدية الأسبوع", staticTitle)

        val datedTitle = CurrencyFormatter.resolveDefaultRoundTitle("تقدية الأسبوع", autoDate = true, nowMillis = 1700000000000L)
        assertTrue(datedTitle.startsWith("تقدية الأسبوع - "))

        val vendors = listOf(
            VendorEntity(id = 1L, name = "العطار", iconKey = "store", sortOrder = 1)
        )
        val items = listOf(
            ShoppingItemEntity(id = 10L, roundId = 1L, vendorId = 1L, name = "أتاي", note = "علبة"),
            ShoppingItemEntity(id = 11L, roundId = 1L, vendorId = 1L, name = "سكر", note = "2 كيلو")
        )
        val shared = CurrencyFormatter.buildShareText(
            vendors = vendors,
            items = items,
            bulletStyle = "NUMBER",
            estimatedItemAmounts = mapOf(10L to 12.0, 11L to 14.0),
            includeEstimatedPrices = true
        )
        assertTrue(shared.contains("1. أتاي (علبة) [~12 درهم]"))
        assertTrue(shared.contains("2. سكر (2 كيلو) [~14 درهم]"))
        assertTrue(shared.contains("التقدير: ~26 درهم"))

        val reimported = WhatsAppListParser.parse(
            rawText = shared,
            vendors = vendors,
            dictionaryItems = emptyList(),
            existingActiveItems = emptyList(),
            fallbackVendorId = 1L
        )
        assertEquals(2, reimported.size)
        assertEquals("أتاي", reimported[0].name)
        assertEquals("علبة", reimported[0].note)
        assertEquals("سكر", reimported[1].name)
        assertEquals("2 كيلو", reimported[1].note)
    }

    @Test
    fun `backup manager and repository persist all new settings and honor custom trash retention`() = runBlocking {
        val customSettings = AppSettingsEntity(
            id = 1,
            priceTrendThresholdPercent = 15,
            priceTrendUseLastAsBaseline = true,
            pocketBudgetPresetsCsv = "100,250,500",
            cleaningFeePresetsCsv = "3,6",
            fixedAmountPresetsCsv = "2,5,10,50",
            frequentChipsLimit = 6,
            showPreDepartureEstimateStrip = false,
            startupTabMode = "REMEMBER_LAST",
            hapticFeedbackEnabled = false,
            defaultRoundTitle = "تقدية نهاية الأسبوع",
            autoDateRoundTitle = true,
            defaultRolloverUnpurchased = false,
            autoCarryoverLeftoverPocket = false,
            autoSettleVendorPendingBalance = false,
            trashRetentionDays = 7,
            shareIncludeEstimatedPrices = true,
            shareBulletStyle = "DOT"
        )

        val payload = FullBackupPayload(
            exportedAt = 123456L,
            vendors = listOf(VendorEntity(id = 1L, name = "العطار", iconKey = "store", sortOrder = 1)),
            rounds = emptyList(),
            shoppingItems = emptyList(),
            vendorPayments = emptyList(),
            passingExpenses = emptyList(),
            dictionaryItems = emptyList(),
            priceHistory = emptyList(),
            appSettings = customSettings
        )
        val json = BackupManager.encodeToJson(payload)
        val decoded = BackupManager.decodeFromJson(json).getOrThrow().appSettings

        assertEquals(15, decoded.priceTrendThresholdPercent)
        assertTrue(decoded.priceTrendUseLastAsBaseline)
        assertEquals("100,250,500", decoded.pocketBudgetPresetsCsv)
        assertEquals("3,6", decoded.cleaningFeePresetsCsv)
        assertEquals("2,5,10,50", decoded.fixedAmountPresetsCsv)
        assertEquals(6, decoded.frequentChipsLimit)
        assertFalse(decoded.showPreDepartureEstimateStrip)
        assertEquals("REMEMBER_LAST", decoded.startupTabMode)
        assertFalse(decoded.hapticFeedbackEnabled)
        assertEquals("تقدية نهاية الأسبوع", decoded.defaultRoundTitle)
        assertTrue(decoded.autoDateRoundTitle)
        assertFalse(decoded.defaultRolloverUnpurchased)
        assertFalse(decoded.autoCarryoverLeftoverPocket)
        assertFalse(decoded.autoSettleVendorPendingBalance)
        assertEquals(7, decoded.trashRetentionDays)
        assertTrue(decoded.shareIncludeEstimatedPrices)
        assertEquals("DOT", decoded.shareBulletStyle)

        repository.ensureInitialized()
        repository.updateAppSettings { customSettings }
        val loaded = db.taqdiyaDao().getAppSettingsOnce()
        assertNotNull(loaded)
        assertEquals(7, loaded?.trashRetentionDays)
        assertEquals("REMEMBER_LAST", loaded?.startupTabMode)
        assertEquals("تقدية نهاية الأسبوع", loaded?.defaultRoundTitle)
    }

    @Test
    fun `karui themes, recurrence shorthand parsing, and widget sort opacity helpers behave correctly`() {
        assertEquals(AppThemeCatalog.PALETTE_KARUI_AMBER, AppThemeCatalog.normalizePalette("KARUI_AMBER"))
        assertEquals(AppThemeCatalog.PALETTE_KARUI_OLED, AppThemeCatalog.normalizePalette("KARUI_OLED"))
        assertEquals(AppThemeCatalog.PALETTE_TERRACOTTA, AppThemeCatalog.normalizePalette("UNKNOWN"))
        assertTrue(AppThemeCatalog.isDarkFirstPalette(AppThemeCatalog.PALETTE_KARUI_AMBER))
        assertTrue(AppThemeCatalog.isDarkFirstPalette(AppThemeCatalog.PALETTE_KARUI_OLED))
        assertFalse(AppThemeCatalog.isDarkFirstPalette(AppThemeCatalog.PALETTE_TERRACOTTA))

        val (dailyName, dailyRule) = RecurrenceHelper.parseRecurrenceInput("حليب !1d")
        assertEquals("حليب", dailyName)
        assertEquals(RecurrenceHelper.RULE_DAILY, dailyRule)

        val (weeklyName, weeklyRule) = RecurrenceHelper.parseRecurrenceInput("خبز !1w")
        assertEquals("خبز", weeklyName)
        assertEquals(RecurrenceHelper.RULE_WEEKLY, weeklyRule)

        val (monthlyName, monthlyRule) = RecurrenceHelper.parseRecurrenceInput("!1m زيت العود")
        assertEquals("زيت العود", monthlyName)
        assertEquals(RecurrenceHelper.RULE_MONTHLY, monthlyRule)

        assertEquals(WidgetSortHelper.MODE_ALPHABETICAL, WidgetSortHelper.nextSortMode(WidgetSortHelper.MODE_PINNED_RECENT))
        assertEquals(WidgetSortHelper.MODE_VENDOR, WidgetSortHelper.nextSortMode(WidgetSortHelper.MODE_ALPHABETICAL))
        assertEquals(WidgetSortHelper.MODE_PINNED_RECENT, WidgetSortHelper.nextSortMode(WidgetSortHelper.MODE_VENDOR))
        assertEquals(45, WidgetSortHelper.normalizeOpacity(50))
        assertEquals(15, WidgetSortHelper.normalizeOpacity(5))
    }

    @Test
    fun `pinning, recurring auto-injection, and backup payload preserve karui fields`() = runBlocking {
        repository.ensureInitialized()
        val dao = db.taqdiyaDao()
        val round = dao.getActiveRoundOnce()!!
        val vendor = dao.getActiveVendorsOnce().first()

        val added = repository.addShoppingItemAndLearn(
            roundId = round.id,
            name = "قهوة",
            note = "نص كيلو",
            vendorId = vendor.id,
            isPinned = true,
            recurrenceRule = RecurrenceHelper.RULE_WEEKLY
        )
        assertTrue(added.isPinned)
        assertEquals(RecurrenceHelper.RULE_WEEKLY, added.recurrenceRule)

        val recurringList = dao.getRecurringItemsOnce()
        assertEquals(1, recurringList.size)
        assertEquals("قهوة", recurringList.first().name)

        // Force due timestamp into the past and ensure processDueRecurringItems injects a fresh item when removed
        dao.permanentlyDeleteShoppingItem(added.id)
        dao.updateRecurringItem(recurringList.first().copy(nextDueAt = 100L))
        val injectedCount = repository.processDueRecurringItems(nowMillis = 10_000_000L)
        assertEquals(1, injectedCount)

        val roundItems = dao.getItemsForRoundOnce(round.id).filter { !it.isDeleted }
        assertTrue(roundItems.any { it.name == "قهوة" && it.recurrenceRule == RecurrenceHelper.RULE_WEEKLY })

        // Calling processDueRecurringItems again should not duplicate because item already exists in active round
        val duplicateInject = repository.processDueRecurringItems(nowMillis = 20_000_000L)
        assertEquals(0, duplicateInject)

        val backupPayload = FullBackupPayload(
            exportedAt = 555555L,
            vendors = listOf(vendor),
            rounds = listOf(round),
            shoppingItems = roundItems,
            vendorPayments = emptyList(),
            passingExpenses = emptyList(),
            dictionaryItems = emptyList(),
            priceHistory = emptyList(),
            appSettings = AppSettingsEntity(
                id = 1,
                themeMode = "DARK",
                colorPalette = AppThemeCatalog.PALETTE_KARUI_AMBER,
                widgetBackgroundOpacity = 45,
                widgetSortMode = WidgetSortHelper.MODE_ALPHABETICAL,
                quickCaptureNotificationEnabled = true
            ),
            recurringItems = listOf(
                RecurringItemEntity(
                    id = 9L,
                    name = "حليب",
                    normalizedName = CurrencyFormatter.normalizeArabicName("حليب"),
                    note = "لتر",
                    vendorId = vendor.id,
                    recurrenceRule = RecurrenceHelper.RULE_DAILY,
                    nextDueAt = 999999L
                )
            )
        )
        val json = BackupManager.encodeToJson(backupPayload)
        val decoded = BackupManager.decodeFromJson(json).getOrThrow()
        assertEquals(AppThemeCatalog.PALETTE_KARUI_AMBER, decoded.appSettings.colorPalette)
        assertEquals(45, decoded.appSettings.widgetBackgroundOpacity)
        assertEquals(WidgetSortHelper.MODE_ALPHABETICAL, decoded.appSettings.widgetSortMode)
        assertTrue(decoded.appSettings.quickCaptureNotificationEnabled)
        assertEquals(1, decoded.recurringItems.size)
        assertEquals("حليب", decoded.recurringItems.first().name)
    }
}
