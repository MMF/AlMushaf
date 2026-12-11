package com.mfouad.almushaf.core.model

enum class AppLanguage(val tag: String) { ARABIC("ar"), ENGLISH("en") }

object Defaults {
    /** The app opens in Arabic on first run, whatever the device language; English is in Settings. */
    val LANGUAGE = AppLanguage.ARABIC

    /** Muhammad Siddiq al-Minshawi, murattal. */
    const val RECITER = 9

    /** Mishari al-Afasy: the default before version 0.2, kept for people who installed then. */
    const val LEGACY_RECITER = 7
}

/**
 * The app's colour theme. LIGHT is the brown one. SYSTEM and SEPIA are no longer offered; a
 * stored choice of either is read as LIGHT. New values go at the end: the choice is stored by name.
 */
enum class ThemeMode { SYSTEM, LIGHT, SEPIA, DARK, GREEN, BLUE }

/** Background of the mushaf page; independent of the app theme. New values go at the end: the choice is stored by name. */
enum class PageBackground { SYSTEM, WHITE, CREAM, SEPIA, GREEN, DARK, BLACK, BLUE }

enum class ReaderMode { PAGE, LIST }

/** How a mushaf page turns: like paper, sliding sideways, or changing at once. */
enum class PageTurnStyle { CURL, SLIDE, NONE }

data class UserPreferences(
    /** The first-run setup has been finished (or skipped by an install from before it existed). */
    val onboardingDone: Boolean = false,
    val language: AppLanguage? = null,
    /** Light until the user chooses otherwise, whatever the device is set to. */
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val pageBackground: PageBackground = PageBackground.WHITE,
    val mushaf: MushafId = MushafId.HAFS_MADINAH_1422,
    val readerMode: ReaderMode = ReaderMode.PAGE,
    val keepScreenOn: Boolean = true,
    /** Scale for ayah text in list view, 1.0 = default. */
    val listFontScale: Float = 1f,
    /** Scale for translation and tafsir text. */
    val secondaryFontScale: Float = 1f,
    val downloadOverWifiOnly: Boolean = false,
    /** Default reciter (id in the bundled catalogue). */
    val reciterId: Int = Defaults.RECITER,
    val playbackSpeed: Float = 1f,
    /** Turn the page automatically to follow the recitation. */
    val followAudio: Boolean = true,
    /** Default tafsir and translation (ids of the library catalogue). */
    val tafsirId: String = "tafsir-16",
    val translationId: String = "translation-20",
    /** Show the translation under each ayah in the list view. */
    val translationInList: Boolean = false,
    /** Draw an ornamental border around the mushaf page, as in print. */
    val pageBorder: Boolean = false,
    /** Memorisation mode: hide the text of the page until an ayah is tapped. */
    val hideText: Boolean = false,
    /** In memorisation mode, keep the first word of each ayah visible. */
    val firstWordHint: Boolean = true,
    /** Colour the letters by tajweed rule in the ayah list. */
    val tajweedColors: Boolean = false,
    /** Speed level of the automatic scroll in the ayah list. */
    val autoScrollLevel: Int = AutoScrollSpeed.DEFAULT_LEVEL,
    /** While a recitation plays, let the automatic scroll keep pace with it. */
    val autoScrollFollowsAudio: Boolean = true,
    /** Where listening last was, for "continue listening"; surah 0 when nothing has been played. */
    val lastListenedSurah: Int = 0,
    val lastListenedAyah: Int = 0,
    val lastListenedReciter: Int = 0,
    /** Bluetooth address of the device the user marked as their car; empty when none. */
    val carBluetoothAddress: String = "",
    val carBluetoothName: String = "",
    val pageTurnStyle: PageTurnStyle = PageTurnStyle.CURL,
    /** A soft paper sound on a completed page turn. */
    /** Switch to the dark theme by the clock, between [nightStartMinutes] and [nightEndMinutes]. */
    val nightSchedule: Boolean = false,
    /** Minutes after midnight. */
    val nightStartMinutes: Int = 20 * 60,
    val nightEndMinutes: Int = 6 * 60,
    /** Minutes of reading a day the reader aims for; 0 when no goal is set. */
    val readingGoalMinutes: Int = ReadingStats.DEFAULT_GOAL,
) {
    /** The theme to show at [minuteOfDay], taking the night schedule into account. */
    fun themeAt(minuteOfDay: Int): ThemeMode = when {
        !nightSchedule -> themeMode
        NightSchedule.isNight(minuteOfDay, nightStartMinutes, nightEndMinutes) -> ThemeMode.DARK
        // By day the schedule shows the chosen light theme (green stays green, and so on).
        themeMode == ThemeMode.DARK || themeMode == ThemeMode.SYSTEM -> ThemeMode.LIGHT
        else -> themeMode
    }
}

object NightSchedule {
    /** True when [minuteOfDay] falls in the night period, which usually wraps past midnight. */
    fun isNight(minuteOfDay: Int, start: Int, end: Int): Boolean = when {
        start == end -> false
        start < end -> minuteOfDay in start until end
        else -> minuteOfDay >= start || minuteOfDay < end
    }

    /** Minutes from [minuteOfDay] until the theme next changes (at least 1). */
    fun minutesToNextChange(minuteOfDay: Int, start: Int, end: Int): Int {
        fun until(target: Int) = ((target - minuteOfDay) % 1440 + 1440) % 1440
        return listOf(until(start), until(end)).filter { it > 0 }.minOrNull() ?: 1440
    }
}

data class LastRead(
    val mushaf: MushafId,
    val page: Int,
    val ayah: AyahKey,
    val timestamp: Long,
)
