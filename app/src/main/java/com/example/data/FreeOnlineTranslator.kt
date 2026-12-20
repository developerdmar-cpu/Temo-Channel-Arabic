package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * 100% FREE, NO-API-KEY, NO-FIREBASE online Arabic translator for remaining channel names.
 * Sends ONLY plain-text channel names (never the ZIP or SQLite database).
 *
 * Strategy:
 * 1. Primary: Google Translate free public web endpoint (`translate.googleapis.com/translate_a/single?client=gtx`).
 * 2. Fallback: MyMemory free public API (`api.mymemory.translated.net`) for any names missed.
 */
class FreeOnlineTranslator {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val arabicRegex = Regex("""[\u0600-\u06FF]""")
    private val cleanupSuffixNoise = Regex("""\s*\b(FHD|UHD|4K|HEVC|MPEG4?|H26[45]|AC3|MP4)\b\s*""", RegexOption.IGNORE_CASE)

    /**
     * Translates a batch of plain-text English channel names into Arabic.
     * Returns a map of `originalName -> arabicName` for entries that contain valid Arabic text.
     */
    suspend fun translateBatch(names: List<String>): Map<String, String> = withContext(Dispatchers.IO) {
        if (names.isEmpty()) return@withContext emptyMap()

        val cleanedInputs = names.map { cleanForLookup(it) }
        val results = LinkedHashMap<String, String>()

        // 1. Try batched Google Translate free public endpoint (client=gtx)
        val gtxResults = runCatching { callGoogleTranslateGtx(cleanedInputs) }.getOrNull()
        if (gtxResults != null && gtxResults.size == names.size) {
            names.forEachIndexed { idx, original ->
                val tr = sanitizeResult(gtxResults[idx])
                if (tr != null) {
                    results[original] = tr
                }
            }
        }

        // 2. Fallback to MyMemory free public endpoint for any remaining names in this batch
        val missingIndices = names.indices.filter { names[it] !in results }
        if (missingIndices.isNotEmpty() && gtxResults == null) {
            for (idx in missingIndices) {
                val original = names[idx]
                val mm = runCatching { callMyMemory(cleanedInputs[idx]) }.getOrNull()
                val tr = sanitizeResult(mm)
                if (tr != null) {
                    results[original] = tr
                }
            }
        }

        // Surface failure only if the entire batch failed on both free endpoints
        if (results.isEmpty() && gtxResults == null && missingIndices.isNotEmpty()) {
            throw IllegalStateException("تعذر الاتصال بخدمة الترجمة المجانية. تأكد من الإنترنت وحاول مرة أخرى.")
        }

        results
    }

    private fun cleanForLookup(name: String): String {
        val cleaned = name
            .replace(cleanupSuffixNoise, " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        return cleaned.ifEmpty { name.trim() }
    }

    private fun sanitizeResult(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw
            .replace("\u200B", "")
            .replace("\uFEFF", "")
            .replace(Regex("""^["'«»]+|["'«»]+$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
        if (cleaned.isEmpty() || cleaned.length > 64) return null
        if (!arabicRegex.containsMatchIn(cleaned)) return null
        return cleaned
    }

    private fun callGoogleTranslateGtx(lines: List<String>): List<String>? {
        val joined = lines.joinToString("\n")
        val encoded = URLEncoder.encode(joined, Charsets.UTF_8.name())
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=ar&dt=t&q=$encoded"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Android)")
            .get()
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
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
    }

    private fun callMyMemory(query: String): String? {
        val encoded = URLEncoder.encode(query, Charsets.UTF_8.name())
        val url = "https://api.mymemory.translated.net/get?q=$encoded&langpair=en|ar"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Android)")
            .get()
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            val json = JSONObject(body)
            val data = json.optJSONObject("responseData") ?: return null
            val translated = data.optString("translatedText", "")
            return translated.takeIf { it.isNotBlank() && !it.startsWith("MYMEMORY WARNING") }
        }
    }
}
