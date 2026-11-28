package com.mfouad.almushaf.core.model

import java.time.DayOfWeek
import java.time.LocalDate

/** A stretch of recitation: whole ayat from [from] to [to], recited [repeat] times. */
data class PlanSegment(val from: AyahKey, val to: AyahKey, val repeat: Int = 1)

enum class PlanKind {
    /** A khatmah over a period; progress comes from the khatmah engine. */
    KHATMAH,
    /** A fixed set of ayat read or listened to on the plan's days. */
    RECITATION,
}

enum class PlanRhythm { RAMADAN, WEEKLY, DAILY }

/**
 * A ready-made plan as the catalog defines it. Plans are data: adding one to the catalog adds
 * it to the home screen, the reminders and the car library without new code.
 */
data class PlanDefinition(
    val id: String,
    val kind: PlanKind,
    val rhythm: PlanRhythm,
    val titleAr: String,
    val titleEn: String,
    val descriptionAr: String,
    val descriptionEn: String,
    /** The ayat of a recitation plan, in order. Empty for a khatmah. */
    val segments: List<PlanSegment>,
    /** The day a weekly plan falls on. */
    val weekday: DayOfWeek? = null,
    /** Default reminder times, minutes after midnight; one reminder is created for each. */
    val reminderTimes: List<Int>,
    /** Opens with a dimmed screen and stops at the end. */
    val sleepMode: Boolean = false,
    /** The listener may choose to keep repeating the whole set. */
    val loopOption: Boolean = false,
    /** False until the project owner has approved the plan's content; such plans are not shown. */
    val approved: Boolean = true,
    val sortOrder: Int = 0,
)

/** How the Ramadan khatmah is paced. */
enum class RamadanPace { ONE_KHATMAH, TWO_KHATMAT, CUSTOM }

/** What the user chose for a plan, and whether it is running. */
data class PlanState(
    val planId: String,
    val enabled: Boolean,
    val paused: Boolean,
    /** Epoch day the plan was last switched on. */
    val enabledDay: Long,
    /** Reminder times chosen by the user, minutes after midnight. */
    val reminderTimes: List<Int>,
    /** Repeat count applied to segments that repeat (e.g. the three short surahs). */
    val repeatOverride: Int? = null,
    val loop: Boolean = false,
    val ramadanPace: RamadanPace = RamadanPace.ONE_KHATMAH,
    /** Days for one khatmah when the pace is custom. */
    val customDays: Int = 30,
    /** -1, 0 or +1: the local moon sighting against the Umm al-Qura calendar. */
    val moonAdjustment: Int = 0,
    val khatmahId: Long? = null,
) {
    val active: Boolean get() = enabled && !paused
}

enum class CompletionSource { READ, LISTENED }

data class PlanCompletion(val planId: String, val day: Long, val source: CompletionSource, val at: Long)

/** When Ramadan is, given the calendar's own dates and the user's moon-sighting adjustment. */
data class RamadanPeriod(val hijriYear: Int, val firstDay: LocalDate, val lengthDays: Int) {
    val lastDay: LocalDate get() = firstDay.plusDays(lengthDays - 1L)
    operator fun contains(date: LocalDate): Boolean = !date.isBefore(firstDay) && !date.isAfter(lastDay)
    /** 1 on the first day of Ramadan. */
    fun dayNumber(date: LocalDate): Int = (date.toEpochDay() - firstDay.toEpochDay()).toInt() + 1
}

object RamadanPlanner {
    /**
     * The Ramadan a plan enabled on [today] belongs to: the one in progress, otherwise the next.
     *
     * @param calendar first day and length of Ramadan of a Hijri year by the Umm al-Qura calendar
     * @param hijriYearOf the Hijri year a date falls in
     * @param adjustment -1, 0 or +1 day for the local moon sighting
     */
    fun period(
        today: LocalDate,
        adjustment: Int,
        hijriYearOf: (LocalDate) -> Int,
        calendar: (hijriYear: Int) -> Pair<LocalDate, Int>,
    ): RamadanPeriod {
        val shift = adjustment.coerceIn(-1, 1).toLong()
        val year = hijriYearOf(today)
        for (y in year - 1..year + 1) {
            val (first, length) = calendar(y)
            val p = RamadanPeriod(y, first.plusDays(shift), length)
            if (!today.isAfter(p.lastDay)) return p
        }
        val (first, length) = calendar(year + 2)
        return RamadanPeriod(year + 2, first.plusDays(shift), length)
    }

    /**
     * Days to give each khatmah so the chosen number of khatmat ends with the month.
     * Enabling late shortens the goal, which is how the khatmah engine catches up.
     */
    fun goalDays(period: RamadanPeriod, today: LocalDate, pace: RamadanPace, customDays: Int): Int {
        val remaining = if (today in period) period.lengthDays - period.dayNumber(today) + 1 else period.lengthDays
        return when (pace) {
            RamadanPace.ONE_KHATMAH -> remaining
            RamadanPace.TWO_KHATMAT -> (remaining + 1) / 2
            RamadanPace.CUSTOM -> customDays.coerceIn(1, 365)
        }.coerceAtLeast(1)
    }

    /** The day the khatmah starts: the first of Ramadan, or today when the month has begun. */
    fun startDay(period: RamadanPeriod, today: LocalDate): LocalDate = if (today in period) today else period.firstDay
}

object PlanSchedule {
    /** Whether a plan is to be done on [date]. */
    fun isDue(plan: PlanDefinition, date: LocalDate): Boolean = when (plan.rhythm) {
        PlanRhythm.DAILY -> true
        PlanRhythm.WEEKLY -> date.dayOfWeek == (plan.weekday ?: DayOfWeek.FRIDAY)
        // A khatmah has its own daily portion.
        PlanRhythm.RAMADAN -> true
    }

    /** Days a reminder of this plan rings on. */
    fun reminderDays(plan: PlanDefinition): Set<DayOfWeek> = when (plan.rhythm) {
        PlanRhythm.WEEKLY -> setOf(plan.weekday ?: DayOfWeek.FRIDAY)
        else -> DayOfWeek.entries.toSet()
    }

    /** The most recent day on or before [date] on which the plan was due. */
    fun lastDueOnOrBefore(plan: PlanDefinition, date: LocalDate): LocalDate {
        var d = date
        repeat(7) { if (isDue(plan, d)) return d else d = d.minusDays(1) }
        return date
    }

    /** The due day before [due]. */
    fun previousDue(plan: PlanDefinition, due: LocalDate): LocalDate = lastDueOnOrBefore(plan, due.minusDays(1))
}

object PlanProgress {
    /**
     * Consecutive due days on which the plan was done, ending at the latest due day. A due day
     * that is today and not yet done does not break the streak: there is still time.
     */
    fun streak(plan: PlanDefinition, doneDays: Set<Long>, today: LocalDate): Int {
        var due = PlanSchedule.lastDueOnOrBefore(plan, today)
        if (due.toEpochDay() !in doneDays) {
            if (due != today) return 0
            due = PlanSchedule.previousDue(plan, due)
        }
        var count = 0
        while (due.toEpochDay() in doneDays) {
            count++
            due = PlanSchedule.previousDue(plan, due)
        }
        return count
    }

    /** A reading counts once every page that holds the plan's ayat has been shown on that day. */
    fun readingComplete(neededPages: Set<Int>, seenPages: Set<Int>): Boolean = neededPages.isNotEmpty() && seenPages.containsAll(neededPages)

    /** A listening counts when the playlist was heard to its end (each segment with its repeats). */
    fun listeningComplete(segmentsFinished: Int, segmentCount: Int): Boolean = segmentCount > 0 && segmentsFinished >= segmentCount

    /** The segments to play: the user's repeat count replaces the catalog's on segments that repeat. */
    fun playlist(plan: PlanDefinition, state: PlanState?): List<PlanSegment> =
        plan.segments.map { s -> if (s.repeat > 1 && state?.repeatOverride != null) s.copy(repeat = state.repeatOverride.coerceIn(1, 99)) else s }
}

/**
 * Finds the surah a spoken or typed request names, in Arabic or in the common English
 * spellings ("al-Kahf", "Al Kahf", "Kahf", "the cave" is not attempted). Used for voice
 * search in the car.
 */
class SurahNameMatcher(private val surahs: List<Surah>) {
    private val arabic = surahs.map { arabicKey(it.nameArabic) to it.number }.sortedByDescending { it.first.length }
    private val latin = surahs.map { latinKey(it.nameLatin) to it.number }.sortedByDescending { it.first.length }

    /** The surah named in [query], or null when none is. A surah number ("surah 18") also counts. */
    fun find(query: String): Int? {
        val ar = arabicKey(query)
        arabic.firstOrNull { (name, _) -> name.isNotEmpty() && containsWord(ar, name) }?.let { return it.second }
        val en = latinKey(query)
        latin.firstOrNull { (name, _) -> name.length >= 3 && containsWord(en, name) }?.let { return it.second }
        // Close English spellings: the same consonants in the same order (Kahf/Kahaf, Mulk/Mulek, Yaseen/Yasin).
        val words = en.split(' ').filter { it.isNotEmpty() }
        val skeletons = words.indices.flatMap { i -> (i until minOf(words.size, i + 3)).map { j -> skeleton(words.subList(i, j + 1).joinToString("")) } }.toSet()
        latin.firstOrNull { (name, _) -> skeleton(name.replace(" ", "")).let { it.length >= 3 && it in skeletons } }?.let { return it.second }
        Regex("(?:surah|sura|سوره|chapter)\\s*(\\d{1,3})").find(en + " " + ar)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 1..114 }?.let { return it }
        return null
    }

    private fun containsWord(text: String, name: String): Boolean {
        var from = 0
        while (true) {
            val at = text.indexOf(name, from)
            if (at < 0) return false
            val before = at == 0 || text[at - 1] == ' '
            val after = at + name.length == text.length || text[at + name.length] == ' '
            if (before && after) return true
            from = at + 1
        }
    }

    companion object {
        /** Arabic without diacritics, the article or spelling variants. */
        fun arabicKey(s: String): String = ArabicNormalizer.normalize(s)
            .replace(Regex("[^\\p{L}\\p{Nd} ]"), " ")
            .split(' ').filter { it.isNotEmpty() }
            .joinToString(" ") { it.removePrefix("ال") }

        /** Latin letters only, lower case, without the article in its usual spellings. */
        fun latinKey(s: String): String = java.text.Normalizer.normalize(s.lowercase(), java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}"), "")
            .replace(Regex("['’`ʿʾ]"), "")
            .replace(Regex("[^a-z0-9 ]"), " ")
            .split(' ').filter { it.isNotEmpty() }
            // "al", "as", "ar"… before a name are the article assimilated to the next letter.
            .filterNot { it in ARTICLES }
            .joinToString(" ")

        private val ARTICLES = setOf("al", "el", "ul", "an", "ar", "as", "ash", "at", "ath", "ad", "adh", "az", "az", "ale")

        /** Consonant skeleton: vowels dropped and doubled letters folded, so spellings that sound alike meet. */
        fun skeleton(s: String): String = s.replace(Regex("[aeiou]"), "").replace(Regex("(.)\\1+"), "$1")
    }
}
