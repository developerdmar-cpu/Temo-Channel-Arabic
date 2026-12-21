package com.example.data

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteStatement
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class SamsungZipRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("samsung_n5300_prefs", Context.MODE_PRIVATE)
    private val sqliteHeader = "SQLite format 3".toByteArray(StandardCharsets.US_ASCII)

    private fun workDir(): File = File(context.cacheDir, "samsung_work").apply { mkdirs() }
    private fun exportDir(): File = File(context.cacheDir, "exports").apply { mkdirs() }

    suspend fun loadPackage(uri: Uri): LoadedPackage = withContext(Dispatchers.IO) {
        val fileName = resolveFileName(uri) ?: "Channel_list_Samsung.zip"
        val rawEntries = readAllZipEntriesRobustly(uri)

        if (rawEntries.isEmpty()) {
            throw IllegalArgumentException("الملف المختار فارغ أو ليس ملف ZIP صالح لقنوات سامسونج.")
        }

        val metadataInfo = parseMetadataXml(rawEntries)
        val databases = mutableListOf<DatabaseMeta>()
        val channels = mutableListOf<ChannelEntry>()
        val dir = workDir()

        for (zipEntry in rawEntries) {
            if (zipEntry.isDirectory) continue
            val bytes = zipEntry.bytes
            if (!isSqliteDatabase(bytes)) continue

            val tempFile = File(dir, "inspect_${System.nanoTime()}.db")
            try {
                tempFile.writeBytes(bytes)
                val db = SQLiteDatabase.openDatabase(
                    tempFile.absolutePath,
                    null,
                    SQLiteDatabase.OPEN_READONLY,
                )
                try {
                    val colInfo = readTableInfo(db, "SRV")
                    val colNames = colInfo.map { it.name }.toSet()
                    if (!colNames.contains("major") || !colNames.contains("srvName")) continue

                    val hasSrvId = colNames.contains("srvId")
                    val hasModifiedByUser = colNames.contains("modifiedByUser")
                    val hasFavTable = hasTable(db, "SRV_FAV")
                    val favRowCount = if (hasFavTable) countTableRows(db, "SRV_FAV") else 0

                    val rowIdCol = when {
                        hasSrvId -> "srvId"
                        hasHiddenRowId(db) -> "rowid"
                        else -> ""
                    }

                    val querySql = when {
                        hasSrvId -> "SELECT major, srvName, CAST(srvId AS TEXT) FROM SRV ORDER BY major, srvId"
                        rowIdCol == "rowid" -> "SELECT major, srvName, CAST(rowid AS TEXT) FROM SRV ORDER BY major, rowid"
                        else -> "SELECT major, srvName, '' FROM SRV ORDER BY major"
                    }

                    val rawRows = mutableListOf<RawChannelRow>()
                    var blobCount = 0
                    var strCount = 0
                    var bigEndianScore = 0
                    var littleEndianScore = 0
                    var nullMajorCount = 0

                    db.rawQuery(querySql, null).use { cursor ->
                        var seq = 0L
                        while (cursor.moveToNext()) {
                            val isMajorNull = cursor.isNull(0)
                            if (isMajorNull) nullMajorCount++
                            val major = if (isMajorNull) 0 else cursor.getInt(0)
                            val srvIdText = if (cursor.isNull(2)) seq.toString() else cursor.getString(2).orEmpty()
                            val rowIdNum = srvIdText.toLongOrNull() ?: seq
                            seq++

                            val type = cursor.getType(1)
                            if (type == Cursor.FIELD_TYPE_BLOB) {
                                blobCount++
                                val blob = cursor.getBlob(1) ?: ByteArray(0)
                                val pairScores = scoreBlobEndianness(blob)
                                littleEndianScore += pairScores.first
                                bigEndianScore += pairScores.second
                                rawRows.add(RawChannelRow(srvIdText, rowIdNum, major, null, blob))
                            } else {
                                strCount++
                                val s = if (cursor.isNull(1)) "" else cursor.getString(1)
                                rawRows.add(RawChannelRow(srvIdText, rowIdNum, major, s, null))
                            }
                        }
                    }

                    if (rawRows.isEmpty()) continue

                    val isBlobSrvName = blobCount > strCount
                    val blobIsBe = bigEndianScore > littleEndianScore
                    val distinctMajors = rawRows.map { it.major }.toSet().size

                    // Detect UTF-16 byte-swapped srvName per DB (40-row sample)
                    var plainChars = 0
                    var swappedChars = 0
                    rawRows.take(40).forEach { r ->
                        val sample = if (r.blobValue != null) {
                            decodeUtf16Blob(r.blobValue, blobIsBe)
                        } else {
                            r.textValue.orEmpty()
                        }
                        for (ch in sample) {
                            val c = ch.code
                            if (c in 1..127) plainChars++
                            else if (c > 255 && (c and 0xFF) == 0) swappedChars++
                        }
                    }
                    val isSwapped = swappedChars > plainChars

                    val dbIndex = databases.size
                    databases.add(
                        DatabaseMeta(
                            index = dbIndex,
                            entryPath = zipEntry.name,
                            rawBytes = bytes,
                            isByteSwapped = isSwapped,
                            hasSrvIdColumn = hasSrvId,
                            hasModifiedByUser = hasModifiedByUser,
                            hasSrvFavTable = hasFavTable,
                            favRowCount = favRowCount,
                            isBlobSrvName = isBlobSrvName,
                            channelCount = rawRows.size,
                            distinctOriginalMajors = distinctMajors,
                            blobEncodingIsBigEndian = blobIsBe,
                            rowIdColumn = rowIdCol,
                            hasNullOriginalMajors = nullMajorCount > 0,
                        )
                    )

                    rawRows.forEachIndexed { rowIdx, row ->
                        val rawText = if (row.blobValue != null) {
                            decodeUtf16Blob(row.blobValue, blobIsBe)
                        } else {
                            row.textValue.orEmpty()
                        }
                        val decodedName = (if (isSwapped) ChannelArabizer.swapBytes(rawText) else rawText)
                            .trimEnd('\u0000')
                        val cat = ChannelArabizer.classify(decodedName, decodedName)
                        channels.add(
                            ChannelEntry(
                                id = "${dbIndex}_${row.srvIdText}_$rowIdx",
                                dbIndex = dbIndex,
                                dbName = zipEntry.name.substringAfterLast('/'),
                                srvIdText = row.srvIdText,
                                rowId = row.rowIdNum,
                                oldMajor = row.major,
                                newMajor = row.major,
                                englishName = decodedName,
                                arabicName = decodedName,
                                category = cat,
                            )
                        )
                    }
                } finally {
                    db.close()
                }
            } catch (_: Exception) {
                // Skip non-channel SQLite DBs (e.g., `sat`) and continue inspecting
            } finally {
                cleanupTempDb(tempFile)
            }
        }

        if (channels.isEmpty()) {
            val fileList = rawEntries.joinToString("، ") { it.name }
            throw IllegalArgumentException("مالقيتش قنوات جوه الملف. الملفات اللي جواه: $fileList")
        }

        LoadedPackage(
            fileName = fileName,
            databases = databases,
            zipEntries = rawEntries,
            channels = channels,
            metadataInfo = metadataInfo,
        )
    }

    /**
     * Strict specification Section 3.5 export:
     * - Opens a FRESH copy of original DB bytes for every export.
     * - Updates strictly by `WHERE srvId = CAST(? AS INTEGER)` (text-precision 64-bit IDs).
     * - Never touches `srvId` or `SRV_FAV`.
     * - Applies `tatweelLevel` ONLY at export time.
     * - Checkpoints WAL, restores header bytes 96..99.
     * - Re-opens and self-checks: row count unchanged, exact `srvId -> major` map matches plan,
     *   names round-trip cleanly, and all `SRV_FAV` rows still join to `SRV`.
     * - Replaces ONLY modified DB entries in the zip; keeps all other entries byte-identical, no folders.
     */
    suspend fun exportZipBytes(
        loaded: LoadedPackage,
        editedChannels: List<ChannelEntry>,
        tatweelLevel: Int = 0,
    ): ByteArray = withContext(Dispatchers.IO) {
        val updatedDbMap = HashMap<String, ByteArray>()
        val dir = workDir()

        for (dbMeta in loaded.databases) {
            val dbChannels = editedChannels.filter { it.dbIndex == dbMeta.index }
            if (dbChannels.isEmpty()) continue

            // Check if any row in this DB actually changed major or name
            val anyChanged = dbChannels.any { it.newMajor != it.oldMajor || it.arabicName != it.englishName }
            val hasExportStretch = tatweelLevel > 0 && dbChannels.any { it.arabicName != it.englishName }
            if (!anyChanged && !hasExportStretch) {
                // Leave untouched DB entry byte-identical in the output zip!
                continue
            }

            val expectedMajorById = HashMap<String, Int>(dbChannels.size)
            val expectedNameById = HashMap<String, String>(dbChannels.size)
            dbChannels.forEach { ch ->
                val finalDisplayName = if (ch.arabicName != ch.englishName && tatweelLevel > 0) {
                    TatweelStretcher.stretch(ch.arabicName, tatweelLevel)
                } else {
                    ch.arabicName
                }
                expectedMajorById[ch.srvIdText] = ch.newMajor
                expectedNameById[ch.srvIdText] = finalDisplayName
            }

            val tempFile = File(dir, "export_${System.nanoTime()}.db")
            try {
                // Always start from a FRESH copy of original DB bytes
                tempFile.writeBytes(dbMeta.rawBytes)

                val keyCol = when {
                    dbMeta.hasSrvIdColumn -> "srvId"
                    dbMeta.rowIdColumn == "rowid" -> "rowid"
                    else -> throw IllegalStateException("قاعدة البيانات (${dbMeta.entryPath}) لا تحتوي على عمود srvId أو rowid.")
                }

                val whereClause = "WHERE $keyCol = CAST(? AS INTEGER)"
                val updateWithNameSql = if (dbMeta.hasModifiedByUser) {
                    "UPDATE SRV SET major = ?, srvName = ?, modifiedByUser = 1 $whereClause"
                } else {
                    "UPDATE SRV SET major = ?, srvName = ? $whereClause"
                }
                val updateMajorOnlySql = "UPDATE SRV SET major = ? $whereClause"

                val db = SQLiteDatabase.openDatabase(
                    tempFile.absolutePath,
                    null,
                    SQLiteDatabase.OPEN_READWRITE,
                )
                try {
                    db.beginTransaction()
                    try {
                        val stmtWithName = db.compileStatement(updateWithNameSql)
                        val stmtMajorOnly = db.compileStatement(updateMajorOnlySql)
                        try {
                            for (ch in dbChannels) {
                                val finalName = expectedNameById[ch.srvIdText] ?: ch.arabicName
                                val nameChanged = finalName != ch.englishName
                                if (nameChanged) {
                                    stmtWithName.clearBindings()
                                    stmtWithName.bindLong(1, ch.newMajor.toLong())
                                    bindSrvName(stmtWithName, 2, finalName, dbMeta)
                                    stmtWithName.bindString(3, ch.srvIdText)
                                    stmtWithName.executeUpdateDelete()
                                } else if (ch.newMajor != ch.oldMajor) {
                                    stmtMajorOnly.clearBindings()
                                    stmtMajorOnly.bindLong(1, ch.newMajor.toLong())
                                    stmtMajorOnly.bindString(2, ch.srvIdText)
                                    stmtMajorOnly.executeUpdateDelete()
                                }
                            }
                        } finally {
                            stmtWithName.close()
                            stmtMajorOnly.close()
                        }
                        db.setTransactionSuccessful()
                    } finally {
                        db.endTransaction()
                    }

                    // Flush WAL journal cleanly before closing/exporting
                    try {
                        db.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { it.moveToFirst() }
                    } catch (_: Exception) {
                    }
                    // If WAL still exists with pending frames, fold back cleanly
                    val walFile = File("${tempFile.absolutePath}-wal")
                    if (walFile.exists() && walFile.length() > 0L) {
                        try {
                            db.disableWriteAheadLogging()
                        } catch (_: Exception) {}
                    }
                } finally {
                    db.close()
                }

                val outBytes = tempFile.readBytes()
                if (outBytes.size < 100) {
                    throw IllegalStateException("فشل كتابة الملف (${dbMeta.entryPath}): الناتج فارغ.")
                }

                // Restore bytes 96..99 (SQLite version stamp) from original bytes
                if (dbMeta.rawBytes.size >= 100 && outBytes.size >= 100) {
                    System.arraycopy(dbMeta.rawBytes, 96, outBytes, 96, 4)
                }

                // Mandatory Self-Check: reopen and verify EXACT srvId -> major map, names, and SRV_FAV
                verifyExportedDatabase(
                    dir = dir,
                    dbMeta = dbMeta,
                    outBytes = outBytes,
                    expectedMajorById = expectedMajorById,
                    expectedNameById = expectedNameById,
                )

                updatedDbMap[dbMeta.entryPath] = outBytes
            } finally {
                cleanupTempDb(tempFile)
            }
        }

        // Rebuild zip keeping exact entry names/order, DEFLATE, NO folder entries
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.setLevel(Deflater.DEFAULT_COMPRESSION)
            for (rawEntry in loaded.zipEntries) {
                if (rawEntry.isDirectory) continue
                val entry = ZipEntry(rawEntry.name)
                zos.putNextEntry(entry)
                val data = updatedDbMap[rawEntry.name] ?: rawEntry.bytes
                zos.write(data)
                zos.closeEntry()
            }
            zos.finish()
        }
        val finalBytes = baos.toByteArray()
        if (finalBytes.size < 100) {
            throw IllegalStateException("تعذر إنشاء ملف ZIP صالح للتصدير.")
        }
        finalBytes
    }

    private fun verifyExportedDatabase(
        dir: File,
        dbMeta: DatabaseMeta,
        outBytes: ByteArray,
        expectedMajorById: Map<String, Int>,
        expectedNameById: Map<String, String>,
    ) {
        val verifyFile = File(dir, "verify_${System.nanoTime()}.db")
        try {
            verifyFile.writeBytes(outBytes)
            val verifyDb = SQLiteDatabase.openDatabase(
                verifyFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY,
            )
            try {
                val keyExpr = when {
                    dbMeta.hasSrvIdColumn -> "CAST(srvId AS TEXT)"
                    dbMeta.rowIdColumn == "rowid" -> "CAST(rowid AS TEXT)"
                    else -> throw IllegalStateException("فشل فحص المعرّف في (${dbMeta.entryPath}).")
                }

                var actualCount = 0
                verifyDb.rawQuery("SELECT $keyExpr, major, srvName FROM SRV", null).use { c ->
                    while (c.moveToNext()) {
                        actualCount++
                        val idText = c.getString(0).orEmpty()
                        val actualMajor = if (c.isNull(1)) 0 else c.getInt(1)
                        val expectedMajor = expectedMajorById[idText]
                            ?: throw IllegalStateException(
                                "فشل فحص (${dbMeta.entryPath}): قناة غير متوقعة ($idText)."
                            )
                        if (actualMajor != expectedMajor) {
                            throw IllegalStateException(
                                "فشل فحص الترقيم في (${dbMeta.entryPath}): القناة $idText أصبحت $actualMajor بدل $expectedMajor."
                            )
                        }

                        val rawName = if (c.getType(2) == Cursor.FIELD_TYPE_BLOB) {
                            decodeUtf16Blob(c.getBlob(2) ?: ByteArray(0), dbMeta.blobEncodingIsBigEndian)
                        } else {
                            if (c.isNull(2)) "" else c.getString(2)
                        }
                        val decoded = (if (dbMeta.isByteSwapped) ChannelArabizer.swapBytes(rawName) else rawName)
                            .trimEnd('\u0000')
                        val expectedName = expectedNameById[idText].orEmpty()
                        if (decoded != expectedName) {
                            throw IllegalStateException(
                                "فشل فحص الاسم في (${dbMeta.entryPath}): تم حفظ '$decoded' بدل '$expectedName'."
                            )
                        }
                    }
                }

                if (actualCount != expectedMajorById.size) {
                    throw IllegalStateException(
                        "فشل فحص عدد القنوات في (${dbMeta.entryPath}): $actualCount بدل ${expectedMajorById.size}."
                    )
                }

                // Verify SRV_FAV integrity if table exists with srvId column
                if (dbMeta.hasSrvFavTable) {
                    val favCols = readTableInfo(verifyDb, "SRV_FAV").map { it.name }.toSet()
                    if (favCols.contains("srvId") && dbMeta.hasSrvIdColumn) {
                        verifyDb.rawQuery(
                            "SELECT count(*) FROM SRV_FAV f LEFT JOIN SRV s ON f.srvId = s.srvId WHERE s.srvId IS NULL",
                            null,
                        ).use { c ->
                            if (c.moveToFirst()) {
                                val orphans = c.getInt(0)
                                if (orphans > 0) {
                                    throw IllegalStateException(
                                        "فشل فحص المفضلة في (${dbMeta.entryPath}): $orphans قناة مفضلة غير مرتبطة."
                                    )
                                }
                            }
                        }
                    }
                }
            } finally {
                verifyDb.close()
            }
        } finally {
            cleanupTempDb(verifyFile)
        }
    }

    suspend fun saveZipToUri(uri: Uri, bytes: ByteArray) = withContext(Dispatchers.IO) {
        if (bytes.isEmpty()) {
            throw IllegalStateException("الملف المُصدَّر فارغ، تم إلغاء الحفظ.")
        }
        context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
            out.write(bytes)
            out.flush()
        } ?: throw IllegalStateException("تعذر حفظ الملف الجديد في المسار المختار.")
    }

    suspend fun createShareableZipUri(fileName: String, bytes: ByteArray): Uri = withContext(Dispatchers.IO) {
        val safeName = ensureZipExtension(fileName).replace(Regex("""[^\w.\-\u0600-\u06FF]"""), "_")
        val file = File(exportDir(), safeName)
        FileOutputStream(file).use { out ->
            out.write(bytes)
            out.flush()
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun loadUserDictText(): String = prefs.getString("user_dict_text", "").orEmpty()

    fun saveUserDictText(text: String) {
        prefs.edit().putString("user_dict_text", text).apply()
    }

    fun loadThemeMode(): ThemeMode {
        val name = prefs.getString("theme_mode", ThemeMode.DARK.name)
        return ThemeMode.entries.firstOrNull { it.name == name } ?: ThemeMode.DARK
    }

    fun saveThemeMode(mode: ThemeMode) {
        prefs.edit().putString("theme_mode", mode.name).apply()
    }

    fun loadAccentPalette(): AccentPalette {
        val name = prefs.getString("accent_palette", AccentPalette.EMERALD.name)
        return AccentPalette.entries.firstOrNull { it.name == name } ?: AccentPalette.EMERALD
    }

    fun saveAccentPalette(palette: AccentPalette) {
        prefs.edit().putString("accent_palette", palette.name).apply()
    }

    fun loadWallpaper(): AppWallpaper {
        val name = prefs.getString("app_wallpaper", AppWallpaper.EMERALD_WAVE.name)
        return AppWallpaper.entries.firstOrNull { it.name == name } ?: AppWallpaper.EMERALD_WAVE
    }

    fun saveWallpaper(wallpaper: AppWallpaper) {
        prefs.edit().putString("app_wallpaper", wallpaper.name).apply()
    }

    fun loadAllowMachineFallback(): Boolean = prefs.getBoolean("allow_machine_fallback", false)

    fun saveAllowMachineFallback(enabled: Boolean) {
        prefs.edit().putBoolean("allow_machine_fallback", enabled).apply()
    }

    private fun parseMetadataXml(entries: List<RawZipEntry>): MetadataInfo {
        val metaEntry = entries.firstOrNull {
            !it.isDirectory && it.name.substringAfterLast('/').equals("metadata.xml", ignoreCase = true)
        } ?: return MetadataInfo()
        val xml = String(metaEntry.bytes, StandardCharsets.UTF_8)
        return MetadataInfo(
            analogCountry = extractXmlTag(xml, "ANALOG_COUNTRY"),
            digitalCountry = extractXmlTag(xml, "DIGITAL_COUNTRY"),
            seiVersion = extractXmlTag(xml, "SEI_VERSION"),
        )
    }

    private fun extractXmlTag(xml: String, tag: String): String {
        val rx = Regex("""<$tag>\s*([^<]+?)\s*</$tag>""", RegexOption.IGNORE_CASE)
        return rx.find(xml)?.groupValues?.getOrNull(1)?.trim().orEmpty()
    }

    private fun ensureZipExtension(name: String): String {
        val trimmed = name.trim().ifEmpty { "Channel_list_Samsung.zip" }
        return if (trimmed.lowercase().endsWith(".zip")) trimmed else "$trimmed.zip"
    }

    private fun readAllZipEntriesRobustly(uri: Uri): List<RawZipEntry> {
        val tempZip = File(workDir(), "incoming_${System.nanoTime()}.zip")
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempZip).use { output ->
                    input.copyTo(output)
                    output.flush()
                }
            } ?: throw IllegalStateException("تعذر فتح الملف المختار من الهاتف.")

            if (tempZip.length() == 0L) {
                throw IllegalArgumentException("الملف المختار فارغ (0 بايت).")
            }

            return try {
                ZipFile(tempZip).use { zf ->
                    val list = mutableListOf<RawZipEntry>()
                    val entries = zf.entries()
                    while (entries.hasMoreElements()) {
                        val e = entries.nextElement()
                        val data = if (e.isDirectory) ByteArray(0) else zf.getInputStream(e).use { it.readBytes() }
                        list.add(RawZipEntry(name = e.name, bytes = data, isDirectory = e.isDirectory))
                    }
                    list
                }
            } catch (_: Exception) {
                tempZip.inputStream().use { stream ->
                    ZipInputStream(stream).use { zis ->
                        val list = mutableListOf<RawZipEntry>()
                        val buffer = ByteArray(8192)
                        var entry = zis.nextEntry
                        while (entry != null) {
                            val out = ByteArrayOutputStream()
                            if (!entry.isDirectory) {
                                var len = zis.read(buffer)
                                while (len > 0) {
                                    out.write(buffer, 0, len)
                                    len = zis.read(buffer)
                                }
                            }
                            list.add(RawZipEntry(entry.name, out.toByteArray(), entry.isDirectory))
                            zis.closeEntry()
                            entry = zis.nextEntry
                        }
                        list
                    }
                }
            }
        } finally {
            try { tempZip.delete() } catch (_: Exception) {}
        }
    }

    private fun bindSrvName(
        stmt: SQLiteStatement,
        index: Int,
        arabicName: String,
        dbMeta: DatabaseMeta,
    ) {
        val encoded = if (dbMeta.isByteSwapped) {
            ChannelArabizer.swapBytes(arabicName)
        } else {
            arabicName
        }
        if (dbMeta.isBlobSrvName) {
            stmt.bindBlob(index, encodeUtf16Blob(encoded, dbMeta.blobEncodingIsBigEndian))
        } else {
            stmt.bindString(index, encoded)
        }
    }

    private fun hasHiddenRowId(db: SQLiteDatabase): Boolean = try {
        db.rawQuery("SELECT rowid FROM SRV LIMIT 1", null).use { true }
    } catch (_: Exception) {
        false
    }

    private fun hasTable(db: SQLiteDatabase, name: String): Boolean = try {
        db.rawQuery(
            "SELECT count(*) FROM sqlite_master WHERE type='table' AND name=?",
            arrayOf(name),
        ).use { it.moveToFirst() && it.getInt(0) > 0 }
    } catch (_: Exception) {
        false
    }

    private fun countTableRows(db: SQLiteDatabase, name: String): Int = try {
        db.rawQuery("SELECT count(*) FROM $name", null).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }
    } catch (_: Exception) {
        0
    }

    private fun isSqliteDatabase(bytes: ByteArray): Boolean {
        if (bytes.size < 100) return false
        for (i in sqliteHeader.indices) {
            if (bytes[i] != sqliteHeader[i]) return false
        }
        return true
    }

    private fun readTableInfo(db: SQLiteDatabase, tableName: String): List<ColumnMeta> {
        val cols = mutableListOf<ColumnMeta>()
        db.rawQuery("PRAGMA table_info($tableName)", null).use { cursor ->
            while (cursor.moveToNext()) {
                cols.add(
                    ColumnMeta(
                        name = cursor.getString(1),
                        type = cursor.getString(2).orEmpty(),
                        pkOrder = cursor.getInt(5),
                    )
                )
            }
        }
        return cols
    }

    private fun resolveFileName(uri: Uri): String? = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    } catch (_: Exception) {
        null
    }

    private fun scoreBlobEndianness(blob: ByteArray): Pair<Int, Int> {
        var le = 0
        var be = 0
        var i = 0
        while (i + 1 < blob.size) {
            val b0 = blob[i].toInt() and 0xFF
            val b1 = blob[i + 1].toInt() and 0xFF
            if (b0 in 0x20..0x7E && b1 == 0) le++
            if (b0 == 0 && b1 in 0x20..0x7E) be++
            i += 2
        }
        return le to be
    }

    private fun decodeUtf16Blob(blob: ByteArray, isBigEndian: Boolean): String {
        val charset = if (isBigEndian) StandardCharsets.UTF_16BE else StandardCharsets.UTF_16LE
        return String(blob, charset)
    }

    private fun encodeUtf16Blob(text: String, isBigEndian: Boolean): ByteArray {
        val charset = if (isBigEndian) StandardCharsets.UTF_16BE else StandardCharsets.UTF_16LE
        return text.toByteArray(charset)
    }

    private fun cleanupTempDb(file: File) {
        try { file.delete() } catch (_: Exception) {}
        try { File("${file.absolutePath}-wal").delete() } catch (_: Exception) {}
        try { File("${file.absolutePath}-shm").delete() } catch (_: Exception) {}
        try { File("${file.absolutePath}-journal").delete() } catch (_: Exception) {}
    }

    private data class ColumnMeta(
        val name: String,
        val type: String,
        val pkOrder: Int,
    )

    private data class RawChannelRow(
        val srvIdText: String,
        val rowIdNum: Long,
        val major: Int,
        val textValue: String?,
        val blobValue: ByteArray?,
    )
}
