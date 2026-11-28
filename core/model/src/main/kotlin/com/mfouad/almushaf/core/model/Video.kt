package com.mfouad.almushaf.core.model

/** One series of video tafsir lessons: a YouTube playlist on a scholar's own channel. */
data class VideoSeries(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val scholarAr: String,
    val scholarEn: String,
    val descriptionAr: String = "",
    val descriptionEn: String = "",
    /** Language the lessons are spoken in (BCP 47). */
    val language: String = "ar",
    val playlistId: String,
    val thumbnail: String? = null,
    val sortOrder: Int = 0,
    /** Set in the catalog when the whole series is about one surah. */
    val surah: Int? = null,
)

data class VideoCatalog(val version: Int = 1, val series: List<VideoSeries> = emptyList())

data class VideoLesson(
    val seriesId: String,
    val videoId: String,
    /** Place in the playlist, from 0. */
    val position: Int,
    val title: String,
    val thumbnail: String?,
    /** Surah the lesson is about, only when that is certain. */
    val surah: Int?,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val watched: Boolean = false,
    val updatedAt: Long = 0,
) {
    val started: Boolean get() = positionMs > 0 || watched
    val fraction: Float get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
}

/** When a lesson counts as watched, and where playback resumes. */
object WatchRules {
    const val WATCHED_FRACTION = 0.9f
    /** Position is saved this often while playing. */
    const val SAVE_EVERY_MS = 5_000L

    fun isWatched(positionMs: Long, durationMs: Long): Boolean =
        durationMs > 0 && positionMs.toFloat() / durationMs >= WATCHED_FRACTION

    /** A lesson that was finished starts again from the beginning; otherwise where it stopped. */
    fun resumeAt(positionMs: Long, durationMs: Long): Long =
        if (isWatched(positionMs, durationMs)) 0 else positionMs.coerceAtLeast(0)

    /** Whether enough has changed since the last save to write again. */
    fun shouldSave(lastSavedMs: Long, positionMs: Long): Boolean =
        kotlin.math.abs(positionMs - lastSavedMs) >= SAVE_EVERY_MS
}

/**
 * Links a lesson to a surah from its title, only when the title leaves no doubt: it must say
 * "سورة" followed by the name of exactly one surah. Anything else (no surah named, two surahs
 * named, a name that is only the start of another word) gives no link. A wrong link would send
 * a reader to the wrong lesson, so a missing one is always preferred.
 */
class VideoSurahMatcher(surahs: List<Surah>) {
    /** Normalised names, longest first, so "آل عمران" is tried before a shorter name. */
    private val names: List<Pair<String, Int>> = surahs
        .map { key(it.nameArabic) to it.number }
        .sortedByDescending { it.first.length }

    fun match(title: String): Int? {
        val text = key(title)
        val found = HashSet<Int>()
        var from = 0
        while (true) {
            val at = text.indexOf(MARKER, from)
            if (at < 0) break
            from = at + MARKER.length
            // "سورة" must be a word of its own (allowing a joined particle before it, as in "وسورة").
            val rest = text.substring(from).trimStart()
            val hit = names.firstOrNull { (name, _) ->
                rest.startsWith(name) && (rest.length == name.length || !rest[name.length].isLetter())
            } ?: continue
            found += hit.second
        }
        return found.singleOrNull()
    }

    private companion object {
        const val MARKER = "سوره"

        /** Folds spelling variants that differ between titles and the database's names. */
        fun key(s: String): String = ArabicNormalizer.normalize(s)
            .replace(Regex("^ال|(?<=\\s)ال"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
