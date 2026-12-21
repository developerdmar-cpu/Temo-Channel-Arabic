package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class TrustedResolveResult(
    val results: Map<String, String>,
    val sources: Map<String, String>,
    val trustedCount: Int,
    val fallbackCount: Int,
)

/**
 * 100% FREE, NO-API-KEY, NO-FIREBASE trusted Arabic TV channel name resolver.
 * Sends ONLY plain-text channel names (never the ZIP or SQLite database).
 *
 * Strategy:
 * 1. English Wikipedia → official human-verified Arabic Wikipedia sitelink (`langlinks=ar`).
 * 2. Wikidata verified TV/broadcast entity search (`wbsearchentities`, `uselang=ar`).
 * 3. Arabic Wikipedia direct TV channel search (title/snippet verification).
 * 4. Optional fallback (`allowMachineFallback = true`, OFF by default): strictly sanitized Google Translate `gtx` / MyMemory.
 */
class FreeOnlineTranslator {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .build()

    private val arabicRegex = Regex("""[\u0600-\u06FF]""")
    private val cleanupSuffixNoise = Regex(
        """\s*\b(FHD|UHD|4K|HEVC|MPEG4?|H26[45]|AC3|MP4|DOLBY|HD|SD|SAT|FEED|DVB|FTA)\b\s*""",
        RegexOption.IGNORE_CASE,
    )
    private val tvDescEnRx = Regex(
        """\b(television|tv|channel|network|broadcaster|broadcasting|satellite|station|news|sports?|movies?|drama|media|cable|arab|arabic|egyptian|saudi|qatari|emirati|kuwaiti|iraqi|syrian|lebanese|jordanian|moroccan|algerian|tunisian|libyan|sudanese|yemeni|palestinian)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val tvDescArRx = Regex(
        """(تلفزيون|تلفاز|قناة|فضائية|بث|شبكة|إخبارية|رياضية|دراما|أفلام|منوعات|دينية|عربية|مصرية|سعودية|قطرية|إماراتية|كويتية|عراقية|سورية|لبنانية|أردنية|مغربية|جزائرية|تونسية|ليبية|سودانية|يمنية|فلسطينية)"""
    )
    private val disambigStripRx = Regex(
        """\s*\([^)]*(?:قناة|تلفاز|تلفزيون|توضيح|شبكة|محطة|برنامج|tv|channel|network|satellite)[^)]*\)\s*""",
        RegexOption.IGNORE_CASE,
    )
    private val leadingChannelRx = Regex("""^(?:قناة|تلفزيون|فضائية)\s+""")
    private val genericBadAr = setOf(
        "ثعلب", "حلم", "فعل", "واحد", "اثنان", "ثلاثة", "نجم", "نجمة", "أعلى", "شمس", "حياة",
        "كوكب", "مباشر", "إضافي", "أفضل", "جديد", "قديم", "قناة", "تلفزيون", "صوت", "صورة",
    )

    suspend fun translateBatch(
        names: List<String>,
        allowMachineFallback: Boolean = false,
    ): Map<String, String> = translateBatchDetailed(names, allowMachineFallback).results

    suspend fun translateBatchDetailed(
        names: List<String>,
        allowMachineFallback: Boolean = false,
    ): TrustedResolveResult = withContext(Dispatchers.IO) {
        if (names.isEmpty()) {
            return@withContext TrustedResolveResult(emptyMap(), emptyMap(), 0, 0)
        }

        val cleanedInputs = names.map { cleanForLookup(it) }
        val results = LinkedHashMap<String, String>()
        val sources = LinkedHashMap<String, String>()
        var trustedCount = 0
        var fallbackCount = 0
        var anyNetworkResponse = false

        val missedIndices = mutableListOf<Int>()
        for (i in names.indices) {
            val orig = names[i]
            val cleaned = cleanedInputs[i]

            val (enHit, enOk) = lookupViaEnWikipedia(cleaned)
            if (enOk) anyNetworkResponse = true
            if (enHit != null) {
                results[orig] = enHit
                sources[orig] = "ويكيبيديا"
                trustedCount++
                continue
            }

            val (wdHit, wdOk) = lookupViaWikidata(cleaned)
            if (wdOk) anyNetworkResponse = true
            if (wdHit != null) {
                results[orig] = wdHit
                sources[orig] = "ويكي بيانات"
                trustedCount++
                continue
            }

            val (arHit, arOk) = lookupViaArWikipedia(cleaned)
            if (arOk) anyNetworkResponse = true
            if (arHit != null) {
                results[orig] = arHit
                sources[orig] = "ويكيبيديا عربي"
                trustedCount++
                continue
            }

            missedIndices.add(i)
        }

        if (allowMachineFallback && missedIndices.isNotEmpty()) {
            val missNames = missedIndices.map { names[it] }
            val missClean = missedIndices.map { cleanedInputs[it] }
            val gtxResults = runCatching { callGoogleTranslateGtx(missClean) }.getOrNull()
            if (gtxResults != null) anyNetworkResponse = true

            if (gtxResults != null && gtxResults.size == missNames.size) {
                missNames.forEachIndexed { idx, original ->
                    val tr = sanitizeChannelArabic(gtxResults[idx], allowGeneric = false)
                    if (tr != null) {
                        results[original] = tr
                        sources[original] = "ترجمة مساعدة"
                        fallbackCount++
                    }
                }
            } else {
                for (i in missNames.indices) {
                    val mm = runCatching { callMyMemory(missClean[i]) }.getOrNull()
                    if (mm != null) anyNetworkResponse = true
                    val tr = sanitizeChannelArabic(mm, allowGeneric = false)
                    if (tr != null) {
                        results[missNames[i]] = tr
                        sources[missNames[i]] = "ترجمة مساعدة"
                        fallbackCount++
                    }
                }
            }
        }

        if (results.isEmpty() && !anyNetworkResponse) {
            throw IllegalStateException("تعذر الاتصال بالمصادر الموثوقة (ويكيبيديا / ويكي بيانات). تأكد من الإنترنت وحاول مرة أخرى.")
        }

        TrustedResolveResult(results, sources, trustedCount, fallbackCount)
    }

    private fun cleanForLookup(name: String): String {
        val cleaned = name
            .replace(Regex("[_/|]+"), " ")
            .replace(cleanupSuffixNoise, " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        return cleaned.ifEmpty { name.trim() }
    }

    private fun normTokens(str: String): Set<String> =
        str.lowercase()
            .replace(Regex("[^a-z0-9]+"), " ")
            .split(' ')
            .filter { it.length >= 2 && it !in setOf("tv", "channel", "the", "satellite", "network") }
            .toSet()

    private fun isTitleRelevant(queryClean: String, candidateTitle: String): Boolean {
        val qNorm = queryClean.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
        val cNorm = candidateTitle.replace(Regex("""\([^)]*\)"""), "")
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
        if (qNorm.isEmpty() || cNorm.isEmpty()) return false
        if (cNorm == qNorm || cNorm.replace(" ", "") == qNorm.replace(" ", "")) return true
        val qTok = normTokens(qNorm)
        val cTok = normTokens(cNorm)
        if (qTok.isEmpty() || cTok.isEmpty()) return false
        val overlap = qTok.count { it in cTok }
        return overlap.toDouble() / qTok.size.toDouble() >= 0.65
    }

    private fun sanitizeChannelArabic(raw: String?, allowGeneric: Boolean): String? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw
            .replace("\u200B", "")
            .replace("\uFEFF", "")
            .replace(disambigStripRx, " ")
            .replace(Regex("""^["'«»]+|["'«»]+$"""), "")
            .replace(leadingChannelRx, "")
            .replace(Regex("""\s*\([^)]*\)\s*"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        if (cleaned.isEmpty() || cleaned.length > 48) return null
        if (!arabicRegex.containsMatchIn(cleaned)) return null
        if (cleaned.split(' ').size > 6) return null
        if (cleaned.any { it in ".،؛?!:\"" }) return null
        if (!allowGeneric && cleaned in genericBadAr) return null
        return cleaned
    }

    private fun fetchBody(url: String): String? = runCatching {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "TemoSamsungArabizer/2.0 (Android; TV Channel Organizer)")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) null else resp.body?.string()
        }
    }.getOrNull()

    private fun lookupViaEnWikipedia(queryClean: String): Pair<String?, Boolean> {
        val encoded = URLEncoder.encode("$queryClean TV channel", Charsets.UTF_8.name())
        val url = "https://en.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch=$encoded&gsrlimit=4&prop=langlinks|description&lllang=ar&lllimit=1&format=json"
        val body = fetchBody(url) ?: return null to false
        return runCatching {
            val pages = JSONObject(body).optJSONObject("query")?.optJSONObject("pages") ?: return null to true
            val list = mutableListOf<JSONObject>()
            val keys = pages.keys()
            while (keys.hasNext()) {
                pages.optJSONObject(keys.next())?.let { list.add(it) }
            }
            list.sortBy { it.optInt("index", 99) }
            for (page in list) {
                val arLink = page.optJSONArray("langlinks")?.optJSONObject(0)?.optString("*", "") ?: ""
                if (arLink.isBlank()) continue
                val desc = page.optString("description", "")
                val title = page.optString("title", "")
                val isTv = tvDescEnRx.containsMatchIn(desc) || Regex("""\b(tv|channel|television|network)\b""", RegexOption.IGNORE_CASE).containsMatchIn(title)
                if (!isTv || !isTitleRelevant(queryClean, title)) continue
                val cleaned = sanitizeChannelArabic(arLink, allowGeneric = true)
                if (cleaned != null) return cleaned to true
            }
            null to true
        }.getOrDefault(null to true)
    }

    private fun lookupViaWikidata(queryClean: String): Pair<String?, Boolean> {
        val encoded = URLEncoder.encode(queryClean, Charsets.UTF_8.name())
        val url = "https://www.wikidata.org/w/api.php?action=wbsearchentities&search=$encoded&language=en&uselang=ar&type=item&limit=5&format=json"
        val body = fetchBody(url) ?: return null to false
        return runCatching {
            val items = JSONObject(body).optJSONArray("search") ?: return null to true
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val desc = item.optString("description", "")
                val arLabel = item.optString("label", "")
                val enMatch = item.optJSONObject("match")?.optString("text", "") ?: ""
                val isTv = tvDescArRx.containsMatchIn(desc) || tvDescEnRx.containsMatchIn(desc)
                if (!isTv || !arabicRegex.containsMatchIn(arLabel)) continue
                if (enMatch.isNotEmpty() && !arabicRegex.containsMatchIn(enMatch) && !isTitleRelevant(queryClean, enMatch)) continue
                val cleaned = sanitizeChannelArabic(arLabel, allowGeneric = true)
                if (cleaned != null) return cleaned to true
            }
            null to true
        }.getOrDefault(null to true)
    }

    private fun lookupViaArWikipedia(queryClean: String): Pair<String?, Boolean> {
        val encoded = URLEncoder.encode("قناة $queryClean", Charsets.UTF_8.name())
        val url = "https://ar.wikipedia.org/w/api.php?action=query&list=search&srsearch=$encoded&srlimit=3&format=json"
        val body = fetchBody(url) ?: return null to false
        return runCatching {
            val hits = JSONObject(body).optJSONObject("query")?.optJSONArray("search") ?: return null to true
            val firstWord = queryClean.lowercase().split(' ').firstOrNull { it.length >= 3 }
            for (i in 0 until hits.length()) {
                val hit = hits.optJSONObject(i) ?: continue
                val title = hit.optString("title", "")
                val snippet = hit.optString("snippet", "")
                val isTv = tvDescArRx.containsMatchIn(title) || tvDescArRx.containsMatchIn(snippet)
                if (!isTv) continue
                val cleaned = sanitizeChannelArabic(title, allowGeneric = false) ?: continue
                if (firstWord != null && !snippet.lowercase().contains(firstWord) && !title.lowercase().contains(firstWord)) continue
                return cleaned to true
            }
            null to true
        }.getOrDefault(null to true)
    }

    private fun callGoogleTranslateGtx(lines: List<String>): List<String>? {
        val joined = lines.joinToString("\n")
        val encoded = URLEncoder.encode(joined, Charsets.UTF_8.name())
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=ar&dt=t&q=$encoded"
        val body = fetchBody(url) ?: return null
        val root = JSONArray(body)
        val sentences = root.optJSONArray(0) ?: return null
        val sb = StringBuilder()
        for (i in 0 until sentences.length()) {
            val seg = sentences.optJSONArray(i) ?: continue
            sb.append(seg.optString(0, ""))
        }
        val split = sb.toString().split('\n')
        return if (split.size == lines.size) split else null
    }

    private fun callMyMemory(query: String): String? {
        val encoded = URLEncoder.encode(query, Charsets.UTF_8.name())
        val url = "https://api.mymemory.translated.net/get?q=$encoded&langpair=en|ar"
        val body = fetchBody(url) ?: return null
        val json = JSONObject(body)
        val data = json.optJSONObject("responseData") ?: return null
        val translated = data.optString("translatedText", "")
        return translated.takeIf { it.isNotBlank() && !it.startsWith("MYMEMORY WARNING") }
    }
}
