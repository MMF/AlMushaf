package com.mfouad.almushaf.core.database.mushaf

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Page layout of one mushaf edition: pages, lines and per-word glyphs. One database file per
 * mushaf; read-only, produced by the content pipeline.
 */
@Database(
    entities = [MushafPageEntity::class, MushafLineEntity::class, MushafGlyphEntity::class],
    version = MushafDatabase.VERSION,
    exportSchema = true,
)
abstract class MushafDatabase : RoomDatabase() {
    abstract fun mushafDao(): MushafDao

    companion object {
        const val VERSION = 1
    }
}
