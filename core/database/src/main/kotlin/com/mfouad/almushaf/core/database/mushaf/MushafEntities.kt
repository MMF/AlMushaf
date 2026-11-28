package com.mfouad.almushaf.core.database.mushaf

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "page")
data class MushafPageEntity(
    @PrimaryKey val page: Int,
    val juz: Int,
    val hizb: Int,
    val rub: Int,
    val surah: Int,
    @ColumnInfo(name = "first_ayah_id") val firstAyahId: Int,
    @ColumnInfo(name = "last_ayah_id") val lastAyahId: Int,
)

@Entity(tableName = "line", primaryKeys = ["page", "line"])
data class MushafLineEntity(
    val page: Int,
    val line: Int,
    /** 0 = ayah text, 1 = surah header, 2 = basmala. */
    val type: Int,
    val surah: Int,
    val centered: Boolean,
)

@Entity(tableName = "glyph", indices = [Index("page"), Index("ayah_id")])
data class MushafGlyphEntity(
    @PrimaryKey val id: Int,
    val page: Int,
    val line: Int,
    /** Order of the glyph within the page. */
    val seq: Int,
    @ColumnInfo(name = "ayah_id") val ayahId: Int,
    val surah: Int,
    val ayah: Int,
    val position: Int,
    val glyph: String,
    val text: String,
    @ColumnInfo(name = "is_end") val isEnd: Boolean,
)
