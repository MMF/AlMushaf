package com.mfouad.almushaf.feature.index

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NearMe
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mfouad.almushaf.core.designsystem.AppTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IndexScreen(
    initialTab: Int,
    openJump: Boolean,
    onOpenPage: (Int) -> Unit,
    onOpenAyah: (surah: Int, ayah: Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: IndexViewModel = hiltViewModel(),
) {
    val data by viewModel.data.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val tabs = IndexTab.entries
    val pagerState = rememberPagerState(initialPage = initialTab.coerceIn(0, tabs.lastIndex)) { tabs.size }
    val scope = rememberCoroutineScope()
    var showJump by rememberSaveable { mutableStateOf(openJump) }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(stringResource(R.string.index_title)) },
                    actions = {
                        IconButton(onClick = { showJump = true }, modifier = Modifier.testTag("index_jump")) {
                            Icon(Icons.Outlined.NearMe, stringResource(R.string.index_jump))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                )
                PrimaryScrollableTabRow(
                    selectedTabIndex = pagerState.currentPage,
                    containerColor = MaterialTheme.colorScheme.background,
                    edgePadding = AppTheme.spacing.md,
                    divider = { com.mfouad.almushaf.core.designsystem.Hairline() },
                ) {
                    tabs.forEachIndexed { i, tab ->
                        Tab(
                            selected = pagerState.currentPage == i,
                            onClick = { scope.launch { pagerState.animateScrollToPage(i) } },
                            text = { Text(stringResource(tab.titleRes()), maxLines = 1) },
                            modifier = Modifier.testTag("index_tab_${tab.name}"),
                        )
                    }
                }
            }
        },
    ) { padding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize().padding(padding),
            beyondViewportPageCount = 0,
        ) { page ->
            when (tabs[page]) {
                IndexTab.SURAHS -> SurahList(data.surahs, viewModel.surahNameTypeface, onOpenPage = { onOpenAyah(it.surah.number, 0) })
                IndexTab.JUZ -> JuzList(data.juzs, viewModel.quranTypeface) { onOpenAyah(it.surah.number, it.ayah) }
                IndexTab.QUARTERS -> QuarterList(data.quarters, viewModel.quranTypeface) { onOpenAyah(it.surah.number, it.ayah) }
                IndexTab.PAGES -> PageGrid(data.pages, onOpenPage)
                IndexTab.SAJDAS -> SajdaList(data.sajdas) { onOpenAyah(it.surah.number, it.ayah) }
                IndexTab.BOOKMARKS -> BookmarksTab(bookmarks, viewModel, onOpenPage, onOpenAyah)
            }
        }
    }

    if (showJump) {
        JumpDialog(
            pageCount = data.pageCount,
            surahCount = data.surahs.size,
            resolve = viewModel::resolve,
            onDismiss = { showJump = false },
            onPage = {
                showJump = false
                onOpenPage(it)
            },
            onAyah = { key ->
                showJump = false
                onOpenAyah(key.surah, key.ayah)
            },
        )
    }
}

internal fun IndexTab.titleRes(): Int = when (this) {
    IndexTab.SURAHS -> R.string.index_tab_surahs
    IndexTab.JUZ -> R.string.index_tab_juz
    IndexTab.QUARTERS -> R.string.index_tab_quarters
    IndexTab.PAGES -> R.string.index_tab_pages
    IndexTab.SAJDAS -> R.string.index_tab_sajdas
    IndexTab.BOOKMARKS -> R.string.index_tab_bookmarks
}
