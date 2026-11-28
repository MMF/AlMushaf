package com.mfouad.almushaf.feature.onboarding

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mfouad.almushaf.core.data.MushafDownloader
import com.mfouad.almushaf.core.data.PageFontStore
import com.mfouad.almushaf.core.datastore.UserPreferencesStore
import com.mfouad.almushaf.core.model.AppLanguage
import com.mfouad.almushaf.core.model.MushafId
import com.mfouad.almushaf.core.model.Reminder
import com.mfouad.almushaf.core.model.ReminderSchedule
import com.mfouad.almushaf.core.model.ReminderType
import com.mfouad.almushaf.core.reminders.ReminderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val store: UserPreferencesStore,
    private val fonts: PageFontStore,
    private val downloader: MushafDownloader,
    private val reminders: ReminderRepository,
) : ViewModel() {

    private val _downloadSizeMb = MutableStateFlow(0)
    val downloadSizeMb: StateFlow<Int> = _downloadSizeMb.asStateFlow()

    init {
        viewModelScope.launch {
            _downloadSizeMb.value = (fonts.catalog(MushafId.HAFS_MADINAH_1422).totalSize / 1_000_000L).toInt()
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            store.setLanguage(language)
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
        }
    }

    /**
     * @param reminderHour hour of a daily reading reminder, or null for none
     */
    fun finish(mushaf: MushafId, downloadForOffline: Boolean, reminderHour: Int?, onDone: () -> Unit) {
        viewModelScope.launch {
            store.setMushaf(mushaf)
            if (reminderHour != null) {
                reminders.save(Reminder(0, ReminderType.WIRD, reminderHour, 0, ReminderSchedule.EVERY_DAY, enabled = true))
            }
            if (downloadForOffline) downloader.start(mushaf)
            store.setOnboardingDone()
            onDone()
        }
    }
}
