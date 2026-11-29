package com.mfouad.almushaf.feature.audio

import android.view.ContextThemeWrapper
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.key
import com.mfouad.almushaf.core.designsystem.LocalIsDark
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.mediarouter.app.MediaRouteButton
import com.google.android.gms.cast.framework.CastButtonFactory

/**
 * The standard Cast button: opens the system's device chooser, and the session controls once
 * connected. Shows nothing when casting is not configured for this build or not possible on
 * this device.
 */
@Composable
fun CastButton(modifier: Modifier = Modifier, viewModel: PlayerViewModel = hiltViewModel()) {
    val cast by viewModel.cast.collectAsStateWithLifecycle()
    if (!cast.available) return
    // The button draws itself from a theme of its own; give it the one that suits the app's
    // theme, which is not always the system's.
    val dark = LocalIsDark.current
    key(dark) {
        AndroidView(
            factory = { context ->
                val themed = ContextThemeWrapper(
                    context,
                    if (dark) androidx.mediarouter.R.style.Theme_MediaRouter else androidx.mediarouter.R.style.Theme_MediaRouter_Light,
                )
                MediaRouteButton(themed).also { CastButtonFactory.setUpMediaRouteButton(context.applicationContext, it) }
            },
            modifier = modifier.size(48.dp).testTag("cast_button"),
        )
    }
}
