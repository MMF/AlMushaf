package com.mfouad.almushaf.feature.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.SwipeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.model.AutoScrollSpeed
import com.mfouad.almushaf.core.model.AutoScrollState

/**
 * The small floating control of the automatic scroll: start/pause, and slower/faster with the
 * current level shown. At the end of a surah it offers to carry on into the next one.
 */
@Composable
internal fun AutoScrollControl(
    state: AutoScrollState,
    level: Int,
    nextSurahName: String?,
    onToggle: () -> Unit,
    onLevel: (Int) -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(12.dp), horizontalAlignment = Alignment.End) {
        if (state.enabled && state.atSurahEnd) {
            Button(onClick = onContinue, modifier = Modifier.padding(bottom = 8.dp).testTag("auto_scroll_continue")) {
                Text(
                    if (nextSurahName != null) stringResource(R.string.reader_auto_scroll_continue, nextSurahName)
                    else stringResource(R.string.reader_auto_scroll_continue_plain),
                )
            }
        }
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
            shadowElevation = 2.dp,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // The speed is always in reach, so it can be set before starting as well as while scrolling.
                run {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onLevel(AutoScrollSpeed.slower(level)) }, enabled = level > AutoScrollSpeed.MIN_LEVEL, modifier = Modifier.testTag("auto_scroll_slower")) {
                            Icon(Icons.Filled.Remove, stringResource(R.string.reader_auto_scroll_slower))
                        }
                        val label = stringResource(R.string.reader_auto_scroll_level, localizedNumber(level), localizedNumber(AutoScrollSpeed.MAX_LEVEL))
                        Text(
                            localizedNumber(level),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(min = 28.dp).semantics { contentDescription = label }.testTag("auto_scroll_level"),
                        )
                        IconButton(onClick = { onLevel(AutoScrollSpeed.faster(level)) }, enabled = level < AutoScrollSpeed.MAX_LEVEL, modifier = Modifier.testTag("auto_scroll_faster")) {
                            Icon(Icons.Filled.Add, stringResource(R.string.reader_auto_scroll_faster))
                        }
                    }
                }
                IconButton(onClick = onToggle, modifier = Modifier.testTag("auto_scroll_toggle")) {
                    if (state.enabled) {
                        Icon(Icons.Filled.Pause, stringResource(R.string.reader_auto_scroll_stop))
                    } else {
                        Icon(Icons.Outlined.SwipeUp, stringResource(R.string.reader_auto_scroll_start))
                    }
                }
            }
        }
    }
}
