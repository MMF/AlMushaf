package com.mfouad.almushaf.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mfouad.almushaf.core.model.AppLanguage
import com.mfouad.almushaf.core.model.MushafId
import com.mfouad.almushaf.core.model.PageBackground
import com.mfouad.almushaf.core.model.ReaderMode
import com.mfouad.almushaf.core.model.ThemeMode
import com.mfouad.almushaf.core.model.UserPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.userPrefs: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

@Singleton
class UserPreferencesStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val store get() = context.userPrefs

    val preferences: Flow<UserPreferences> = store.data.map { p ->
        UserPreferences(
            onboardingDone = p[Keys.ONBOARDING_DONE] ?: false,
            language = p[Keys.LANGUAGE]?.let { tag -> AppLanguage.entries.firstOrNull { it.tag == tag } },
            themeMode = enumOr(p[Keys.THEME], ThemeMode.SYSTEM),
            pageBackground = enumOr(p[Keys.PAGE_BACKGROUND], PageBackground.CREAM),
            mushaf = p[Keys.MUSHAF]?.let(::MushafId) ?: MushafId.HAFS_MADINAH_1422,
            readerMode = enumOr(p[Keys.READER_MODE], ReaderMode.PAGE),
            keepScreenOn = p[Keys.KEEP_SCREEN_ON] ?: true,
            listFontScale = p[Keys.LIST_FONT_SCALE] ?: 1f,
            secondaryFontScale = p[Keys.SECONDARY_FONT_SCALE] ?: 1f,
            downloadOverWifiOnly = p[Keys.WIFI_ONLY] ?: false,
            reciterId = p[Keys.RECITER] ?: 7,
            playbackSpeed = p[Keys.SPEED] ?: 1f,
            followAudio = p[Keys.FOLLOW_AUDIO] ?: true,
            tafsirId = p[Keys.TAFSIR] ?: "tafsir-16",
            translationId = p[Keys.TRANSLATION] ?: "translation-20",
            translationInList = p[Keys.TRANSLATION_IN_LIST] ?: false,
            hideText = p[Keys.HIDE_TEXT] ?: false,
            firstWordHint = p[Keys.FIRST_WORD_HINT] ?: true,
            tajweedColors = p[Keys.TAJWEED] ?: false,
        )
    }.distinctUntilChanged()

    suspend fun setOnboardingDone() = store.edit { it[Keys.ONBOARDING_DONE] = true }
    suspend fun setLanguage(language: AppLanguage) = store.edit { it[Keys.LANGUAGE] = language.tag }
    suspend fun setThemeMode(mode: ThemeMode) = store.edit { it[Keys.THEME] = mode.name }
    suspend fun setPageBackground(bg: PageBackground) = store.edit { it[Keys.PAGE_BACKGROUND] = bg.name }
    suspend fun setMushaf(id: MushafId) = store.edit { it[Keys.MUSHAF] = id.value }
    suspend fun setReaderMode(mode: ReaderMode) = store.edit { it[Keys.READER_MODE] = mode.name }
    suspend fun setKeepScreenOn(on: Boolean) = store.edit { it[Keys.KEEP_SCREEN_ON] = on }
    suspend fun setListFontScale(scale: Float) = store.edit { it[Keys.LIST_FONT_SCALE] = scale.coerceIn(0.7f, 2f) }
    suspend fun setSecondaryFontScale(scale: Float) =
        store.edit { it[Keys.SECONDARY_FONT_SCALE] = scale.coerceIn(0.7f, 2f) }
    suspend fun setWifiOnly(on: Boolean) = store.edit { it[Keys.WIFI_ONLY] = on }
    suspend fun setReciter(id: Int) = store.edit { it[Keys.RECITER] = id }
    suspend fun setPlaybackSpeed(speed: Float) = store.edit { it[Keys.SPEED] = speed.coerceIn(0.5f, 2f) }
    suspend fun setFollowAudio(on: Boolean) = store.edit { it[Keys.FOLLOW_AUDIO] = on }
    suspend fun setTafsir(id: String) = store.edit { it[Keys.TAFSIR] = id }
    suspend fun setTranslation(id: String) = store.edit { it[Keys.TRANSLATION] = id }
    suspend fun setTranslationInList(on: Boolean) = store.edit { it[Keys.TRANSLATION_IN_LIST] = on }
    suspend fun setHideText(on: Boolean) = store.edit { it[Keys.HIDE_TEXT] = on }
    suspend fun setFirstWordHint(on: Boolean) = store.edit { it[Keys.FIRST_WORD_HINT] = on }
    suspend fun setTajweedColors(on: Boolean) = store.edit { it[Keys.TAJWEED] = on }

    /** Back to defaults, including the first-run flag. */
    suspend fun reset() = store.edit { it.clear() }

    private inline fun <reified T : Enum<T>> enumOr(name: String?, default: T): T =
        name?.let { n -> enumValues<T>().firstOrNull { it.name == n } } ?: default

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val LANGUAGE = stringPreferencesKey("language")
        val THEME = stringPreferencesKey("theme_mode")
        val PAGE_BACKGROUND = stringPreferencesKey("page_background")
        val MUSHAF = stringPreferencesKey("mushaf")
        val READER_MODE = stringPreferencesKey("reader_mode")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val LIST_FONT_SCALE = floatPreferencesKey("list_font_scale")
        val SECONDARY_FONT_SCALE = floatPreferencesKey("secondary_font_scale")
        val WIFI_ONLY = booleanPreferencesKey("download_wifi_only")
        val RECITER = intPreferencesKey("reciter_id")
        val SPEED = floatPreferencesKey("playback_speed")
        val FOLLOW_AUDIO = booleanPreferencesKey("follow_audio")
        val TAFSIR = stringPreferencesKey("tafsir_id")
        val TRANSLATION = stringPreferencesKey("translation_id")
        val TRANSLATION_IN_LIST = booleanPreferencesKey("translation_in_list")
        val HIDE_TEXT = booleanPreferencesKey("hide_text")
        val FIRST_WORD_HINT = booleanPreferencesKey("first_word_hint")
        val TAJWEED = booleanPreferencesKey("tajweed_colors")
    }
}
