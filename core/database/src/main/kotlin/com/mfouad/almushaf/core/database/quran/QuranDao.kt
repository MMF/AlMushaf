package com.mfouad.almushaf.core.database.quran

import androidx.room.Dao
import androidx.room.Query
import androidx.room.RawQuery
import androidx.sqlite.db.SupportSQLiteQuery

data class WordOccurrence(val wordId: Int, val ayahId: Int, val position: Int, val text: String)

@Dao
interface QuranDao {
    @Query("SELECT * FROM surah ORDER BY id")
    suspend fun surahs(): List<SurahEntity>

    @Query("SELECT * FROM ayah WHERE id = :id")
    suspend fun ayahById(id: Int): AyahEntity?

    @Query("SELECT * FROM ayah WHERE surah = :surah AND ayah = :ayah")
    suspend fun ayah(surah: Int, ayah: Int): AyahEntity?

    @Query("SELECT * FROM ayah WHERE id BETWEEN :fromId AND :toId ORDER BY id")
    suspend fun ayahRange(fromId: Int, toId: Int): List<AyahEntity>

    @Query("SELECT * FROM ayah WHERE surah = :surah ORDER BY ayah")
    suspend fun ayahsOfSurah(surah: Int): List<AyahEntity>

    /** First ayah of each of the 240 quarters, in order. */
    @Query("SELECT * FROM ayah WHERE id IN (SELECT MIN(id) FROM ayah GROUP BY rub) ORDER BY id")
    suspend fun quarterStarts(): List<AyahEntity>

    @Query("SELECT * FROM ayah WHERE sajda = 1 ORDER BY id")
    suspend fun sajdas(): List<AyahEntity>

    @Query("SELECT * FROM word WHERE ayah_id = :ayahId ORDER BY position")
    suspend fun words(ayahId: Int): List<WordEntity>

    @Query("SELECT COUNT(*) FROM ayah")
    suspend fun ayahCount(): Int

    @Query("SELECT COUNT(*) FROM word")
    suspend fun wordCount(): Int

    @Query(
        "SELECT ayah.* FROM ayah_fts JOIN ayah ON ayah.id = ayah_fts.rowid " +
            "WHERE ayah_fts MATCH :query AND (:surah = 0 OR ayah.surah = :surah) AND (:juz = 0 OR ayah.juz = :juz) " +
            "ORDER BY ayah.id LIMIT :limit",
    )
    suspend fun search(query: String, limit: Int, surah: Int = 0, juz: Int = 0): List<AyahEntity>

    @Query(
        "SELECT COUNT(*) FROM ayah_fts JOIN ayah ON ayah.id = ayah_fts.rowid " +
            "WHERE ayah_fts MATCH :query AND (:surah = 0 OR ayah.surah = :surah) AND (:juz = 0 OR ayah.juz = :juz)",
    )
    suspend fun searchCount(query: String, surah: Int = 0, juz: Int = 0): Int

    // ---- words and morphology

    @Query("SELECT * FROM word WHERE ayah_id IN (:ayahIds) ORDER BY ayah_id, position")
    suspend fun wordsOfAyat(ayahIds: List<Int>): List<WordEntity>

    @Query("SELECT * FROM word_gloss WHERE ayah_id = :ayahId ORDER BY position")
    suspend fun glosses(ayahId: Int): List<WordGlossEntity>

    @Query("SELECT * FROM word WHERE ayah_id = :ayahId AND position = :position")
    suspend fun word(ayahId: Int, position: Int): WordEntity?

    @Query("SELECT * FROM word_morph WHERE word_id = :wordId")
    suspend fun morph(wordId: Int): WordMorphEntity?

    @Query("SELECT COUNT(*) FROM word_morph WHERE root = :root")
    suspend fun rootCount(root: String): Int

    @Query(
        "SELECT word.id AS wordId, word.ayah_id AS ayahId, word.position AS position, word.text_qpc AS text " +
            "FROM word_morph JOIN word ON word.id = word_morph.word_id WHERE word_morph.root = :root ORDER BY word.id LIMIT :limit",
    )
    suspend fun occurrencesOfRoot(root: String, limit: Int): List<WordOccurrence>

    @Query("SELECT DISTINCT word.ayah_id FROM word_morph JOIN word ON word.id = word_morph.word_id WHERE word_morph.root = :root ORDER BY word.ayah_id")
    suspend fun ayahIdsForRoot(root: String): List<Int>

    @Query("SELECT DISTINCT word.ayah_id FROM word_morph JOIN word ON word.id = word_morph.word_id WHERE word_morph.lemma_search = :lemma ORDER BY word.ayah_id")
    suspend fun ayahIdsForLemma(lemma: String): List<Int>

    @Query("SELECT DISTINCT root FROM word_morph WHERE root IS NOT NULL AND lemma_search = :lemma LIMIT 1")
    suspend fun rootOfLemma(lemma: String): String?

    @Query("SELECT * FROM ayah WHERE id IN (:ids) ORDER BY id")
    suspend fun ayatByIds(ids: List<Int>): List<AyahEntity>

    // ---- tajweed

    @Query("SELECT * FROM ayah_tajweed WHERE ayah_id BETWEEN :fromId AND :toId")
    suspend fun tajweed(fromId: Int, toId: Int): List<AyahTajweedEntity>

    /** Ayat that contain a given rule, for the lessons' examples. */
    @Query("SELECT ayah_id FROM ayah_tajweed WHERE (',' || spans || ',') LIKE :pattern ORDER BY ayah_id LIMIT :limit")
    suspend fun ayatWithRule(pattern: String, limit: Int): List<Int>

    /** Hand-built substring queries (a variable number of LIKE terms). */
    @RawQuery
    suspend fun rawAyat(query: SupportSQLiteQuery): List<AyahEntity>

    @RawQuery
    suspend fun rawCount(query: SupportSQLiteQuery): Int
}
