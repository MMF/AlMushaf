package com.mfouad.almushaf

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // One small read so the first frame already has the right theme and start destination.
        val initial: UserPreferences = runBlocking { preferencesStore.preferences.first() }
        link.value = AppLink.from(intent)
        setContent {
            val prefs by preferencesStore.preferences.collectAsStateWithLifecycle(initialValue = initial)
            AlMushafTheme(themeMode = prefs.themeMode) {
                AlMushafNavHost(
                    onboardingDone = initial.onboardingDone,
                    link = link.value,
                    onLinkHandled = { link.value = null },
                )
            }
        }
    }

    /** Where a notification or widget asked to go; consumed by the navigation host. */
    private val link = mutableStateOf<AppLink?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        AppLink.from(intent)?.let { link.value = it }
    }
}
