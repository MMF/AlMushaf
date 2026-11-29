package com.mfouad.almushaf

import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mfouad.almushaf.core.data.MushafRepository
import com.mfouad.almushaf.core.database.user.ReadingPageEntity
import com.mfouad.almushaf.core.model.AppLanguage
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.PageBackground
import com.mfouad.almushaf.core.model.ThemeMode
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * Records the screens used for the store listing, with a reader's worth of data behind them.
 * Run on request, like [RedesignCaptures]; `store_listing/build_listing.py` frames the pictures.
 */
abstract class StoreCaptures(private val suffix: String) {
    abstract val state: AppStateRule
    abstract val rule: AppRule

    @Before fun onlyOnRequest() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("captures") == "true")
    }

    private val arabic get() = suffix.startsWith("ar")

    private fun seed() = runBlocking {
        val id = MushafRepository.HAFS_MADINAH_1422.id
        state.entryPoint.reading().savePosition(id, 3, AyahKey(2, 6), System.currentTimeMillis() - 25 * 60_000L)
        val khatmat = state.entryPoint.khatmat()
        val khatmah = khatmat.create(if (arabic) "ختمة الشهر" else "This month", goalDays = 30, startDay = LocalDate.now().toEpochDay() - 9)
        khatmat.markReadTo(khatmah, 187)
        val today = LocalDate.now().toEpochDay()
        val stats = state.entryPoint.readingStatsDao()
        listOf(18, 12, 25, 9, 22, 15, 14).forEachIndexed { i, minutes -> stats.addSeconds(today - 6 + i, minutes * 60) }
        for (page in 1..6) stats.addPage(ReadingPageEntity(today, page))
    }

    private fun shot(name: String) {
        Thread.sleep(900)
        Screenshots.check(rule, "store_${name}_$suffix", compare = false)
    }

    @Test fun screens() {
        seed()
        rule.awaitTag("continue_reading")
        rule.awaitTag("khatmah_card")
        shot("home")

        rule.clickTag("continue_reading")
        rule.awaitTag("mushaf_page_3")
        rule.awaitNoTag("reader_top_bar")
        shot("reader")
        androidx.test.espresso.Espresso.pressBack()
        rule.awaitTag("home")

        // The index and search are in the bar on a phone and in the rail on a tablet; same tags.
        rule.clickTag("nav_index")
        rule.awaitTag("surah_1")
        shot("index")

        rule.clickTag("nav_search")
        rule.awaitTag("search_field")
        rule.onNodeWithTag("search_field").performTextInput("الصابرين")
        rule.waitUntil(TIMEOUT) { rule.exists("search_text_results") || rule.exists("search_results") }
        androidx.test.espresso.Espresso.closeSoftKeyboard()
        shot("search")

        rule.clickTag("nav_home")
        rule.awaitTag("home")
        rule.scrollHomeTo("stats_card")
        rule.clickTag("stats_card")
        rule.awaitTag("stats")
        shot("stats")
        androidx.test.espresso.Espresso.pressBack()
        rule.awaitTag("home")

        // The player, with a recitation loaded and paused part-way.
        rule.runOnUiThread { state.entryPoint.engine().play(AyahKey(36, 1)) }
        rule.waitUntil(60_000) { state.entryPoint.engine().state.value.let { it.durationMs > 0 && it.positionMs > 4_000 } }
        rule.runOnUiThread {
            state.entryPoint.engine().seekTo(AyahKey(36, 27))
            state.entryPoint.engine().pause()
        }
        rule.awaitTag("mini_player")
        val words = if (arabic) 0.8f else 0.2f
        rule.onNodeWithTag("mini_player").performTouchInput { click(percentOffset(words, 0.5f)) }
        rule.awaitTag("player_sheet")
        shot("player")
        rule.runOnUiThread { state.entryPoint.engine().stop() }
    }
}

@RunWith(AndroidJUnit4::class)
class StoreCapturesEnglish : StoreCaptures("en") {
    @get:Rule(order = 0) override val state = AppStateRule(language = AppLanguage.ENGLISH, theme = ThemeMode.LIGHT)
    @get:Rule(order = 1) override val rule = createAndroidComposeRule<MainActivity>()
}

@RunWith(AndroidJUnit4::class)
class StoreCapturesArabic : StoreCaptures("ar") {
    @get:Rule(order = 0) override val state = AppStateRule(language = AppLanguage.ARABIC, theme = ThemeMode.LIGHT)
    @get:Rule(order = 1) override val rule = createAndroidComposeRule<MainActivity>()
}

/** The night theme, for one picture of the home screen and one of the page. */
abstract class StoreNightCaptures(private val suffix: String) {
    abstract val state: AppStateRule
    abstract val rule: AppRule

    @Before fun onlyOnRequest() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("captures") == "true")
    }

    @Test fun night() {
        runBlocking {
            state.entryPoint.reading().savePosition(MushafRepository.HAFS_MADINAH_1422.id, 3, AyahKey(2, 6), System.currentTimeMillis() - 25 * 60_000L)
        }
        rule.awaitTag("continue_reading")
        rule.clickTag("continue_reading")
        rule.awaitTag("mushaf_page_3")
        rule.awaitNoTag("reader_top_bar")
        Thread.sleep(900)
        Screenshots.check(rule, "store_night_$suffix", compare = false)
    }
}

@RunWith(AndroidJUnit4::class)
class StoreNightCapturesEnglish : StoreNightCaptures("en") {
    @get:Rule(order = 0) override val state = AppStateRule(language = AppLanguage.ENGLISH, theme = ThemeMode.DARK, pageBackground = PageBackground.DARK)
    @get:Rule(order = 1) override val rule = createAndroidComposeRule<MainActivity>()
}

@RunWith(AndroidJUnit4::class)
class StoreNightCapturesArabic : StoreNightCaptures("ar") {
    @get:Rule(order = 0) override val state = AppStateRule(language = AppLanguage.ARABIC, theme = ThemeMode.DARK, pageBackground = PageBackground.DARK)
    @get:Rule(order = 1) override val rule = createAndroidComposeRule<MainActivity>()
}
