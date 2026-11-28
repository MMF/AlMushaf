package com.mfouad.almushaf.core.model

@JvmInline
value class MushafId(val value: String) {
    companion object {
        val HAFS_MADINAH_1422 = MushafId("hafs_madinah_1422")
    }
}

enum class Riwayah { HAFS, WARSH }

/** Static description of a mushaf edition. Adding a mushaf = a new descriptor + its layout pack. */
data class MushafDescriptor(
    val id: MushafId,
    val riwayah: Riwayah,
    val pageCount: Int,
    val linesPerPage: Int,
    /** Asset path of the bundled layout database, or null when it is a downloaded pack. */
    val bundledLayoutAsset: String?,
    /** True when every page has its own glyph font (KFGQPC page fonts). */
    val usesPageFonts: Boolean,
)

enum class LineType { AYAH, SURAH_HEADER, BASMALA }

/** One tappable unit on a mushaf line: a word, or an ayah-end marker. */
data class PageWord(
    val ayahId: Int,
    val key: AyahKey,
    /** 1-based position inside the ayah; the end marker comes last. */
    val position: Int,
    /** Glyph code in the page font. */
    val glyph: String,
    /** Unicode text for the fallback font. */
    val text: String,
    val isAyahEnd: Boolean,
)

data class PageLine(
    val number: Int,
    val type: LineType,
    /** Surah number for [LineType.SURAH_HEADER] and [LineType.BASMALA] lines. */
    val surah: Int,
    val centered: Boolean,
    val words: List<PageWord>,
)

data class PageLayout(
    val mushaf: MushafId,
    val page: Int,
    val linesPerPage: Int,
    val lines: List<PageLine>,
    val juz: Int,
    val hizb: Int,
    val rub: Int,
    /** Surah of the first ayah on the page (for the header). */
    val surah: Int,
    val firstAyahId: Int,
    val lastAyahId: Int,
)

/** Maps a mushaf's own ayah numbering to canonical Hafs keys and back. */
interface AyahNumbering {
    fun toCanonical(surah: Int, ayah: Int): AyahKey
    fun fromCanonical(key: AyahKey): AyahKey

    object Identity : AyahNumbering {
        override fun toCanonical(surah: Int, ayah: Int) = AyahKey(surah, ayah)
        override fun fromCanonical(key: AyahKey) = key
    }
}

data class JuzInfo(val number: Int, val firstAyah: AyahKey, val page: Int)

data class QuarterInfo(
    /** 1..240 */
    val index: Int,
    val firstAyah: AyahKey,
    val page: Int,
    val textPreview: String,
) {
    val hizb: Int get() = (index - 1) / 4 + 1
    val juz: Int get() = (index - 1) / 8 + 1
    /** 0 = start of hizb, 1 = quarter, 2 = half, 3 = three quarters. */
    val quarterInHizb: Int get() = (index - 1) % 4
}

data class SajdaInfo(val ayah: AyahKey, val page: Int)

/** Where a font can be loaded from. */
sealed interface FontSource {
    data class Asset(val path: String) : FontSource
    data class Local(val file: java.io.File) : FontSource
}
