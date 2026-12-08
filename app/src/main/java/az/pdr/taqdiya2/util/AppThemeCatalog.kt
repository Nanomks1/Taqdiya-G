package az.pdr.taqdiya2.util

object AppThemeCatalog {
    const val PALETTE_TERRACOTTA = "TERRACOTTA"
    const val PALETTE_VIBRANT_COBALT = "VIBRANT_COBALT"
    const val PALETTE_KARUI_AMBER = "KARUI_AMBER"
    const val PALETTE_KARUI_OLED = "KARUI_OLED"

    fun normalizePalette(raw: String?): String {
        return when (raw?.trim()?.uppercase()) {
            PALETTE_VIBRANT_COBALT -> PALETTE_VIBRANT_COBALT
            PALETTE_KARUI_AMBER -> PALETTE_KARUI_AMBER
            PALETTE_KARUI_OLED -> PALETTE_KARUI_OLED
            else -> PALETTE_TERRACOTTA
        }
    }

    fun isDarkFirstPalette(paletteKey: String?): Boolean {
        val normalized = normalizePalette(paletteKey)
        return normalized == PALETTE_KARUI_AMBER || normalized == PALETTE_KARUI_OLED
    }

    fun paletteTitleArabic(paletteKey: String?): String {
        return when (normalizePalette(paletteKey)) {
            PALETTE_VIBRANT_COBALT -> "ياقوتي ومرجاني"
            PALETTE_KARUI_AMBER -> "كاروي الأصفر الداكن"
            PALETTE_KARUI_OLED -> "أسود ليلي نقي"
            else -> "زمرد وعنبر"
        }
    }
}
