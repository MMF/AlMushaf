package com.mfouad.almushaf.core.model

enum class AppLanguage(val tag: String) { ARABIC("ar"), ENGLISH("en") }

enum class ThemeMode { SYSTEM, LIGHT, SEPIA, DARK }

/** Background of the mushaf page; independent of the app theme. */
enum class PageBackground { SYSTEM, WHITE, CREAM, SEPIA, GREEN, DARK, BLACK }

enum class ReaderMode { PAGE, LIST }

data class UserPreferences(
    val onboardingDone: Boolean = false,
    val language: AppLanguage? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val pageBackground: PageBackground = PageBackground.CREAM,
    val mushaf: MushafId = MushafId.HAFS_MADINAH_1422,
    val readerMode: ReaderMode = ReaderMode.PAGE,
    val keepScreenOn: Boolean = true,
    /** Scale for ayah text in list view, 1.0 = default. */
    val listFontScale: Float = 1f,
    /** Scale for translation and tafsir text. */
    val secondaryFontScale: Float = 1f,
    val downloadOverWifiOnly: Boolean = false,
    /** Default reciter (id in the bundled catalogue). 7 = Mishari al-Afasy. */
    val reciterId: Int = 7,
    val playbackSpeed: Float = 1f,
    /** Turn the page automatically to follow the recitation. */
    val followAudio: Boolean = true,
    /** Default tafsir and translation (ids of the library catalogue). */
    val tafsirId: String = "tafsir-16",
    val translationId: String = "translation-20",
    /** Show the translation under each ayah in the list view. */
    val translationInList: Boolean = false,
    /** Memorisation mode: hide the text of the page until an ayah is tapped. */
    val hideText: Boolean = false,
    /** In memorisation mode, keep the first word of each ayah visible. */
    val firstWordHint: Boolean = true,
    /** Colour the letters by tajweed rule in the ayah list. */
    val tajweedColors: Boolean = false,
)

data class LastRead(
    val mushaf: MushafId,
    val page: Int,
    val ayah: AyahKey,
    val timestamp: Long,
)
