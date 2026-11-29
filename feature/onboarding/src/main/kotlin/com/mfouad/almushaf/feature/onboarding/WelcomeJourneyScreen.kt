package com.mfouad.almushaf.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mfouad.almushaf.core.designsystem.AppIcons
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.Medallion
import com.mfouad.almushaf.core.designsystem.Motion
import kotlinx.coroutines.launch

private class JourneyPage(val icon: ImageVector, val title: Int, val body: Int, val points: List<Int>)

/** What the app offers, a page at a time. Every line names something that is in the app today. */
private val Pages = listOf(
    JourneyPage(
        AppIcons.Mushaf, R.string.journey_welcome_title, R.string.journey_welcome_body,
        listOf(R.string.journey_welcome_1, R.string.journey_welcome_2, R.string.journey_welcome_3),
    ),
    JourneyPage(
        AppIcons.Bookmark, R.string.journey_read_title, R.string.journey_read_body,
        listOf(R.string.journey_read_1, R.string.journey_read_2, R.string.journey_read_3),
    ),
    JourneyPage(
        AppIcons.Tafsir, R.string.journey_understand_title, R.string.journey_understand_body,
        listOf(R.string.journey_understand_1, R.string.journey_understand_2, R.string.journey_understand_3),
    ),
    JourneyPage(
        AppIcons.Headphones, R.string.journey_listen_title, R.string.journey_listen_body,
        listOf(R.string.journey_listen_1, R.string.journey_listen_2, R.string.journey_listen_3),
    ),
    JourneyPage(
        AppIcons.Khatmah, R.string.journey_constant_title, R.string.journey_constant_body,
        listOf(R.string.journey_constant_1, R.string.journey_constant_2, R.string.journey_constant_3),
    ),
)

/**
 * The welcome journey. It can be left at any page with "Skip"; the last page's button ends it.
 * Swiping, the button and the system back key all move between pages.
 */
@Composable
fun WelcomeJourneyScreen(onFinish: () -> Unit) {
    val pager = rememberPagerState { Pages.size }
    val scope = rememberCoroutineScope()
    val colors = AppTheme.colors
    val last = pager.currentPage == Pages.lastIndex

    // Back goes to the page before; on the first page it leaves, as Skip does.
    BackHandler {
        if (pager.currentPage > 0) scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } else onFinish()
    }

    Column(
        Modifier.fillMaxSize().background(colors.background).safeDrawingPadding().testTag("journey"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.sm).height(56.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onFinish, modifier = Modifier.heightIn(min = 48.dp).testTag("journey_skip")) {
                Text(stringResource(R.string.journey_skip), color = colors.textSecondary)
            }
        }
        HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth().testTag("journey_pager")) { index ->
            val page = Pages[index]
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AppTheme.spacing.xl)
                    .testTag("journey_page_$index"),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Kept to a reading width on tablets.
                Column(Modifier.widthIn(max = 520.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Medallion(Modifier.padding(top = AppTheme.spacing.lg).size(176.dp).clearAndSetSemantics {}) {
                        Icon(page.icon, null, tint = colors.onHero, modifier = Modifier.size(52.dp))
                    }
                    Text(
                        stringResource(page.title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.text,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = AppTheme.spacing.xl).semantics { heading() },
                    )
                    Text(
                        stringResource(page.body),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = AppTheme.spacing.sm),
                    )
                    Column(
                        Modifier.padding(top = AppTheme.spacing.xl, bottom = AppTheme.spacing.lg).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md),
                    ) {
                        page.points.forEach { point ->
                            Row(verticalAlignment = Alignment.Top) {
                                Box(Modifier.padding(top = 4.dp).size(22.dp).clip(CircleShape).background(colors.primarySoft), contentAlignment = Alignment.Center) {
                                    Icon(AppIcons.Check, null, tint = colors.primary, modifier = Modifier.size(14.dp))
                                }
                                Text(
                                    stringResource(point),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.text,
                                    modifier = Modifier.padding(start = AppTheme.spacing.md),
                                )
                            }
                        }
                    }
                }
            }
        }
        // Where in the journey: a longer mark for the page that is open.
        Row(Modifier.padding(top = AppTheme.spacing.md).clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(Pages.size) { i ->
                val width by animateDpAsState(if (i == pager.currentPage) 24.dp else 8.dp, Motion.spatial(), label = "journeyDot")
                Box(
                    Modifier.size(width = width, height = 8.dp).clip(CircleShape)
                        .background(if (i == pager.currentPage) colors.primary else colors.divider),
                )
            }
        }
        Button(
            onClick = { if (last) onFinish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
            modifier = Modifier
                .padding(horizontal = AppTheme.spacing.xl, vertical = AppTheme.spacing.xl)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("journey_next"),
        ) {
            Text(stringResource(if (last) R.string.journey_start else R.string.onboarding_next))
        }
    }
}
