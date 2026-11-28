package com.mfouad.almushaf.feature.memorize

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mfouad.almushaf.core.data.QuizQuestion
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.displayName
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.model.Recall
import com.mfouad.almushaf.core.designsystem.R as DesignR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SessionScaffold(title: String, progress: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(title)
                        if (progress.isNotEmpty()) Text(progress, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(DesignR.string.common_back)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding -> Box(Modifier.fillMaxSize().padding(padding).navigationBarsPadding()) { content() } }
}

@Composable
private fun QuranText(text: String, font: FontFamily, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(
            text = text,
            style = TextStyle(fontFamily = font, fontSize = 26.sp, lineHeight = 52.sp, color = MaterialTheme.colorScheme.onSurface, textAlign = align),
            modifier = modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun Finished(title: String, body: String, onBack: () -> Unit, extra: @Composable () -> Unit = {}) {
    Column(Modifier.fillMaxSize().padding(40.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Filled.CheckCircle, null, tint = AppTheme.extra.gold, modifier = Modifier.size(48.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 16.dp).testTag("session_finished"))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp, bottom = 20.dp))
        extra()
        TextButton(onClick = onBack) { Text(stringResource(DesignR.string.common_done)) }
    }
}

/** Review of passages that are due: recite from memory, uncover, then say how it went. */
@Composable
fun ReviewScreen(onBack: () -> Unit, viewModel: ReviewViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val font = remember { FontFamily(viewModel.quranTypeface) }
    val card = state.current
    SessionScaffold(
        title = stringResource(R.string.memo_review_title),
        progress = if (card != null) stringResource(R.string.memo_session_progress, localizedNumber(state.index + 1), localizedNumber(state.queue.size)) else "",
        onBack = onBack,
    ) {
        when {
            state.loading -> Unit
            card == null -> Finished(
                stringResource(R.string.memo_review_done_title),
                stringResource(R.string.memo_review_done_body, localizedNumber(state.reviewed)),
                onBack,
            )
            else -> Column(Modifier.fillMaxSize()) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = AppTheme.spacing.gutter)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.memo_passage, state.surah?.displayName().orEmpty(), localizedNumber(card.fromAyah), localizedNumber(card.toAyah)),
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.testTag("review_reference"),
                            )
                            Text(
                                stringResource(DesignR.string.common_page, localizedNumber(card.page)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = viewModel::listen) { Icon(Icons.AutoMirrored.Outlined.VolumeUp, stringResource(R.string.memo_listen)) }
                    }
                    if (state.revealed) {
                        QuranText(state.ayat.joinToString(" ") { it.text }, font, Modifier.padding(top = 16.dp).testTag("review_text"))
                    } else {
                        // Only the opening words, as a prompt.
                        val opening = state.ayat.firstOrNull()?.text?.split(' ')?.take(2)?.joinToString(" ").orEmpty()
                        QuranText("$opening …", font, Modifier.padding(top = 16.dp))
                        Text(
                            stringResource(R.string.memo_recite_prompt),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }
                if (!state.revealed) {
                    Button(onClick = viewModel::reveal, modifier = Modifier.fillMaxWidth().padding(AppTheme.spacing.gutter).heightIn(min = 52.dp).testTag("review_reveal")) {
                        Text(stringResource(R.string.memo_reveal))
                    }
                } else {
                    Text(
                        stringResource(R.string.memo_how_was_it),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter),
                    )
                    Row(Modifier.fillMaxWidth().padding(AppTheme.spacing.md), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            Recall.AGAIN to R.string.memo_grade_again,
                            Recall.HARD to R.string.memo_grade_hard,
                            Recall.GOOD to R.string.memo_grade_good,
                            Recall.EASY to R.string.memo_grade_easy,
                        ).forEach { (recall, label) ->
                            FilledTonalButton(
                                onClick = { viewModel.grade(recall) },
                                modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("grade_${recall.name}"),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp),
                            ) { Text(stringResource(label), maxLines = 1) }
                        }
                    }
                }
            }
        }
    }
}

/** Self-test over the passages in the plan: complete the ayah, what comes next, order the ayat. */
@Composable
fun QuizScreen(onBack: () -> Unit, viewModel: QuizViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val font = remember { FontFamily(viewModel.quranTypeface) }
    val q = state.current
    SessionScaffold(
        title = stringResource(R.string.memo_self_test),
        progress = if (q != null) stringResource(R.string.memo_session_progress, localizedNumber(state.index + 1), localizedNumber(state.questions.size)) else "",
        onBack = onBack,
    ) {
        when {
            state.loading -> Unit
            state.questions.isEmpty() -> Finished(stringResource(R.string.memo_quiz_empty_title), stringResource(R.string.memo_quiz_empty_body), onBack)
            q == null -> Finished(
                stringResource(R.string.memo_quiz_done_title),
                stringResource(R.string.memo_quiz_score, localizedNumber(state.correct), localizedNumber(state.questions.size)),
                onBack,
            ) { OutlinedButton(onClick = viewModel::restart, modifier = Modifier.padding(bottom = 8.dp)) { Text(stringResource(R.string.memo_quiz_again)) } }
            else -> {
                val surah = state.surahs.getOrNull(q.key.surah - 1)
                Column(Modifier.fillMaxSize()) {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = AppTheme.spacing.gutter)) {
                        Text(
                            stringResource(
                                when (q) {
                                    is QuizQuestion.CompleteAyah -> R.string.memo_q_complete
                                    is QuizQuestion.WhatComesNext -> R.string.memo_q_next
                                    is QuizQuestion.OrderAyat -> R.string.memo_q_order
                                },
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.testTag("quiz_question"),
                        )
                        Text(
                            stringResource(DesignR.string.common_surah_ayah, surah?.displayName().orEmpty(), localizedNumber(q.key.ayah)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 12.dp),
                        )
                        when (q) {
                            is QuizQuestion.CompleteAyah -> QuranText(
                                if (state.revealed) (q.shown + q.hidden).joinToString(" ") else q.shown.joinToString(" ") + " …",
                                font,
                            )
                            is QuizQuestion.WhatComesNext -> {
                                QuranText(q.prompt, font)
                                if (state.revealed) {
                                    Text(stringResource(R.string.memo_q_answer), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 16.dp))
                                    QuranText(q.answer, font)
                                }
                            }
                            is QuizQuestion.OrderAyat -> q.shuffled.forEach { ayahIndex ->
                                val order = state.picked.indexOf(ayahIndex)
                                val right = state.revealed && order == ayahIndex
                                val wrong = state.revealed && order != ayahIndex
                                val shape = MaterialTheme.shapes.medium
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 5.dp)
                                        .clip(shape)
                                        .background(
                                            when {
                                                right -> MaterialTheme.colorScheme.primaryContainer
                                                wrong -> MaterialTheme.colorScheme.errorContainer
                                                order >= 0 -> MaterialTheme.colorScheme.secondaryContainer
                                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                                            },
                                        )
                                        .border(1.dp, AppTheme.extra.hairline, shape)
                                        .clickable(role = Role.Button) { viewModel.pick(ayahIndex) }
                                        .padding(12.dp)
                                        .testTag("quiz_order_$ayahIndex"),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (order >= 0) {
                                        Text(localizedNumber(order + 1), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(end = 12.dp))
                                    }
                                    Box(Modifier.weight(1f)) { QuranText(q.ayat[ayahIndex], font) }
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(AppTheme.spacing.gutter), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        when {
                            q is QuizQuestion.OrderAyat && state.revealed ->
                                Button(onClick = viewModel::continueAfterOrdering, modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("quiz_continue")) {
                                    Text(stringResource(R.string.memo_q_continue))
                                }
                            q is QuizQuestion.OrderAyat ->
                                OutlinedButton(onClick = viewModel::resetPicks, enabled = state.picked.isNotEmpty(), modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                                    Text(stringResource(R.string.memo_q_reset))
                                }
                            !state.revealed ->
                                Button(onClick = viewModel::reveal, modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("quiz_reveal")) {
                                    Text(stringResource(R.string.memo_reveal))
                                }
                            else -> {
                                OutlinedButton(onClick = { viewModel.answer(false) }, modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("quiz_missed")) {
                                    Text(stringResource(R.string.memo_q_missed))
                                }
                                Button(onClick = { viewModel.answer(true) }, modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("quiz_knew")) {
                                    Text(stringResource(R.string.memo_q_knew))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
