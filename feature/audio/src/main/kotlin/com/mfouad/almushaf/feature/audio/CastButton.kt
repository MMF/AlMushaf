package com.mfouad.almushaf.feature.audio

import androidx.compose.foundation.layout.size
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
    AndroidView(
        factory = { context ->
            MediaRouteButton(context).also { CastButtonFactory.setUpMediaRouteButton(context.applicationContext, it) }
        },
        modifier = modifier.size(48.dp).testTag("cast_button"),
    )
}
