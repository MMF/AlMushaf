package com.mfouad.almushaf.core.model

/**
 * Canonical ayah address in Hafs (Kufi) numbering. All user data is keyed on this,
 * never on a page number, so it survives switching between masahif.
 */
data class AyahKey(val surah: Int, val ayah: Int) : Comparable<AyahKey> {
    override fun compareTo(other: AyahKey): Int =
        if (surah != other.surah) surah.compareTo(other.surah) else ayah.compareTo(other.ayah)

    override fun toString(): String = "$surah:$ayah"

    companion object {
        fun parse(text: String): AyahKey? {
            val parts = text.trim().split(':', ' ', '-', '/').filter { it.isNotEmpty() }
            if (parts.size != 2) return null
            val s = parts[0].toIntOrNull() ?: return null
            val a = parts[1].toIntOrNull() ?: return null
            return AyahKey(s, a)
        }
    }
}

enum class RevelationPlace { MAKKAH, MADINAH }

data class Surah(
    val number: Int,
    val nameArabic: String,
    val nameLatin: String,
    val nameEnglish: String,
    val revelationPlace: RevelationPlace,
    val revelationOrder: Int,
    val ayahCount: Int,
    val hasBasmala: Boolean,
    /** Sequential id (1..6236) of this surah's first ayah. */
    val firstAyahId: Int,
)

data class Ayah(
    /** Sequential id, 1..6236. */
    val id: Int,
    val key: AyahKey,
    /** Uthmani text in the KFGQPC Hafs Unicode encoding (for the KFGQPC Hafs font). */
    val text: String,
    val juz: Int,
    val hizb: Int,
    /** Quarter index 1..240 (rub' al-hizb). */
    val rub: Int,
    val sajda: Boolean,
)

object QuranInfo {
    const val SURAH_COUNT = 114
    const val AYAH_COUNT = 6236
    const val JUZ_COUNT = 30
    const val HIZB_COUNT = 60
    const val RUB_COUNT = 240
}
