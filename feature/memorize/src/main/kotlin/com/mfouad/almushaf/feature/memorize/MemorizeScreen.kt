package com.mfouad.almushaf.feature.memorize

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mfouad.almushaf.core.designsystem.AppCard
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.Hairline
import com.mfouad.almushaf.core.designsystem.displayName
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.designsystem.R as DesignR

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MemorizeScreen(
    onBack: () -> Unit,
    onStartReview: () -> Unit,
    onStartQuiz: () -> Unit,
    onOpenAyah: (surah: Int, ayah: Int) -> Unit,
    viewModel: MemorizeViewModel = hiltViewModel(),
) {
    val overview by viewModel.overview.collectAsStateWithLifecycle()
    val surahs by viewModel.surahs.collectAsStateWithLifecycle()
    var adding by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.memo_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(DesignR.string.common_back)) }
                },
                actions = {
                    IconButton(onClick = { adding = true }, modifier = Modifier.testTag("memo_add")) {
                        Icon(Icons.Outlined.Add, stringResource(R.string.memo_add_surah))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        val o = overview ?: return@Scaffold
        LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("memorize"), contentPadding = PaddingValues(bottom = 32.dp)) {
            if (o.cards.isEmpty()) {
                item {
                    Column(Modifier.fillMaxWidth().padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.memo_empty_title), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                        Text(
                            stringResource(R.string.memo_empty_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 6.dp, bottom = 16.dp),
                        )
                        Button(onClick = { adding = true }, modifier = Modifier.testTag("memo_add_first")) { Text(stringResource(R.string.memo_add_surah)) }
                    }
                }
                return@LazyColumn
            }
            item(key = "today") {
                AppCard(Modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.gutter, vertical = 8.dp)) {
                    Column(Modifier.padding(AppTheme.spacing.lg)) {
                        Text(
                            if (o.dueToday.isEmpty()) stringResource(R.string.memo_nothing_due)
                            else pluralStringResource(R.plurals.memo_due, o.dueToday.size, localizedNumber(o.dueToday.size)),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.testTag("memo_due"),
                        )
                        Text(
                            stringResource(R.string.memo_due_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onStartReview, enabled = o.dueToday.isNotEmpty(), modifier = Modifier.testTag("memo_review")) {
                                Text(stringResource(R.string.memo_start_review))
                            }
                            OutlinedButton(onClick = onStartQuiz, modifier = Modifier.testTag("memo_quiz")) { Text(stringResource(R.string.memo_self_test)) }
                        }
                    }
                }
            }
            item(key = "surah_title") { Label(stringResource(R.string.memo_progress_surah)) }
            items(o.surahs, key = { "s${it.surah}" }) { p ->
                val surah = surahs.getOrNull(p.surah - 1)
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = AppTheme.spacing.gutter, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(surah?.displayName().orEmpty(), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.memo_solid_of, localizedNumber(p.solidAyat), localizedNumber(p.totalAyat)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LinearProgressIndicator(
                            progress = { p.fraction },
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(4.dp).clip(CircleShape),
                            color = AppTheme.extra.gold,
                            drawStopIndicator = {},
                            gapSize = 0.dp,
                        )
                    }
                    IconButton(onClick = { viewModel.removeSurah(p.surah) }) {
                        Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.memo_remove_surah))
                    }
                }
            }
            item(key = "juz") {
                Label(stringResource(R.string.memo_progress_juz))
                FlowRow(
                    Modifier.padding(horizontal = AppTheme.spacing.gutter),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    o.juzProgress.forEachIndexed { i, fraction ->
                        val label = stringResource(R.string.memo_juz_percent, localizedNumber(i + 1), localizedNumber((fraction * 100).toInt()))
                        Box(
                            Modifier
                                .size(38.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(
                                    // Deeper green the more of the juz is solidly memorised.
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.08f + 0.85f * fraction.coerceIn(0f, 1f)),
                                )
                                .semantics { contentDescription = label },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                localizedNumber(i + 1),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (fraction > 0.5f) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
            if (o.weak.isNotEmpty()) {
                item(key = "weak_title") { Label(stringResource(R.string.memo_weak)) }
                items(o.weak, key = { "w${it.id}" }) { card ->
                    val surah = surahs.getOrNull(card.surah - 1)
                    Column(Modifier.clickable(role = Role.Button) { onOpenAyah(card.surah, card.fromAyah) }) {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = AppTheme.spacing.gutter),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                stringResource(R.string.memo_passage, surah?.displayName().orEmpty(), localizedNumber(card.fromAyah), localizedNumber(card.toAyah)),
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                pluralStringResource(R.plurals.memo_lapses, card.state.lapses, localizedNumber(card.state.lapses)),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Hairline(Modifier.padding(start = AppTheme.spacing.gutter))
                    }
                }
            }
        }
    }

    if (adding) {
        val planned = overview?.surahs?.map { it.surah }?.toSet().orEmpty()
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text(stringResource(R.string.memo_add_surah)) },
            text = {
                LazyColumn(Modifier.heightIn(max = 420.dp).testTag("memo_surah_picker")) {
                    // Shortest surahs first: where memorisation usually begins.
                    items(surahs.filter { it.number !in planned }.sortedByDescending { it.number }, key = { it.number }) { surah ->
                        Text(
                            localizedNumber(surah.number) + "  " + surah.displayName(),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) {
                                    viewModel.addSurah(surah.number)
                                    adding = false
                                }
                                .padding(vertical = 14.dp)
                                .testTag("memo_pick_${surah.number}"),
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { adding = false }) { Text(stringResource(DesignR.string.common_cancel)) } },
        )
    }
}

@Composable
private fun Label(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = AppTheme.spacing.gutter, end = AppTheme.spacing.gutter, top = 20.dp, bottom = 8.dp).semantics { heading() },
    )
}
