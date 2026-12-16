package com.mfouad.almushaf

import com.mfouad.almushaf.core.designsystem.SystemBarsBehind
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.Motion
import com.mfouad.almushaf.core.designsystem.geometricPattern
import com.mfouad.almushaf.core.designsystem.reducedMotion

/** How long the splash is shown on a cold start. */
const val SPLASH_MS = 2_000L

/** How far below the centre the mushaf starts before it rises into place. */
private val RISE = 18.dp

/**
 * The app's splash: the brown field with the same star-and-cross lattice as the home screen's
 * card, the mushaf rising a little into the centre as it appears, and the app's name below.
 *
 * The system's own splash screen can only show a flat colour, so it is kept to that colour and
 * to the instant before the first frame; this takes over from it without a visible change.
 */
@Composable
fun SplashOverlay(modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val reduced = reducedMotion()
    val appear = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, Motion.emphasized()) }
    val name = stringResource(R.string.app_name)
    // The brown field is dark in every theme.
    SystemBarsBehind(statusDark = true)

    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(colors.heroTop, colors.heroBottom)))
            .geometricPattern(colors.heroGold.copy(alpha = 0.16f), cell = 44.dp)
            // Nothing under the splash can be touched while it shows.
            .pointerInput(Unit) { detectTapGestures { } }
            .semantics { contentDescription = name }
            .testTag("splash"),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_photo),
            contentDescription = null,
            modifier = Modifier.size(300.dp).graphicsLayer {
                alpha = appear.value
                translationY = (1f - appear.value) * RISE.toPx()
            },
        )
        Image(
            painter = painterResource(R.drawable.splash_wordmark),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 48.dp)
                .width(200.dp)
                .graphicsLayer { alpha = appear.value },
        )
    }
}
