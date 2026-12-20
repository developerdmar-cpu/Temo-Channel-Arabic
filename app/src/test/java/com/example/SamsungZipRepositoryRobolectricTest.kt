package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.ChannelArabizer
import com.example.data.ChannelCategory
import com.example.data.SamsungZipRepository
import com.example.data.SortMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SamsungZipRepositoryRobolectricTest {

    private fun buildDbBytes(context: Context, name: String, setup: (SQLiteDatabase) -> Unit): ByteArray {
        val dbFile = File(context.cacheDir, name)
        if (dbFile.exists()) dbFile.delete()
        val db = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        setup(db)
        db.close()
        val bytes = dbFile.readBytes()
        dbFile.delete()
        return bytes
    }

    @Test
    fun `handles T-KTSNUABC-1400_2 fixture with 64-bit srvId, OTA duplicate majors, SRV_FAV, dvbt, dvb_analog, and metadata`(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SamsungZipRepository(context)

        // 64-bit srvIds above 2^53 (9_007_199_254_740_992) matching real Samsung 1400.2 exports!
        val baseSrvId = 8_100_000_000_000_000_000L
        val dvbsRows = listOf(
            Triple(baseSrvId + 1L, 584, "Makkah TV"),
            Triple(baseSrvId + 2L, 584, "OTA_TEST_1"),      // Real OTA major collision at 584
            Triple(baseSrvId + 3L, 588, "CBC Drama"),
            Triple(baseSrvId + 4L, 588, "OTA_TEST_2"),      // Real OTA major collision at 588
            Triple(baseSrvId + 5L, 590, "Rotana Cinema"),
            Triple(baseSrvId + 6L, 590, "OTA_TEST_3"),      // Real OTA major collision at 590
            Triple(baseSrvId + 7L, 12, "MBC 2"),
            Triple(baseSrvId + 8L, 20, "Al Jazeera"),
            Triple(baseSrvId + 9L, 25, "beIN SPORTS HD2"),
            Triple(baseSrvId + 10L, 30, "AL SA3AA DRAMA"),
        )
        val favSrvIds = listOf(baseSrvId + 1L, baseSrvId + 3L, baseSrvId + 8L, baseSrvId + 9L)

        val dvbsBytes = buildDbBytes(context, "test_dvbs_1400.db") { db ->
            db.execSQL("CREATE TABLE SRV (srvId INTEGER PRIMARY KEY, major INTEGER, srvName TEXT, modifiedByUser INTEGER DEFAULT 0)")
            db.execSQL("CREATE TABLE SRV_FAV (favId INTEGER PRIMARY KEY, srvId INTEGER, favGroup INTEGER)")
            for ((srvId, major, name) in dvbsRows) {
                db.execSQL(
                    "INSERT INTO SRV (srvId, major, srvName) VALUES (?, ?, ?)",
                    arrayOf<Any>(srvId, major, name)
                )
            }
            favSrvIds.forEachIndexed { idx, srvId ->
                db.execSQL(
                    "INSERT INTO SRV_FAV (favId, srvId, favGroup) VALUES (?, ?, ?)",
                    arrayOf<Any>(idx + 1, srvId, 1)
                )
            }
        }

        val dvbtBytes = buildDbBytes(context, "test_dvbt_1400.db") { db ->
            db.execSQL("CREATE TABLE SRV (srvId INTEGER PRIMARY KEY, major INTEGER, srvName TEXT)")
            db.execSQL("INSERT INTO SRV (srvId, major, srvName) VALUES (?, ?, ?)", arrayOf<Any>(baseSrvId + 101L, 1, "MBC Masr"))
            db.execSQL("INSERT INTO SRV (srvId, major, srvName) VALUES (?, ?, ?)", arrayOf<Any>(baseSrvId + 102L, 2, "Al Arabiya"))
        }

        // Empty-name row in dvb_analog (like real firmware 1400.2)
        val analogBytes = buildDbBytes(context, "test_analog_1400.db") { db ->
            db.execSQL("CREATE TABLE SRV (srvId INTEGER PRIMARY KEY, major INTEGER, srvName TEXT)")
            db.execSQL("INSERT INTO SRV (srvId, major, srvName) VALUES (?, ?, ?)", arrayOf<Any>(baseSrvId + 201L, 1, ""))
        }

        // Non-channel sat DB (no SRV table) — must be ignored and kept untouched
        val satBytes = buildDbBytes(context, "test_sat_1400.db") { db ->
            db.execSQL("CREATE TABLE SAT_INFO (satId INTEGER PRIMARY KEY, name TEXT)")
            db.execSQL("INSERT INTO SAT_INFO (satId, name) VALUES (1, 'Nilesat')")
        }

        val metadataXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <TVS_XML_STORAGE>
                <ANALOG_COUNTRY>45</ANALOG_COUNTRY>
                <DIGITAL_COUNTRY>5198920</DIGITAL_COUNTRY>
                <SEI_VERSION>71</SEI_VERSION>
            </TVS_XML_STORAGE>
        """.trimIndent().toByteArray(Charsets.UTF_8)

        val zipFile = File(context.cacheDir, "Channel_list_T-KTSNUABC-1400_2.zip")
        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            zos.putNextEntry(ZipEntry("dvbs"))
            zos.write(dvbsBytes)
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("dvbt"))
            zos.write(dvbtBytes)
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("dvb_analog"))
            zos.write(analogBytes)
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("sat"))
            zos.write(satBytes)
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("metadata.xml"))
            zos.write(metadataXml)
            zos.closeEntry()
        }

        // 1. Load package
        val loaded = repo.loadPackage(Uri.fromFile(zipFile))
        assertEquals("71", loaded.metadataInfo.seiVersion)
        assertEquals("45", loaded.metadataInfo.analogCountry)
        assertEquals("5198920", loaded.metadataInfo.digitalCountry)
        assertEquals(favSrvIds.size, loaded.totalFavRows)

        val dvbsMeta = loaded.databases.first { it.entryPath == "dvbs" }
        assertTrue(dvbsMeta.hasSrvIdColumn)
        assertTrue(dvbsMeta.hasSrvFavTable)
        assertTrue(dvbsMeta.hasDuplicateOriginalMajors)
        assertEquals(dvbsRows.size, dvbsMeta.channelCount)
        assertEquals(dvbsRows.size + 2 + 1, loaded.channels.size)

        // Verify 64-bit srvId survived verbatim as String with zero precision loss!
        val makkah = loaded.channels.first { it.englishName == "Makkah TV" }
        assertEquals((baseSrvId + 1L).toString(), makkah.srvIdText)

        // 2. Round-trip export UNCHANGED (preserving OTA duplicate majors 584/588/590)
        val unchangedBytes = repo.exportZipBytes(
            loaded = loaded,
            editedChannels = loaded.channels,
            tatweelLevel = 0,
        )
        assertTrue(unchangedBytes.size > 500)

        // 3. Process (Arabize + Smart N5300 sort) and export WITH Tatweel level 1
        val processed = ChannelArabizer.processChannels(
            channels = loaded.channels,
            enableKnownArabization = true,
            enableAutoSpelling = true,
            allowPhoneticFallback = false,
            sortMode = SortMode.SMART_N5300,
            customOrderText = "",
            userDictMap = emptyMap(),
        )

        // Verify OTA rows stayed untranslated and moved to TEST category at the end
        val ota1 = processed.channels.first { it.englishName == "OTA_TEST_1" }
        assertEquals("OTA_TEST_1", ota1.arabicName)
        assertEquals(ChannelCategory.TEST, ota1.category)

        // Verify Tatweel is NOT mutated in UI state names
        val jazeeraInState = processed.channels.first { it.englishName == "Al Jazeera" }
        assertEquals("الجزيرة", jazeeraInState.arabicName)

        val exportedBytes = repo.exportZipBytes(
            loaded = loaded,
            editedChannels = processed.channels,
            tatweelLevel = 1,
        )
        assertTrue(exportedBytes.size > 500)

        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(exportedBytes)).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                entries[e.name] = zis.readBytes()
                zis.closeEntry()
                e = zis.nextEntry
            }
        }
        assertTrue(entries.containsKey("dvbs"))
        assertTrue(entries.containsKey("dvbt"))
        assertTrue(entries.containsKey("dvb_analog"))
        assertTrue(entries.containsKey("sat"))
        assertEquals(String(metadataXml), String(entries["metadata.xml"]!!))

        // Verify exported dvbs DB directly: row count, exact 64-bit srvIds, tatweel applied, ZERO SRV_FAV orphans!
        val verifyFile = File(context.cacheDir, "verify_out_dvbs_1400.db")
        verifyFile.writeBytes(entries["dvbs"]!!)
        val verifyDb = SQLiteDatabase.openDatabase(verifyFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)

        verifyDb.rawQuery("SELECT count(*) FROM SRV", null).use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(dvbsRows.size, c.getInt(0))
        }

        verifyDb.rawQuery("SELECT srvName FROM SRV WHERE CAST(srvId AS TEXT) = ?", arrayOf((baseSrvId + 8L).toString())).use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("الـجـزيـرة", c.getString(0))
        }

        // Verify SRV_FAV join has zero orphans!
        verifyDb.rawQuery(
            "SELECT count(*) FROM SRV_FAV f LEFT JOIN SRV s ON f.srvId = s.srvId WHERE s.srvId IS NULL",
            null
        ).use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(0, c.getInt(0))
        }

        verifyDb.close()
        verifyFile.delete()
        zipFile.delete()
    }
}
