package com.example

import com.example.data.ChannelArabizer
import com.example.data.ChannelCategory
import com.example.data.ChannelEntry
import com.example.data.SelfTestRunner
import com.example.data.SortMode
import com.example.data.TatweelStretcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChannelArabizerTest {

    private fun entry(major: Int, name: String, srvId: Long = major.toLong() + 8_100_000_000_000_000_000L) = ChannelEntry(
        id = "0_srv_$srvId",
        dbIndex = 0,
        dbName = "dvbs",
        srvIdText = srvId.toString(),
        oldMajor = major,
        newMajor = major,
        englishName = name,
        arabicName = name,
        category = ChannelArabizer.classify(name, name),
    )

    @Test
    fun allTwelveSpecSelfTestsPass() {
        val results = SelfTestRunner.runAll()
        assertEquals(12, results.size)
        val failures = results.filterNot { it.passed }
        assertTrue(
            "Self-tests failed: ${failures.joinToString { "${it.name}: expected='${it.expected}' actual='${it.actual}'" }}",
            failures.isEmpty()
        )
    }

    @Test
    fun strictAutoModeRejectsUnknownWordsAndAppendsThem() {
        val unknown = ChannelArabizer.autoArabize("MYSTERYBRANDX TV", allowPhoneticFallback = false)
        assertNull(unknown.arabicName)
        assertTrue(unknown.unknownWords.any { it.equals("mysterybrandx", ignoreCase = true) })

        val merged = ChannelArabizer.mergeUnknownWordsIntoDictText(
            currentText = "existing=موجود",
            unknownCounts = mapOf("mysterybrandx" to 5, "ab" to 10, "newterm" to 2),
            limit = 60,
        )
        assertTrue(merged.contains("existing=موجود"))
        assertTrue(merged.contains("mysterybrandx="))
        assertTrue(merged.contains("newterm="))
        // Short words (<3 chars) should not clutter the user dictionary
        assertFalse(merged.contains("\nab="))
    }

    @Test
    fun exactN5300SortingSequenceIsRespected() {
        val raw = listOf(
            entry(1, "TEST FEED 1"),
            entry(2, "beIN Sports HD 1"),
            entry(3, "Al Jazeera"),
            entry(4, "Zee Aflam"),
            entry(5, "MBC 2"),
            entry(6, "Rotana Cinema"),
            entry(7, "CBC Drama"),
            entry(8, "Makkah TV"),
            entry(9, "Al Hayat Muslsalat"),
            entry(10, "ON Time Sports 1"),
            entry(11, "Extra News"),
            entry(12, "B4U Aflam"),
            entry(13, "Cima"),
            entry(14, "Al Rahma"),
            entry(15, "Spacetoon Arabic"),
            entry(16, "Mazzika"),
            entry(17, "MBC Masr"),
            entry(18, "Unknown Local Ch"),
        )

        val result = ChannelArabizer.processChannels(
            channels = raw,
            enableKnownArabization = true,
            enableAutoSpelling = true,
            allowPhoneticFallback = false,
            sortMode = SortMode.SMART_N5300,
            customOrderText = "",
            userDictMap = emptyMap(),
        )

        val orderCategories = result.channels.map { it.category }
        for (i in 0 until orderCategories.size - 1) {
            assertTrue(
                "Expected ${orderCategories[i]} before ${orderCategories[i + 1]}",
                orderCategories[i].order <= orderCategories[i + 1].order
            )
        }

        assertEquals(ChannelCategory.ISLAMIC, result.channels.first().category)
        assertEquals(1, result.channels.first().newMajor)
        assertEquals(ChannelCategory.TEST, result.channels.last().category)
        assertEquals(raw.size, result.channels.last().newMajor)
    }

    @Test
    fun specCategoryOrderIsRespected() {
        val raw = listOf(
            entry(1, "TEST FEED 1"),
            entry(2, "Makkah TV"),
            entry(3, "MBC Masr"),
            entry(4, "CBC Drama"),
            entry(5, "Rotana Cinema"),
            entry(6, "Al Jazeera"),
            entry(7, "beIN Sports HD 1"),
            entry(8, "Spacetoon Arabic"),
            entry(9, "Mazzika"),
        )

        val result = ChannelArabizer.processChannels(
            channels = raw,
            enableKnownArabization = true,
            enableAutoSpelling = true,
            allowPhoneticFallback = false,
            sortMode = SortMode.SPEC_CATEGORY,
            customOrderText = "",
            userDictMap = emptyMap(),
        )

        val specOrders = result.channels.map { it.category.specOrder }
        for (i in 0 until specOrders.size - 1) {
            assertTrue(
                "Expected specOrder ${specOrders[i]} before ${specOrders[i + 1]}",
                specOrders[i] <= specOrders[i + 1]
            )
        }
        assertEquals(ChannelCategory.GENERAL, result.channels.first().category)
        assertEquals(ChannelCategory.TEST, result.channels.last().category)
    }

    @Test
    fun handlesLargeChannelListsWithoutTruncation() {
        val large = (1..1250).map { i ->
            when {
                i % 50 == 0 -> entry(i, "Quran TV $i")
                i % 25 == 0 -> entry(i, "Test Ch $i")
                else -> entry(i, "Channel $i")
            }
        }
        val result = ChannelArabizer.processChannels(
            channels = large,
            enableKnownArabization = true,
            enableAutoSpelling = true,
            allowPhoneticFallback = false,
            sortMode = SortMode.SMART_N5300,
            customOrderText = "",
            userDictMap = emptyMap(),
        )
        assertEquals(1250, result.channels.size)
        assertEquals(1, result.channels.first().newMajor)
        assertEquals(1250, result.channels.last().newMajor)
        assertEquals(1250, result.channels.map { it.newMajor }.toSet().size)
    }

    @Test
    fun swapBytesAndTatweelRespectRules() {
        val sample = "MBC Masr HD"
        assertEquals(sample, ChannelArabizer.swapBytes(ChannelArabizer.swapBytes(sample)))
        assertEquals("الـجـزيـرة", TatweelStretcher.stretch("الجزيرة", 1))
        assertEquals("الــجــزيــرة", TatweelStretcher.stretch("الجزيرة", 2))
        // Non-joining letter 'ر' must not receive tatweel after it, and 'لا' ligature stays intact
        assertEquals("لا", TatweelStretcher.stretch("لا", 2))
        assertEquals("دار", TatweelStretcher.stretch("دار", 2))
    }

    @Test
    fun userDictionaryAndCustomOrderWork() {
        val raw = listOf(
            entry(10, "Al Jazeera"),
            entry(20, "My Custom TV"),
            entry(30, "CBC Drama"),
        )
        val userDict = ChannelArabizer.parseUserDictionaryText("My Custom TV=قناتي المفضلة\nemptyword=")
        assertEquals(1, userDict.size)

        val result = ChannelArabizer.processChannels(
            channels = raw,
            enableKnownArabization = true,
            enableAutoSpelling = true,
            allowPhoneticFallback = false,
            sortMode = SortMode.CUSTOM,
            customOrderText = "CBC Drama\n10\nMissing Channel",
            userDictMap = userDict,
        )
        assertEquals("سي بي سي دراما", result.channels[0].arabicName)
        assertEquals(1, result.channels[0].newMajor)
        assertEquals("الجزيرة", result.channels[1].arabicName)
        assertEquals(2, result.channels[1].newMajor)
        assertEquals("قناتي المفضلة", result.channels[2].arabicName)
        assertEquals(listOf("Missing Channel"), result.unmatchedCustomLines)
    }

    @Test
    fun manualAndKnownNamesAreNotOverwrittenByReapply() {
        val manual = entry(1, "MBC Masr").copy(
            arabicName = "اسمي اليدوي",
            isManualName = true,
        )
        val result = ChannelArabizer.processChannels(
            channels = listOf(manual),
            enableKnownArabization = true,
            enableAutoSpelling = true,
            allowPhoneticFallback = true,
            sortMode = SortMode.KEEP_ORIGINAL,
            customOrderText = "",
            userDictMap = mapOf("mbc masr" to "شيء آخر"),
        )
        assertEquals("اسمي اليدوي", result.channels[0].arabicName)
        assertEquals(0, result.newlyArabizedCount)
    }

    @Test
    fun compoundWordsAndNoiseSuffixesWork() {
        assertEquals("روتانا سينما", ChannelArabizer.arabizeKnown("ROTANA CINEMA FHD"))
        assertEquals("روتانا سينما", ChannelArabizer.arabizeKnown("ROTANACINEMA"))
        assertEquals("الحياة دراما", ChannelArabizer.arabizeKnown("ALHAYATDRAMA HEVC"))
        assertEquals("سي بي سي سفرة", ChannelArabizer.arabizeKnown("CBCSOFRA MPEG4"))
        assertEquals("اون تايم سبورت 1", ChannelArabizer.arabizeKnown("ON Time Sports 1 FHD"))
        assertEquals("المجد للقرآن", ChannelArabizer.arabizeKnown("Al Majd Quran HD"))
        assertEquals("المجد", ChannelArabizer.arabizeKnown("AlMajd"))
        assertEquals("زلزال دراما", ChannelArabizer.autoArabize("ZILZALDRAMA").arabicName)
        assertEquals("ابل افلام", ChannelArabizer.autoArabize("APPLEAFLAM").arabicName)
        assertEquals("بانوراما دراما 2", ChannelArabizer.autoArabize("PANORAMADRAMA2").arabicName)
    }
}
