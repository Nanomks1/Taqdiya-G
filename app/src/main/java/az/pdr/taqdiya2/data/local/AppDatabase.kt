package az.pdr.taqdiya2.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        VendorEntity::class,
        ShoppingRoundEntity::class,
        ShoppingItemEntity::class,
        VendorPaymentEntity::class,
        PassingExpenseEntity::class,
        DictionaryItemEntity::class,
        PriceHistoryEntity::class,
        AppSettingsEntity::class,
        RecurringItemEntity::class
    ],
    version = 12,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun taqdiyaDao(): TaqdiyaDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Safe no-op or column preservation for legacy schema v1->v2
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Safe no-op or column preservation for legacy schema v2->v3
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Safe no-op or column preservation for legacy schema v3->v4
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE dictionary_items ADD COLUMN customUnitsCsv TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE app_settings ADD COLUMN privacyMaskPocketOnly INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE app_settings ADD COLUMN colorPalette TEXT NOT NULL DEFAULT 'TERRACOTTA'")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN animationMode TEXT NOT NULL DEFAULT 'LIGHT'")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE app_settings ADD COLUMN fontFamilyKey TEXT NOT NULL DEFAULT 'IBM_PLEX'")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN customFontRegularName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN customFontMediumName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN customFontBoldName TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE dictionary_items ADD COLUMN secondaryVendorIdsCsv TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE app_settings ADD COLUMN autoLinkMoneyToFixed INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN autoLinkCountToCount INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN autoLinkWeightToWeight INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN defaultPricingTab TEXT NOT NULL DEFAULT 'WEIGHT'")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN enableQuickFixedBuyButton INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN weightUnitsCsv TEXT NOT NULL DEFAULT '${AppSettingsEntity.DEFAULT_WEIGHT_UNITS_CSV}'")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN fixedUnitsCsv TEXT NOT NULL DEFAULT '${AppSettingsEntity.DEFAULT_FIXED_UNITS_CSV}'")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN countUnitsCsv TEXT NOT NULL DEFAULT '${AppSettingsEntity.DEFAULT_COUNT_UNITS_CSV}'")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN autoKeepScreenAwakeInMarket INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN defaultPricingCurrencyInRials INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN showCleaningFeeOption INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN showPriceTrendBadges INTEGER NOT NULL DEFAULT 1")
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE app_settings ADD COLUMN priceTrendThresholdPercent INTEGER NOT NULL DEFAULT 5")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN priceTrendUseLastAsBaseline INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN pocketBudgetPresetsCsv TEXT NOT NULL DEFAULT '${AppSettingsEntity.DEFAULT_POCKET_BUDGET_PRESETS_CSV}'")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN cleaningFeePresetsCsv TEXT NOT NULL DEFAULT '${AppSettingsEntity.DEFAULT_CLEANING_FEE_PRESETS_CSV}'")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN fixedAmountPresetsCsv TEXT NOT NULL DEFAULT '${AppSettingsEntity.DEFAULT_FIXED_AMOUNT_PRESETS_CSV}'")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN frequentChipsLimit INTEGER NOT NULL DEFAULT 12")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN showPreDepartureEstimateStrip INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN startupTabMode TEXT NOT NULL DEFAULT 'PREP'")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN hapticFeedbackEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN defaultRoundTitle TEXT NOT NULL DEFAULT '${AppSettingsEntity.DEFAULT_ROUND_TITLE}'")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN autoDateRoundTitle INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN defaultRolloverUnpurchased INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN autoCarryoverLeftoverPocket INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN autoSettleVendorPendingBalance INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN trashRetentionDays INTEGER NOT NULL DEFAULT 30")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN shareIncludeEstimatedPrices INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN shareBulletStyle TEXT NOT NULL DEFAULT 'DASH'")
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE shopping_items ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE shopping_items ADD COLUMN recurrenceRule TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN widgetBackgroundOpacity INTEGER NOT NULL DEFAULT 100")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN widgetSortMode TEXT NOT NULL DEFAULT 'PINNED_RECENT'")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN quickCaptureNotificationEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recurring_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `normalizedName` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `vendorId` INTEGER NOT NULL,
                        `recurrenceRule` TEXT NOT NULL,
                        `isPinned` INTEGER NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `lastTriggeredAt` INTEGER NOT NULL,
                        `nextDueAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_items_normalizedName` ON `recurring_items` (`normalizedName`)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "taqdiya_ledger.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11,
                        MIGRATION_11_12
                    )
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
