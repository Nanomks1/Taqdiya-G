package az.pdr.taqdiya2.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "vendors")
data class VendorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val specialty: String = "",
    val iconKey: String = "store",
    val sortOrder: Int = 0,
    // Positive (> 0): "بقا ليا عندو" (Vendor owes me change)
    // Negative (< 0): "بقا ليه عندي" (I owe the vendor money/change)
    val pendingBalanceDirhams: Double = 0.0,
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null
)

@Entity(tableName = "shopping_rounds")
data class ShoppingRoundEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val initialPocketDirhams: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis(),
    val isActive: Boolean = true,
    val isArchived: Boolean = false,
    val completedAt: Long? = null,
    val archivedTotalSpentDirhams: Double = 0.0,
    val archivedSavingsDirhams: Double = 0.0,
    val archivedItemsCount: Int = 0
)

@Entity(
    tableName = "shopping_items",
    indices = [Index("roundId"), Index("vendorId")]
)
data class ShoppingItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val roundId: Long,
    val vendorId: Long,
    val name: String,
    val note: String = "",
    val isPurchased: Boolean = false,
    val purchaseMode: String = "WEIGHT",
    val unitPriceDirhams: Double = 0.0,
    val quantity: Double = 1.0,
    val cleaningFeeDirhams: Double = 0.0,
    val totalDirhams: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val isPinned: Boolean = false,
    val recurrenceRule: String = ""
)

@Entity(
    tableName = "recurring_items",
    indices = [Index("normalizedName")]
)
data class RecurringItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val normalizedName: String,
    val note: String = "",
    val vendorId: Long,
    val recurrenceRule: String = "WEEKLY",
    val isPinned: Boolean = false,
    val isEnabled: Boolean = true,
    val lastTriggeredAt: Long = System.currentTimeMillis(),
    val nextDueAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "vendor_payments",
    indices = [Index(value = ["roundId", "vendorId"], unique = true)]
)
data class VendorPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val roundId: Long,
    val vendorId: Long,
    val calculatedTotalDirhams: Double,
    val actualPaidDirhams: Double,
    val forgivenDiscountDirhams: Double = 0.0,
    val recordedPendingChangeDirhams: Double = 0.0,
    val paidAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "passing_expenses",
    indices = [Index("roundId")]
)
data class PassingExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val roundId: Long,
    val title: String,
    val amountDirhams: Double,
    val createdAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null
)

@Entity(
    tableName = "dictionary_items",
    indices = [Index(value = ["normalizedName"], unique = true)]
)
data class DictionaryItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val normalizedName: String,
    val defaultVendorId: Long,
    val defaultNote: String = "",
    val customUnitsCsv: String = "",
    val usageCount: Int = 1,
    val lastPriceDirhams: Double = 0.0,
    val lastUpdated: Long = System.currentTimeMillis(),
    val secondaryVendorIdsCsv: String = ""
)

@Entity(
    tableName = "price_history",
    indices = [Index("normalizedName"), Index("shoppingItemId")]
)
data class PriceHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemName: String,
    val normalizedName: String,
    val vendorId: Long,
    val vendorName: String,
    val purchaseMode: String = "WEIGHT",
    val unitPriceDirhams: Double,
    val quantity: Double = 1.0,
    val totalPaidDirhams: Double,
    val shoppingItemId: Long? = null,
    val recordedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    // "LIGHT" (نهاري ساطع للسوق), "DARK" (ليلي مريح), "SYSTEM" (تلقائي)
    val themeMode: String = "LIGHT",
    // إظهار الريال بجانب الدرهم (1 درهم = 20 ريال)
    val showRial: Boolean = true,
    // "NORMAL" (100%), "LARGE" (110%), "EXTRA_LARGE" (120%)
    val uiScaleMode: String = "NORMAL",
    // عين الخصوصية: إخفاء المبالغ المالية برمز (***)
    val privacyMaskAmounts: Boolean = false,
    // نطاق عين الخصوصية: true = إخفاء المبلغ في الجيب فقط، false = إخفاء كل المبالغ
    val privacyMaskPocketOnly: Boolean = false,
    // رمز قفل التطبيق السري (4 أرقام، فارغ يعني بدون قفل)
    val pinCode: String = "",
    // نسق الألوان المختار: "TERRACOTTA", "VIBRANT_COBALT", "KARUI_AMBER", "KARUI_OLED"
    val colorPalette: String = "TERRACOTTA",
    // وضع الحركات البصرية (Animations): "FULL" (كاملة), "LIGHT" (خفيفة), "OFF" (إطفاء)
    val animationMode: String = "LIGHT",
    // عائلة الخط المختارة: "IBM_PLEX", "VAZIRMATN", "RUBIK", "BALOO", "SYSTEM"
    val fontFamilyKey: String = "IBM_PLEX",
    // أسماء ملفات الخطوط المخصصة المرفوعة يدوياً (.ttf / .otf)
    val customFontRegularName: String = "",
    val customFontMediumName: String = "",
    val customFontBoldName: String = "",
    // إعدادات ربط المقادير بحاسبة الثمن ("احسب الثمن") وخيارات السوق
    val autoLinkMoneyToFixed: Boolean = true,
    val autoLinkCountToCount: Boolean = true,
    val autoLinkWeightToWeight: Boolean = true,
    val defaultPricingTab: String = "WEIGHT",
    val enableQuickFixedBuyButton: Boolean = true,
    val weightUnitsCsv: String = DEFAULT_WEIGHT_UNITS_CSV,
    val fixedUnitsCsv: String = DEFAULT_FIXED_UNITS_CSV,
    val countUnitsCsv: String = DEFAULT_COUNT_UNITS_CSV,
    val autoKeepScreenAwakeInMarket: Boolean = true,
    val defaultPricingCurrencyInRials: Boolean = false,
    val showCleaningFeeOption: Boolean = true,
    val showPriceTrendBadges: Boolean = true,
    // قواعد مؤشر الغلاء والرخاء
    val priceTrendThresholdPercent: Int = 5,
    val priceTrendUseLastAsBaseline: Boolean = false,
    // اختصارات سريعة مخصصة (ميزانية الجيب، ثمن التنقية، المبلغ المقطوع)
    val pocketBudgetPresetsCsv: String = DEFAULT_POCKET_BUDGET_PRESETS_CSV,
    val cleaningFeePresetsCsv: String = DEFAULT_CLEANING_FEE_PRESETS_CSV,
    val fixedAmountPresetsCsv: String = DEFAULT_FIXED_AMOUNT_PRESETS_CSV,
    // شاشة التحضير والتشغيل
    val frequentChipsLimit: Int = 12,
    val showPreDepartureEstimateStrip: Boolean = true,
    val startupTabMode: String = "PREP",
    val hapticFeedbackEnabled: Boolean = true,
    // سلوك إنهاء الجولة والدفع وسلة المحذوفات
    val defaultRoundTitle: String = DEFAULT_ROUND_TITLE,
    val autoDateRoundTitle: Boolean = false,
    val defaultRolloverUnpurchased: Boolean = true,
    val autoCarryoverLeftoverPocket: Boolean = true,
    val autoSettleVendorPendingBalance: Boolean = true,
    val trashRetentionDays: Int = 30,
    // خيارات مشاركة القائمة (واتساب)
    val shareIncludeEstimatedPrices: Boolean = false,
    val shareBulletStyle: String = "DASH",
    // خيارات الويدجت والإضافة السريعة من شريط الإشعارات (مستوحاة من Karui)
    val widgetBackgroundOpacity: Int = 100,
    val widgetSortMode: String = "PINNED_RECENT",
    val quickCaptureNotificationEnabled: Boolean = false
) {
    companion object {
        const val DEFAULT_WEIGHT_UNITS_CSV =
            "كيلو,نص كيلو,2 كيلو,3 كيلو,رابعة,نص رابعة,3 رابعات,غرام"
        const val DEFAULT_FIXED_UNITS_CSV =
            "5 دراهم,10 دراهم,20 درهم,درهم,ريال"
        const val DEFAULT_COUNT_UNITS_CSV =
            "حبة,علبة,قرعة,باكية,بلاطو,خنيشة,ربطة,قبطة,كيس,حك,بيدوزة,كأس,قطعة,شاصية,خنشة"
        const val DEFAULT_POCKET_BUDGET_PRESETS_CSV = "50,100,150,200,300,500"
        const val DEFAULT_CLEANING_FEE_PRESETS_CSV = "2,3,4,5"
        const val DEFAULT_FIXED_AMOUNT_PRESETS_CSV = "1,2,3,5,10,15,20,30"
        const val DEFAULT_ROUND_TITLE = "جولة التقدية الحالية"
    }
}
