package com.mfouad.almushaf

import com.mfouad.almushaf.core.mushaf.MushafTypefaces
import com.mfouad.almushaf.core.data.MushafRepository
import com.mfouad.almushaf.core.audio.SurahArtwork
import com.mfouad.almushaf.core.audio.ReciterPhotos
import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.mfouad.almushaf.core.data.AppScope
import com.mfouad.almushaf.core.data.KhatmahRepository
import com.mfouad.almushaf.core.data.ReadingRepository
import com.mfouad.almushaf.core.datastore.UserPreferencesStore
import com.mfouad.almushaf.widget.updateAllWidgets
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class AlMushafApp : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory

    @Inject lateinit var reading: ReadingRepository
    @Inject lateinit var khatmat: KhatmahRepository
    @Inject lateinit var preferences: UserPreferencesStore

    @Inject lateinit var typefaces: MushafTypefaces
    @Inject lateinit var mushaf: MushafRepository
    @Inject lateinit var artwork: SurahArtwork

    @Inject
    @AppScope
    lateinit var appScope: CoroutineScope

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    /**
     * The system wants memory back, or the app has left the screen: everything that can be made
     * or read again is let go. What is on screen is held by the screen itself and stays.
     */
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        typefaces.clear()
        mushaf.clearCache()
        artwork.clear()
        ReciterPhotos.clear()
    }

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    override fun onCreate() {
        // First, before Hilt or anything else opens a file: clear what the older app with this
        // package left behind (once).
        LegacyCleanup.runOnce(this)
        super.onCreate()
        // Keep home-screen widgets in step with reading position and khatmah progress.
        appScope.launch {
            val lastRead = preferences.preferences.map { it.mushaf }.distinctUntilChanged().flatMapLatest { reading.observeLastRead(it) }
            combine(lastRead, khatmat.all) { last, all -> last?.page to all.map { it.khatmah.currentPage } }
                .distinctUntilChanged()
                .debounce(1500)
                .collect { runCatching { updateAllWidgets(this@AlMushafApp) } }
        }
    }
}
