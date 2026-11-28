package com.mfouad.almushaf

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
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

/** Opens the reader from the home screen and waits for a page to be drawn. */
fun AppRule.openReader(page: Int = 1) {
    clickTag("continue_reading")
    awaitTag("mushaf_page_$page")
}

/** Makes sure the reader's bars are showing (they hide themselves shortly after opening). */
fun AppRule.showReaderChrome(page: Int) {
    if (!exists("reader_top_bar")) {
        onNodeWithTag("mushaf_page_$page").performTouchInput { down(center); up() }
    }
    awaitTag("reader_top_bar")
}

fun androidx.compose.ui.test.SemanticsNodeInteraction.performTouchInputLongPress() =
    performTouchInput { down(center); advanceEventTime(900); up() }

/** In the ayah list the bars are toggled by tapping an ayah. */
fun AppRule.showListChrome() {
    if (!exists("reader_top_bar")) clickTag("list_ayah_1")
    awaitTag("reader_top_bar")
}
