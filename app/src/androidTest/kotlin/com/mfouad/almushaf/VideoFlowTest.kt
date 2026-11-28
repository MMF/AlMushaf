package com.mfouad.almushaf

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mfouad.almushaf.core.database.video.VideoLessonEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import java.io.File

/** With no series in the catalog (as shipped until sources are confirmed) the section says so. */
@RunWith(AndroidJUnit4::class)
class VideoEmptyTest {
    @get:Rule(order = 0) val state = AppStateRule()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    @Test fun theSectionIsReachedFromHomeAndNavigationAndExplainsThatItIsEmpty() {
        rule.awaitTag("home")
        rule.onNodeWithTag("home").performScrollToNode(hasTestTag("home_video"))
        rule.clickTag("home_video")
        rule.awaitTag("video_empty_catalog")
        rule.clickTag("nav_home")
        rule.clickTag("nav_video")
        rule.awaitTag("video_empty_catalog")
        Screenshots.check(rule, "video_empty", compare = false)
    }
}

/** A series with stored lessons, as after a first fetch; this build has no API key, so nothing new is fetched. */
@RunWith(AndroidJUnit4::class)
class VideoFlowTest {
    @get:Rule(order = 0) val state = AppStateRule()

    /** Puts a made-up series (test data only, not a real playlist) on the device before the app starts. */
    @get:Rule(order = 1) val seed = object : TestWatcher() {
        override fun starting(description: Description) {
            val context = ApplicationProvider.getApplicationContext<Context>()
            File(context.filesDir, "video").mkdirs()
            File(context.filesDir, "video/catalog.json").writeText(
                """{"version":1,"series":[{"id":"test","title_ar":"سلسلة تجريبية","title_en":"Test series","scholar_ar":"اسم تجريبي","scholar_en":"Test scholar","playlist_id":"PLtest","sort_order":1}]}""",
            )
            runBlocking {
                state.entryPoint.videoDao().replaceLessons(
                    "test",
                    (0 until 12).map { VideoLessonEntity("test", "vid$it", it, "Lesson title $it", "lesson title $it", null, if (it == 2) 2 else null) },
                    fetchedAt = 0,
                )
                state.entryPoint.videoRepository().saveProgress("test", "vid1", 60_000, 600_000)
            }
            state.entryPoint.videoRepository().useLocalCatalogOnly()
        }
    }
    @get:Rule(order = 2) val rule = createAndroidComposeRule<MainActivity>()

    @Test fun seriesListSearchAndOfflineNote() {
        rule.clickTag("nav_video")
        rule.awaitTag("video_series_test")
        // A lesson in progress is offered at the top.
        rule.onNodeWithTag("video_continue_vid1").assertIsDisplayed()
        Screenshots.check(rule, "video_home", compare = false)
        rule.clickTag("video_series_test")
        rule.awaitTag("video_lesson_vid0")
        // The list could not be updated (no key in this build): the stored one is shown, with a note.
        rule.awaitTag("video_offline_note")
        rule.onNodeWithTag("video_search").performTextInput("title 11")
        rule.awaitTag("video_lesson_vid11")
        rule.awaitNoTag("video_lesson_vid0")
        Screenshots.check(rule, "video_series", compare = false)
    }

    @Test fun playerShowsTheLessonItsNumberAndMovesBetweenLessons() {
        rule.clickTag("nav_video")
        rule.clickTag("video_series_test")
        rule.clickTag("video_lesson_vid0")
        rule.awaitTag("video_player")
        rule.awaitTag("video_lesson_title")
        rule.onNodeWithTag("video_lesson_title").assertTextContains("Lesson title 0")
        rule.onNodeWithTag("video_lesson_number").assertTextContains("Lesson 1 of 12")
        rule.onNodeWithTag("video_previous").assertIsNotEnabled()
        rule.clickTag("video_next")
        rule.waitUntil(TIMEOUT) { rule.onAllNodes(hasTestTag("video_lesson_title")).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("video_lesson_title").assertTextContains("Lesson title 1")
        // The auto-play choice is remembered.
        rule.clickTag("video_autoplay")
        rule.waitUntil(TIMEOUT) { !runBlocking { state.entryPoint.preferences().preferences.first() }.videoAutoplayNext }
        assertThat(runBlocking { state.entryPoint.preferences().preferences.first() }.videoAutoplayNext).isFalse()
        Screenshots.check(rule, "video_player", compare = false)
    }
}
