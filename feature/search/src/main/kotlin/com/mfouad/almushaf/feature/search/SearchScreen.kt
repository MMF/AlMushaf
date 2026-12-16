package com.mfouad.almushaf.feature.search

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.ui.platform.LocalConfiguration
import com.mfouad.almushaf.core.designsystem.AppIcons
import com.mfouad.almushaf.core.designsystem.AppFilterChip
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mfouad.almushaf.core.data.SearchHit
import com.mfouad.almushaf.core.data.SearchMode
import com.mfouad.almushaf.core.designsystem.isArabicUi
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.Hairline
import com.mfouad.almushaf.core.designsystem.displayName
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.model.Surah
import com.mfouad.almushaf.core.designsystem.R as DesignR

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    onOpenAyah: (surah: Int, ayah: Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current
    val quranFont = remember { FontFamily(viewModel.quranTypeface) }

    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let(viewModel::setQuery)
        }
    }
    val voicePrompt = stringResource(R.string.search_voice_prompt)
    val open: (Int, Int) -> Unit = { surah, ayah ->
        viewModel.rememberQuery()
        focus.clearFocus()
        onOpenAyah(surah, ayah)
    }

    // On a phone held sideways the keyboard leaves room for little more than the field: while
    // typing there, the filters make way for the results and return when the keyboard closes.
    val cramped = WindowInsets.isImeVisible && LocalConfiguration.current.screenHeightDp < 480 && state.query.isNotEmpty()

    // The results end at the keyboard, not behind it.
    Column(
        modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Top))
            .imePadding().testTag("search"),
    ) {
        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::setQuery,
            placeholder = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(AppIcons.Search, null) },
            trailingIcon = {
                Row {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setQuery("") }) { Icon(AppIcons.Close, stringResource(R.string.search_clear)) }
                    }
                    IconButton(
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar")
                                .putExtra(RecognizerIntent.EXTRA_PROMPT, voicePrompt)
                            try {
                                voice.launch(intent)
                            } catch (_: ActivityNotFoundException) {
                                // No speech recogniser on this device: typing still works.
                            }
                        },
                        modifier = Modifier.testTag("search_voice"),
                    ) { Icon(AppIcons.Mic, stringResource(R.string.search_voice)) }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.extraLarge,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                viewModel.rememberQuery()
                focus.clearFocus()
            }),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = AppTheme.spacing.lg, end = AppTheme.spacing.lg, top = if (cramped) 0.dp else AppTheme.spacing.lg, bottom = if (cramped) 0.dp else AppTheme.spacing.sm)
                .testTag("search_field"),
        )
        if (!cramped) Filters(state, viewModel)

        val results = state.results
        val textHits = state.textHits
        when {
            textHits != null -> LazyColumn(Modifier.fillMaxSize().testTag("search_text_results"), contentPadding = PaddingValues(bottom = 24.dp)) {
                item(key = "count") {
                    Text(
                        text = if (textHits.isEmpty()) {
                            stringResource(R.string.search_text_none)
                        } else {
                            pluralStringResource(R.plurals.search_result_count, textHits.size, localizedNumber(textHits.size))
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter, vertical = 10.dp).semantics { heading() },
                    )
                }
                items(textHits, key = { it.pack.id + "/" + it.ayahId }) { hit ->
                    val surah = state.surahs.getOrNull(hit.key.surah - 1)
                    Column(Modifier.clickable(role = Role.Button) { open(hit.key.surah, hit.key.ayah) }.testTag("text_result_${hit.ayahId}")) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.gutter, vertical = 12.dp)) {
                            Text(
                                stringResource(DesignR.string.common_surah_ayah, surah?.displayName().orEmpty(), localizedNumber(hit.key.ayah)) +
                                    "  ·  " + (if (isArabicUi()) hit.pack.nameAr else hit.pack.nameEn),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            CompositionLocalProvider(
                                LocalLayoutDirection provides if (hit.pack.language == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr,
                            ) {
                                Text(hit.snippet, style = MaterialTheme.typography.bodyMedium, maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                            }
                        }
                        Hairline()
                    }
                }
            }
            results == null -> History(history, onPick = viewModel::setQuery, onForget = { viewModel.forget(it) }, onClear = { viewModel.clearHistory() })
            else -> LazyColumn(Modifier.fillMaxSize().testTag("search_results"), contentPadding = PaddingValues(bottom = 24.dp)) {
                results.reference?.let { key ->
                    val surah = state.surahs.getOrNull(key.surah - 1)
                    item(key = "reference") {
                        Shortcut(
                            icon = { Icon(AppIcons.Jump, null, tint = MaterialTheme.colorScheme.primary) },
                            title = stringResource(DesignR.string.common_surah_ayah, surah?.displayName().orEmpty(), localizedNumber(key.ayah)),
                            subtitle = stringResource(R.string.search_go_to),
                            tag = "search_reference",
                        ) { open(key.surah, key.ayah) }
                    }
                }
                items(results.surahs, key = { "s${it.number}" }) { surah ->
                    Shortcut(
                        icon = { Icon(AppIcons.Mushaf, null, tint = MaterialTheme.colorScheme.primary) },
                        title = stringResource(DesignR.string.common_surah_name, surah.displayName()),
                        subtitle = pluralStringResource(DesignR.plurals.common_ayah_count, surah.ayahCount, localizedNumber(surah.ayahCount)),
                        tag = "search_surah_${surah.number}",
                    ) { open(surah.number, 0) }
                }
                item(key = "count") {
                    Text(
                        text = if (results.total == 0) {
                            stringResource(R.string.search_no_results, results.query)
                        } else {
                            pluralStringResource(R.plurals.search_result_count, results.total, localizedNumber(results.total)) +
                                if (results.total > results.hits.size) "  ·  " + stringResource(R.string.search_showing_first, localizedNumber(results.hits.size)) else ""
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(horizontal = AppTheme.spacing.gutter, vertical = 10.dp)
                            .semantics { heading() }
                            .testTag("search_count"),
                    )
                }
                items(results.hits, key = { it.ayahId }) { hit ->
                    ResultRow(hit, state.surahs.getOrNull(hit.key.surah - 1), state.pages[hit.ayahId], quranFont) { open(hit.key.surah, hit.key.ayah) }
                }
            }
        }
    }
}

@Composable
private fun Filters(state: SearchUiState, viewModel: SearchViewModel) {
    var surahMenu by remember { mutableStateOf(false) }
    var juzMenu by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = AppTheme.spacing.lg),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SearchScope.entries.forEach { scope ->
            AppFilterChip(
                selected = state.scope == scope,
                onClick = { viewModel.setScope(scope) },
                label = {
                    Text(
                        stringResource(
                            when (scope) {
                                SearchScope.QURAN -> R.string.search_scope_quran
                                SearchScope.TRANSLATIONS -> R.string.search_scope_translations
                                SearchScope.TAFSIR -> R.string.search_scope_tafsir
                            },
                        ),
                    )
                },
                modifier = Modifier.testTag("scope_${scope.name}"),
            )
        }
    }
    if (state.scope != SearchScope.QURAN) {
        Text(
            stringResource(R.string.search_scope_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter, vertical = 6.dp),
        )
        return
    }
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = AppTheme.spacing.lg),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SearchMode.entries.forEach { mode ->
            AppFilterChip(
                selected = state.mode == mode,
                onClick = { viewModel.setMode(mode) },
                label = {
                    Text(
                        stringResource(
                            when (mode) {
                                SearchMode.TEXT -> R.string.search_mode_text
                                SearchMode.ROOT -> R.string.search_mode_root
                                SearchMode.LEMMA -> R.string.search_mode_lemma
                            },
                        ),
                    )
                },
                modifier = Modifier.testTag("mode_${mode.name}"),
            )
        }
        Box {
            val selected = state.surahs.getOrNull(state.filter.surah - 1)
            AppFilterChip(
                selected = selected != null,
                onClick = { if (selected != null) viewModel.setFilter(state.filter.copy(surah = 0)) else surahMenu = true },
                label = { Text(selected?.displayName() ?: stringResource(R.string.search_filter_surah)) },
                modifier = Modifier.testTag("filter_surah"),
            )
            DropdownMenu(expanded = surahMenu, onDismissRequest = { surahMenu = false }, modifier = Modifier.heightIn(max = 420.dp)) {
                state.surahs.forEach { s ->
                    DropdownMenuItem(
                        text = { Text(localizedNumber(s.number) + "  " + s.displayName()) },
                        onClick = {
                            viewModel.setFilter(state.filter.copy(surah = s.number, juz = 0))
                            surahMenu = false
                        },
                        modifier = Modifier.testTag("filter_surah_${s.number}"),
                    )
                }
            }
        }
        Box {
            AppFilterChip(
                selected = state.filter.juz > 0,
                onClick = { if (state.filter.juz > 0) viewModel.setFilter(state.filter.copy(juz = 0)) else juzMenu = true },
                label = {
                    Text(
                        if (state.filter.juz > 0) stringResource(DesignR.string.common_juz, localizedNumber(state.filter.juz))
                        else stringResource(R.string.search_filter_juz),
                    )
                },
                modifier = Modifier.testTag("filter_juz"),
            )
            DropdownMenu(expanded = juzMenu, onDismissRequest = { juzMenu = false }, modifier = Modifier.heightIn(max = 420.dp)) {
                (1..30).forEach { j ->
                    DropdownMenuItem(
                        text = { Text(stringResource(DesignR.string.common_juz, localizedNumber(j))) },
                        onClick = {
                            viewModel.setFilter(state.filter.copy(juz = j, surah = 0))
                            juzMenu = false
                        },
                    )
                }
            }
        }
        if (state.mode == SearchMode.TEXT) AppFilterChip(
            selected = state.filter.exactPhrase,
            onClick = { viewModel.setFilter(state.filter.copy(exactPhrase = !state.filter.exactPhrase)) },
            label = { Text(stringResource(R.string.search_filter_exact)) },
            modifier = Modifier.testTag("filter_exact"),
        )
    }
}

@Composable
private fun History(history: List<String>, onPick: (String) -> Unit, onForget: (String) -> Unit, onClear: () -> Unit) {
    if (history.isEmpty()) {
        Column(Modifier.fillMaxSize().padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(AppIcons.Search, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(R.string.search_empty_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
            Text(
                stringResource(R.string.search_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize().testTag("search_history")) {
        item {
            Row(Modifier.fillMaxWidth().padding(start = AppTheme.spacing.gutter, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.search_recent),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                TextButton(onClick = onClear) { Text(stringResource(R.string.search_clear_history)) }
            }
        }
        items(history, key = { it }) { q ->
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button) { onPick(q) }.heightIn(min = 56.dp).padding(start = AppTheme.spacing.gutter, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(AppIcons.History, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(q, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f).padding(horizontal = 14.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                IconButton(onClick = { onForget(q) }) { Icon(AppIcons.Close, stringResource(R.string.search_remove_recent)) }
            }
        }
    }
}

@Composable
private fun Shortcut(icon: @Composable () -> Unit, title: String, subtitle: String, tag: String, onClick: () -> Unit) {
    Column(Modifier.clickable(role = Role.Button, onClick = onClick).testTag(tag)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = AppTheme.spacing.gutter, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon()
            Column(Modifier.padding(horizontal = 14.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Hairline(Modifier.padding(start = 58.dp))
    }
}

@Composable
private fun ResultRow(hit: SearchHit, surah: Surah?, page: Int?, quranFont: FontFamily, onClick: () -> Unit) {
    val highlight = MaterialTheme.colorScheme.secondaryContainer
    val text = remember(hit, highlight) {
        buildAnnotatedString {
            hit.words.forEachIndexed { i, word ->
                if (i > 0) append(' ')
                if (i in hit.matched) withStyle(SpanStyle(background = highlight)) { append(word) } else append(word)
            }
        }
    }
    Column(Modifier.clickable(role = Role.Button, onClick = onClick).testTag("result_${hit.key.surah}_${hit.key.ayah}")) {
        Column(Modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.gutter, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(DesignR.string.common_surah_ayah, surah?.displayName().orEmpty(), localizedNumber(hit.key.ayah)),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                if (page != null) {
                    Text(
                        stringResource(DesignR.string.common_page, localizedNumber(page)),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = text,
                    style = TextStyle(fontFamily = quranFont, fontSize = 21.sp, lineHeight = 40.sp, color = MaterialTheme.colorScheme.onSurface),
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )
            }
        }
        Hairline()
    }
}
