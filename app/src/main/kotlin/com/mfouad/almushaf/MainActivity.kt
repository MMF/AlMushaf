package com.mfouad.almushaf

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import kotlinx.coroutines.launch
import androidx.lifecycle.lifecycleScope
import com.mfouad.almushaf.core.model.Defaults
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import com.mfouad.almushaf.core.model.NightSchedule
import kotlinx.coroutines.delay
import java.time.LocalTime
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mfouad.almushaf.core.audio.cast.CastController
import com.mfouad.almushaf.core.datastore.UserPreferencesStore
import com.mfouad.almushaf.core.designsystem.AlMushafTheme
import com.mfouad.almushaf.core.model.UserPreferences
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject lateinit var preferencesStore: UserPreferencesStore
    @Inject lateinit var castController: CastController
    @Inject lateinit var playbackEngine: com.mfouad.almushaf.core.audio.PlaybackEngine

    /** Asked once, the first time something is recited: without it the playback notification (with pause and stop) cannot show. */
    private val askNotifications = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }
    private var askedNotifications = false

    override fun onCreate(savedInstanceState: Bundle?) {
        // The system's splash is only a flat colour here and leaves as soon as the first frame
        // is ready; the app's own splash (SplashOverlay) is what is seen, and takes over from it
        // with the same colour, so nothing is seen to change.
        installSplashScreen()
        // Shown from a cold start only: a rotation or a return from the background brings a
        // saved state with it.
        val showSplash = mutableStateOf(splashEnabled && savedInstanceState == null)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // One small read so the first frame already has the right theme.
        val initial: UserPreferences = runBlocking {
            val stored = preferencesStore.preferences.first()
            if (stored.language == null) {
                // First run: Arabic, whatever the device language. English is in Settings.
                preferencesStore.setLanguage(Defaults.LANGUAGE)
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(Defaults.LANGUAGE.tag))
            }
            stored
        }
        link.value = AppLink.from(intent)
        castController.start()
        lifecycleScope.launch {
            playbackEngine.state.collect { playback ->
                if (playback.active && !askedNotifications && android.os.Build.VERSION.SDK_INT >= 33 &&
                    androidx.core.content.ContextCompat.checkSelfPermission(this@MainActivity, android.Manifest.permission.POST_NOTIFICATIONS) !=
                    android.content.pm.PackageManager.PERMISSION_GRANTED
                ) {
                    askedNotifications = true
                    askNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
        setContent {
            val prefs by preferencesStore.preferences.collectAsStateWithLifecycle(initialValue = initial)
            // With a night schedule the theme follows the clock; wake up exactly when it next changes.
            val theme by produceState(prefs.themeAt(minuteOfDay()), prefs) {
                value = prefs.themeAt(minuteOfDay())
                while (prefs.nightSchedule) {
                    val wait = NightSchedule.minutesToNextChange(minuteOfDay(), prefs.nightStartMinutes, prefs.nightEndMinutes)
                    delay(wait * 60_000L - (System.currentTimeMillis() % 60_000L) + 500L)
                    value = prefs.themeAt(minuteOfDay())
                }
            }
            AlMushafTheme(themeMode = theme) {
                // First run (or "Initial setup" in Settings): the setup steps, then the app on Home.
                if (!prefs.onboardingDone) {
                    com.mfouad.almushaf.feature.onboarding.SetupScreen(onFinish = {})
                } else {
                    AlMushafNavHost(
                        link = link.value,
                        onLinkHandled = { link.value = null },
                    )
                }
                // Counted from the moment the splash is first drawn, by the real clock: a slow
                // start must not use up its time before it is seen.
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    if (showSplash.value) {
                        // Wait until it has actually been drawn.
                        androidx.compose.runtime.withFrameNanos { }
                        androidx.compose.runtime.withFrameNanos { }
                        lifecycleScope.launch {
                            delay(splashMillis)
                            showSplash.value = false
                        }
                    }
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = showSplash.value,
                    enter = androidx.compose.animation.EnterTransition.None,
                    exit = androidx.compose.animation.fadeOut(com.mfouad.almushaf.core.designsystem.Motion.emphasized()),
                ) { SplashOverlay() }
            }
        }
    }

    companion object {
        /** Tests switch the splash off so that they do not each wait two seconds behind it. */
        @JvmStatic var splashEnabled: Boolean = true

        /** How long the splash shows; the test of the splash itself lengthens it to look at it. */
        @JvmStatic var splashMillis: Long = SPLASH_MS
    }

    private fun minuteOfDay(): Int = LocalTime.now().let { it.hour * 60 + it.minute }

    /** Where a notification or widget asked to go; consumed by the navigation host. */
    private val link = mutableStateOf<AppLink?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        AppLink.from(intent)?.let { link.value = it }
    }
}
