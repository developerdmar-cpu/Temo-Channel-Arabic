package com.example.data

data class SelfTestCase(
    val name: String,
    val expected: String,
    val actual: String,
    val passed: Boolean,
)

/**
 * Built-in pure-function assertions from specification Section 6.
 */
object SelfTestRunner {

    fun runAll(): List<SelfTestCase> = listOf(
        check("arab(\"MBC Masr\")", "ام بي سي مصر", ChannelArabizer.arabizeKnown("MBC Masr").orEmpty()),
        check("arab(\"beIN SPORTS HD2\")", "بي ان سبورت 2", ChannelArabizer.arabizeKnown("beIN SPORTS HD2").orEmpty()),
        check("arab(\"AD Sport 1 HD\")", "ابو ظبي الرياضية 1", ChannelArabizer.arabizeKnown("AD Sport 1 HD").orEmpty()),
        check("auto(\"AL SA3AA DRAMA\")", "الساعة دراما", ChannelArabizer.autoArabize("AL SA3AA DRAMA").arabicName.orEmpty()),
        check("auto(\"Sada ElBalad Drama\")", "صدى البلد دراما", ChannelArabizer.autoArabize("Sada ElBalad Drama").arabicName.orEmpty()),
        check("auto(\"ZILZAL MOSALSALAT\")", "زلزال مسلسلات", ChannelArabizer.autoArabize("ZILZAL MOSALSALAT").arabicName.orEmpty()),
        check("auto(\"AL ALAM\")", "العالم", ChannelArabizer.autoArabize("AL ALAM").arabicName.orEmpty()),
        check("auto(\"Al-Majd3\")", "المجد 3", ChannelArabizer.autoArabize("Al-Majd3").arabicName.orEmpty()),
        check("stretch(\"الجزيرة\", 1)", "الـجـزيـرة", TatweelStretcher.stretch("الجزيرة", 1)),
        check("stretch(\"الجزيرة\", 2)", "الــجــزيــرة", TatweelStretcher.stretch("الجزيرة", 2)),
        check("swap(\"䄀氀\")", "Al", ChannelArabizer.swapBytes("䄀氀")),
        check("swap(swap(\"MBC Masr\"))", "MBC Masr", ChannelArabizer.swapBytes(ChannelArabizer.swapBytes("MBC Masr"))),
    )

    private fun check(name: String, expected: String, actual: String): SelfTestCase =
        SelfTestCase(name = name, expected = expected, actual = actual, passed = expected == actual)
}
