package com.mfouad.almushaf.core.database.mushaf

import androidx.room.Dao
import androidx.room.Query

data class SurahStartPage(val surah: Int, val page: Int)

data class AyahPage(val ayahId: Int, val page: Int)

@Dao
interface MushafDao {
    @Query("SELECT * FROM page WHERE page = :page")
    suspend fun page(page: Int): MushafPageEntity?

    @Query("SELECT * FROM page ORDER BY page")
    suspend fun pages(): List<MushafPageEntity>

    @Query("SELECT * FROM line WHERE page = :page ORDER BY line")
    suspend fun lines(page: Int): List<MushafLineEntity>

    @Query("SELECT * FROM glyph WHERE page = :page ORDER BY seq")
    suspend fun glyphs(page: Int): List<MushafGlyphEntity>

    @Query("SELECT MIN(page) FROM glyph WHERE ayah_id = :ayahId")
    suspend fun pageOfAyah(ayahId: Int): Int?

    @Query("SELECT surah, MIN(page) AS page FROM line WHERE type = 1 GROUP BY surah ORDER BY surah")
    suspend fun surahStartPages(): List<SurahStartPage>

    @Query("SELECT ayah_id AS ayahId, MIN(page) AS page FROM glyph WHERE ayah_id IN (:ayahIds) GROUP BY ayah_id")
    suspend fun pagesOfAyahs(ayahIds: List<Int>): List<AyahPage>

    @Query("SELECT COUNT(*) FROM page")
    suspend fun pageCount(): Int
}
