package az.pdr.taqdiya2

import az.pdr.taqdiya2.util.AppThemeCatalog
import az.pdr.taqdiya2.util.RecurrenceHelper
import az.pdr.taqdiya2.util.WidgetSortHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KaruiLogicUnitTest {

    @Test
    fun `karui theme catalog normalizes and detects dark-first themes`() {
        assertEquals(AppThemeCatalog.PALETTE_KARUI_AMBER, AppThemeCatalog.normalizePalette("KARUI_AMBER"))
        assertEquals(AppThemeCatalog.PALETTE_KARUI_OLED, AppThemeCatalog.normalizePalette("KARUI_OLED"))
        assertEquals(AppThemeCatalog.PALETTE_VIBRANT_COBALT, AppThemeCatalog.normalizePalette("VIBRANT_COBALT"))
        assertEquals(AppThemeCatalog.PALETTE_TERRACOTTA, AppThemeCatalog.normalizePalette("UNKNOWN_PALETTE"))

        assertTrue(AppThemeCatalog.isDarkFirstPalette(AppThemeCatalog.PALETTE_KARUI_AMBER))
        assertTrue(AppThemeCatalog.isDarkFirstPalette(AppThemeCatalog.PALETTE_KARUI_OLED))
        assertFalse(AppThemeCatalog.isDarkFirstPalette(AppThemeCatalog.PALETTE_TERRACOTTA))
        assertFalse(AppThemeCatalog.isDarkFirstPalette(AppThemeCatalog.PALETTE_VIBRANT_COBALT))
    }

    @Test
    fun `recurrence shorthand parsing and scheduling work as expected`() {
        val (dailyName, dailyRule) = RecurrenceHelper.parseRecurrenceInput("حليب !1d")
        assertEquals("حليب", dailyName)
        assertEquals(RecurrenceHelper.RULE_DAILY, dailyRule)

        val (threeDayName, threeDayRule) = RecurrenceHelper.parseRecurrenceInput("بيض !3d")
        assertEquals("بيض", threeDayName)
        assertEquals(RecurrenceHelper.RULE_EVERY_3_DAYS, threeDayRule)

        val (weeklyName, weeklyRule) = RecurrenceHelper.parseRecurrenceInput("خبز !1w")
        assertEquals("خبز", weeklyName)
        assertEquals(RecurrenceHelper.RULE_WEEKLY, weeklyRule)

        val (monthlyName, monthlyRule) = RecurrenceHelper.parseRecurrenceInput("!1m زيت العود")
        assertEquals("زيت العود", monthlyName)
        assertEquals(RecurrenceHelper.RULE_MONTHLY, monthlyRule)

        val (plainName, noRule) = RecurrenceHelper.parseRecurrenceInput("مطيشة")
        assertEquals("مطيشة", plainName)
        assertEquals(RecurrenceHelper.RULE_NONE, noRule)

        val now = 1_700_000_000_000L
        assertTrue(RecurrenceHelper.computeNextDueAt(now, RecurrenceHelper.RULE_DAILY) > now)
        assertTrue(RecurrenceHelper.computeNextDueAt(now, RecurrenceHelper.RULE_WEEKLY) > now)
        assertEquals(0L, RecurrenceHelper.computeNextDueAt(now, RecurrenceHelper.RULE_NONE))
    }

    @Test
    fun `widget sort mode cycling and opacity normalization work cleanly`() {
        assertEquals(WidgetSortHelper.MODE_ALPHABETICAL, WidgetSortHelper.nextSortMode(WidgetSortHelper.MODE_PINNED_RECENT))
        assertEquals(WidgetSortHelper.MODE_VENDOR, WidgetSortHelper.nextSortMode(WidgetSortHelper.MODE_ALPHABETICAL))
        assertEquals(WidgetSortHelper.MODE_PINNED_RECENT, WidgetSortHelper.nextSortMode(WidgetSortHelper.MODE_VENDOR))

        assertEquals(15, WidgetSortHelper.normalizeOpacity(0))
        assertEquals(15, WidgetSortHelper.normalizeOpacity(15))
        assertEquals(45, WidgetSortHelper.normalizeOpacity(45))
        assertEquals(75, WidgetSortHelper.normalizeOpacity(75))
        assertEquals(100, WidgetSortHelper.normalizeOpacity(100))
        assertEquals(100, WidgetSortHelper.normalizeOpacity(200))
    }
}
