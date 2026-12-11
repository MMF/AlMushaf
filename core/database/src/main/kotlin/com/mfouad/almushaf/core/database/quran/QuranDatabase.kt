package com.mfouad.almushaf.core.database.quran

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Read-only Quran text. Built by tools/content-pipeline from verified sources and shipped
 * as an asset; never written to by the app. Bump [VERSION] together with the pipeline's
 * QURAN_DB_VERSION to replace the installed copy.
 */
@Database(
    entities = [SurahEntity::class, AyahEntity::class, WordEntity::class, WordMorphEntity::class, WordGlossEntity::class, AyahTajweedEntity::class, AyahFtsEntity::class],
    version = QuranDatabase.VERSION,
    exportSchema = true,
)
abstract class QuranDatabase : RoomDatabase() {
    abstract fun quranDao(): QuranDao

    companion object {
        const val VERSION = 4
        const val ASSET = "content/quran.db"
        // Prefixed: this app installs over an older one with the same package, whose files must never be mistaken for its own.
        const val FILE = "almushaf_quran.db"
    }
}
