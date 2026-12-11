package com.mfouad.almushaf.feature.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mfouad.almushaf.core.audio.Reciter
import com.mfouad.almushaf.core.audio.ReciterRepository
import com.mfouad.almushaf.core.data.BackupRepository
import com.mfouad.almushaf.core.data.LibraryRepository
import com.mfouad.almushaf.core.data.MushafRepository
import com.mfouad.almushaf.core.data.TextKind
import com.mfouad.almushaf.core.data.TextPack
import com.mfouad.almushaf.core.model.MushafDescriptor
import com.mfouad.almushaf.core.model.MushafId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.mfouad.almushaf.core.data.FontDownloadState
import com.mfouad.almushaf.core.data.RestoreResult
import com.mfouad.almushaf.core.reminders.ReminderRepository
import com.mfouad.almushaf.core.data.MushafDownloader
import com.mfouad.almushaf.core.data.PageFontStore
import com.mfouad.almushaf.core.data.ReadingRepository
import com.mfouad.almushaf.core.datastore.UserPreferencesStore
import com.mfouad.almushaf.core.model.AppLanguage
import com.mfouad.almushaf.core.model.PageBackground
import com.mfouad.almushaf.core.model.PageTurnStyle
import com.mfouad.almushaf.core.model.ThemeMode
import com.mfouad.almushaf.core.model.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OfflineState(val download: FontDownloadState = FontDownloadState(0, 0, 0, 0), val downloading: Boolean = false)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val store: UserPreferencesStore,
    private val fonts: PageFontStore,
    private val downloader: MushafDownloader,
    private val reading: ReadingRepository,
    private val backup: BackupRepository,
    private val reminders: ReminderRepository,
    private val reciterRepository: ReciterRepository,
    private val library: LibraryRepository,
    mushafRepository: MushafRepository,
) : ViewModel() {

    val masahif: List<MushafDescriptor> = mushafRepository.available
    val tafasir: List<TextPack> = library.packs(TextKind.TAFSIR)
    val translations: List<TextPack> = library.packs(TextKind.TRANSLATION)

    private val _reciters = MutableStateFlow<List<Reciter>>(emptyList())
    val reciters: StateFlow<List<Reciter>> = _reciters.asStateFlow()

    init {
        viewModelScope.launch { _reciters.value = reciterRepository.reciters() }
    }

    fun setMushaf(id: MushafId) = viewModelScope.launch { store.setMushaf(id) }
    fun setReciter(id: Int) = viewModelScope.launch { store.setReciter(id) }
    fun setTafsir(id: String) = viewModelScope.launch { store.setTafsir(id) }
    fun setTranslation(id: String) = viewModelScope.launch { store.setTranslation(id) }
    fun setPageTurnStyle(style: PageTurnStyle) = viewModelScope.launch { store.setPageTurnStyle(style) }
    fun setNightSchedule(on: Boolean) = viewModelScope.launch { store.setNightSchedule(on) }
    fun setNightStart(minutes: Int) = viewModelScope.launch { store.setNightStart(minutes) }
    fun setNightEnd(minutes: Int) = viewModelScope.launch { store.setNightEnd(minutes) }

    /** The user's data as a backup file's text. */
    suspend fun exportBackup(): String = backup.export()

    /** Replaces the user's data with a backup, then re-sets the alarms of the restored reminders. */
    suspend fun restoreBackup(text: String): RestoreResult {
        val result = backup.restore(text)
        if (result is RestoreResult.Restored) reminders.rescheduleAll()
        return result
    }

    val preferences: StateFlow<UserPreferences> =
        store.preferences.stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    val offline: StateFlow<OfflineState> = store.preferences.map { it.mushaf }.distinctUntilChanged().flatMapLatest { id ->
        fonts.refreshState(id)
        combine(fonts.state(id), downloader.active(id)) { state, active -> OfflineState(state, active) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OfflineState())

    /** Switches the app language through AppCompat's per-app locales; the activity is recreated. */
    /** Shows the first-run setup again; it covers the app until it is finished. */
    fun reopenSetup() = viewModelScope.launch { store.reopenSetup() }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            store.setLanguage(language)
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
        }
    }

    fun setTheme(mode: ThemeMode) = viewModelScope.launch { store.setThemeMode(mode) }
    fun setPageBackground(bg: PageBackground) = viewModelScope.launch { store.setPageBackground(bg) }
    fun setTajweedColors(on: Boolean) = viewModelScope.launch { store.setTajweedColors(on) }
    fun setKeepScreenOn(on: Boolean) = viewModelScope.launch { store.setKeepScreenOn(on) }
    fun setListFontScale(scale: Float) = viewModelScope.launch { store.setListFontScale(scale) }
    fun setWifiOnly(on: Boolean) = viewModelScope.launch { store.setWifiOnly(on) }

    fun startDownload() = viewModelScope.launch {
        val prefs = store.preferences.first()
        downloader.start(prefs.mushaf, reading.lastRead(prefs.mushaf)?.page ?: 1, prefs.downloadOverWifiOnly)
    }

    fun cancelDownload() = viewModelScope.launch { downloader.cancel(store.preferences.first().mushaf) }

    fun deleteDownloads() = viewModelScope.launch {
        val id = store.preferences.first().mushaf
        downloader.cancel(id)
        fonts.deleteDownloaded(id)
    }

    fun clearHistory() = viewModelScope.launch { reading.clearHistory() }
}
