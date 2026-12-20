package com.example.data

/**
 * Applies tatweel (ـ U+0640) stretching to Arabic names ONLY at export time.
 * Rules from specification Section 3.4:
 * - Insert `level` copies of U+0640 after an Arabic letter when the next char is an Arabic letter.
 * - Never insert after non-joining letters: ا أ إ آ د ذ ر ز و ؤ ة ء ى
 * - Never insert between ل and any alef (ا أ إ آ) to preserve the lam-alef ligature.
 */
object TatweelStretcher {

    const val TATWEEL: Char = '\u0640'

    private val NON_JOINING = setOf('ا', 'أ', 'إ', 'آ', 'د', 'ذ', 'ر', 'ز', 'و', 'ؤ', 'ة', 'ء', 'ى')
    private val ALEFS = setOf('ا', 'أ', 'إ', 'آ')

    private fun isArabicLetter(ch: Char): Boolean = ch in '\u0621'..'\u063A' || ch in '\u0641'..'\u064A'

    fun stretch(text: String, level: Int): String {
        val clamped = level.coerceIn(0, 3)
        if (clamped == 0 || text.length < 2) return text
        val kashida = TATWEEL.toString().repeat(clamped)
        val sb = StringBuilder(text.length + text.length * clamped)
        for (i in text.indices) {
            val ch = text[i]
            sb.append(ch)
            if (i + 1 < text.length) {
                val next = text[i + 1]
                val canJoin = isArabicLetter(ch) &&
                    isArabicLetter(next) &&
                    ch !in NON_JOINING &&
                    !(ch == 'ل' && next in ALEFS)
                if (canJoin) {
                    sb.append(kashida)
                }
            }
        }
        return sb.toString()
    }
}
