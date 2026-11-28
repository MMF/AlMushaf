package com.mfouad.almushaf.core.audio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.mfouad.almushaf.core.data.AppScope
import com.mfouad.almushaf.core.data.PlanRepository
import com.mfouad.almushaf.core.data.QuranRepository
import com.mfouad.almushaf.core.database.user.AudioDownloadDao
import com.mfouad.almushaf.core.datastore.UserPreferencesStore
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.PlanSegment
import com.mfouad.almushaf.core.model.SurahNameMatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/** One entry of the listening library: a folder to open or something to play. */
data class LibraryNode(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val playable: Boolean = false,
    val browsable: Boolean = false,
    /** Surah whose picture stands for this entry, when it has one. */
    val surah: Int? = null,
    val reciterId: Int? = null,
    /** Shown for information only (for example "no connection"). */
    val notice: Boolean = false,
)

/**
 * The listening library as a tree: continue listening, ready-made plans, surahs, juz,
 * reciters, downloads. Android Auto draws its screens from this tree, and car mode on the
 * phone shows the same lists, so there is one definition of both. Lists are kept short:
 * the 114 surahs come in groups of twenty and the thirty juz in groups of ten.
 */
@Singleton
class ListeningLibrary @Inject constructor(
    @ApplicationContext private val context: Context,
    private val quran: QuranRepository,
    private val reciters: ReciterRepository,
    private val plans: PlanRepository,
    private val downloads: AudioDownloadDao,
    private val preferences: UserPreferencesStore,
    private val engine: PlaybackEngine,
    private val playlist: PlaylistPlayer,
    @AppScope private val scope: CoroutineScope,
) {
    private val artCache = HashMap<String, ByteArray>()

    init {
        // Remember where listening is, so "continue listening" resumes the exact ayah.
        scope.launch {
            engine.state.map { Triple(it.surah, it.ayah, it.reciter?.id ?: 0) }.distinctUntilChanged().collect { (surah, ayah, reciter) ->
                if (surah > 0 && ayah > 0 && reciter > 0) preferences.setLastListened(surah, ayah, reciter)
            }
        }
        engine.onLibraryRequest = { id -> scope.launch(Dispatchers.Main) { play(id) } }
        engine.artwork = { surah, reciter -> artworkBlocking(surah, reciter) }
    }

    private fun arabic() = context.resources.configuration.locales[0].language == "ar"
    private fun text(id: Int, vararg args: Any) = context.getString(id, *args)

    fun online(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork ?: return false) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun children(parentId: String): List<LibraryNode> = withContext(Dispatchers.Default) {
        val surahs = quran.surahs()
        val ar = arabic()
        fun surahTitle(n: Int) = surahs[n - 1].let { s -> "${n}. " + if (ar) s.nameArabic else s.nameLatin }
        fun surahSubtitle(n: Int) = surahs[n - 1].let { s -> if (ar) s.nameLatin else s.nameArabic }
        fun groups(prefix: String, count: Int, size: Int, label: Int) = (1..count step size).map { from ->
            val to = minOf(from + size - 1, count)
            LibraryNode("$prefix/$from-$to", text(label, from, to), browsable = true)
        }
        when {
            parentId == ROOT -> buildList {
                if (!online()) add(LibraryNode("notice/offline", text(R.string.library_offline_title), text(R.string.library_offline_body), notice = true))
                val prefs = preferences.preferences.first()
                if (prefs.lastListenedSurah in 1..114) {
                    add(
                        LibraryNode(
                            CONTINUE, text(R.string.library_continue),
                            text(R.string.library_surah_ayah, surahs[prefs.lastListenedSurah - 1].let { if (ar) it.nameArabic else it.nameLatin }, prefs.lastListenedAyah),
                            playable = true, surah = prefs.lastListenedSurah,
                        ),
                    )
                }
                if (plans.definitions().isNotEmpty()) add(LibraryNode(PLANS, text(R.string.library_plans), browsable = true))
                add(LibraryNode(SURAHS, text(R.string.library_surahs), browsable = true))
                add(LibraryNode(JUZ, text(R.string.library_juz), browsable = true))
                add(LibraryNode(RECITERS, text(R.string.library_reciters), browsable = true))
                add(LibraryNode(DOWNLOADS, text(R.string.library_downloads), browsable = true))
            }
            parentId == PLANS -> plans.definitions().map { p ->
                LibraryNode("plan/${p.id}", if (ar) p.titleAr else p.titleEn, playable = true, surah = p.segments.firstOrNull()?.from?.surah)
            }
            parentId == SURAHS -> groups("surahs", 114, GROUP, R.string.library_surah_group)
            parentId.startsWith("surahs/") -> range(parentId).map { n -> LibraryNode("surah/$n", surahTitle(n), surahSubtitle(n), playable = true, surah = n) }
            parentId == JUZ -> groups("juzs", 30, 10, R.string.library_juz_group)
            parentId.startsWith("juzs/") -> range(parentId).map { j -> LibraryNode("juz/$j", text(R.string.library_juz_item, j), playable = true) }
            parentId == RECITERS -> reciters.reciters().map { r ->
                LibraryNode("reciter/${r.id}", if (ar) r.nameAr else r.nameEn, styleLabel(r), browsable = true, reciterId = r.id)
            }
            parentId.startsWith("reciter/") && parentId.count { it == '/' } == 1 -> {
                val id = parentId.substringAfter('/')
                (1..114 step GROUP).map { from ->
                    val to = minOf(from + GROUP - 1, 114)
                    LibraryNode("reciter/$id/$from-$to", text(R.string.library_surah_group, from, to), browsable = true, reciterId = id.toIntOrNull())
                }
            }
            parentId.startsWith("reciter/") -> {
                val id = parentId.split('/')[1].toIntOrNull()
                range(parentId).map { n -> LibraryNode("rs/$id/$n", surahTitle(n), surahSubtitle(n), playable = true, surah = n, reciterId = id) }
            }
            parentId == DOWNLOADS -> {
                val byReciter = downloads.observeAll().first().filter { reciters.isDownloaded(it.reciterId, it.surah) }.groupBy { it.reciterId }
                if (byReciter.isEmpty()) {
                    listOf(LibraryNode("notice/no_downloads", text(R.string.library_no_downloads), notice = true))
                } else {
                    byReciter.keys.mapNotNull { reciters.reciter(it) }.map { r ->
                        LibraryNode("downloads/${r.id}", if (ar) r.nameAr else r.nameEn, text(R.string.library_download_count, byReciter[r.id]!!.size), browsable = true, reciterId = r.id)
                    }
                }
            }
            parentId.startsWith("downloads/") -> {
                val id = parentId.substringAfter('/').toIntOrNull() ?: return@withContext emptyList()
                // Kept short for the road: the first forty downloaded surahs of this reciter.
                (1..114).filter { reciters.isDownloaded(id, it) }.take(40).map { n ->
                    LibraryNode("rs/$id/$n", surahTitle(n), surahSubtitle(n), playable = true, surah = n, reciterId = id)
                }
            }
            else -> emptyList()
        }
    }

    private fun range(id: String): IntRange {
        val part = id.substringAfterLast('/').split('-').mapNotNull { it.toIntOrNull() }
        return if (part.size == 2) part[0]..part[1] else IntRange.EMPTY
    }

    private fun styleLabel(r: Reciter): String = when (r.style) {
        RecitationStyle.MUJAWWAD -> text(R.string.library_style_mujawwad)
        RecitationStyle.MUALLIM -> text(R.string.library_style_muallim)
        else -> text(R.string.library_style_murattal)
    }

    /** Starts whatever a playable entry stands for. Returns false when the id is not playable. */
    suspend fun play(id: String): Boolean {
        val parts = id.split('/')
        when {
            id == CONTINUE -> {
                val prefs = preferences.preferences.first()
                val state = engine.state.value
                if (state.active && !state.playing) {
                    engine.togglePlayPause()
                } else if (!state.playing) {
                    if (prefs.lastListenedSurah !in 1..114) return false
                    playlist.clear()
                    engine.play(AyahKey(prefs.lastListenedSurah, prefs.lastListenedAyah.coerceAtLeast(1)), prefs.lastListenedReciter.takeIf { it > 0 }, RepeatSettings())
                }
            }
            parts[0] == "plan" -> playlist.playPlan(parts.getOrNull(1) ?: return false)
            parts[0] == "surah" -> playSurah(parts.getOrNull(1)?.toIntOrNull() ?: return false, null)
            parts[0] == "rs" -> playSurah(parts.getOrNull(2)?.toIntOrNull() ?: return false, parts.getOrNull(1)?.toIntOrNull())
            parts[0] == "juz" -> {
                val j = parts.getOrNull(1)?.toIntOrNull()?.takeIf { it in 1..30 } ?: return false
                val starts = quran.quarterStarts()
                val first = starts.getOrNull((j - 1) * 8) ?: return false
                val lastId = (starts.getOrNull(j * 8)?.id ?: (PlanRepository.LAST_AYAH_ID + 1)) - 1
                val last = quran.keyOf(lastId) ?: return false
                playlist.play("juz/$j", text(R.string.library_juz_item, j), listOf(PlanSegment(first.key, last)))
            }
            else -> return false
        }
        return true
    }

    private fun playSurah(surah: Int, reciterId: Int?) {
        if (surah !in 1..114) return
        playlist.clear()
        // From the first ayah, going on to the following surahs as the app's own player does.
        engine.play(AyahKey(surah, 1), reciterId, RepeatSettings())
    }

    /** Entries matching a spoken or typed request: a surah (optionally by a named reciter), a juz, a plan. */
    suspend fun search(query: String): List<LibraryNode> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val ar = arabic()
        val surahs = quran.surahs()
        val out = ArrayList<LibraryNode>()
        val reciter = findReciter(q)
        // The reciter's name must not be mistaken for a surah's: look for the surah in what is left.
        val rest = reciter?.let { r -> stripReciter(q, r) } ?: q
        SurahNameMatcher(surahs).find(rest)?.let { n ->
            val s = surahs[n - 1]
            out += if (reciter != null) {
                LibraryNode("rs/${reciter.id}/$n", if (ar) s.nameArabic else s.nameLatin, if (ar) reciter.nameAr else reciter.nameEn, playable = true, surah = n, reciterId = reciter.id)
            } else {
                LibraryNode("surah/$n", if (ar) s.nameArabic else s.nameLatin, playable = true, surah = n)
            }
        }
        Regex("(?:juz|جزء|الجزء)\\s*(\\d{1,2})", RegexOption.IGNORE_CASE).find(q)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 1..30 }?.let { j ->
            out += LibraryNode("juz/$j", text(R.string.library_juz_item, j), playable = true)
        }
        val key = SurahNameMatcher.arabicKey(q)
        val latin = SurahNameMatcher.latinKey(q)
        plans.definitions().filter { p ->
            val a = SurahNameMatcher.arabicKey(p.titleAr)
            val e = SurahNameMatcher.latinKey(p.titleEn)
            (key.isNotEmpty() && (a.contains(key) || key.contains(a))) || (latin.length >= 4 && (e.contains(latin) || latin.contains(e)))
        }.forEach { p -> out += LibraryNode("plan/${p.id}", if (ar) p.titleAr else p.titleEn, playable = true) }
        if (out.isEmpty() && reciter != null) out += LibraryNode("reciter/${reciter.id}", if (ar) reciter.nameAr else reciter.nameEn, browsable = true, reciterId = reciter.id)
        return out
    }

    /** What "play …" should start: the best match, or where listening stopped when nothing is named. */
    suspend fun resolveVoiceRequest(query: String?): String? {
        if (query.isNullOrBlank()) return CONTINUE.takeIf { preferences.preferences.first().lastListenedSurah in 1..114 } ?: "surah/1"
        val hits = search(query)
        hits.firstOrNull { it.playable }?.let { return it.id }
        // A reciter alone: their recitation from the beginning.
        return hits.firstOrNull { it.reciterId != null }?.let { "rs/${it.reciterId}/1" }
    }

    private suspend fun findReciter(query: String): Reciter? {
        val a = SurahNameMatcher.arabicKey(query)
        val e = SurahNameMatcher.latinKey(query)
        val default = preferences.preferences.first().reciterId
        return reciters.reciters()
            .filter { r -> reciterKeys(r).any { (ak, ek) -> (ak.isNotEmpty() && a.contains(ak)) || (ek.length >= 4 && e.contains(ek)) } }
            // Several recordings of one reciter: the user's default if it is among them, else the first.
            .let { hits -> hits.firstOrNull { it.id == default } ?: hits.firstOrNull() }
    }

    /** A reciter is recognised by the last part of his name (as-Sudais, al-Minshawi) in either script. */
    private fun reciterKeys(r: Reciter): List<Pair<String, String>> {
        val ar = SurahNameMatcher.arabicKey(r.nameAr).split(' ').filter { it.length >= 3 }
        val en = SurahNameMatcher.latinKey(r.nameEn).split(' ').filter { it.length >= 4 }
        return listOf((ar.lastOrNull().orEmpty()) to (en.lastOrNull().orEmpty()))
    }

    private fun stripReciter(query: String, r: Reciter): String {
        val (ak, ek) = reciterKeys(r).first()
        val a = SurahNameMatcher.arabicKey(query).replace(ak.ifEmpty { "\u0000" }, " ")
        val e = SurahNameMatcher.latinKey(query).replace(ek.ifEmpty { "\u0000" }, " ")
        return "$a $e"
    }

    // ---------------------------------------------------------------- repeat, surah and reciter steps

    /** Off → repeat this surah (or loop the playlist) → off. Returns true when repeating is now on. */
    suspend fun toggleRepeat(): Boolean {
        val s = engine.state.value
        if (!s.active || s.surah !in 1..114) return false
        val on = !s.repeat.isDefault && s.repeat.rangeRepeats == RepeatSettings.FOREVER
        if (on) {
            engine.setRepeat(RepeatSettings())
            return false
        }
        val last = quran.surah(s.surah)?.ayahCount ?: return false
        playlist.clear()
        engine.setRepeat(RepeatSettings(rangeStart = AyahKey(s.surah, 1), rangeEnd = AyahKey(s.surah, last), rangeRepeats = RepeatSettings.FOREVER))
        return true
    }

    fun nextSurah() {
        val s = engine.state.value
        if (playlist.next()) return
        if (s.active && s.surah in 1..113) playSurah(s.surah + 1, s.reciter?.id)
    }

    fun previousSurah() {
        val s = engine.state.value
        if (playlist.previous()) return
        if (s.active && s.surah in 2..114) playSurah(s.surah - 1, s.reciter?.id)
    }

    /** Moves to the next reciter in the list, keeping the place. Returns the reciter now in use. */
    suspend fun nextReciter(): Reciter? {
        val all = reciters.reciters()
        if (all.isEmpty()) return null
        val current = engine.state.value.reciter?.id ?: preferences.preferences.first().reciterId
        val next = all[(all.indexOfFirst { it.id == current } + 1).mod(all.size)]
        engine.setReciter(next.id)
        return next
    }

    // ---------------------------------------------------------------- artwork

    /** A square picture for an entry: the reciter's photograph when there is one, else the surah's name on the app's green. */
    fun artwork(surah: Int?, reciterId: Int?, reciterImage: String?): ByteArray? {
        val key = "${reciterImage ?: ""}/${surah ?: 0}"
        artCache[key]?.let { return it }
        val bytes = runCatching {
            if (reciterImage != null && surah == null) {
                context.assets.open(reciterImage).use { it.readBytes() }
            } else {
                val name = surah?.let { n -> surahNames?.getOrNull(n - 1) }
                render(name, surah)
            }
        }.getOrNull() ?: return null
        artCache[key] = bytes
        return bytes
    }

    @Volatile private var surahNames: List<String>? = null

    /** Called once the surah names are known, so artwork can be drawn without suspending. */
    suspend fun warmUp() {
        if (surahNames == null) surahNames = quran.surahs().map { it.nameArabic }
    }

    private fun artworkBlocking(surah: Int, reciter: Reciter): ByteArray? = artwork(surah, reciter.id, null)

    private fun render(name: String?, number: Int?): ByteArray {
        val size = 512
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), 0xFF0F4C3A.toInt(), 0xFF0A3629.toInt(), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 6f
        paint.color = 0xFFD9BC7F.toInt()
        canvas.drawRoundRect(28f, 28f, size - 28f, size - 28f, 36f, 36f, paint)
        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        if (name != null) {
            paint.color = 0xFFFFFFFF.toInt()
            paint.textSize = 96f
            // Long names are narrowed to stay inside the frame.
            val width = paint.measureText(name)
            if (width > size - 120f) paint.textSize *= (size - 120f) / width
            canvas.drawText(name, size / 2f, size / 2f + 20f, paint)
        }
        if (number != null) {
            paint.color = 0xFFD9BC7F.toInt()
            paint.textSize = 56f
            canvas.drawText(number.toString(), size / 2f, size - 90f, paint)
        }
        return ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    }

    companion object {
        const val ROOT = "root"
        const val CONTINUE = "continue"
        const val PLANS = "plans"
        const val SURAHS = "surahs"
        const val JUZ = "juz"
        const val RECITERS = "reciters"
        const val DOWNLOADS = "downloads"
        /** Surahs per group. */
        const val GROUP = 20
    }
}
