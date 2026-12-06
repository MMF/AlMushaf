package com.mfouad.almushaf

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.mfouad.almushaf.core.model.AyahKey
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The two tools added to the grid: listening to a chosen passage, and the test on the page. */
@RunWith(AndroidJUnit4::class)
class ListenAndPageTestFlowTest {
    @get:Rule(order = 0) val state = AppStateRule()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    @After fun stop() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync { state.entryPoint.engine().stop() }
    }

    private fun open(tile: String, screen: String) {
        rule.clickTag("nav_tools")
        rule.awaitTag("tools")
        rule.clickTag(tile)
        rule.awaitTag(screen)
    }

    @Test fun listeningPlaysTheChosenPassageWithItsRepeats() {
        open("tool_listen", "listen")
        // The reciter is the one last chosen: the default on a fresh install.
        rule.awaitTag("listen_reciter")
        // From al-Ikhlas; the end follows to the end of that surah.
        rule.clickTag("listen_from_surah")
        rule.awaitTag("listen_surahs")
        rule.onNodeWithTag("listen_surahs").performScrollToNode(hasTestTag("listen_surah_112"))
        rule.clickTag("listen_surah_112")
        rule.awaitNoTag("listen_surahs")
        // To the second ayah of an-Nas: a passage across three surahs.
        rule.clickTag("listen_to_surah")
        rule.awaitTag("listen_surahs")
        rule.onNodeWithTag("listen_surahs").performScrollToNode(hasTestTag("listen_surah_114"))
        rule.clickTag("listen_surah_114")
        rule.awaitNoTag("listen_surahs")
        repeat(4) { rule.clickTag("listen_to_minus") }
        rule.clickTag("listen_ayah_repeat_3")
        rule.clickTag("listen_passage_repeat_2")
        Screenshots.check(rule, "listen", compare = false)
        rule.clickTag("listen_play")

        val engine = state.entryPoint.engine()
        rule.waitUntil(TIMEOUT) { engine.state.value.repeat.rangeEnd != null && engine.state.value.surah == 112 }
        val repeat = engine.state.value.repeat
        assertThat(repeat.rangeStart).isEqualTo(AyahKey(112, 1))
        assertThat(repeat.rangeEnd).isEqualTo(AyahKey(114, 2))
        assertThat(repeat.ayahRepeats).isEqualTo(3)
        assertThat(repeat.rangeRepeats).isEqualTo(2)
    }

    /** What the test page says is uncovered, in order: "108:2", or "107:3,108:2". */
    private fun uncovered(): List<String> = rule.onNodeWithTag("page_test").fetchSemanticsNode()
        .config[SemanticsProperties.ContentDescription].joinToString("").split(',').filter { it.isNotEmpty() }

    @Test fun thePageTestUncoversTheAyahThatIsTouched() {
        open("tool_page_test", "page_test")
        // Limited to al-Kawthar: page 602, below Quraysh and al-Ma'un.
        rule.clickTag("page_test_scope")
        rule.awaitTag("page_test_scopes")
        rule.onNodeWithTag("page_test_scopes").performScrollToNode(hasTestTag("page_test_scope_108"))
        rule.clickTag("page_test_scope_108")
        rule.awaitTag("page_test_page_602")
        rule.waitUntil(TIMEOUT) { uncovered().size == 1 && uncovered().single().startsWith("108:") }
        val asked = uncovered().single()
        Screenshots.check(rule, "page_test", compare = false)

        // A touch on the hidden text near the top uncovers the ayah touched there, in Quraysh:
        // not the neighbour of the ayah asked.
        touches@ for (y in listOf(0.2f, 0.26f, 0.32f)) {
            for (x in listOf(0.3f, 0.5f, 0.7f)) {
                if (uncovered().size > 1) break@touches
                rule.onNodeWithTag("page_test_page_602").performTouchInput { click(Offset(width * x, height * y)) }
                rule.waitForIdle()
            }
        }
        assertThat(uncovered()).hasSize(2)
        assertThat(uncovered().first()).startsWith("106:")
        assertThat(uncovered().last()).isEqualTo(asked)

        // The buttons uncover the ayah after the last shown; the page follows onto the next one.
        repeat(3 - asked.substringAfter(':').toInt() + 1) { rule.clickTag("page_test_next") }
        rule.awaitTag("page_test_page_603")
        assertThat(uncovered().last()).isEqualTo("109:1")
        rule.clickTag("page_test_another")
        rule.waitUntil(TIMEOUT) { uncovered().size == 1 && uncovered().single().startsWith("108:") }
    }
}
