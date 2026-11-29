package com.mfouad.almushaf

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mfouad.almushaf.core.data.MushafRepository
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
 * Records the redesigned screens with some reading behind them, for review. Not part of the
 * normal run: the player needs a real recitation from the network. Run with
 * `-Pandroid.testInstrumentationRunnerArguments.captures=true` and a class filter; the pictures
 * land with the other captures (see docs/testing.md).
 */
abstract class RedesignCaptures(private val name: String) {
    abstract val state: AppStateRule
    abstract val rule: AppRule

    @Before fun onlyOnRequest() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("captures") == "true")
    }

    /** A reader part-way through a khatmah, stopped on a page of al-Baqarah. */
    protected fun seed() = runBlocking {
        val id = MushafRepository.HAFS_MADINAH_1422.id
        state.entryPoint.reading().savePosition(id, 2, AyahKey(2, 1), System.currentTimeMillis() - 3 * 3_600_000L)
        state.entryPoint.reading().savePosition(id, 12, AyahKey(2, 77), System.currentTimeMillis() - 40 * 60_000L)
        val khatmat = state.entryPoint.khatmat()
        val khatmah = khatmat.create(if (name.contains("_ar")) "ختمة الشهر" else "This month", goalDays = 30, startDay = LocalDate.now().toEpochDay() - 9)
        khatmat.markReadTo(khatmah, 187)
    }

    @Test fun homeIndexAndPlayer() {
        seed()
        rule.awaitTag("continue_reading")
        rule.awaitTag("khatmah_card")
        Thread.sleep(1500)
        Screenshots.check(rule, "redesign_home_$name", compare = false)
        rule.onNodeWithTag("home").performScrollToNode(hasTestTag("daily_ayah"))
        rule.awaitTag("daily_ayah")
        Thread.sleep(600)
        Screenshots.check(rule, "redesign_home_lower_$name", compare = false)

        rule.clickTag("nav_index")
        rule.awaitTag("surah_1")
        Thread.sleep(1200)
        Screenshots.check(rule, "redesign_index_$name", compare = false)

        // Ya-Sin: long enough for its ayah ticks to show, short enough to load quickly.
        rule.runOnUiThread { state.entryPoint.engine().play(AyahKey(36, 1)) }
        rule.waitUntil(60_000) { state.entryPoint.engine().state.value.let { it.durationMs > 0 && it.positionMs > 4_000 } }
        rule.runOnUiThread {
            state.entryPoint.engine().seekTo(AyahKey(36, 27))
            state.entryPoint.engine().pause()
        }
        rule.awaitTag("mini_player")
        Thread.sleep(1200)
        Screenshots.check(rule, "redesign_index_mini_player_$name", compare = false)
        // The bar's middle is a transport button; its words are on the side where reading starts.
        val words = if (name.endsWith("_ar")) 0.8f else 0.2f
        rule.onNodeWithTag("mini_player").performTouchInput { click(percentOffset(words, 0.5f)) }
        rule.awaitTag("player_sheet")
        Thread.sleep(1200)
        Screenshots.check(rule, "redesign_player_$name", compare = false)
        rule.runOnUiThread { state.entryPoint.engine().stop() }
    }
}

@RunWith(AndroidJUnit4::class)
class RedesignCapturesPaperArabic : RedesignCaptures("paper_ar") {
    @get:Rule(order = 0) override val state = AppStateRule(language = AppLanguage.ARABIC, theme = ThemeMode.LIGHT)
    @get:Rule(order = 1) override val rule = createAndroidComposeRule<MainActivity>()
}

@RunWith(AndroidJUnit4::class)
class RedesignCapturesNightArabic : RedesignCaptures("night_ar") {
    @get:Rule(order = 0) override val state = AppStateRule(language = AppLanguage.ARABIC, theme = ThemeMode.DARK, pageBackground = PageBackground.DARK)
    @get:Rule(order = 1) override val rule = createAndroidComposeRule<MainActivity>()
}

@RunWith(AndroidJUnit4::class)
class RedesignCapturesPaperEnglish : RedesignCaptures("paper_en") {
    @get:Rule(order = 0) override val state = AppStateRule(language = AppLanguage.ENGLISH, theme = ThemeMode.LIGHT)
    @get:Rule(order = 1) override val rule = createAndroidComposeRule<MainActivity>()
}
