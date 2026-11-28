package com.mfouad.almushaf.feature.reader

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.Hairline
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.model.ReaderMode
import kotlin.math.roundToInt
import com.mfouad.almushaf.core.designsystem.R as DesignR

@Composable
internal fun ReaderTopBar(
    title: String,
    subtitle: String,
    bookmarked: Boolean,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onAppearance: () -> Unit,
    castButton: @Composable () -> Unit = {},
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.97f), modifier = Modifier.testTag("reader_top_bar")) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
                    .height(64.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(DesignR.string.common_back))
                }
                Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                castButton()
                IconButton(onClick = onToggleBookmark, modifier = Modifier.testTag("reader_bookmark_page")) {
                    if (bookmarked) {
                        Icon(Icons.Filled.Bookmark, stringResource(R.string.reader_remove_page_bookmark), tint = AppTheme.extra.gold)
                    } else {
                        Icon(Icons.Outlined.BookmarkBorder, stringResource(R.string.reader_bookmark_page))
                    }
                }
                IconButton(onClick = onAppearance, modifier = Modifier.testTag("reader_appearance")) {
                    Icon(Icons.Outlined.Palette, stringResource(R.string.reader_appearance))
                }
            }
            Hairline()
        }
    }
}

@Composable
internal fun ReaderBottomBar(
    page: Int,
    pageCount: Int,
    readerMode: ReaderMode,
    onPageSelected: (Int) -> Unit,
    onOpenIndex: () -> Unit,
    onToggleMode: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.97f), modifier = Modifier.testTag("reader_bottom_bar")) {
        Column {
            Hairline()
            Column(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.displayCutout))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                var dragging by remember { mutableFloatStateOf(-1f) }
                val shown = if (dragging >= 0f) dragging.roundToInt() else page
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val pageLabel = stringResource(DesignR.string.common_page, localizedNumber(shown))
                    // The slider follows the mushaf: page 1 on the right.
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Slider(
                            value = shown.toFloat(),
                            onValueChange = { dragging = it },
                            onValueChangeFinished = {
                                if (dragging >= 0f) onPageSelected(dragging.roundToInt().coerceIn(1, pageCount))
                                dragging = -1f
                            },
                            valueRange = 1f..pageCount.toFloat(),
                            modifier = Modifier.weight(1f).testTag("reader_page_slider").semantics { contentDescription = pageLabel },
                        )
                    }
                    Text(
                        text = localizedNumber(shown),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(start = 12.dp),
                    )
                }
                Row(Modifier.fillMaxWidth()) {
                    TextButton(onClick = onOpenIndex, modifier = Modifier.weight(1f).testTag("reader_open_index")) {
                        Icon(Icons.Outlined.FormatListNumbered, null)
                        Text(stringResource(R.string.reader_index), Modifier.padding(start = 8.dp))
                    }
                    TextButton(onClick = onToggleMode, modifier = Modifier.weight(1f).testTag("reader_toggle_mode")) {
                        if (readerMode == ReaderMode.PAGE) {
                            Icon(Icons.AutoMirrored.Outlined.ViewList, null)
                            Text(stringResource(R.string.reader_mode_list), Modifier.padding(start = 8.dp))
                        } else {
                            Icon(Icons.AutoMirrored.Outlined.MenuBook, null)
                            Text(stringResource(R.string.reader_mode_page), Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }
        }
    }
}
