package com.mfouad.almushaf.core.database.library

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** A surah of a tafsir or translation that has been fetched and stored. */
@Entity(tableName = "text_surah", primaryKeys = ["pack_id", "surah"])
data class TextSurahEntity(
    @ColumnInfo(name = "pack_id") val packId: String,
    val surah: Int,
    val bytes: Long,
)

@Entity(tableName = "text_entry", indices = [Index(value = ["pack_id", "ayah_id"], unique = true)])
data class TextEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "pack_id") val packId: String,
    @ColumnInfo(name = "ayah_id") val ayahId: Int,
    val surah: Int,
    val ayah: Int,
    /** Plain text with paragraph breaks; markup from the source is removed. */
    val text: String,
    /** Search key: normalised Arabic, or lower-cased text for other languages. */
    @ColumnInfo(name = "text_search") val textSearch: String,
)

@Fts4(contentEntity = TextEntryEntity::class)
@Entity(tableName = "text_entry_fts")
data class TextEntryFtsEntity(
    @ColumnInfo(name = "text_search") val textSearch: String,
)

data class PackProgress(
    @ColumnInfo(name = "pack_id") val packId: String,
    val surahs: Int,
    val bytes: Long,
)

@Dao
interface LibraryDao {
    @Query("SELECT pack_id, COUNT(*) AS surahs, SUM(bytes) AS bytes FROM text_surah GROUP BY pack_id")
    fun observeProgress(): Flow<List<PackProgress>>

    @Query("SELECT surah FROM text_surah WHERE pack_id = :packId")
    suspend fun storedSurahs(packId: String): List<Int>

    @Query("SELECT COUNT(*) FROM text_surah WHERE pack_id = :packId AND surah = :surah")
    suspend fun hasSurah(packId: String, surah: Int): Int

    @Query("SELECT * FROM text_entry WHERE pack_id = :packId AND ayah_id = :ayahId")
    suspend fun entry(packId: String, ayahId: Int): TextEntryEntity?

    /** For commentaries that explain several ayat together under the first of them. */
    @Query(
        "SELECT * FROM text_entry WHERE pack_id = :packId AND surah = :surah AND ayah <= :ayah AND text != '' " +
            "ORDER BY ayah DESC LIMIT 1",
    )
    suspend fun entryAtOrBefore(packId: String, surah: Int, ayah: Int): TextEntryEntity?

    @Query("SELECT * FROM text_entry WHERE pack_id = :packId AND ayah_id BETWEEN :fromId AND :toId ORDER BY ayah_id")
    suspend fun entries(packId: String, fromId: Int, toId: Int): List<TextEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<TextEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSurah(surah: TextSurahEntity)

    @Query("DELETE FROM text_entry WHERE pack_id = :packId AND surah = :surah")
    suspend fun deleteEntries(packId: String, surah: Int)

    @Transaction
    suspend fun storeSurah(packId: String, surah: Int, entries: List<TextEntryEntity>, bytes: Long) {
        deleteEntries(packId, surah)
        insertEntries(entries)
        insertSurah(TextSurahEntity(packId, surah, bytes))
    }

    @Query("DELETE FROM text_entry WHERE pack_id = :packId")
    suspend fun deleteAllEntries(packId: String)

    @Query("DELETE FROM text_surah WHERE pack_id = :packId")
    suspend fun deleteAllSurahs(packId: String)

    @Transaction
    suspend fun deletePack(packId: String) {
        deleteAllEntries(packId)
        deleteAllSurahs(packId)
    }

    @Query(
        "SELECT text_entry.* FROM text_entry_fts JOIN text_entry ON text_entry.id = text_entry_fts.rowid " +
            "WHERE text_entry_fts MATCH :query AND text_entry.pack_id IN (:packIds) ORDER BY text_entry.ayah_id LIMIT :limit",
    )
    suspend fun search(query: String, packIds: List<String>, limit: Int): List<TextEntryEntity>
}

/**
 * Tafsir and translation text the user has fetched. Everything in it can be downloaded
 * again, so it has no migrations (a schema change simply clears it) and is not backed up.
 */
@Database(
    entities = [TextSurahEntity::class, TextEntryEntity::class, TextEntryFtsEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class LibraryDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao

    companion object {
        // Prefixed: this app installs over an older one with the same package, whose files must never be mistaken for its own.
        const val FILE = "almushaf_library.db"
    }
}
