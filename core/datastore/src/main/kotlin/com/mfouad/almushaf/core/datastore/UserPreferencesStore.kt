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
import com.mfouad.almushaf.core.model.AutoScrollSpeed
import com.mfouad.almushaf.core.model.Defaults
import com.mfouad.almushaf.core.model.MushafId
import com.mfouad.almushaf.core.model.PageBackground
import com.mfouad.almushaf.core.model.PageTurnStyle
import com.mfouad.almushaf.core.model.ReaderMode
import com.mfouad.almushaf.core.model.ThemeMode
import com.mfouad.almushaf.core.model.UserPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

// Prefixed, like the databases: never the name of a file left by the older app this one replaces.
private val Context.userPrefs: DataStore<Preferences> by preferencesDataStore(name = "almushaf_user_preferences")

@Singleton
class UserPreferencesStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val store get() = context.userPrefs

    val preferences: Flow<UserPreferences> = store.data.map { p ->
        UserPreferences(
            onboardingDone = p[Keys.ONBOARDING_DONE] ?: false,
            language = p[Keys.LANGUAGE]?.let { tag -> AppLanguage.entries.firstOrNull { it.tag == tag } },
            themeMode = enumOr(p[Keys.THEME], ThemeMode.LIGHT).let {
                // Choices no longer offered fall back to the brown theme.
                if (it == ThemeMode.SYSTEM || it == ThemeMode.SEPIA) ThemeMode.LIGHT else it
            },
            pageBackground = enumOr(p[Keys.PAGE_BACKGROUND], PageBackground.WHITE),
            mushaf = p[Keys.MUSHAF]?.let(::MushafId) ?: MushafId.HAFS_MADINAH_1422,
            readerMode = enumOr(p[Keys.READER_MODE], ReaderMode.PAGE),
            keepScreenOn = p[Keys.KEEP_SCREEN_ON] ?: true,
            readingGoalMinutes = p[Keys.READING_GOAL_MINUTES] ?: com.mfouad.almushaf.core.model.ReadingStats.DEFAULT_GOAL,
            listFontScale = p[Keys.LIST_FONT_SCALE] ?: 1f,
            secondaryFontScale = p[Keys.SECONDARY_FONT_SCALE] ?: 1f,
            downloadOverWifiOnly = p[Keys.WIFI_ONLY] ?: false,
            // No stored choice: a finished onboarding without one means an install from before the
            // default changed, which keeps the reciter it has been hearing.
            reciterId = p[Keys.RECITER] ?: if (p[Keys.ONBOARDING_DONE] == true) Defaults.LEGACY_RECITER else Defaults.RECITER,
            playbackSpeed = p[Keys.SPEED] ?: 1f,
            followAudio = p[Keys.FOLLOW_AUDIO] ?: true,
            tafsirId = p[Keys.TAFSIR] ?: "tafsir-16",
            translationId = p[Keys.TRANSLATION] ?: "translation-20",
            translationInList = p[Keys.TRANSLATION_IN_LIST] ?: false,
            hideText = p[Keys.HIDE_TEXT] ?: false,
            pageBorder = p[Keys.PAGE_BORDER] ?: false,
            firstWordHint = p[Keys.FIRST_WORD_HINT] ?: true,
            tajweedColors = p[Keys.TAJWEED] ?: false,
            autoScrollLevel = AutoScrollSpeed.clamp(p[Keys.AUTO_SCROLL_LEVEL] ?: AutoScrollSpeed.DEFAULT_LEVEL),
            autoScrollFollowsAudio = p[Keys.AUTO_SCROLL_FOLLOW] ?: true,
            lastListenedSurah = p[Keys.LAST_AUDIO_SURAH] ?: 0,
            lastListenedAyah = p[Keys.LAST_AUDIO_AYAH] ?: 0,
            lastListenedReciter = p[Keys.LAST_AUDIO_RECITER] ?: 0,
            carBluetoothAddress = p[Keys.CAR_BT_ADDRESS].orEmpty(),
            carBluetoothName = p[Keys.CAR_BT_NAME].orEmpty(),
            pageTurnStyle = enumOr(p[Keys.PAGE_TURN_STYLE], PageTurnStyle.CURL),
            nightSchedule = p[Keys.NIGHT_SCHEDULE] ?: false,
            nightStartMinutes = p[Keys.NIGHT_START] ?: (20 * 60),
            nightEndMinutes = p[Keys.NIGHT_END] ?: (6 * 60),
        )
    }.distinctUntilChanged()

    /** Ends first run. A fresh install gets the current default reciter written down; an existing choice is kept. */
    suspend fun setOnboardingDone() = store.edit {
        if (it[Keys.ONBOARDING_DONE] != true && it[Keys.RECITER] == null) it[Keys.RECITER] = Defaults.RECITER
        it[Keys.ONBOARDING_DONE] = true
    }
    /**
     * Shows the first-run setup again (from Settings). The reciter in use is written down first:
     * an older install that never stored one would otherwise read as the new default.
     */
    suspend fun reopenSetup() = store.edit {
        if (it[Keys.RECITER] == null) it[Keys.RECITER] = if (it[Keys.ONBOARDING_DONE] == true) Defaults.LEGACY_RECITER else Defaults.RECITER
        it[Keys.ONBOARDING_DONE] = false
    }
    suspend fun setLanguage(language: AppLanguage) = store.edit { it[Keys.LANGUAGE] = language.tag }
    suspend fun setThemeMode(mode: ThemeMode) = store.edit { it[Keys.THEME] = mode.name }
    suspend fun setPageBackground(bg: PageBackground) = store.edit { it[Keys.PAGE_BACKGROUND] = bg.name }
    suspend fun setMushaf(id: MushafId) = store.edit { it[Keys.MUSHAF] = id.value }
    suspend fun setReaderMode(mode: ReaderMode) = store.edit { it[Keys.READER_MODE] = mode.name }
    suspend fun setKeepScreenOn(on: Boolean) = store.edit { it[Keys.KEEP_SCREEN_ON] = on }
    suspend fun setReadingGoalMinutes(minutes: Int) = store.edit { it[Keys.READING_GOAL_MINUTES] = minutes.coerceIn(0, 600) }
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
    suspend fun setPageBorder(on: Boolean) = store.edit { it[Keys.PAGE_BORDER] = on }
    suspend fun setFirstWordHint(on: Boolean) = store.edit { it[Keys.FIRST_WORD_HINT] = on }
    suspend fun setTajweedColors(on: Boolean) = store.edit { it[Keys.TAJWEED] = on }
    suspend fun setAutoScrollLevel(level: Int) = store.edit { it[Keys.AUTO_SCROLL_LEVEL] = AutoScrollSpeed.clamp(level) }
    suspend fun setAutoScrollFollowsAudio(on: Boolean) = store.edit { it[Keys.AUTO_SCROLL_FOLLOW] = on }
    suspend fun setLastListened(surah: Int, ayah: Int, reciterId: Int) = store.edit {
        it[Keys.LAST_AUDIO_SURAH] = surah
        it[Keys.LAST_AUDIO_AYAH] = ayah
        it[Keys.LAST_AUDIO_RECITER] = reciterId
    }
    suspend fun setCarBluetooth(address: String, name: String) = store.edit {
        it[Keys.CAR_BT_ADDRESS] = address
        it[Keys.CAR_BT_NAME] = name
    }
    suspend fun setPageTurnStyle(style: PageTurnStyle) = store.edit { it[Keys.PAGE_TURN_STYLE] = style.name }
    suspend fun setNightSchedule(on: Boolean) = store.edit { it[Keys.NIGHT_SCHEDULE] = on }
    suspend fun setNightStart(minutes: Int) = store.edit { it[Keys.NIGHT_START] = minutes.coerceIn(0, 1439) }
    suspend fun setNightEnd(minutes: Int) = store.edit { it[Keys.NIGHT_END] = minutes.coerceIn(0, 1439) }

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
        val READING_GOAL_MINUTES = intPreferencesKey("reading_goal_minutes")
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
        val PAGE_BORDER = booleanPreferencesKey("page_border")
        val FIRST_WORD_HINT = booleanPreferencesKey("first_word_hint")
        val TAJWEED = booleanPreferencesKey("tajweed_colors")
        val AUTO_SCROLL_LEVEL = intPreferencesKey("auto_scroll_level")
        val AUTO_SCROLL_FOLLOW = booleanPreferencesKey("auto_scroll_follow_audio")
        val LAST_AUDIO_SURAH = intPreferencesKey("last_audio_surah")
        val LAST_AUDIO_AYAH = intPreferencesKey("last_audio_ayah")
        val LAST_AUDIO_RECITER = intPreferencesKey("last_audio_reciter")
        val CAR_BT_ADDRESS = stringPreferencesKey("car_bt_address")
        val CAR_BT_NAME = stringPreferencesKey("car_bt_name")
        val PAGE_TURN_STYLE = stringPreferencesKey("page_turn_style")
        val NIGHT_SCHEDULE = booleanPreferencesKey("night_schedule")
        val NIGHT_START = intPreferencesKey("night_start_minutes")
        val NIGHT_END = intPreferencesKey("night_end_minutes")
    }
}
