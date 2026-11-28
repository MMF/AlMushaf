package com.mfouad.almushaf.widget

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
import androidx.glance.layout.Column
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
private val Background = ColorProvider(day = Color(0xFFFBF6EA), night = Color(0xFF1A1E1B))
private val Ink = ColorProvider(day = Color(0xFF1C1B17), night = Color(0xFFE6E3DA))
private val Muted = ColorProvider(day = Color(0xFF746E5F), night = Color(0xFF9AA39C))
private val Accent = ColorProvider(day = Color(0xFF0F4C3A), night = Color(0xFF8FD3B5))
private val Gold = ColorProvider(day = Color(0xFF8A6A2F), night = Color(0xFFD9BC7F))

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
                        backgroundColor = ColorProvider(day = Color(0x220F4C3A), night = Color(0x338FD3B5)),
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
        val bitmap = ayah?.let { renderAyah(QuranText.withoutMarker(it.text), ep.typefaces().unicodeHafs, if (night) 0xFFE6E3DA.toInt() else 0xFF1C1B17.toInt()) }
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

    private fun renderAyah(text: String, typeface: android.graphics.Typeface, color: Int): Bitmap {
        val width = 900
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = 54f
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
            if (layout.height <= 520) break
            paint.textSize -= 4f
        } while (paint.textSize > 26f)
        val bitmap = Bitmap.createBitmap(width, layout.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        layout.draw(Canvas(bitmap))
        return bitmap
    }
}

/**
 * The ayat the daily widget cycles through. This is an editorial selection of references only
 * (short, self-contained ayat of remembrance, mercy and patience); the text always comes from
 * the Quran database. The project owner can change the list freely.
 */
object DailyAyah {
    val keys: List<AyahKey> = listOf(
        AyahKey(2, 152), AyahKey(2, 153), AyahKey(2, 186), AyahKey(2, 201), AyahKey(2, 255), AyahKey(2, 286),
        AyahKey(3, 8), AyahKey(3, 139), AyahKey(3, 173), AyahKey(3, 200), AyahKey(7, 56), AyahKey(8, 2),
        AyahKey(9, 51), AyahKey(11, 88), AyahKey(13, 28), AyahKey(14, 7), AyahKey(16, 97), AyahKey(16, 128),
        AyahKey(17, 9), AyahKey(17, 82), AyahKey(18, 10), AyahKey(20, 114), AyahKey(21, 87), AyahKey(24, 35),
        AyahKey(25, 74), AyahKey(29, 69), AyahKey(33, 41), AyahKey(39, 53), AyahKey(40, 60), AyahKey(49, 13),
        AyahKey(55, 60), AyahKey(57, 4), AyahKey(59, 22), AyahKey(65, 3), AyahKey(67, 2), AyahKey(93, 5),
        AyahKey(94, 5), AyahKey(94, 6), AyahKey(103, 3), AyahKey(112, 1),
    )

    fun forDay(epochDay: Long): AyahKey = keys[(epochDay % keys.size).toInt().let { if (it < 0) it + keys.size else it }]
}

const val DESTINATION_CONTINUE = "continue"
const val DESTINATION_AYAH = "ayah"
const val EXTRA_SURAH = "almushaf.surah"
const val EXTRA_AYAH = "almushaf.ayah"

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
}
