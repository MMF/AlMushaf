package com.mfouad.almushaf

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mfouad.almushaf.core.designsystem.AppCard
import com.mfouad.almushaf.core.designsystem.AppIcons
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.ScreenHeader
import com.mfouad.almushaf.core.designsystem.starPath
import kotlinx.serialization.Serializable

/** The tools: what the app offers besides reading, as a grid of tiles. A section of the bar. */
@Serializable
data object ToolsRoute

enum class Tool(val label: Int, val icon: ImageVector, val tag: String) {
    SEARCH(R.string.tool_search, AppIcons.Search, "tool_search"),
    MEMORIZE(R.string.tool_memorize, AppIcons.Memorize, "tool_memorize"),
    PAGE_TEST(R.string.tool_page_test, AppIcons.CheckCircle, "tool_page_test"),
    RECITATIONS(R.string.tool_recitations, AppIcons.Headphones, "tool_recitations"),
    LISTEN(R.string.tool_listen, AppIcons.Repeat, "tool_listen"),
    KHATMAT(R.string.tool_khatmat, AppIcons.Khatmah, "tool_khatmat"),
    STATS(R.string.tool_stats, AppIcons.Stats, "tool_stats"),
    TAJWEED(R.string.tool_tajweed, AppIcons.Tajweed, "tool_tajweed"),
    REMINDERS(R.string.tool_reminders, AppIcons.Bell, "tool_reminders"),
    SHARE_APP(R.string.tool_share_app, AppIcons.Share, "tool_share_app"),
}

@Composable
fun ToolsScreen(onOpen: (Tool) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().testTag("tools")) {
        ScreenHeader(title = stringResource(R.string.nav_tools))
        LazyVerticalGrid(
            // Three across on a phone, more where there is room.
            columns = GridCells.Adaptive(minSize = 104.dp),
            contentPadding = PaddingValues(horizontal = AppTheme.spacing.gutter, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(Tool.entries, key = { it.tag }) { tool -> ToolTile(tool, onClick = { onOpen(tool) }) }
        }
    }
}

/** One tool: its icon on a small medallion in the colours of the home screen, its name under it. */
@Composable
private fun ToolTile(tool: Tool, onClick: () -> Unit) {
    AppCard(onClick = onClick, modifier = Modifier.fillMaxWidth().semantics { role = Role.Button }.testTag(tool.tag)) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ToolMedallion(tool.icon)
            Text(
                stringResource(tool.label),
                style = MaterialTheme.typography.titleSmall,
                color = AppTheme.colors.text,
                textAlign = TextAlign.Center,
                minLines = 2,
                maxLines = 2,
            )
        }
    }
}

/** A round brown field with a gold rim and a faint eight-point star behind the icon. */
@Composable
private fun ToolMedallion(icon: ImageVector) {
    val colors = AppTheme.colors
    Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val centre = Offset(size.width / 2, size.height / 2)
            val radius = size.minDimension / 2
            drawCircle(Brush.verticalGradient(listOf(colors.heroTop, colors.heroBottom)), radius, centre)
            drawCircle(colors.heroGold.copy(alpha = 0.9f), radius - 0.75.dp.toPx(), centre, style = Stroke(1.5.dp.toPx()))
            drawCircle(colors.heroGold.copy(alpha = 0.35f), radius * 0.86f, centre, style = Stroke(0.75.dp.toPx()))
            drawPath(starPath(centre, radius * 0.8f), colors.heroGold.copy(alpha = 0.22f), style = Stroke(0.75.dp.toPx()))
        }
        Icon(icon, null, tint = colors.onHero, modifier = Modifier.size(24.dp))
    }
}

/** Where the app is in the store: what "Share the app" sends. */
/** The app's Play Store page, from the installed application id (com.Quran.Tajweed), never a written-out copy of it. */
fun storeAddress(context: android.content.Context): String =
    "https://play.google.com/store/apps/details?id=${context.packageName}"

/** Opens the system's share sheet with a line about the app and its address in the store. */
fun shareApp(context: android.content.Context) {
    val send = android.content.Intent(android.content.Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(android.content.Intent.EXTRA_TEXT, context.getString(R.string.share_app_text, storeAddress(context)))
    context.startActivity(android.content.Intent.createChooser(send, context.getString(R.string.tool_share_app)))
}
