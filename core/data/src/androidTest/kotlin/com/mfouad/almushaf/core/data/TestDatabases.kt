package com.mfouad.almushaf.core.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mfouad.almushaf.core.database.MushafDatabaseProvider
import com.mfouad.almushaf.core.database.quran.QuranDatabase
import com.mfouad.almushaf.core.database.user.UserDatabase
import kotlinx.coroutines.Dispatchers

internal object TestDatabases {
    val context: Context get() = ApplicationProvider.getApplicationContext()

    /** The bundled, pipeline-built Quran database, exactly as the app opens it. */
    val quran: QuranDatabase by lazy {
        Room.databaseBuilder(context, QuranDatabase::class.java, "test-quran.db")
            .createFromAsset(QuranDatabase.ASSET)
            .build()
    }

    val quranRepository: QuranRepository by lazy { QuranRepository(quran.quranDao()) }

    val mushafRepository: MushafRepository by lazy { MushafRepository(MushafDatabaseProvider(context), Dispatchers.IO) }

    fun inMemoryUserDb(): UserDatabase =
        Room.inMemoryDatabaseBuilder(context, UserDatabase::class.java).allowMainThreadQueries().build()
}
