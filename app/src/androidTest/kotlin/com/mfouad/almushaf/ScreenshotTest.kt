package com.mfouad.almushaf

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertWithMessage
import com.mfouad.almushaf.core.model.AppLanguage
import com.mfouad.almushaf.core.model.PageBackground
import com.mfouad.almushaf.core.model.ThemeMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.math.abs

/**
 * Captures key screens and compares them with the reference images in
 * `androidTest/assets/goldens`. Captures are written to the test's additional output
 * directory (Gradle copies it to `app/build/outputs/connected_android_test_additional_output`);
 * a screen without a reference image is recorded but not compared. See docs/testing.md.
 */
internal object Screenshots {
    private const val CHANNEL_TOLERANCE = 28
    private const val MAX_DIFFERENT_FRACTION = 0.01

    fun check(rule: AppRule, name: String, compare: Boolean = true) {
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        save(bitmap, name)
        if (!compare) return
        val golden = runCatching {
            InstrumentationRegistry.getInstrumentation().context.assets.open("goldens/$name.png").use(BitmapFactory::decodeStream)
        }.getOrNull() ?: return
        assertWithMessage("$name: size differs from the reference").that("${bitmap.width}x${bitmap.height}")
            .isEqualTo("${golden.width}x${golden.height}")
        val fraction = differentFraction(bitmap, golden)
        assertWithMessage("$name: %.2f%% of pixels differ from the reference".format(fraction * 100))
            .that(fraction).isAtMost(MAX_DIFFERENT_FRACTION)
    }

    private fun save(bitmap: Bitmap, name: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val dir = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")?.let(::File)
            ?: File(instrumentation.targetContext.getExternalFilesDir(null), "screenshots")
        dir.mkdirs()
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun differentFraction(a: Bitmap, b: Bitmap): Double {
        val n = a.width * a.height
        val pa = IntArray(n).also { a.getPixels(it, 0, a.width, 0, 0, a.width, a.height) }
        val pb = IntArray(n).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) }
        var different = 0
        for (i in 0 until n) {
            val x = pa[i]
            val y = pb[i]
            if (abs(Color.red(x) - Color.red(y)) > CHANNEL_TOLERANCE ||
                abs(Color.green(x) - Color.green(y)) > CHANNEL_TOLERANCE ||
                abs(Color.blue(x) - Color.blue(y)) > CHANNEL_TOLERANCE
            ) different++
        }
        return different.toDouble() / n
    }
}

@RunWith(AndroidJUnit4::class)
class ScreenshotEnglishTest {
    @get:Rule(order = 0) val state = AppStateRule()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    @Test fun readerPages() {
        rule.openReader()
        rule.awaitNoTag("reader_top_bar")
        Screenshots.check(rule, "reader_page_1")
        rule.showReaderChrome(1)
        Screenshots.check(rule, "reader_chrome")
    }

    @Test fun indexSurahs() {
        rule.clickTag("nav_index")
        rule.awaitTag("surah_1")
        Screenshots.check(rule, "index_surahs_en")
    }

    @Test fun homeAndSettings() {
        rule.awaitTag("continue_reading")
        // The home screen shows today's date, so it is recorded but not compared.
        Screenshots.check(rule, "home_en", compare = false)
        rule.clickTag("nav_settings")
        rule.awaitTag("settings")
        Screenshots.check(rule, "settings_en", compare = false)
    }
}

@RunWith(AndroidJUnit4::class)
class ScreenshotArabicDarkTest {
    @get:Rule(order = 0) val state = AppStateRule(language = AppLanguage.ARABIC, theme = ThemeMode.DARK, pageBackground = PageBackground.DARK)
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    @Test fun readerAndIndexInArabicDark() {
        rule.awaitTag("continue_reading")
        Screenshots.check(rule, "home_ar_dark", compare = false)
        rule.clickTag("nav_index")
        rule.awaitTag("surah_1")
        Screenshots.check(rule, "index_surahs_ar_dark")
        rule.clickTag("surah_2")
        rule.awaitTag("mushaf_page_2")
        rule.awaitNoTag("reader_top_bar")
        Screenshots.check(rule, "reader_page_2_dark")
    }
}

@RunWith(AndroidJUnit4::class)
class ScreenshotOnboardingTest {
    @get:Rule(order = 0) val state = AppStateRule(onboardingDone = false)
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    @Test fun onboardingSteps() {
        rule.awaitTag("onboarding")
        Screenshots.check(rule, "onboarding_language")
        rule.clickTag("onboarding_next")
        rule.awaitTag("onboarding_mushaf_hafs")
        Screenshots.check(rule, "onboarding_mushaf")
    }
}
