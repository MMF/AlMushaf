package com.mfouad.almushaf.core.database.quran

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "surah")
data class SurahEntity(
    @PrimaryKey val id: Int,
    @ColumnInfo(name = "name_ar") val nameArabic: String,
    @ColumnInfo(name = "name_latin") val nameLatin: String,
    @ColumnInfo(name = "name_en") val nameEnglish: String,
    /** 0 = Makkah, 1 = Madinah. */
    val place: Int,
    @ColumnInfo(name = "revelation_order") val revelationOrder: Int,
    @ColumnInfo(name = "ayah_count") val ayahCount: Int,
    @ColumnInfo(name = "has_basmala") val hasBasmala: Boolean,
    @ColumnInfo(name = "first_ayah_id") val firstAyahId: Int,
)

@Entity(
    tableName = "ayah",
    indices = [Index(value = ["surah", "ayah"], unique = true), Index("juz"), Index("rub")],
)
data class AyahEntity(
    @PrimaryKey val id: Int,
    val surah: Int,
    val ayah: Int,
    /** KFGQPC Hafs Unicode encoding; rendered with the KFGQPC Hafs font. */
    @ColumnInfo(name = "text_qpc") val textQpc: String,
    /** Standard Unicode Uthmani text; used for copy and share. */
    @ColumnInfo(name = "text_uthmani") val textUthmani: String,
    /** Normalised text for search (see ArabicNormalizer). */
    @ColumnInfo(name = "text_search") val textSearch: String,
    val juz: Int,
    val hizb: Int,
    val rub: Int,
    val sajda: Boolean,
)

@Entity(tableName = "word", indices = [Index(value = ["ayah_id", "position"], unique = true)])
data class WordEntity(
    @PrimaryKey val id: Int,
    @ColumnInfo(name = "ayah_id") val ayahId: Int,
    val position: Int,
    @ColumnInfo(name = "text_qpc") val textQpc: String,
    @ColumnInfo(name = "text_search") val textSearch: String,
    /** Word-by-word English meaning and transliteration (Quran.com). */
    @ColumnInfo(name = "meaning_en") val meaningEn: String,
    val translit: String,
)

/**
 * Morphology of one word, from the Quranic Arabic Corpus (as revised in quran-morphology).
 * [segments] holds the word's parts, one per line, as "form<TAB>tag<TAB>features".
 */
/**
 * An Arabic explanation of a difficult word or short phrase, from "السراج في بيان غريب القرآن".
 * It covers [span] consecutive words of the ayah starting at [position]. [phrase] and [meaning]
 * are the book's own text, unchanged.
 */
@Entity(tableName = "word_gloss", indices = [Index(value = ["ayah_id", "position"])])
data class WordGlossEntity(
    @PrimaryKey val id: Int,
    @ColumnInfo(name = "ayah_id") val ayahId: Int,
    val position: Int,
    val span: Int,
    val phrase: String,
    val meaning: String,
)

@Entity(tableName = "word_morph", indices = [Index("root"), Index("lemma_search")])
data class WordMorphEntity(
    @PrimaryKey @ColumnInfo(name = "word_id") val wordId: Int,
    val root: String?,
    val lemma: String?,
    @ColumnInfo(name = "lemma_search") val lemmaSearch: String?,
    /** Tag of the stem: N, V, P, ... */
    val pos: String,
    val segments: String,
)

/**
 * Tajweed rules of an ayah as colour spans over its displayed text ([AyahEntity.textQpc]):
 * "start:end:rule" triples separated by commas, where rule indexes TajweedRule.
 */
@Entity(tableName = "ayah_tajweed")
data class AyahTajweedEntity(
    @PrimaryKey @ColumnInfo(name = "ayah_id") val ayahId: Int,
    val spans: String,
)

@Fts4(contentEntity = AyahEntity::class)
@Entity(tableName = "ayah_fts")
data class AyahFtsEntity(
    @ColumnInfo(name = "text_search") val textSearch: String,
)
