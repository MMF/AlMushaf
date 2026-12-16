package com.mfouad.almushaf.widget

import com.mfouad.almushaf.core.designsystem.NightColors
import com.mfouad.almushaf.core.designsystem.PaperColors
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.mfouad.almushaf.MainActivity
import com.mfouad.almushaf.R
import com.mfouad.almushaf.core.data.KhatmahRepository
import com.mfouad.almushaf.core.data.MushafRepository
import com.mfouad.almushaf.core.data.QuranRepository
import com.mfouad.almushaf.core.data.ReadingRepository
import com.mfouad.almushaf.core.datastore.UserPreferencesStore
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.DailyAyah
import com.mfouad.almushaf.core.model.QuranText
import com.mfouad.almushaf.core.mushaf.MushafTypefaces
import com.mfouad.almushaf.core.reminders.ReminderLinks
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.time.LocalDate

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun quran(): QuranRepository
    fun reading(): ReadingRepository
    fun khatmat(): KhatmahRepository
    fun mushaf(): MushafRepository
    fun preferences(): UserPreferencesStore
    fun typefaces(): MushafTypefaces
}

private fun entryPoint(context: Context) = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)

/** Widget palette: the app's green and paper, with a night variant. */
// The app's own tokens, by day and by night.
private val Background = ColorProvider(day = PaperColors.background, night = NightColors.surface)
private val Ink = ColorProvider(day = PaperColors.text, night = NightColors.text)
private val Muted = ColorProvider(day = PaperColors.textSecondary, night = NightColors.textSecondary)
private val Accent = ColorProvider(day = PaperColors.primary, night = NightColors.primary)
private val Tile = ColorProvider(day = PaperColors.raised, night = NightColors.raised)
private val OnAccent = ColorProvider(day = PaperColors.onPrimary, night = NightColors.onPrimary)
private val Gold = ColorProvider(day = PaperColors.goldInk, night = NightColors.goldInk)

private fun open(context: Context, destination: String, page: Int? = null): Intent =
    Intent(context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        .putExtra(ReminderLinks.EXTRA_DESTINATION, destination)
        .apply { if (page != null) putExtra(ReminderLinks.EXTRA_PAGE, page) }
        // Distinct data so pending intents of different widgets do not overwrite each other.
        .setData(android.net.Uri.parse("almushaf://open/$destination/${page ?: 0}"))

@Composable
private fun Card(onClick: Intent, content: @Composable ColumnScope.() -> Unit) {
    GlanceTheme {
        Column(
            modifier = GlanceModifier.fillMaxSize().background(Background).cornerRadius(20.dp).padding(16.dp).clickable(actionStartActivity(onClick)),
            verticalAlignment = Alignment.CenterVertically,
        ) { content() }
    }
}

/** Opens the mushaf at the last read page. */
class ContinueReadingWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val ep = entryPoint(context)
        val mushaf = ep.preferences().preferences.first().mushaf
        val last = ep.reading().lastRead(mushaf)
        val surah = last?.let { ep.quran().surah(it.ayah.surah) }
        val arabic = context.resources.configuration.locales[0].language == "ar"
        provideContent {
            Card(open(context, DESTINATION_CONTINUE)) {
                Text(context.getString(R.string.widget_continue_title), style = TextStyle(color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Medium))
                Spacer(GlanceModifier.height(4.dp))
                Text(
                    text = surah?.let { if (arabic) it.nameArabic else it.nameLatin } ?: context.getString(R.string.widget_continue_start),
                    style = TextStyle(color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
                if (last != null) {
                    Text(context.getString(R.string.widget_page, last.page), style = TextStyle(color = Muted, fontSize = 13.sp))
                }
            }
        }
    }
}

/** Progress of the current khatmah and today's portion. */
class WirdWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val status = entryPoint(context).khatmat().current()
        provideContent {
            val portion = status?.portion
            Card(open(context, ReminderLinks.DESTINATION_WIRD, portion?.fromPage)) {
                Text(context.getString(R.string.widget_wird_title), style = TextStyle(color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Medium))
                Spacer(GlanceModifier.height(4.dp))
                Text(
                    text = when {
                        status == null -> context.getString(R.string.widget_wird_none)
                        portion?.fromPage != null && portion.toPage != null -> context.getString(R.string.widget_wird_pages, portion.fromPage, portion.toPage)
                        else -> context.getString(R.string.widget_wird_done)
                    },
                    style = TextStyle(color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold),
                    maxLines = 2,
                )
                if (status != null) {
                    Spacer(GlanceModifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = status.khatmah.fraction,
                        modifier = GlanceModifier.fillMaxWidth().height(4.dp),
                        color = Accent,
                        backgroundColor = ColorProvider(day = PaperColors.primarySoft, night = NightColors.primarySoft),
                    )
                    Spacer(GlanceModifier.height(4.dp))
                    Text(
                        context.getString(R.string.widget_wird_progress, status.khatmah.pagesRead, status.khatmah.totalPages),
                        style = TextStyle(color = Muted, fontSize = 12.sp),
                    )
                }
            }
        }
    }
}

/**
 * An ayah for the day. Glance cannot use custom fonts, so the ayah is drawn into a bitmap with
 * the KFGQPC Hafs font; the text itself comes from the Quran database.
 */
class AyahOfDayWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val ep = entryPoint(context)
        val key = DailyAyah.forDay(LocalDate.now().toEpochDay())
        val ayah = ep.quran().ayah(key)
        val surah = ep.quran().surah(key.surah)
        val night = (context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        val bitmap = ayah?.let { renderAyah(context, QuranText.withoutMarker(it.text), ep.typefaces().unicodeHafs, if (night) 0xFFE6E3DA.toInt() else 0xFF1C1B17.toInt()) }
        val arabic = context.resources.configuration.locales[0].language == "ar"
        provideContent {
            Card(open(context, DESTINATION_AYAH, null).putExtra(EXTRA_SURAH, key.surah).putExtra(EXTRA_AYAH, key.ayah)) {
                Text(context.getString(R.string.widget_ayah_title), style = TextStyle(color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Medium))
                Spacer(GlanceModifier.height(6.dp))
                if (bitmap != null) {
                    Image(
                        provider = ImageProvider(bitmap),
                        contentDescription = ayah.text,
                        modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                    )
                }
                Text(
                    context.getString(R.string.widget_ayah_reference, surah?.let { if (arabic) it.nameArabic else it.nameLatin }.orEmpty(), key.ayah),
                    style = TextStyle(color = Muted, fontSize = 12.sp),
                )
            }
        }
    }

    /** Null when there is no memory for the picture: the widget then names the ayah only. */
    private fun renderAyah(context: Context, text: String, typeface: android.graphics.Typeface, color: Int): Bitmap? {
        // Never wider than the screen: the launcher refuses widgets with pictures larger than it.
        val width = minOf(WIDTH, context.resources.displayMetrics.run { minOf(widthPixels, heightPixels) })
        val unit = width / WIDTH.toFloat()
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = 54f * unit
            this.color = color
        }
        // Long ayat get smaller text so the whole ayah stays visible.
        var layout: StaticLayout
        do {
            layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setLineSpacing(0f, 1.2f)
                .build()
            if (layout.height <= 520 * unit) break
            paint.textSize -= 4f * unit
        } while (paint.textSize > 26f * unit)
        return try {
            Bitmap.createBitmap(width, layout.height.coerceIn(1, width), Bitmap.Config.ARGB_8888).also { layout.draw(Canvas(it)) }
        } catch (_: OutOfMemoryError) {
            null
        }
    }

    private companion object {
        const val WIDTH = 900
    }
}

/** Shortcuts to the places people open most: the mushaf where they stopped, the index, search and recitations. */
class QuickActionsWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            GlanceTheme {
                Row(
                    modifier = GlanceModifier.fillMaxSize().background(Background).cornerRadius(20.dp).padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val actions = listOf(
                        R.string.nav_mushaf to DESTINATION_CONTINUE,
                        R.string.nav_index to DESTINATION_INDEX,
                        R.string.nav_search to DESTINATION_SEARCH,
                        R.string.nav_audio to DESTINATION_AUDIO,
                    )
                    actions.forEachIndexed { index, (label, destination) ->
                        Box(
                            modifier = GlanceModifier.defaultWeight().fillMaxHeight().padding(4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = GlanceModifier.fillMaxSize()
                                    .background(if (index == 0) Accent else Tile)
                                    .cornerRadius(14.dp)
                                    .clickable(actionStartActivity(open(context, destination))),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    context.getString(label),
                                    style = TextStyle(color = if (index == 0) OnAccent else Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Today's date in the Hijri (Umm al-Qura) calendar, with the weekday. Opens the app. */
class HijriDateWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val locale = context.resources.configuration.locales[0]
        // Arabic uses Arabic-Indic digits, as the rest of the app does.
        val base = if (locale.language == "ar") android.icu.util.ULocale("ar@numbers=arab") else android.icu.util.ULocale.forLocale(locale)
        val hijri = base.setKeywordValue("calendar", "islamic-umalqura")
        val now = java.util.Date()
        val weekday = android.icu.text.SimpleDateFormat("EEEE", hijri).format(now)
        val day = android.icu.text.SimpleDateFormat("d", hijri).format(now)
        val monthYear = android.icu.text.SimpleDateFormat("MMMM y G", hijri).format(now)
        provideContent {
            Card(open(context, DESTINATION_HOME)) {
                Text(weekday, style = TextStyle(color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Medium))
                Text(day, style = TextStyle(color = Ink, fontSize = 34.sp, fontWeight = FontWeight.Bold))
                Text(monthYear, style = TextStyle(color = Muted, fontSize = 13.sp), maxLines = 1)
            }
        }
    }
}

const val DESTINATION_HOME = "home"
const val DESTINATION_CAR = "car"
const val DESTINATION_INDEX = "index"
const val DESTINATION_SEARCH = "search"
const val DESTINATION_AUDIO = "audio"
const val DESTINATION_CONTINUE = "continue"
const val DESTINATION_AYAH = "ayah"
const val EXTRA_SURAH = "almushaf.surah"
const val EXTRA_AYAH = "almushaf.ayah"

class QuickActionsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickActionsWidget()
}

class HijriDateWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HijriDateWidget()
}

class ContinueReadingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ContinueReadingWidget()
}

class WirdWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WirdWidget()
}

class AyahOfDayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AyahOfDayWidget()
}

/** Refreshes every widget; called when the reading position or khatmah progress changes. */
suspend fun updateAllWidgets(context: Context) {
    ContinueReadingWidget().updateAll(context)
    WirdWidget().updateAll(context)
    AyahOfDayWidget().updateAll(context)
    HijriDateWidget().updateAll(context)
}
