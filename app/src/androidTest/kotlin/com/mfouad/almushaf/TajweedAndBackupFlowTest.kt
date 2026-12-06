package com.mfouad.almushaf

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TajweedAndBackupFlowTest {
    @get:Rule(order = 0) val state = AppStateRule()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    @Test fun tajweedColoursAndLegendInTheAyahList() {
        rule.openReader()
        rule.showReaderChrome(1)
        rule.clickTag("reader_toggle_mode")
        rule.awaitTag("reader_list")
        rule.showListChrome()
        rule.clickTag("reader_appearance")
        // Tajweed colours are off until the reader turns them on.
        org.junit.Assert.assertFalse(kotlinx.coroutines.runBlocking { state.entryPoint.preferences().preferences.first() }.tajweedColors)
        rule.awaitTag("tajweed_colors")
        rule.clickTag("tajweed_colors")
        // Back closes the sheet (a system back press, so it reaches the sheet's own window).
        androidx.test.espresso.Espresso.pressBack()
        rule.awaitTag("tajweed_legend")
        rule.onNodeWithTag("list_ayah_1").assertIsDisplayed()
        // The colour spans of the whole Quran load once, off the main thread; then hide the bars.
        Thread.sleep(5000)
        if (rule.exists("reader_top_bar")) rule.tapBesideAyah(3)
        rule.awaitNoTag("reader_top_bar")
        Screenshots.check(rule, "reader_tajweed", compare = false)
    }

    @Test fun settingsShowTheVersionPrivacyPolicyAndSources() {
        rule.clickTag("nav_settings")
        rule.awaitTag("settings_header")
        Screenshots.check(rule, "settings_top", compare = false)
        rule.onNodeWithTag("settings").performScrollToNode(hasTestTag("settings_version"))
        rule.onNodeWithTag("settings_version").assertIsDisplayed()
        Screenshots.check(rule, "settings_about", compare = false)
        rule.clickTag("settings_privacy")
        rule.awaitTag("privacy")
        Screenshots.check(rule, "privacy", compare = false)
        androidx.test.espresso.Espresso.pressBack()
        rule.clickTag("settings_about")
        rule.awaitTag("about")
    }

    @Test fun tajweedLessonsExplainARuleWithExamples() {
        rule.clickTag("nav_settings")
        rule.awaitTag("settings")
        rule.onNodeWithTag("settings").performScrollToNode(hasTestTag("settings_tajweed"))
        rule.clickTag("settings_tajweed")
        rule.awaitTag("tajweed_rule_QALQALAH")
        rule.clickTag("tajweed_rule_QALQALAH")
        rule.awaitTag("tajweed_rule_sheet")
        rule.onNodeWithTag("tajweed_rule_name").assertIsDisplayed()
        Screenshots.check(rule, "tajweed_rule", compare = false)
    }

    @Test fun backupControlsAreInSettings() {
        rule.clickTag("nav_settings")
        rule.awaitTag("settings")
        rule.onNodeWithTag("settings").performScrollToNode(hasTestTag("backup_export"))
        rule.onNodeWithTag("backup_export").assertIsDisplayed()
        rule.onNodeWithTag("backup_restore").assertIsDisplayed()
        // Clear of the bar's raised centre button, which lies over the foot of the list.
        rule.onNodeWithTag("settings").performTouchInput { swipeUp(startY = centerY, endY = centerY - 500f) }
        // Saving and restoring both ask where: a file, or Google Drive.
        for (button in listOf("backup_export", "backup_restore")) {
            rule.clickTag(button)
            rule.awaitTag("backup_place_file")
            rule.onNodeWithTag("backup_place_drive").assertIsDisplayed()
            rule.clickTag("backup_place_cancel")
            rule.awaitNoTag("backup_place_file")
        }
    }
}
