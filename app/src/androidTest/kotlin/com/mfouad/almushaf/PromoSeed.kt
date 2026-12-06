package com.mfouad.almushaf

import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mfouad.almushaf.core.data.MushafRepository
import com.mfouad.almushaf.core.database.user.ReadingPageEntity
import com.mfouad.almushaf.core.model.AppLanguage
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.ThemeMode
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * Holds the app open in Arabic with a reader's worth of data, so the promotional video can be
 * recorded by hand (adb screenrecord and taps). Run on request with `-P...promo=true`; the
 * `promoMinutes` argument sets how long the app stays open (default 20).
 */
@RunWith(AndroidJUnit4::class)
class PromoSeed {
    @get:Rule(order = 0) val state = AppStateRule(language = AppLanguage.ARABIC, theme = ThemeMode.LIGHT)
    @get:Rule(order = 1) val rule = ActivityScenarioRule(MainActivity::class.java)

    @Before fun onlyOnRequest() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("promo") == "true")
    }

    @Test fun hold() {
        runBlocking {
            val id = MushafRepository.HAFS_MADINAH_1422.id
            state.entryPoint.reading().savePosition(id, 3, AyahKey(2, 6), System.currentTimeMillis() - 25 * 60_000L)
            val khatmat = state.entryPoint.khatmat()
            val khatmah = khatmat.create("ختمة الشهر", goalDays = 30, startDay = LocalDate.now().toEpochDay() - 9)
            khatmat.markReadTo(khatmah, 187)
            val today = LocalDate.now().toEpochDay()
            val stats = state.entryPoint.readingStatsDao()
            listOf(18, 12, 25, 9, 22, 15, 14).forEachIndexed { i, minutes -> stats.addSeconds(today - 6 + i, minutes * 60) }
            for (page in 1..6) stats.addPage(ReadingPageEntity(today, page))
        }
        val minutes = InstrumentationRegistry.getArguments().getString("promoMinutes")?.toLongOrNull() ?: 20L
        Thread.sleep(minutes * 60_000L)
    }
}
