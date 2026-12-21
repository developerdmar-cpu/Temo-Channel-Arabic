package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CatArabicMovies
import com.example.ui.theme.CatEgyptianDrama
import com.example.ui.theme.CatForeignMovies
import com.example.ui.theme.CatGeneral
import com.example.ui.theme.CatIslamic
import com.example.ui.theme.CatKids
import com.example.ui.theme.CatMusic
import com.example.ui.theme.CatNews
import com.example.ui.theme.CatOther
import com.example.ui.theme.CatSports
import com.example.ui.theme.CatTest

/**
 * Channel categories supporting both:
 * - Smart N5300 order: Islamic -> Egyptian Drama -> Arabic Movies -> Foreign Movies -> News -> Sports -> General -> Kids -> Music -> Other -> Test
 * - Spec 8-D order: General -> Drama -> Movies -> News -> Sports -> Kids -> Music -> Religious -> Other -> Test
 */
enum class ChannelCategory(
    val order: Int,
    val specOrder: Int,
    val arabicLabel: String,
    val shortLabel: String,
    val accentColor: Color,
    val isPrimarySequence: Boolean = false,
) {
    ISLAMIC(0, 7, "دينية إسلامية", "دينية", CatIslamic, isPrimarySequence = true),
    EGYPTIAN_DRAMA(1, 1, "مسلسلات مصرية", "مسلسلات", CatEgyptianDrama, isPrimarySequence = true),
    ARABIC_MOVIES(2, 2, "أفلام عربي", "أفلام عربي", CatArabicMovies, isPrimarySequence = true),
    FOREIGN_MOVIES(3, 2, "أفلام أجنبي", "أفلام أجنبي", CatForeignMovies, isPrimarySequence = true),
    NEWS(4, 3, "أخبار", "أخبار", CatNews, isPrimarySequence = true),
    SPORTS(5, 4, "رياضة", "رياضة", CatSports, isPrimarySequence = true),
    GENERAL(6, 0, "عامة", "عامة", CatGeneral),
    KIDS(7, 5, "أطفال", "أطفال", CatKids),
    MUSIC(8, 6, "موسيقى", "موسيقى", CatMusic),
    OTHER(9, 8, "أخرى", "أخرى", CatOther),
    TEST(10, 9, "تجريبية", "تجريبية", CatTest),
}

enum class SortMode(val titleAr: String, val subtitleAr: String) {
    SMART_N5300(
        titleAr = "الترتيب الذكي (سامسونج)",
        subtitleAr = "دينية إسلامية ← مسلسلات مصرية ← أفلام عربي ← أفلام أجنبي ← أخبار ← رياضة ← باقي القنوات",
    ),
    SPEC_CATEGORY(
        titleAr = "ترتيب حسب النوع القياسي",
        subtitleAr = "عامة ← مسلسلات ← أفلام ← أخبار ← رياضة ← أطفال ← موسيقى ← دينية ← أخرى ← تجريبية",
    ),
    KEEP_ORIGINAL(
        titleAr = "سيب الترتيب زي ما هو",
        subtitleAr = "تعريب الأسماء فقط مع الحفاظ على أرقام القنوات (ومكررات OTA كما هي)",
    ),
    CUSTOM(
        titleAr = "ترتيب مخصص يدويًا",
        subtitleAr = "اكتب كل قناة في سطر بالاسم أو الرقم لتتصدر القائمة",
    ),
}

enum class ThemeMode(val labelAr: String) {
    SYSTEM("تلقائي"),
    DARK("داكن"),
    LIGHT("فاتح"),
}

enum class AccentPalette(val labelAr: String, val darkHex: Long, val lightHex: Long) {
    EMERALD("زمردي", 0xFF39C6AA, 0xFF0A6E5C),
    SAPPHIRE("أزرق سماوي", 0xFF38BDF8, 0xFF0284C7),
    VIOLET("بنفسجي ملكي", 0xFFA78BFA, 0xFF7C3AED),
    AMBER("ذهبي عنبري", 0xFFF0BC58, 0xFFB8801E),
    ROSE("مرجاني وردي", 0xFFFB7185, 0xFFE11D48),
    CYAN("فيروزي جليدي", 0xFF2DD4BF, 0xFF0F766E),
}

enum class AppWallpaper(val labelAr: String) {
    EMERALD_WAVE("موج زمردي"),
    AURORA_SAPPHIRE("شفق أزرق"),
    COSMIC_VIOLET("كون بنفسجي"),
    AMBER_SILK("حرير ذهبي"),
    GLACIER_MINT("كريستال جليدي"),
    CLASSIC_TV("شاشة كلاسيكية"),
    NONE("بدون صورة"),
}

enum class TatweelLevel(val level: Int, val labelAr: String) {
    NONE(0, "عادي"),
    LIGHT(1, "مط خفيف"),
    MEDIUM(2, "متوسط"),
    WIDE(3, "عريض جدًا"),
}

/**
 * Metadata extracted read-only from metadata.xml (never modified on export).
 */
data class MetadataInfo(
    val analogCountry: String = "",
    val digitalCountry: String = "",
    val seiVersion: String = "",
) {
    val isEmpty: Boolean
        get() = analogCountry.isBlank() && digitalCountry.isBlank() && seiVersion.isBlank()
}

data class ChannelEntry(
    val id: String,
    val dbIndex: Int,
    val dbName: String,
    /** Exact SQLite srvId stored as String to avoid precision loss above 2^53 (8.1e18). */
    val srvIdText: String = "",
    val rowId: Long = -1L,
    val oldMajor: Int,
    val newMajor: Int,
    val englishName: String,
    val arabicName: String,
    val category: ChannelCategory,
    val matchedKnownDict: Boolean = false,
    val isAiTranslated: Boolean = false,
    val isManualCategory: Boolean = false,
    val isManualName: Boolean = false,
) {
    val isRenamed: Boolean get() = arabicName != englishName
}

data class DatabaseMeta(
    val index: Int,
    val entryPath: String,
    val rawBytes: ByteArray,
    val isByteSwapped: Boolean,
    val hasSrvIdColumn: Boolean,
    val hasModifiedByUser: Boolean,
    val hasSrvFavTable: Boolean,
    val favRowCount: Int,
    val isBlobSrvName: Boolean,
    val channelCount: Int,
    val distinctOriginalMajors: Int,
    val blobEncodingIsBigEndian: Boolean = false,
    val rowIdColumn: String = "srvId",
    val hasNullOriginalMajors: Boolean = false,
) {
    val hasDuplicateOriginalMajors: Boolean get() = distinctOriginalMajors != channelCount

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DatabaseMeta) return false
        return index == other.index &&
            entryPath == other.entryPath &&
            rawBytes.contentEquals(other.rawBytes) &&
            isByteSwapped == other.isByteSwapped &&
            hasSrvIdColumn == other.hasSrvIdColumn &&
            hasModifiedByUser == other.hasModifiedByUser &&
            hasSrvFavTable == other.hasSrvFavTable &&
            favRowCount == other.favRowCount &&
            isBlobSrvName == other.isBlobSrvName &&
            channelCount == other.channelCount &&
            distinctOriginalMajors == other.distinctOriginalMajors &&
            blobEncodingIsBigEndian == other.blobEncodingIsBigEndian &&
            rowIdColumn == other.rowIdColumn &&
            hasNullOriginalMajors == other.hasNullOriginalMajors
    }

    override fun hashCode(): Int {
        var result = index
        result = 31 * result + entryPath.hashCode()
        result = 31 * result + rawBytes.contentHashCode()
        result = 31 * result + isByteSwapped.hashCode()
        result = 31 * result + hasSrvIdColumn.hashCode()
        result = 31 * result + hasModifiedByUser.hashCode()
        result = 31 * result + hasSrvFavTable.hashCode()
        result = 31 * result + favRowCount
        result = 31 * result + isBlobSrvName.hashCode()
        result = 31 * result + channelCount
        result = 31 * result + distinctOriginalMajors
        result = 31 * result + blobEncodingIsBigEndian.hashCode()
        result = 31 * result + rowIdColumn.hashCode()
        result = 31 * result + hasNullOriginalMajors.hashCode()
        return result
    }
}

data class RawZipEntry(
    val name: String,
    val bytes: ByteArray,
    val isDirectory: Boolean,
)

data class LoadedPackage(
    val fileName: String,
    val databases: List<DatabaseMeta>,
    val zipEntries: List<RawZipEntry>,
    val channels: List<ChannelEntry>,
    val metadataInfo: MetadataInfo = MetadataInfo(),
) {
    val totalFavRows: Int get() = databases.sumOf { it.favRowCount }
}

data class CustomRule(
    val englishKey: String,
    val arabicValue: String,
)

data class AutoArabizeResult(
    val arabicName: String?,
    val unknownWords: List<String>,
)

data class ProcessResult(
    val channels: List<ChannelEntry>,
    val newlyArabizedCount: Int,
    val knownMatchedCount: Int,
    val autoMatchedCount: Int,
    val unknownWordCounts: Map<String, Int>,
    val unmatchedCustomLines: List<String>,
)
