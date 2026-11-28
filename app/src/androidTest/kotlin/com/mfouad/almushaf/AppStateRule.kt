package com.mfouad.almushaf

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.mfouad.almushaf.core.model.AppLanguage
import com.mfouad.almushaf.core.model.PageBackground
import com.mfouad.almushaf.core.model.ThemeMode
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.runBlocking
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Puts the app in a known state before the activity starts: empty user data, chosen language
 * and theme, and onboarding either done or not.
 */
class AppStateRule(
    private val onboardingDone: Boolean = true,
    private val language: AppLanguage = AppLanguage.ENGLISH,
    private val theme: ThemeMode = ThemeMode.LIGHT,
    private val pageBackground: PageBackground = PageBackground.CREAM,
) : TestWatcher() {

    val entryPoint: TestEntryPoint by lazy {
        EntryPointAccessors.fromApplication(ApplicationProvider.getApplicationContext<Context>(), TestEntryPoint::class.java)
    }

    override fun starting(description: Description) {
        // Reminders ask for the notification permission; grant it so no system dialog interrupts a test.
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(
                ApplicationProvider.getApplicationContext<Context>().packageName,
                android.Manifest.permission.POST_NOTIFICATIONS,
            )
        }
        runBlocking {
            entryPoint.userDatabase().clearAllTables()
            entryPoint.videoDatabase().clearAllTables()
            // The video catalog is read from the device only, so tests do not depend on the network.
            java.io.File(ApplicationProvider.getApplicationContext<Context>().filesDir, "video/catalog.json").delete()
            entryPoint.videoRepository().useLocalCatalogOnly()
            val prefs = entryPoint.preferences()
            prefs.reset()
            prefs.setLanguage(language)
            prefs.setThemeMode(theme)
            prefs.setPageBackground(pageBackground)
            if (onboardingDone) prefs.setOnboardingDone()
        }
        // Before any activity exists AppCompat cannot reach the system's per-app language, so a
        // language left by an earlier run would win. Set it on the system service directly.
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            ApplicationProvider.getApplicationContext<Context>().getSystemService(android.app.LocaleManager::class.java)
                .applicationLocales = android.os.LocaleList.forLanguageTags(language.tag)
        }
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
        }
    }
}
