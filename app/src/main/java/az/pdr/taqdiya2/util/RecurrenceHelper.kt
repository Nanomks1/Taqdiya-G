package az.pdr.taqdiya2.util

import java.util.Calendar

object RecurrenceHelper {
    const val RULE_NONE = ""
    const val RULE_DAILY = "DAILY"
    const val RULE_EVERY_3_DAYS = "EVERY_3_DAYS"
    const val RULE_WEEKLY = "WEEKLY"
    const val RULE_MONTHLY = "MONTHLY"

    val ALL_RULES: List<String> = listOf(
        RULE_NONE,
        RULE_DAILY,
        RULE_EVERY_3_DAYS,
        RULE_WEEKLY,
        RULE_MONTHLY
    )

    private val SHORTHAND_REGEX = Regex("""(?:^|\s)!(1d|3d|1w|1m)(?=\s|$)""", RegexOption.IGNORE_CASE)

    fun normalizeRule(raw: String?): String {
        return when (raw?.trim()?.uppercase()) {
            RULE_DAILY, "1D", "!1D" -> RULE_DAILY
            RULE_EVERY_3_DAYS, "3D", "!3D" -> RULE_EVERY_3_DAYS
            RULE_WEEKLY, "1W", "!1W" -> RULE_WEEKLY
            RULE_MONTHLY, "1M", "!1M" -> RULE_MONTHLY
            else -> RULE_NONE
        }
    }

    /**
     * Parses Karui-inspired recurrence shorthand markers such as:
     * "حليب !1d" -> Pair("حليب", RULE_DAILY)
     * "!1w زيت المائدة" -> Pair("زيت المائدة", RULE_WEEKLY)
     */
    fun parseRecurrenceInput(rawText: String): Pair<String, String> {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return "" to RULE_NONE
        val match = SHORTHAND_REGEX.find(trimmed) ?: return trimmed to RULE_NONE
        val code = match.groupValues.getOrNull(1)?.uppercase().orEmpty()
        val rule = when (code) {
            "1D" -> RULE_DAILY
            "3D" -> RULE_EVERY_3_DAYS
            "1W" -> RULE_WEEKLY
            "1M" -> RULE_MONTHLY
            else -> RULE_NONE
        }
        val cleanName = SHORTHAND_REGEX.replace(trimmed, " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        return cleanName to rule
    }

    fun computeNextDueAt(fromMillis: Long, rule: String): Long {
        val normalized = normalizeRule(rule)
        if (normalized == RULE_NONE) return 0L
        val cal = Calendar.getInstance().apply {
            timeInMillis = fromMillis
            set(Calendar.HOUR_OF_DAY, 6)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        when (normalized) {
            RULE_DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
            RULE_EVERY_3_DAYS -> cal.add(Calendar.DAY_OF_YEAR, 3)
            RULE_WEEKLY -> cal.add(Calendar.DAY_OF_YEAR, 7)
            RULE_MONTHLY -> cal.add(Calendar.MONTH, 1)
        }
        // Guard in case `fromMillis` was earlier than 06:00 on the same target day
        if (cal.timeInMillis <= fromMillis) {
            cal.timeInMillis = fromMillis + when (normalized) {
                RULE_DAILY -> 24L * 60L * 60L * 1000L
                RULE_EVERY_3_DAYS -> 3L * 24L * 60L * 60L * 1000L
                RULE_WEEKLY -> 7L * 24L * 60L * 60L * 1000L
                RULE_MONTHLY -> 30L * 24L * 60L * 60L * 1000L
                else -> 24L * 60L * 60L * 1000L
            }
        }
        return cal.timeInMillis
    }

    fun labelArabic(rule: String): String {
        return when (normalizeRule(rule)) {
            RULE_DAILY -> "يومي"
            RULE_EVERY_3_DAYS -> "كل 3 أيام"
            RULE_WEEKLY -> "أسبوعي"
            RULE_MONTHLY -> "شهري"
            else -> "مرة واحدة"
        }
    }

    fun shortCode(rule: String): String {
        return when (normalizeRule(rule)) {
            RULE_DAILY -> "!1d"
            RULE_EVERY_3_DAYS -> "!3d"
            RULE_WEEKLY -> "!1w"
            RULE_MONTHLY -> "!1m"
            else -> ""
        }
    }
}

object WidgetSortHelper {
    const val MODE_PINNED_RECENT = "PINNED_RECENT"
    const val MODE_ALPHABETICAL = "ALPHABETICAL"
    const val MODE_VENDOR = "VENDOR"

    fun normalizeSortMode(raw: String?): String {
        return when (raw?.trim()?.uppercase()) {
            MODE_ALPHABETICAL -> MODE_ALPHABETICAL
            MODE_VENDOR -> MODE_VENDOR
            else -> MODE_PINNED_RECENT
        }
    }

    fun nextSortMode(current: String?): String {
        return when (normalizeSortMode(current)) {
            MODE_PINNED_RECENT -> MODE_ALPHABETICAL
            MODE_ALPHABETICAL -> MODE_VENDOR
            else -> MODE_PINNED_RECENT
        }
    }

    fun labelArabic(mode: String?): String {
        return when (normalizeSortMode(mode)) {
            MODE_ALPHABETICAL -> "أبجدي"
            MODE_VENDOR -> "حسب البائع"
            else -> "المثبت والأحدث"
        }
    }

    fun normalizeOpacity(raw: Int): Int {
        return when (raw) {
            15, 45, 75, 100 -> raw
            in 0..29 -> 15
            in 30..59 -> 45
            in 60..87 -> 75
            else -> 100
        }
    }
}
