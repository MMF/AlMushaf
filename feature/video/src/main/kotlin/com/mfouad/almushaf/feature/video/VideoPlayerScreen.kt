package com.mfouad.almushaf.feature.video

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.Hairline
import com.mfouad.almushaf.core.designsystem.SectionTitle
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import com.mfouad.almushaf.core.designsystem.R as DesignR

/** What the embedded player reports that the screen must explain. */
private enum class PlayerProblem { NOT_EMBEDDABLE, OTHER }

private fun openInYouTube(context: Context, videoId: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$videoId")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // No browser and no YouTube app: nothing to open it with.
    }
}

/**
 * YouTube's own embedded (IFrame) player, with its controls, branding and advertisements as
 * YouTube shows them. It plays only while this screen is in the foreground: the view follows
 * the lifecycle and pauses when the app is left or the screen turns off.
 */
@Composable
private fun YouTubePlayer(
    videoId: String,
    startSeconds: Float,
    onDuration: (Float) -> Unit,
    onPosition: (Float) -> Unit,
    onPaused: () -> Unit,
    onEnded: () -> Unit,
    onProblem: (PlayerProblem?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var player by remember { mutableStateOf<YouTubePlayer?>(null) }
    val duration by rememberUpdatedState(onDuration)
    val position by rememberUpdatedState(onPosition)
    val paused by rememberUpdatedState(onPaused)
    val ended by rememberUpdatedState(onEnded)
    val problem by rememberUpdatedState(onProblem)

    val view = remember {
        YouTubePlayerView(context).apply {
            enableAutomaticInitialization = false
            // Never plays in the background or with the screen off.
            enableBackgroundPlayback(false)
            val options = IFramePlayerOptions.Builder(context)
                .controls(1) // YouTube's own controls, including quality and speed
                .rel(0)
                .fullscreen(0) // rotating the phone fills the screen instead
                .build()
            initialize(
                object : AbstractYouTubePlayerListener() {
                    override fun onReady(youTubePlayer: YouTubePlayer) { player = youTubePlayer }
                    override fun onVideoDuration(youTubePlayer: YouTubePlayer, duration: Float) = duration(duration)
                    override fun onCurrentSecond(youTubePlayer: YouTubePlayer, second: Float) = position(second)
                    override fun onStateChange(youTubePlayer: YouTubePlayer, state: PlayerConstants.PlayerState) {
                        when (state) {
                            PlayerConstants.PlayerState.PLAYING -> problem(null)
                            PlayerConstants.PlayerState.PAUSED -> paused()
                            PlayerConstants.PlayerState.ENDED -> ended()
                            else -> Unit
                        }
                    }
                    override fun onError(youTubePlayer: YouTubePlayer, error: PlayerConstants.PlayerError) {
                        problem(if (error == PlayerConstants.PlayerError.VIDEO_NOT_PLAYABLE_IN_EMBEDDED_PLAYER) PlayerProblem.NOT_EMBEDDABLE else PlayerProblem.OTHER)
                    }
                },
                options,
            )
        }
    }
    DisposableEffect(view, lifecycle) {
        lifecycle.addObserver(view)
        onDispose {
            lifecycle.removeObserver(view)
            view.release()
        }
    }
    LaunchedEffect(player, videoId) { player?.loadVideo(videoId, startSeconds) }
    AndroidView(factory = { view }, modifier = modifier)
}

@Composable
fun VideoPlayerScreen(onBack: () -> Unit, viewModel: VideoPlayerViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    var problem by remember { mutableStateOf<PlayerProblem?>(null) }
    val current = state.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    // The place is saved when the screen is left or the app goes to the background.
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_PAUSE) viewModel.saveNow() }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            viewModel.saveNow()
        }
    }
    // Turned sideways, the video fills the screen and the system bars step aside.
    DisposableEffect(landscape) {
        val window = (context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        if (landscape) {
            controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose { controller?.show(WindowInsetsCompat.Type.systemBars()) }
    }
    LaunchedEffect(current?.videoId) { problem = null }

    val startSeconds = state.startSeconds
    val playerSlot: @Composable (Modifier) -> Unit = { modifier ->
        Box(modifier.background(Color.Black).testTag("video_player"), contentAlignment = Alignment.Center) {
            if (current != null && startSeconds != null) {
                YouTubePlayer(
                    videoId = current.videoId,
                    startSeconds = remember(current.videoId) { viewModel.resumeSeconds() },
                    onDuration = viewModel::onDuration,
                    onPosition = viewModel::onPosition,
                    onPaused = viewModel::saveNow,
                    onEnded = { viewModel.onEnded() },
                    onProblem = { problem = it },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (landscape) {
        playerSlot(Modifier.fillMaxSize())
        return
    }

    val listState = rememberLazyListState()
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Box {
                playerSlot(Modifier.fillMaxWidth().aspectRatio(16f / 9f))
                // A dark disc keeps the arrow visible over any frame of the video.
                IconButton(
                    onClick = onBack,
                    colors = androidx.compose.material3.IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(alpha = 0.45f)),
                    modifier = Modifier.align(Alignment.TopStart).padding(4.dp).testTag("video_back"),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(DesignR.string.common_back), tint = Color.White)
                }
            }
            problem?.let { p ->
                Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.errorContainer).padding(16.dp).testTag("video_problem"), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        stringResource(if (p == PlayerProblem.NOT_EMBEDDABLE) R.string.video_not_embeddable else R.string.video_player_error),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer, textAlign = TextAlign.Center,
                    )
                    current?.let { lesson ->
                        Button(onClick = { openInYouTube(context, lesson.videoId) }, modifier = Modifier.padding(top = 8.dp).testTag("video_open_youtube")) {
                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, null)
                            Text(stringResource(R.string.video_open_in_youtube), Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }
            LazyColumn(Modifier.fillMaxSize().testTag("video_player_list"), state = listState, contentPadding = PaddingValues(bottom = 24.dp)) {
                item {
                    Column(Modifier.padding(horizontal = AppTheme.spacing.gutter, vertical = 12.dp)) {
                        if (current != null) {
                            Text(
                                stringResource(R.string.video_lesson_of, localizedNumber(current.position + 1), localizedNumber(state.lessons.size)),
                                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("video_lesson_number"),
                            )
                            Text(current.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.testTag("video_lesson_title"))
                        }
                        state.series?.let { Text(it.scholar(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            FilledTonalIconButton(onClick = { state.previous?.let { viewModel.open(it.videoId) } }, enabled = state.previous != null, modifier = Modifier.testTag("video_previous")) {
                                Icon(Icons.Filled.SkipPrevious, stringResource(R.string.video_previous))
                            }
                            FilledTonalIconButton(onClick = { state.next?.let { viewModel.open(it.videoId) } }, enabled = state.next != null, modifier = Modifier.padding(start = 8.dp).testTag("video_next")) {
                                Icon(Icons.Filled.SkipNext, stringResource(R.string.video_next))
                            }
                            Text(stringResource(R.string.video_autoplay_next), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
                            Switch(checked = state.autoplayNext, onCheckedChange = viewModel::setAutoplayNext, modifier = Modifier.testTag("video_autoplay"))
                        }
                    }
                    SectionTitle(stringResource(R.string.video_all_lessons), Modifier.padding(top = 4.dp, bottom = 4.dp))
                }
                items(state.lessons, key = { it.videoId }) { lesson ->
                    LessonRow(lesson, state.surahs, current = lesson.videoId == current?.videoId) { viewModel.open(lesson.videoId) }
                    Hairline(Modifier.padding(start = AppTheme.spacing.gutter))
                }
            }
        }
    }
}
