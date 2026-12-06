package com.mfouad.almushaf

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.rules.ActivityScenarioRule

typealias AppRule = AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>

/** The emulator used for these tests is slow; database-backed screens can take a while. */
const val TIMEOUT = 30_000L

@OptIn(ExperimentalTestApi::class)
fun AppRule.awaitTag(tag: String) = waitUntilAtLeastOneExists(hasTestTag(tag), TIMEOUT)

@OptIn(ExperimentalTestApi::class)
fun AppRule.awaitNoTag(tag: String) = waitUntilDoesNotExist(hasTestTag(tag), TIMEOUT)

fun AppRule.clickTag(tag: String) {
    awaitTag(tag)
    onNodeWithTag(tag).performClick()
}

fun AppRule.exists(tag: String): Boolean = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

/** Opens Search: it is a tile of the Tools section of the bar. */
fun AppRule.openSearch() {
    clickTag("nav_tools")
    clickTag("tool_search")
    awaitTag("search_field")
}

/** Opens the reader from the home screen and waits for a page to be drawn. */
fun AppRule.openReader(page: Int = 1) {
    clickTag("continue_reading")
    awaitTag("mushaf_page_$page")
}

/** Makes sure the reader's bars are showing (they hide themselves shortly after opening). */
fun AppRule.showReaderChrome(page: Int) {
    if (!exists("reader_top_bar")) {
        tapPageMargin(page)
    }
    awaitTag("reader_top_bar")
}

/** Taps the empty lower part of the first page (above the bottom bar). */
fun AppRule.tapPageMargin(page: Int) {
    onNodeWithTag("mushaf_page_$page").performTouchInput { val p = percentOffset(0.5f, 0.80f); down(p); up() }
}

/** Taps the empty space beside a short ayah in the list (its text starts at the right). */
fun AppRule.tapBesideAyah(ayahId: Int) {
    awaitTag("list_ayah_$ayahId")
    onNodeWithTag("list_ayah_$ayahId").performTouchInput { val p = percentOffset(0.02f, 0.5f); down(p); up() }
}

fun androidx.compose.ui.test.SemanticsNodeInteraction.performTouchInputLongPress() =
    performTouchInput { down(center); advanceEventTime(900); up() }

/** In the ayah list the bars are toggled by tapping an ayah. */
fun AppRule.showListChrome() {
    if (!exists("reader_top_bar")) tapBesideAyah(1)
    awaitTag("reader_top_bar")
}

/** Scrolls the home list to a card, waiting for sections whose data arrives a moment after the screen. */
fun AppRule.scrollHomeTo(tag: String) {
    awaitTag("home")
    val end = System.currentTimeMillis() + TIMEOUT
    while (true) {
        try {
            onNodeWithTag("home").performScrollToNode(hasTestTag(tag))
            return
        } catch (e: AssertionError) {
            if (System.currentTimeMillis() > end) throw e
            Thread.sleep(300)
        }
    }
}

/**
 * The first page that comes into view when the reader, open at page 1, is turned once: page 2
 * on a phone, page 3 where two pages are shown side by side (tablets in landscape).
 */
fun AppRule.pageAfterTheFirstTurn(): Int = if (exists("mushaf_page_2")) 3 else 2

