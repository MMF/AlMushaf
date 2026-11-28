package com.mfouad.almushaf.feature.video

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.OndemandVideo
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.mfouad.almushaf.core.designsystem.AppCard
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.Hairline
import com.mfouad.almushaf.core.designsystem.SectionTitle
import com.mfouad.almushaf.core.designsystem.displayName
import com.mfouad.almushaf.core.designsystem.isArabicUi
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.model.Surah
import com.mfouad.almushaf.core.model.VideoLesson
import com.mfouad.almushaf.core.model.VideoSeries
import com.mfouad.almushaf.core.designsystem.R as DesignR

@Composable
internal fun VideoSeries.title(): String = if (isArabicUi()) titleAr else titleEn

@Composable
internal fun VideoSeries.scholar(): String = if (isArabicUi()) scholarAr else scholarEn

@Composable
internal fun VideoSeries.description(): String = if (isArabicUi()) descriptionAr else descriptionEn

/** A 16:9 picture from YouTube, with the watch progress along its foot. */
@Composable
internal fun Thumbnail(url: String?, fraction: Float, watched: Boolean, modifier: Modifier = Modifier) {
    Box(modifier.aspectRatio(16f / 9f).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
        if (url != null) {
            AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(Icons.Outlined.OndemandVideo, null, Modifier.align(Alignment.Center), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (watched) {
            Icon(
                Icons.Filled.CheckCircle, stringResource(R.string.video_watched),
                Modifier.align(Alignment.TopEnd).padding(4.dp).size(18.dp), tint = AppTheme.extra.gold,
            )
        } else if (fraction > 0f) {
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp),
                color = AppTheme.extra.gold,
                trackColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.4f),
                drawStopIndicator = {},
            )
        }
    }
}

@Composable
internal fun StateMessage(title: String, body: String, modifier: Modifier = Modifier, tag: String, action: (@Composable () -> Unit)? = null) {
    Column(modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp).testTag(tag), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Outlined.OndemandVideo, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 16.dp))
        Text(
            body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp),
        )
        action?.let { Box(Modifier.padding(top = 16.dp)) { it() } }
    }
}

@Composable
internal fun errorTitle(e: VideoError) = stringResource(
    when (e) {
        VideoError.NETWORK -> R.string.video_error_network_title
        VideoError.QUOTA -> R.string.video_error_quota_title
        VideoError.NOT_SET_UP -> R.string.video_error_setup_title
        VideoError.PLAYLIST -> R.string.video_error_playlist_title
    },
)

@Composable
internal fun errorBody(e: VideoError) = stringResource(
    when (e) {
        VideoError.NETWORK -> R.string.video_error_network_body
        VideoError.QUOTA -> R.string.video_error_quota_body
        VideoError.NOT_SET_UP -> R.string.video_error_setup_body
        VideoError.PLAYLIST -> R.string.video_error_playlist_body
    },
)

/** A lesson being watched, as a card in a horizontal row. */
@Composable
private fun ContinueCard(lesson: VideoLesson, seriesTitle: String, onClick: () -> Unit) {
    Column(Modifier.width(220.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick).testTag("video_continue_${lesson.videoId}")) {
        Thumbnail(lesson.thumbnail, lesson.fraction, lesson.watched, Modifier.fillMaxWidth())
        Text(lesson.title, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
        Text(seriesTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ContinueRow(state: VideoHomeUiState, onOpenLesson: (seriesId: String, videoId: String) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = AppTheme.spacing.gutter),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.testTag("video_continue_row"),
    ) {
        items(state.continueWatching, key = { it.videoId }) { lesson ->
            val series = state.series.firstOrNull { it.series.id == lesson.seriesId }?.series
            ContinueCard(lesson, series?.title().orEmpty()) { onOpenLesson(lesson.seriesId, lesson.videoId) }
        }
    }
}

/**
 * The home screen's entry to video tafsir: a card that opens the section and, when a lesson
 * is in progress, the "continue watching" row.
 */
@Composable
fun VideoHomeSection(
    onOpen: () -> Unit,
    onOpenLesson: (seriesId: String, videoId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VideoHomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(modifier) {
        AppCard(Modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.gutter).testTag("home_video"), onClick = onOpen) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.OndemandVideo, null, tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.padding(start = 14.dp).weight(1f)) {
                    Text(stringResource(R.string.video_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.video_home_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (state.continueWatching.isNotEmpty()) {
            SectionTitle(stringResource(R.string.video_continue), Modifier.padding(top = 16.dp, bottom = 8.dp))
            ContinueRow(state, onOpenLesson)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoHomeScreen(
    onOpenSeries: (String) -> Unit,
    onOpenLesson: (seriesId: String, videoId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VideoHomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.video_title)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = viewModel::refresh, modifier = Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(Modifier.fillMaxSize().testTag("video_home"), contentPadding = PaddingValues(bottom = 24.dp)) {
                if (state.loading) {
                    item { Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
                } else if (state.series.isEmpty()) {
                    item {
                        StateMessage(stringResource(R.string.video_empty_catalog_title), stringResource(R.string.video_empty_catalog_body), tag = "video_empty_catalog")
                    }
                } else {
                    if (state.continueWatching.isNotEmpty()) {
                        item {
                            SectionTitle(stringResource(R.string.video_continue), Modifier.padding(top = 8.dp, bottom = 8.dp))
                            ContinueRow(state, onOpenLesson)
                        }
                    }
                    item { SectionTitle(stringResource(R.string.video_series), Modifier.padding(top = 20.dp, bottom = 8.dp)) }
                    items(state.series, key = { it.series.id }) { card ->
                        AppCard(
                            Modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.gutter, vertical = 6.dp).testTag("video_series_${card.series.id}"),
                            onClick = { onOpenSeries(card.series.id) },
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Thumbnail(card.series.thumbnail, 0f, false, Modifier.width(128.dp))
                                Column(Modifier.padding(start = 14.dp).weight(1f)) {
                                    Text(card.series.title(), style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(card.series.scholar(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                                    if (card.lessons > 0) {
                                        Text(
                                            if (card.watched > 0) {
                                                stringResource(R.string.video_watched_count, localizedNumber(card.watched), localizedNumber(card.lessons))
                                            } else {
                                                pluralStringResource(R.plurals.video_lesson_count, card.lessons, localizedNumber(card.lessons))
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One lesson in a list: number, picture, title, the surah it is about when that is known. */
@Composable
internal fun LessonRow(lesson: VideoLesson, surahs: List<Surah>, current: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .background(if (current) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.background)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = AppTheme.spacing.gutter, vertical = 10.dp)
            .testTag("video_lesson_${lesson.videoId}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Thumbnail(lesson.thumbnail, lesson.fraction, lesson.watched, Modifier.width(120.dp))
        Column(Modifier.padding(start = 14.dp).weight(1f)) {
            Text(
                stringResource(R.string.video_lesson_number, localizedNumber(lesson.position + 1)),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
            )
            Text(lesson.title, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            lesson.surah?.let { n -> surahs.getOrNull(n - 1) }?.let { surah ->
                Text(
                    stringResource(R.string.video_about_surah, stringResource(DesignR.string.common_surah_name, surah.displayName())),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoSeriesScreen(onBack: () -> Unit, onOpenLesson: (seriesId: String, videoId: String) -> Unit, viewModel: VideoSeriesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val series = state.series
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(series?.title().orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        series?.let { Text(it.scholar(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(DesignR.string.common_back)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = viewModel::refresh, modifier = Modifier.fillMaxSize().padding(padding)) {
            val description = series?.description().orEmpty()
            LazyColumn(Modifier.fillMaxSize().testTag("video_series"), contentPadding = PaddingValues(bottom = 24.dp)) {
                val error = state.error
                when {
                    state.loading && state.lessons.isEmpty() -> item {
                        Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    }
                    // Nothing stored and nothing fetched: say why.
                    state.lessons.isEmpty() && error != null -> item {
                        StateMessage(errorTitle(error), errorBody(error), tag = "video_error_${error.name}") {
                            if (error != VideoError.NOT_SET_UP) Button(onClick = viewModel::refresh, modifier = Modifier.testTag("video_retry")) { Text(stringResource(R.string.video_retry)) }
                        }
                    }
                    state.lessons.isEmpty() -> item {
                        StateMessage(stringResource(R.string.video_empty_series_title), stringResource(R.string.video_empty_series_body), tag = "video_empty_series")
                    }
                    else -> {
                        description.takeIf { it.isNotBlank() }?.let { text ->
                            item {
                                Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter, vertical = 8.dp))
                            }
                        }
                        // The stored list is shown even when it could not be updated.
                        if (error != null) {
                            item {
                                Row(Modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.gutter).testTag("video_offline_note"), verticalAlignment = Alignment.CenterVertically) {
                                    Text(stringResource(R.string.video_offline_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                                    TextButton(onClick = viewModel::refresh) { Text(stringResource(R.string.video_retry)) }
                                }
                            }
                        }
                        item {
                            OutlinedTextField(
                                value = state.query,
                                onValueChange = viewModel::setQuery,
                                singleLine = true,
                                placeholder = { Text(stringResource(R.string.video_search_hint)) },
                                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                                trailingIcon = {
                                    if (state.query.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.setQuery("") }) { Icon(Icons.Outlined.Close, stringResource(R.string.video_search_clear)) }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.gutter, vertical = 8.dp).testTag("video_search"),
                            )
                        }
                        if (state.shown.isEmpty()) {
                            item {
                                Text(
                                    stringResource(R.string.video_no_results), style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(32.dp).testTag("video_no_results"),
                                )
                            }
                        }
                        items(state.shown, key = { it.videoId }) { lesson ->
                            LessonRow(lesson, state.surahs, current = false) { onOpenLesson(lesson.seriesId, lesson.videoId) }
                            Hairline(Modifier.padding(start = AppTheme.spacing.gutter))
                        }
                    }
                }
            }
        }
    }
}
