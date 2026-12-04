package az.pdr.taqdiya2.util

import az.pdr.taqdiya2.data.local.DictionaryItemEntity
import az.pdr.taqdiya2.data.local.ShoppingItemEntity
import az.pdr.taqdiya2.data.local.VendorEntity

data class ParsedWhatsAppCandidate(
    val key: String,
    val rawText: String,
    val name: String,
    val note: String,
    val suggestedVendorId: Long,
    val alreadyInRound: Boolean
)

object WhatsAppListParser {

    private val DECORATIVE_LINE_REGEX = Regex("^[=\\-_─*•·\\s]+$")
    private val LEADING_BULLET_REGEX = Regex("^(?:[-•*✅☑☐🛒]+|\\[\\s?[xX]?\\s?]|\\d+[.)\\-]\\s*)\\s*")
    private val BRACKET_SECTION_REGEX = Regex("^\\[\\s*(.+?)\\s*]$")
    private val SINGLE_VENDOR_EXPORT_HEADER_REGEX = Regex("^قائمة\\s+التقدية\\s*[-–—]\\s*(.+?):?$")
    private val TRAILING_PARENS_REGEX = Regex("^(.+?)\\s*\\(([^()]+)\\)\\s*$")
    private val TRAILING_ESTIMATED_PRICE_REGEX = Regex("\\s*\\[~\\s*\\d+(?:[.,]\\d+)?\\s*(?:دراهم|درهم|د\\.م)\\s*]\\s*$")
    private val ITEM_COLON_SPLIT_REGEX = Regex("^(.+?)\\s*[:\\-]\\s+(.+)$")
    private val COMMA_LIST_SPLIT_REGEX = Regex("\\s*(?:[،؛;]|(?<!\\d),(?!\\d))\\s*")

    private val BOILERPLATE_PREFIXES = listOf(
        "قائمة النواقص للتقدية",
        "قائمة التقدية فارغة",
        "المجموع:",
        "المجموع :",
        "السلام عليكم",
        "جيب معاك",
        "جيب لنا",
        "الله يرحم الوالدين",
        "عافاك"
    )

    // Recognized Moroccan quantity/price phrases
    private val PREFIX_UNIT_PHRASE_REGEX = Regex(
        "^(?:" +
            "نص\\s+رابعة|نصف\\s+رابعة|3\\s*رابعات|ثلاث\\s+رابعات|رابعة|" +
            "نص\\s+كيلو|نصف\\s+كيلو|نص\\s+بلاطو|نصف\\s+بلاطو|بلاطو|" +
            "\\d+(?:[.,]\\d+)?\\s*(?:دراهم|درهم|د\\.م|دم|dh|dhs|ريال|أريال|اريال|كيلو|كغ|kg|غرام|غ|g|لتر|يترو|علبة|علب|قرعة|قراعي|باكية|باكيات|حبة|حبات|قطعة|قطع|ربطة|ربطات|خنيشة|خنيشات|بيضات|بيضة)|" +
            "(?:كيلو|علبة|قرعة|باكية|ربطة|خنيشة)\\s*(?:صغيرة|صغير|متوسطة|متوسط|كبيرة|كبير)?" +
            ")\\s+(?:من\\s+)?(.+)$",
        RegexOption.IGNORE_CASE
    )

    private val SUFFIX_UNIT_PHRASE_REGEX = Regex(
        "^(.+?)\\s+(?:بـ?\\s*)?(" +
            "نص\\s+رابعة|نصف\\s+رابعة|3\\s*رابعات|ثلاث\\s+رابعات|رابعة|" +
            "نص\\s+كيلو|نصف\\s+كيلو|نص\\s+بلاطو|نصف\\s+بلاطو|بلاطو|" +
            "\\d+(?:[.,]\\d+)?\\s*(?:دراهم|درهم|د\\.م|دم|dh|dhs|ريال|أريال|اريال|كيلو|كغ|kg|غرام|غ|g|لتر|يترو|علبة|علب|قرعة|قراعي|باكية|باكيات|حبة|حبات|قطعة|قطع|ربطة|ربطات|خنيشة|خنيشات|بيضات|بيضة)|" +
            "(?:كيلو|علبة|قرعة|باكية|ربطة|خنيشة)\\s*(?:صغيرة|صغير|متوسطة|متوسط|كبيرة|كبير)?" +
            ")$",
        RegexOption.IGNORE_CASE
    )

    private val PUMPKIN_GUARD_PREFIXES = listOf("قرعة خضراء", "قرعة حمراء", "قرعة سلوي", "قرعة سلوى")

    fun parse(
        rawText: String,
        vendors: List<VendorEntity>,
        dictionaryItems: List<DictionaryItemEntity>,
        existingActiveItems: List<ShoppingItemEntity>,
        fallbackVendorId: Long? = null
    ): List<ParsedWhatsAppCandidate> {
        if (rawText.isBlank() || vendors.isEmpty()) return emptyList()

        val defaultVendorId = fallbackVendorId?.takeIf { id -> vendors.any { it.id == id } }
            ?: vendors.first().id
        val existingUnpurchasedNorms = existingActiveItems
            .filter { !it.isDeleted && !it.isPurchased }
            .map { CurrencyFormatter.normalizeArabicName(it.name) }
            .toSet()

        val lines = rawText.replace("\r\n", "\n").split('\n')
        val results = mutableListOf<ParsedWhatsAppCandidate>()
        val seenNormsInImport = LinkedHashMap<String, Int>()
        var currentSectionVendorId: Long? = null
        var candidateIndex = 0

        for (rawLine in lines) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || DECORATIVE_LINE_REGEX.matches(trimmed)) continue

            val cleanedHeaderCheck = trimmed.replace("*", "").replace("🛒", "").trim()
            if (BOILERPLATE_PREFIXES.any { cleanedHeaderCheck.startsWith(it) }) continue

            // 1. Check for `[ Vendor Name ]` section header from `buildShareText`
            val bracketMatch = BRACKET_SECTION_REGEX.matchEntire(cleanedHeaderCheck)
            if (bracketMatch != null) {
                val sectionName = bracketMatch.groupValues[1].trim()
                if (sectionName == "متفرقات") {
                    currentSectionVendorId = null
                } else {
                    findVendorMatch(sectionName, vendors)?.let { currentSectionVendorId = it.id }
                }
                continue
            }

            // 2. Check for `قائمة التقدية - Vendor Name:` single-vendor export header
            val singleExportMatch = SINGLE_VENDOR_EXPORT_HEADER_REGEX.matchEntire(cleanedHeaderCheck)
            if (singleExportMatch != null) {
                val sectionName = singleExportMatch.groupValues[1].trim()
                findVendorMatch(sectionName, vendors)?.let { currentSectionVendorId = it.id }
                continue
            }

            // 3. Check for standalone vendor header ending with `:` (e.g. `مول الخضرة:`)
            if (cleanedHeaderCheck.endsWith(":") && !cleanedHeaderCheck.contains('،') && !cleanedHeaderCheck.contains(',')) {
                val possibleVendor = cleanedHeaderCheck.removeSuffix(":").trim()
                val matchedVendor = findVendorMatch(possibleVendor, vendors)
                if (matchedVendor != null) {
                    currentSectionVendorId = matchedVendor.id
                    continue
                }
                // Generic header like "النواقص:" -> skip header line
                if (possibleVendor.length <= 20 && !possibleVendor.any { it.isDigit() }) {
                    continue
                }
            }

            // 4. Split comma/semicolon-separated items on a single line
            val chunks = trimmed.split(COMMA_LIST_SPLIT_REGEX)
            for (chunk in chunks) {
                val itemRaw = chunk.trim()
                    .replace(LEADING_BULLET_REGEX, "")
                    .replace("*", "")
                    .trim()
                if (itemRaw.isEmpty() || DECORATIVE_LINE_REGEX.matches(itemRaw)) continue
                if (BOILERPLATE_PREFIXES.any { itemRaw.startsWith(it) }) continue

                val (parsedName, parsedNote) = extractNameAndNote(itemRaw)
                val cleanName = parsedName.trim()
                if (cleanName.isEmpty()) continue
                val cleanNote = parsedNote.trim()
                val normName = CurrencyFormatter.normalizeArabicName(cleanName)
                if (normName.isEmpty()) continue

                val suggestedVendorId = resolveVendorId(
                    itemName = cleanName,
                    sectionVendorId = currentSectionVendorId,
                    vendors = vendors,
                    dictionaryItems = dictionaryItems,
                    fallbackVendorId = defaultVendorId
                )

                val existingIdx = seenNormsInImport[normName]
                if (existingIdx != null) {
                    // Merge duplicate inside the same pasted text instead of duplicating rows
                    val prev = results[existingIdx]
                    if (prev.note.isBlank() && cleanNote.isNotBlank()) {
                        results[existingIdx] = prev.copy(note = cleanNote)
                    }
                    continue
                }

                seenNormsInImport[normName] = results.size
                results.add(
                    ParsedWhatsAppCandidate(
                        key = "wa_${candidateIndex++}_$normName",
                        rawText = itemRaw,
                        name = cleanName,
                        note = cleanNote,
                        suggestedVendorId = suggestedVendorId,
                        alreadyInRound = normName in existingUnpurchasedNorms
                    )
                )
            }
        }

        return results
    }

    internal fun extractNameAndNote(itemText: String): Pair<String, String> {
        val clean = itemText.trim().replace(TRAILING_ESTIMATED_PRICE_REGEX, "").trim()

        // 1. Exported parentheses format: "مطيشة (2 كيلو)"
        TRAILING_PARENS_REGEX.matchEntire(clean)?.let { match ->
            val namePart = match.groupValues[1].trim()
            val notePart = match.groupValues[2].trim()
            if (namePart.isNotEmpty()) {
                return namePart to notePart
            }
        }

        // 2. Colon / dash inside item: "بطاطا: 2 كيلو" or "أتاي - علبة كبيرة"
        ITEM_COLON_SPLIT_REGEX.matchEntire(clean)?.let { match ->
            val left = match.groupValues[1].trim()
            val right = match.groupValues[2].trim()
            if (left.isNotEmpty() && right.isNotEmpty()) {
                return left to right
            }
        }

        // Guard Moroccan pumpkin names ("قرعة خضراء", "قرعة حمراء", "قرعة سلوي")
        val normClean = CurrencyFormatter.normalizeArabicName(clean)
        val isPumpkin = PUMPKIN_GUARD_PREFIXES.any {
            normClean.startsWith(CurrencyFormatter.normalizeArabicName(it))
        }

        // 3. Prefix unit/price: "2 كيلو بطاطا", "نص كيلو عدس", "5 دراهم نعناع"
        if (!isPumpkin) {
            PREFIX_UNIT_PHRASE_REGEX.matchEntire(clean)?.let { match ->
                val fullMatch = clean.removeSuffix(match.groupValues[1]).trim()
                    .removeSuffix("من").trim()
                val restName = match.groupValues[1].trim()
                // Avoid stripping the entire item if restName is only an adjective like "كبيرة"
                val normRest = CurrencyFormatter.normalizeArabicName(restName)
                if (restName.isNotEmpty() &&
                    normRest !in setOf("صغيره", "صغير", "متوسطه", "متوسط", "كبيره", "كبير", "طري", "مطحون", "حبوب")
                ) {
                    return restName to fullMatch
                }
            }
        }

        // 4. Suffix unit/price: "بطاطا 2 كيلو", "نعناع 5 دراهم", "ربيع ب 3 دراهم"
        SUFFIX_UNIT_PHRASE_REGEX.matchEntire(clean)?.let { match ->
            val itemName = match.groupValues[1].trim()
            val unitOrMoney = match.groupValues[2].trim()
            val normItem = CurrencyFormatter.normalizeArabicName(itemName)
            // Keep "دجاجة متوسطة" or "قرعة خضراء" intact if suffix wasn't a real unit
            if (itemName.isNotEmpty() && unitOrMoney.isNotEmpty() && normItem != "قرعه") {
                return itemName to unitOrMoney
            }
        }

        return clean to ""
    }

    private fun findVendorMatch(query: String, vendors: List<VendorEntity>): VendorEntity? {
        val clean = query.trim()
        if (clean.isEmpty()) return null
        val normQuery = CurrencyFormatter.normalizeArabicName(clean)
        return vendors.firstOrNull {
            CurrencyFormatter.normalizeArabicName(it.name) == normQuery
        } ?: vendors.firstOrNull {
            CurrencyFormatter.matchesArabicQuery(it.name, clean)
        }
    }

    private fun resolveVendorId(
        itemName: String,
        sectionVendorId: Long?,
        vendors: List<VendorEntity>,
        dictionaryItems: List<DictionaryItemEntity>,
        fallbackVendorId: Long
    ): Long {
        if (sectionVendorId != null && vendors.any { it.id == sectionVendorId }) {
            return sectionVendorId
        }

        val norm = CurrencyFormatter.normalizeArabicName(itemName)
        val exactDict = dictionaryItems.firstOrNull {
            CurrencyFormatter.normalizeArabicName(it.name) == norm || it.normalizedName == norm
        } ?: dictionaryItems.firstOrNull {
            norm.length >= 3 && CurrencyFormatter.matchesArabicQuery(it.name, norm)
        }
        if (exactDict != null && vendors.any { it.id == exactDict.defaultVendorId }) {
            return exactDict.defaultVendorId
        }

        // Keyword fallback matching typical Moroccan market stalls
        val guessedVendor = when {
            norm.contains("مطيش") || norm.contains("بطاط") || norm.contains("بصل") ||
                norm.contains("خيزو") || norm.contains("فلف") || norm.contains("ربيع") ||
                norm.contains("نعناع") || norm.contains("معدنوس") || norm.contains("خس") ||
                norm.contains("قرعه خضراء") || norm.contains("قرعه حمراء") ->
                vendors.firstOrNull { it.iconKey == "eco" || it.name.contains("خضر") }

            norm.contains("بنان") || norm.contains("تفاح") || norm.contains("ليمون") ||
                norm.contains("مندرين") || norm.contains("دلاح") || norm.contains("عنب") ->
                vendors.firstOrNull { it.iconKey == "nutrition" || it.name.contains("فواكه") }

            norm.contains("لحم") || norm.contains("كفت") || norm.contains("دجاج") ||
                norm.contains("بيض") ->
                vendors.firstOrNull { it.iconKey == "set_meal" || it.iconKey == "egg" || it.name.contains("كزار") }

            norm.contains("جافيل") || norm.contains("تيد") || norm.contains("مسحوق") ||
                norm.contains("صابون") || norm.contains("سائل") ->
                vendors.firstOrNull { it.iconKey == "cleaning" || it.name.contains("درو") || it.name.contains("نظاف") }

            norm.contains("حوت") || norm.contains("سمك") || norm.contains("سردين") ->
                vendors.firstOrNull { it.iconKey == "fish" || it.name.contains("حوت") }

            norm.contains("اتاي") || norm.contains("سكر") || norm.contains("زيت") ||
                norm.contains("دقيق") || norm.contains("عدس") || norm.contains("لوبيا") ||
                norm.contains("حمص") || norm.contains("كمون") || norm.contains("ابزار") ||
                norm.contains("فرماج") || norm.contains("حليب") || norm.contains("قهوه") ->
                vendors.firstOrNull { it.iconKey == "store" || it.name.contains("عطار") || it.name.contains("حانوت") }

            else -> null
        }

        return guessedVendor?.id ?: fallbackVendorId
    }
}
