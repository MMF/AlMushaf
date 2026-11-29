package com.mfouad.almushaf

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mfouad.almushaf.core.designsystem.AlMushafTheme
import com.mfouad.almushaf.core.designsystem.AppCard
import com.mfouad.almushaf.core.designsystem.AppIcons
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.IconDisc
import com.mfouad.almushaf.core.designsystem.Medallion
import com.mfouad.almushaf.core.designsystem.OrnamentDivider
import com.mfouad.almushaf.core.designsystem.PlayPauseIcon
import com.mfouad.almushaf.core.designsystem.ProgressLine
import com.mfouad.almushaf.core.designsystem.ProgressRing
import com.mfouad.almushaf.core.designsystem.SectionTitle
import com.mfouad.almushaf.core.designsystem.StarBadge
import com.mfouad.almushaf.core.designsystem.geometricPattern
import com.mfouad.almushaf.core.designsystem.illuminatedBorder
import com.mfouad.almushaf.core.model.ThemeMode
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Draws the design system itself (colours, type, icons, ornaments, components) in Paper and
 * Night, for review. Recorded on request like [RedesignCaptures].
 */
@RunWith(AndroidJUnit4::class)
class DesignSpecimenCaptures {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Before fun onlyOnRequest() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("captures") == "true")
    }

    @Test fun specimens() {
        var theme = ThemeMode.LIGHT
        var sheet = 0
        val state = androidx.compose.runtime.mutableStateOf(theme to sheet)
        rule.setContent {
            val (mode, page) = state.value
            AlMushafTheme(mode) {
                Box(Modifier.fillMaxSize().background(AppTheme.colors.background).padding(top = 28.dp)) {
                    when (page) {
                        0 -> ColourAndType()
                        else -> IconsOrnamentsComponents()
                    }
                }
            }
        }
        for ((mode, name) in listOf(ThemeMode.LIGHT to "paper", ThemeMode.DARK to "night")) {
            for ((page, part) in listOf(0 to "colour_type", 1 to "icons_ornament")) {
                theme = mode
                sheet = page
                state.value = theme to sheet
                rule.waitForIdle()
                save(rule.onRoot().captureToImage().asAndroidBitmap(), "redesign_system_${part}_$name")
            }
        }
    }

    private fun save(bitmap: Bitmap, name: String) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val dir = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")?.let(::File)
            ?: File(instrumentation.targetContext.getExternalFilesDir(null), "screenshots")
        dir.mkdirs()
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}

@Composable
private fun Swatch(name: String, color: Color, on: Color) {
    Column(Modifier.width(84.dp)) {
        Box(
            Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(10.dp)).background(color)
                .border(1.dp, AppTheme.colors.divider, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) { Text("Aa ع", style = MaterialTheme.typography.labelLarge, color = on) }
        Text(name, style = MaterialTheme.typography.labelSmall, color = AppTheme.colors.textSecondary, maxLines = 1)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColourAndType() {
    val c = AppTheme.colors
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle("Colour", Modifier.padding(horizontal = 0.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Swatch("background", c.background, c.text)
            Swatch("surface", c.surface, c.text)
            Swatch("raised", c.raised, c.text)
            Swatch("divider", c.divider, c.text)
            Swatch("primary", c.primary, c.onPrimary)
            Swatch("primaryDark", c.primaryDark, c.onPrimary)
            Swatch("primarySoft", c.primarySoft, c.text)
            Swatch("hero", c.heroBottom, c.onHero)
            Swatch("gold", c.gold, c.text)
            Swatch("goldSoft", c.goldSoft, c.text)
            Swatch("goldInk on surface", c.surface, c.goldInk)
            Swatch("secondary text", c.surface, c.textSecondary)
        }
        SectionTitle("Type", Modifier.padding(top = 6.dp))
        val t = MaterialTheme.typography
        val samples: List<Triple<String, TextStyle, String>> = listOf(
            Triple("displaySmall 32", t.displaySmall, "سورة البقرة  Al-Baqarah"),
            Triple("headlineLarge 28", t.headlineLarge, "الفهرس  Index"),
            Triple("headlineMedium 24", t.headlineMedium, "ورد اليوم  Today’s wird"),
            Triple("titleLarge 19", t.titleLarge, "علوم التجويد  Tajweed"),
            Triple("titleMedium 16", t.titleMedium, "متابعة القراءة  Continue reading"),
            Triple("bodyLarge 16", t.bodyLarge, "تُحمَّل الصفحات أثناء القراءة. Pages download as you read."),
            Triple("bodyMedium 14", t.bodyMedium, "من الصفحة ٥ إلى ٢٤  ·  Pages 5 to 24"),
            Triple("bodySmall 12", t.bodySmall, "مكية · ٧ آيات  ·  Makki · 7 ayat"),
            Triple("labelLarge 14", t.labelLarge, "افتح حيث توقفت  Open where you stopped"),
        )
        samples.forEach { (name, style, text) ->
            Column {
                Text(name, style = t.labelSmall, color = c.goldInk)
                Text(text, style = style, color = c.text, maxLines = 1)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IconsOrnamentsComponents() {
    val c = AppTheme.colors
    val icons: List<Pair<String, ImageVector>> = listOf(
        "Home" to AppIcons.Home, "Index" to AppIcons.Index, "Mushaf" to AppIcons.Mushaf, "Search" to AppIcons.Search,
        "Settings" to AppIcons.Settings, "Juz" to AppIcons.Juz, "Hizb" to AppIcons.Hizb, "Khatmah" to AppIcons.Khatmah,
        "Tajweed" to AppIcons.Tajweed, "Tafsir" to AppIcons.Tafsir, "Bookmark" to AppIcons.Bookmark, "Marked" to AppIcons.BookmarkFilled,
        "Memorize" to AppIcons.Memorize, "Jump" to AppIcons.Jump, "Listen" to AppIcons.Headphones, "Previous" to AppIcons.SkipPrevious,
        "Next" to AppIcons.SkipNext, "Repeat" to AppIcons.Repeat, "Speed" to AppIcons.Speed, "Sleep" to AppIcons.Sleep,
        "Stop" to AppIcons.Stop, "Forward" to AppIcons.ArrowForward, "Back" to AppIcons.ArrowBack, "Down" to AppIcons.ChevronDown,
        "Chevron" to AppIcons.ChevronForward, "Close" to AppIcons.Close, "Check" to AppIcons.Check, "History" to AppIcons.History,
        "Download" to AppIcons.Download, "Streak" to AppIcons.Streak,
    )
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle("Icons", Modifier.padding(horizontal = 0.dp))
        // Shown left to right so the directional ones are seen as drawn.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                icons.forEach { (name, icon) ->
                    Column(Modifier.width(62.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(icon, null, tint = c.text, modifier = Modifier.size(28.dp))
                        Text(name, style = MaterialTheme.typography.labelSmall, color = c.textSecondary, maxLines = 1)
                    }
                }
                Column(Modifier.width(62.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    PlayPauseIcon(playing = false, tint = c.text)
                    Text("Play", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                }
                Column(Modifier.width(62.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    PlayPauseIcon(playing = true, tint = c.text)
                    Text("Pause", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                }
            }
        }
        SectionTitle("Ornament", Modifier.padding(top = 4.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StarBadge("١")
            StarBadge("114")
            StarBadge("٣٠", emphasized = true, size = 52.dp)
            Medallion(Modifier.size(96.dp))
            Box(
                Modifier.weight(1f).height(96.dp).clip(RoundedCornerShape(20.dp))
                    .background(Brush.verticalGradient(listOf(c.heroTop, c.heroBottom)))
                    .geometricPattern(c.heroGold.copy(alpha = 0.16f)),
            )
        }
        OrnamentDivider()
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.surface).illuminatedBorder(20.dp, c.gold).padding(18.dp),
            contentAlignment = Alignment.Center,
        ) { Text("Illuminated border", style = MaterialTheme.typography.titleSmall, color = c.goldInk) }
        SectionTitle("Components", Modifier.padding(top = 4.dp))
        AppCard(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                ProgressRing(progress = 0.62f, size = 56.dp, stroke = 5.dp) {
                    Text("٥", style = MaterialTheme.typography.titleMedium, color = c.text)
                }
                Column(Modifier.weight(1f)) {
                    Text("AppCard · ProgressRing", style = MaterialTheme.typography.titleMedium, color = c.text)
                    Text("A hairline instead of a shadow", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                    ProgressLine(0.3f, Modifier.padding(top = 8.dp))
                }
                IconDisc(AppIcons.Khatmah)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("0.75×" to false, "1×" to true, "1.25×" to false).forEach { (label, selected) ->
                Box(
                    Modifier.height(38.dp).clip(CircleShape).background(if (selected) c.primary else c.raised).padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) c.onPrimary else c.text) }
            }
        }
    }
}
