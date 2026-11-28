package com.mfouad.almushaf.core.database

import android.content.Context
import androidx.room.Room
import com.mfouad.almushaf.core.database.library.LibraryDao
import com.mfouad.almushaf.core.database.library.LibraryDatabase
import com.mfouad.almushaf.core.database.video.VideoDao
import com.mfouad.almushaf.core.database.video.VideoDatabase
import com.mfouad.almushaf.core.database.mushaf.MushafDatabase
import com.mfouad.almushaf.core.database.quran.QuranDao
import com.mfouad.almushaf.core.database.quran.QuranDatabase
import com.mfouad.almushaf.core.database.user.AnnotationDao
import com.mfouad.almushaf.core.database.user.AudioDownloadDao
import com.mfouad.almushaf.core.database.user.BackupDao
import com.mfouad.almushaf.core.database.user.KhatmahDao
import com.mfouad.almushaf.core.database.user.MemorisationDao
import com.mfouad.almushaf.core.database.user.ReminderDao
import com.mfouad.almushaf.core.database.user.SearchHistoryDao
import com.mfouad.almushaf.core.database.user.ReadingDao
import com.mfouad.almushaf.core.database.user.UserDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun quranDatabase(@ApplicationContext context: Context): QuranDatabase =
        Room.databaseBuilder(context, QuranDatabase::class.java, QuranDatabase.FILE)
            .createFromAsset(QuranDatabase.ASSET)
            // Content is replaced wholesale: a version bump re-copies the asset.
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun quranDao(db: QuranDatabase): QuranDao = db.quranDao()

    @Provides
    @Singleton
    fun userDatabase(@ApplicationContext context: Context): UserDatabase =
        Room.databaseBuilder(context, UserDatabase::class.java, UserDatabase.FILE)
            .addMigrations(*UserMigrations.ALL)
            .build()

    @Provides
    @Singleton
    fun libraryDatabase(@ApplicationContext context: Context): LibraryDatabase =
        Room.databaseBuilder(context, LibraryDatabase::class.java, LibraryDatabase.FILE)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun libraryDao(db: LibraryDatabase): LibraryDao = db.libraryDao()

    /** Watch progress lives here, so this database is never cleared on upgrade: add migrations. */
    @Provides
    @Singleton
    fun videoDatabase(@ApplicationContext context: Context): VideoDatabase =
        Room.databaseBuilder(context, VideoDatabase::class.java, VideoDatabase.FILE).build()

    @Provides
    fun videoDao(db: VideoDatabase): VideoDao = db.videoDao()

    @Provides
    fun readingDao(db: UserDatabase): ReadingDao = db.readingDao()

    @Provides
    fun annotationDao(db: UserDatabase): AnnotationDao = db.annotationDao()

    @Provides
    fun audioDownloadDao(db: UserDatabase): AudioDownloadDao = db.audioDownloadDao()

    @Provides
    fun searchHistoryDao(db: UserDatabase): SearchHistoryDao = db.searchHistoryDao()

    @Provides
    fun khatmahDao(db: UserDatabase): KhatmahDao = db.khatmahDao()

    @Provides
    fun memorisationDao(db: UserDatabase): MemorisationDao = db.memorisationDao()

    @Provides
    fun reminderDao(db: UserDatabase): ReminderDao = db.reminderDao()

    @Provides
    fun backupDao(db: UserDatabase): BackupDao = db.backupDao()
}

/** Opens (and caches) the layout database of each mushaf. */
@Singleton
class MushafDatabaseProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val open = HashMap<String, MushafDatabase>()

    /**
     * @param bundledAsset asset path when the layout ships in the APK
     * @param packFile downloaded layout pack otherwise
     */
    @Synchronized
    fun get(mushafId: String, bundledAsset: String?, packFile: File? = null): MushafDatabase =
        open.getOrPut(mushafId) {
            val builder = Room.databaseBuilder(context, MushafDatabase::class.java, "mushaf-$mushafId.db")
            when {
                bundledAsset != null -> builder.createFromAsset(bundledAsset)
                packFile != null -> builder.createFromFile(packFile)
                else -> error("Mushaf $mushafId has no layout source")
            }
            builder.fallbackToDestructiveMigration(dropAllTables = true).build()
        }
}
