package com.example.data

object ChannelArabizer {

    // Regex families from specification Section 3.2
    private val BEIN_REGEX = Regex("""^bein sports (max )?hd ?(\d+)$""")
    private val BEIN_SIMPLE_REGEX = Regex("""^bein sports (max )?(\d+)$""")
    private val HD_SD_SUFFIX_REGEX = Regex(""" (hd|sd|fhd|uhd|4k|hevc|mpeg4?|h26[45]|ac3|mp4|dolby|tv|sat)$""")
    private val HD_SD_ONLY_REGEX = Regex(""" (hd|sd|fhd|uhd|4k|hevc|mpeg4?|h26[45]|ac3|mp4|dolby)$""")
    private val MBC_NUM_REGEX = Regex("""^mbc (\d)$""")
    private val AD_SPORT_REGEX = Regex("""^ad sports? (\d)$""")
    private val KSA_SPORT_REGEX = Regex("""^ksa sports? (\d)$""")

    private val SKIP_ARABIZE_RX = Regex("""(?:^|[^a-z0-9])(test|spare|feed|promo|ota|data|radio)(?:$|[^a-z0-9])""", RegexOption.IGNORE_CASE)
    private val DROP_TOKENS = setOf("hd", "sd", "fhd", "uhd", "4k", "hevc", "mpeg", "mpeg4", "h265", "h264", "ac3", "mp4", "dolby", "the", "ch", "for", "of")
    private val VOWELS = setOf('a', 'e', 'i', 'o', 'u', 'y')
    private val ARABIC_CHAR_REGEX = Regex("""[\u0600-\u06FF]""")
    private val CAMEL_SPLIT_1 = Regex("""([a-z])([A-Z])""")
    private val CAMEL_SPLIT_2 = Regex("""([A-Z]+)([A-Z][a-z])""")
    private val NON_ALNUM_REGEX = Regex("""[^a-zA-Z0-9]+""")
    private val LETTERS_PLUS_DIGIT_REGEX = Regex("""^([a-zA-Z]+)(\d)$""")
    private val PURE_DIGITS_REGEX = Regex("""^\d+$""")

    // Classification regexes preserving both exact N5300 6-group separation and Spec 8-D coverage
    private val TEST_RX = Regex(
        """(?:^|[^a-z0-9])(test|spare|feed|promo|ota|data|radio|service|demo|blank|unnamed|null)(?:$|[^a-z0-9])"""
    )

    private val ISLAMIC_RX = Regex(
        """\b(quran|quraan|alquran|iqraa|iqra|huda|hoda|rahma|alrahma|resala|resalah|alresala|makkah|mecca|madina|madinah|alsalam|salam|sunnah|sunna|karamah|islam|islamic|imam|majd|almajd|magd|almagd|alnas|hekma|rawda|alfath|fath|basira|basirah|afasy|alafasy|nada|kawthar|safa|wesal|waad|iman|eman|azhari|azhar|tarteel|daawah|dawah|zad|nbowa|nbawi|haj|othaimeen|malakoot|keraza|fadjr|menhag)\b|قرآن|قران|اقرأ|إقرأ|الهدى|الرحمة|الرسالة|مكة|المدينة|السلام|السنة|إسلام|اسلام|المجد|الناس|الحكمة|الفتح|العفاسي|الندى|الكوثر|صفا|وصال|الوعد|الإيمان|الازهري|كرامة|الامام|زاد|الحج|النبوية|النبوي|العثيمين"""
    )

    private val EGYPTIAN_DRAMA_RX = Regex(
        """(drama|mosalsal|mosalsalat|mosalsalate|mosalslat|moslslat|muslsalat|muslslat|hakayat|hekayat|hikayat|hekaya|hareem|masraheyat|sa3aa|sa3a|hawanem|hawanim|zilzal|ostora|maspero|moga ?comedy|nile ?comedy|darbaka|series)|دراما|مسلسلات|مسلسل|حكايات|حكاية|حريم|مسرحيات|ساعة|هوانم|زلزال|اسطورة|ماسبيرو|كوميدي"""
    )

    private val FOREIGN_MOVIES_RX = Regex(
        """(mbc ?2|mbc ?max|mbc ?action|mbc ?bollywood|mbc ?variety|dubai ?one|zee ?aflam|zee ?cinema|b4u ?aflam|b4u ?plus|b4u ?movies|fox ?movies|fox ?action|fox ?family|top ?movies|mix ?hollywood|mix ?one|mix ?movies|\bmix\b|one ?movies|scare|horror|star ?movies|osn ?movies|paramount|hollywood|bollywood|action|axn|hbo|syfy|amc|\btcm\b|tnt|movie|movies|majestic|cinemax|thriller|oscar|hindi|hendi)|ام بي سي 2|ام بي سي ماكس|ام بي سي اكشن|ام بي سي بوليوود|دبي وان|زي افلام|بي فور يو|فوكس موفيز|فوكس اكشن|توب موفيز|ميكس هوليوود|هوليوود|بوليوود|اكشن|أكشن|رعب|ماجستيك|موفيز|اوسكار|هندي"""
    )

    private val ARABIC_MOVIES_RX = Regex(
        """(aflam|cinema|cima|film|films|classic|zaman|toktok|egybest|baitak)|افلام|أفلام|سينما|كلاسيك|سيما|فيلم|زمان|توك توك|بيتك"""
    )

    private val NEWS_RX = Regex(
        """news|jazeera|arabiya|hadath|ekhbaria|ekhbariya|asharq|bbc|cnn|france ?24|rt ?arab|cnbc|alhurra|hurra|mayadeen|akhbar|ghad|dw ?arabia|cgtn|alam|mubasher|mekameleen|echorouk|ahrar|haqiqa|masirah|alaan|الاخبارية|الجزيرة|العربية|الحدث|الحرة|نيوز|الميادين|الغد|الشرق|العالم|مباشر|مكملين|الشروق|الاحرار|الحقيقة|المسيرة|الان|اخبار|أخبار"""
    )

    private val SPORTS_RX = Regex(
        """sport|sports|bein|kass|ahly|zamalek|racing|heddaf|ssc|ontime|on ?time|football|soccer|eurosport|wwe|kora|koora|رياض|سبورت|الاهلي|الأهلي|الزمالك|الكاس|كأس|الهداف|اون تايم|بي ان|ريسنج|كورة"""
    )

    private val KIDS_RX = Regex(
        """kids|toon|baby|cartoon|cn ?arabia|spacetoon|mbc ?3|toyor|karameesh|jannah|junior|majid|سبيس|كرتون|كيدز|اطفال|أطفال|طيور|كراميش|جونيور|ماجد"""
    )

    private val MUSIC_RX = Regex(
        """music|clip|mazzika|melody|sha3beyat|njoom|hits|pop|موسيق|ميوزيك|كليب|مزيكا|ميلودي|شعبيات|نجوم|هيتس|بوب"""
    )

    fun swapBytes(s: String): String {
        if (s.isEmpty()) return s
        val sb = StringBuilder(s.length)
        for (ch in s) {
            val c = ch.code
            sb.append((((c and 0xFF) shl 8) or (c ushr 8)).toChar())
        }
        return sb.toString()
    }

    fun normalize(name: String): String =
        name.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()

    fun shouldSkipName(name: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return true
        return SKIP_ARABIZE_RX.containsMatchIn(trimmed)
    }

    /**
     * Exact Section 3.2 / 8-A known-channel lookup (`arab(name)`).
     */
    fun arabizeKnown(
        name: String,
        userDict: Map<String, String> = emptyMap(),
    ): String? {
        val rawNorm = normalize(name)
        if (rawNorm.isEmpty()) return null

        userDict[rawNorm]?.let { return it }

        // Handle "beIN SPORTS HD2" and "beIN SPORTS MAX HD 1"
        BEIN_REGEX.find(rawNorm)?.let { m ->
            val mid = if (m.groupValues[1].isNotEmpty()) "ماكس " else ""
            return "بي ان سبورت $mid${m.groupValues[2]}"
        }

        val stripped = rawNorm.replace(HD_SD_ONLY_REGEX, "").trim()
        val strippedExtra = rawNorm.replace(HD_SD_SUFFIX_REGEX, "").trim()
        userDict[stripped]?.let { return it }
        userDict[strippedExtra]?.let { return it }

        BEIN_SIMPLE_REGEX.find(stripped)?.let { m ->
            val mid = if (m.groupValues[1].isNotEmpty()) "ماكس " else ""
            return "بي ان سبورت $mid${m.groupValues[2]}"
        }
        MBC_NUM_REGEX.find(stripped)?.let { return "ام بي سي ${it.groupValues[1]}" }
        AD_SPORT_REGEX.find(stripped)?.let { return "ابو ظبي الرياضية ${it.groupValues[1]}" }
        KSA_SPORT_REGEX.find(stripped)?.let { return "السعودية الرياضية ${it.groupValues[1]}" }

        return Dictionaries.KNOWN_CHANNELS[rawNorm]
            ?: Dictionaries.KNOWN_CHANNELS[stripped]
            ?: Dictionaries.KNOWN_CHANNELS[strippedExtra]
            ?: Dictionaries.KNOWN_CHANNELS_COMPACT[rawNorm.replace(" ", "")]
            ?: Dictionaries.KNOWN_CHANNELS_COMPACT[stripped.replace(" ", "")]
            ?: Dictionaries.KNOWN_CHANNELS_COMPACT[strippedExtra.replace(" ", "")]
    }

    /**
     * Exact Section 3.2 strict dictionary-based auto Arabization (`auto(name)`).
     * Never guesses phonetically unless `allowPhoneticFallback = true`.
     * If ANY token is unknown (and phonetic fallback is off), returns null and reports unknownWords.
     */
    fun autoArabize(
        name: String,
        userDict: Map<String, String> = emptyMap(),
        allowPhoneticFallback: Boolean = false,
    ): AutoArabizeResult {
        if (name.isBlank()) return AutoArabizeResult(null, emptyList())
        if (ARABIC_CHAR_REGEX.containsMatchIn(name)) return AutoArabizeResult(null, emptyList())

        // Split camelCase (`AlHayat` -> `Al Hayat`, `ElBalad` -> `El Balad`), then split on non-alphanumerics
        val camelSplit = name
            .replace(CAMEL_SPLIT_2, "$1 $2")
            .replace(CAMEL_SPLIT_1, "$1 $2")
        val rawTokens = camelSplit
            .split(NON_ALNUM_REGEX)
            .filter { it.isNotBlank() }

        val out = mutableListOf<String>()
        val unknowns = mutableListOf<String>()
        var prefixAl = false
        var hasAnyArabicToken = false

        for (rawTok in rawTokens) {
            val lower = rawTok.lowercase()
            if (lower in DROP_TOKENS) continue

            if (lower == "al" || lower == "el") {
                prefixAl = true
                continue
            }

            val resolved = resolveToken(
                rawTok = rawTok,
                lower = lower,
                userDict = userDict,
                allowPhoneticFallback = allowPhoneticFallback,
            )

            if (resolved == null) {
                unknowns.add(lower)
                continue
            }

            val withPrefix = if (prefixAl) {
                prefixAl = false
                if (resolved.startsWith("ال") || resolved.firstOrNull()?.isDigit() == true) {
                    resolved
                } else {
                    "ال$resolved"
                }
            } else {
                resolved
            }

            if (ARABIC_CHAR_REGEX.containsMatchIn(withPrefix)) {
                hasAnyArabicToken = true
            }
            out.add(withPrefix)
        }

        if (unknowns.isNotEmpty() || !hasAnyArabicToken || out.isEmpty()) {
            return AutoArabizeResult(arabicName = null, unknownWords = unknowns)
        }

        return AutoArabizeResult(
            arabicName = out.joinToString(" ").replace(Regex("\\s+"), " ").trim(),
            unknownWords = emptyList(),
        )
    }

    private fun resolveToken(
        rawTok: String,
        lower: String,
        userDict: Map<String, String>,
        allowPhoneticFallback: Boolean,
    ): String? {
        // 1. User dictionary (highest priority)
        userDict[lower]?.let { return it }

        // 2. Built-in word dictionary (Section 8-B)
        Dictionaries.WORD_DICTIONARY[lower]?.let { return it }

        // 3. Fused prefix (`alyoom`, `alsa3eed`, `elbalad`): strip al/el if remainder >= 3 letters
        if ((lower.startsWith("al") || lower.startsWith("el")) && lower.length >= 5) {
            val rem = lower.substring(2)
            val base = userDict[rem] ?: Dictionaries.WORD_DICTIONARY[rem]
            if (base != null) {
                return if (base.startsWith("ال")) base else "ال$base"
            }
        }

        // 4. Letters + single digit (`majd3` -> `مجد 3`)
        LETTERS_PLUS_DIGIT_REGEX.find(lower)?.let { m ->
            val wordPart = m.groupValues[1]
            val digitPart = m.groupValues[2]
            val wordAr = userDict[wordPart]
                ?: Dictionaries.WORD_DICTIONARY[wordPart]
                ?: if ((wordPart.startsWith("al") || wordPart.startsWith("el")) && wordPart.length >= 5) {
                    val rem = wordPart.substring(2)
                    val b = userDict[rem] ?: Dictionaries.WORD_DICTIONARY[rem]
                    b?.let { if (it.startsWith("ال")) it else "ال$it" }
                } else null
            if (wordAr != null) {
                return "$wordAr $digitPart"
            }
        }

        // 5. Pure digits kept as-is
        if (PURE_DIGITS_REGEX.matches(lower)) {
            return lower
        }

        // 6. All-caps acronyms of 2-3 letters, or 4 letters with no vowel (Section 8-C)
        val isAllUpperLetters = rawTok.all { it in 'A'..'Z' }
        val hasNoVowel = rawTok.lowercase().none { it in VOWELS }
        if (isAllUpperLetters && ((rawTok.length in 2..3) || (rawTok.length == 4 && hasNoVowel))) {
            val spelled = rawTok.mapNotNull { Dictionaries.ACRONYM_LETTERS[it] }
            if (spelled.size == rawTok.length) {
                return spelled.joinToString(" ")
            }
        }

        // 6.5 Strict dictionary-only compound segmentation for glued satellite names (e.g. ROTANACINEMA, ALHAYATDRAMA)
        if (lower.length >= 6 && lower.all { it in 'a'..'z' || it in '0'..'9' }) {
            segmentCompoundWord(lower, userDict)?.let { return it }
        }

        // 7. Optional phonetic fallback (OFF by default!)
        if (allowPhoneticFallback && lower.any { it in 'a'..'z' }) {
            val phonetic = transliterateLatinToArabic(lower)
            if (phonetic.isNotEmpty()) return phonetic
        }

        return null
    }

    /**
     * Exact dynamic-programming splitter for glued compound English channel words.
     * Succeeds ONLY when 100% of the string decomposes into known dictionary words / digits (zero guessing).
     */
    private fun segmentCompoundWord(
        lower: String,
        userDict: Map<String, String>,
    ): String? {
        val n = lower.length
        val best = arrayOfNulls<List<String>>(n + 1)
        best[0] = emptyList()

        for (i in 0 until n) {
            val prev = best[i] ?: continue
            // Match userDict / WORD_DICTIONARY tokens (length >= 3) or single digits
            val ch = lower[i]
            if (ch in '0'..'9') {
                val end = i + 1
                val cand = prev + ch.toString()
                if (best[end] == null || cand.size < best[end]!!.size) {
                    best[end] = cand
                }
            }
            for (word in Dictionaries.SEGMENT_WORDS) {
                val end = i + word.length
                if (end <= n && lower.startsWith(word, i)) {
                    val ar = userDict[word] ?: Dictionaries.WORD_DICTIONARY[word] ?: continue
                    val cand = prev + ar
                    if (best[end] == null || cand.size < best[end]!!.size) {
                        best[end] = cand
                    }
                }
            }
            // Allow glued "al" / "el" prefix before a known word
            if (i + 5 <= n && (lower.startsWith("al", i) || lower.startsWith("el", i))) {
                val start = i + 2
                for (word in Dictionaries.SEGMENT_WORDS) {
                    val end = start + word.length
                    if (end <= n && lower.startsWith(word, start)) {
                        val ar = userDict[word] ?: Dictionaries.WORD_DICTIONARY[word] ?: continue
                        val prefixed = if (ar.startsWith("ال")) ar else "ال$ar"
                        val cand = prev + prefixed
                        if (best[end] == null || cand.size < best[end]!!.size) {
                            best[end] = cand
                        }
                    }
                }
            }
        }
        val parts = best[n] ?: return null
        return if (parts.size in 2..5) parts.joinToString(" ") else null
    }

    private fun transliterateLatinToArabic(raw: String): String {
        val s = raw.lowercase()
        val sb = StringBuilder()
        var i = 0
        while (i < s.length) {
            val rem = s.substring(i)
            when {
                rem.startsWith("tion") -> { sb.append("شن"); i += 4 }
                rem.startsWith("sh") -> { sb.append("ش"); i += 2 }
                rem.startsWith("ch") -> { sb.append("تش"); i += 2 }
                rem.startsWith("th") -> { sb.append("ث"); i += 2 }
                rem.startsWith("ph") -> { sb.append("ف"); i += 2 }
                rem.startsWith("gh") -> { sb.append("غ"); i += 2 }
                rem.startsWith("kh") -> { sb.append("خ"); i += 2 }
                rem.startsWith("ee") || rem.startsWith("ea") -> { sb.append("ي"); i += 2 }
                rem.startsWith("oo") || rem.startsWith("ou") -> { sb.append("و"); i += 2 }
                rem.startsWith("qu") -> { sb.append("كو"); i += 2 }
                else -> {
                    val ch = s[i]
                    sb.append(
                        when (ch) {
                            'a' -> "ا"
                            'b' -> "ب"
                            'c' -> if (i + 1 < s.length && s[i + 1] in "eiy") "س" else "ك"
                            'd' -> "د"
                            'e' -> if (i == 0) "اي" else if (i == s.lastIndex) "" else "ي"
                            'f' -> "ف"
                            'g' -> "ج"
                            'h' -> "ه"
                            'i' -> "ي"
                            'j' -> "ج"
                            'k' -> "ك"
                            'l' -> "ل"
                            'm' -> "م"
                            'n' -> "ن"
                            'o' -> "و"
                            'p' -> "ب"
                            'q' -> "ق"
                            'r' -> "ر"
                            's' -> "س"
                            't' -> "ت"
                            'u' -> "و"
                            'v' -> "ف"
                            'w' -> "و"
                            'x' -> "كس"
                            'y' -> "ي"
                            'z' -> "ز"
                            '3' -> "ع"
                            '7' -> "ح"
                            in '0'..'9' -> ch.toString()
                            else -> ""
                        }
                    )
                    i++
                }
            }
        }
        return sb.toString()
    }

    fun classify(
        englishName: String,
        arabicName: String,
        matchedKnownDict: Boolean = false,
    ): ChannelCategory {
        val combined = "$englishName $arabicName".lowercase()
        if (TEST_RX.containsMatchIn(combined)) return ChannelCategory.TEST
        if (ISLAMIC_RX.containsMatchIn(combined)) return ChannelCategory.ISLAMIC
        if (EGYPTIAN_DRAMA_RX.containsMatchIn(combined)) return ChannelCategory.EGYPTIAN_DRAMA
        if (FOREIGN_MOVIES_RX.containsMatchIn(combined)) return ChannelCategory.FOREIGN_MOVIES
        if (ARABIC_MOVIES_RX.containsMatchIn(combined)) return ChannelCategory.ARABIC_MOVIES
        if (NEWS_RX.containsMatchIn(combined)) return ChannelCategory.NEWS
        if (SPORTS_RX.containsMatchIn(combined)) return ChannelCategory.SPORTS
        if (KIDS_RX.containsMatchIn(combined)) return ChannelCategory.KIDS
        if (MUSIC_RX.containsMatchIn(combined)) return ChannelCategory.MUSIC
        if (matchedKnownDict || arabicName != englishName) return ChannelCategory.GENERAL
        return ChannelCategory.OTHER
    }

    fun parseUserDictionaryText(text: String): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        text.split('\n').forEach { line ->
            val idx = line.indexOf('=')
            if (idx > 0) {
                val key = line.substring(0, idx).trim().lowercase()
                val value = line.substring(idx + 1).trim()
                if (key.isNotEmpty() && value.isNotEmpty()) {
                    map[key] = value
                }
            }
        }
        return map
    }

    /**
     * Appends top 60 unknown words (>= 3 letters, not already listed) as `word=` lines.
     */
    fun mergeUnknownWordsIntoDictText(
        currentText: String,
        unknownCounts: Map<String, Int>,
        limit: Int = 60,
    ): String {
        val existingKeys = currentText
            .split('\n')
            .mapNotNull { line ->
                val idx = line.indexOf('=')
                if (idx > 0) line.substring(0, idx).trim().lowercase() else null
            }
            .toSet()

        val topNew = unknownCounts.entries
            .filter { (word, _) -> word.length >= 3 && word.any { it in 'a'..'z' } && word !in existingKeys }
            .sortedByDescending { it.value }
            .take(limit)
            .map { "${it.key}=" }

        if (topNew.isEmpty()) return currentText
        val trimmed = currentText.trimEnd()
        return if (trimmed.isEmpty()) {
            topNew.joinToString("\n")
        } else {
            trimmed + "\n" + topNew.joinToString("\n")
        }
    }

    fun processChannels(
        channels: List<ChannelEntry>,
        enableKnownArabization: Boolean,
        enableAutoSpelling: Boolean,
        allowPhoneticFallback: Boolean,
        sortMode: SortMode,
        customOrderText: String,
        userDictMap: Map<String, String>,
    ): ProcessResult {
        val working = channels.map { it.copy() }.toMutableList()
        val usedKnownNames = working.map { it.arabicName }.toMutableSet()
        val unknownCounts = LinkedHashMap<String, Int>()
        var newlyArabized = 0
        var knownCount = 0
        var autoCount = 0

        for (i in working.indices) {
            val item = working[i]
            // Never overwrite manual edits or already translated rows
            if (item.isManualName || item.arabicName != item.englishName) continue
            if (shouldSkipName(item.englishName)) continue

            var matchedKnown = false
            var candidate: String? = null

            // 1. Known channels dictionary (Section 8-A) — used at most once per file!
            if (enableKnownArabization) {
                val known = arabizeKnown(item.englishName, userDictMap)
                if (known != null && !usedKnownNames.contains(known)) {
                    candidate = known
                    matchedKnown = true
                    usedKnownNames.add(known)
                    knownCount++
                }
            }

            // 2. Strict dictionary auto-spelling (Section 3.2 + 8-B + 8-C)
            if (candidate == null && enableAutoSpelling) {
                val autoRes = autoArabize(
                    name = item.englishName,
                    userDict = userDictMap,
                    allowPhoneticFallback = allowPhoneticFallback,
                )
                if (autoRes.arabicName != null) {
                    candidate = autoRes.arabicName
                    autoCount++
                } else {
                    autoRes.unknownWords.forEach { w ->
                        unknownCounts[w] = (unknownCounts[w] ?: 0) + 1
                    }
                }
            }

            if (candidate != null) {
                val newCat = if (item.isManualCategory) {
                    item.category
                } else {
                    classify(item.englishName, candidate, matchedKnown)
                }
                working[i] = item.copy(
                    arabicName = candidate,
                    matchedKnownDict = matchedKnown,
                    isAiTranslated = false,
                    category = newCat,
                )
                newlyArabized++
            }
        }

        // Refresh categories for non-pinned entries
        for (i in working.indices) {
            val item = working[i]
            if (!item.isManualCategory) {
                working[i] = item.copy(
                    category = classify(item.englishName, item.arabicName, item.matchedKnownDict)
                )
            }
        }

        val unmatched = mutableListOf<String>()
        val byDb = working.groupBy { it.dbIndex }
        val sortedResult = mutableListOf<ChannelEntry>()

        when (sortMode) {
            SortMode.SMART_N5300 -> {
                for (dbIdx in byDb.keys.sorted()) {
                    val list = byDb[dbIdx].orEmpty()
                        .sortedWith(compareBy<ChannelEntry>({ it.category.order }, { it.oldMajor }, { it.srvIdText }))
                        .mapIndexed { idx, ch -> ch.copy(newMajor = idx + 1) }
                    sortedResult.addAll(list)
                }
            }

            SortMode.SPEC_CATEGORY -> {
                for (dbIdx in byDb.keys.sorted()) {
                    val list = byDb[dbIdx].orEmpty()
                        .sortedWith(compareBy<ChannelEntry>({ it.category.specOrder }, { it.oldMajor }, { it.srvIdText }))
                        .mapIndexed { idx, ch -> ch.copy(newMajor = idx + 1) }
                    sortedResult.addAll(list)
                }
            }

            SortMode.KEEP_ORIGINAL -> {
                for (dbIdx in byDb.keys.sorted()) {
                    val list = byDb[dbIdx].orEmpty()
                        .sortedWith(compareBy<ChannelEntry>({ it.oldMajor }, { it.srvIdText }))
                        .map { it.copy(newMajor = it.oldMajor) }
                    sortedResult.addAll(list)
                }
            }

            SortMode.CUSTOM -> {
                val lines = customOrderText
                    .split('\n')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }

                val positionMap = HashMap<String, Int>()
                val hitIndices = HashSet<Int>()

                lines.forEachIndexed { lineIdx, line ->
                    val kl = line.lowercase()
                    val kn = normalize(line).replace(HD_SD_SUFFIX_REGEX, "").trim()
                    val numTarget = kl.toIntOrNull()
                    for (ch in working) {
                        if (positionMap.containsKey(ch.id)) continue
                        val matches = if (numTarget != null) {
                            ch.oldMajor == numTarget
                        } else {
                            ch.arabicName.lowercase() == kl ||
                                ch.englishName.lowercase() == kl ||
                                (kn.isNotEmpty() && normalize(ch.englishName).replace(HD_SD_SUFFIX_REGEX, "").trim() == kn)
                        }
                        if (matches) {
                            positionMap[ch.id] = lineIdx
                            hitIndices.add(lineIdx)
                        }
                    }
                }

                lines.forEachIndexed { idx, line ->
                    if (!hitIndices.contains(idx)) unmatched.add(line)
                }

                for (dbIdx in byDb.keys.sorted()) {
                    val list = byDb[dbIdx].orEmpty()
                        .sortedWith(
                            compareBy<ChannelEntry>(
                                { positionMap[it.id] ?: Int.MAX_VALUE },
                                { it.oldMajor },
                                { it.srvIdText },
                            )
                        )
                        .mapIndexed { idx, ch -> ch.copy(newMajor = idx + 1) }
                    sortedResult.addAll(list)
                }
            }
        }

        return ProcessResult(
            channels = sortedResult,
            newlyArabizedCount = newlyArabized,
            knownMatchedCount = knownCount,
            autoMatchedCount = autoCount,
            unknownWordCounts = unknownCounts,
            unmatchedCustomLines = unmatched,
        )
    }
}
