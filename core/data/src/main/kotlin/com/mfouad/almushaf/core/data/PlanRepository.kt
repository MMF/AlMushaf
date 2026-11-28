package com.mfouad.almushaf.core.data

import android.content.Context
import android.icu.util.Calendar
import android.icu.util.IslamicCalendar
import com.mfouad.almushaf.core.database.user.PlanCompletionEntity
import com.mfouad.almushaf.core.database.user.PlanDao
import com.mfouad.almushaf.core.database.user.PlanReadingEntity
import com.mfouad.almushaf.core.database.user.PlanStateEntity
import com.mfouad.almushaf.core.datastore.UserPreferencesStore
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.CompletionSource
import com.mfouad.almushaf.core.model.PlanCompletion
import com.mfouad.almushaf.core.model.PlanDefinition
import com.mfouad.almushaf.core.model.PlanKind
import com.mfouad.almushaf.core.model.PlanProgress
import com.mfouad.almushaf.core.model.PlanRhythm
import com.mfouad.almushaf.core.model.PlanSchedule
import com.mfouad.almushaf.core.model.PlanSegment
import com.mfouad.almushaf.core.model.PlanState
import com.mfouad.almushaf.core.model.RamadanPace
import com.mfouad.almushaf.core.model.RamadanPeriod
import com.mfouad.almushaf.core.model.RamadanPlanner
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/** Ramadan by the Umm al-Qura calendar, as the platform's calendar data gives it. */
object UmmAlQura {
    private fun calendar() = IslamicCalendar().apply { calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA }

    private fun toLocalDate(c: Calendar): LocalDate =
        java.time.Instant.ofEpochMilli(c.timeInMillis).atZone(ZoneId.of(c.timeZone.id)).toLocalDate()

    /** First day of Ramadan of [hijriYear] and how many days the month has. */
    fun ramadan(hijriYear: Int): Pair<LocalDate, Int> {
        val c = calendar()
        c.clear()
        c.set(hijriYear, IslamicCalendar.RAMADAN, 1, 12, 0, 0)
        return toLocalDate(c) to c.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun hijriYear(date: LocalDate): Int {
        val c = calendar()
        c.timeInMillis = date.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        return c.get(Calendar.YEAR)
    }

    fun period(today: LocalDate, adjustment: Int): RamadanPeriod = RamadanPlanner.period(today, adjustment, ::hijriYear, ::ramadan)
}

@Serializable
private class PlanCatalogDto(val version: Int = 1, val plans: List<PlanDto> = emptyList())

@Serializable
private class SegmentDto(val surah: Int, val from: Int? = null, val to: Int? = null, val repeat: Int = 1)

@Serializable
private class PlanDto(
    val id: String,
    val kind: String,
    val rhythm: String,
    val weekday: String? = null,
    @SerialName("title_ar") val titleAr: String,
    @SerialName("title_en") val titleEn: String,
    @SerialName("description_ar") val descriptionAr: String = "",
    @SerialName("description_en") val descriptionEn: String = "",
    val segments: List<SegmentDto> = emptyList(),
    @SerialName("reminder_times") val reminderTimes: List<String> = emptyList(),
    @SerialName("sleep_mode") val sleepMode: Boolean = false,
    @SerialName("loop_option") val loopOption: Boolean = false,
    val approved: Boolean = true,
    @SerialName("sort_order") val sortOrder: Int = 0,
)

/** A plan as the screens show it: what it is, what the user chose, and how it is going. */
data class PlanOverview(
    val plan: PlanDefinition,
    val state: PlanState?,
    val streak: Int,
    val doneToday: Boolean,
    val dueToday: Boolean,
    val history: List<PlanCompletion>,
    /** For a khatmah plan that is running. */
    val khatmah: KhatmahStatus? = null,
    /** For the Ramadan plan: the month it is set for. */
    val ramadan: RamadanPeriod? = null,
    /** The page the plan's reading opens on now. */
    val readingPage: Int? = null,
) {
    val enabled: Boolean get() = state?.enabled == true
    val paused: Boolean get() = state?.paused == true
}

/**
 * Ready-made plans: the catalog that defines them, what the user switched on, and the record
 * of each time one was done. Reminders are attached by `PlanManager` in the reminders module.
 */
@Singleton
class PlanRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: PlanDao,
    private val quran: QuranRepository,
    private val mushaf: MushafRepository,
    private val khatmat: KhatmahRepository,
    private val preferences: UserPreferencesStore,
    private val time: TimeSource,
    @IoDispatcher private val io: CoroutineDispatcher,
) {
    private val mutex = Mutex()
    private var catalog: List<PlanDefinition>? = null
    /** For tests: catalog text used instead of the bundled file. */
    var catalogOverride: String? = null
        set(value) {
            field = value
            catalog = null
        }

    /** Every plan in the catalog, including ones not yet approved for display. */
    suspend fun allDefinitions(): List<PlanDefinition> = catalog ?: mutex.withLock {
        catalog ?: withContext(io) {
            val text = catalogOverride ?: context.assets.open("plans/catalog.json").use { it.readBytes().decodeToString() }
            parse(text, quran.surahs().associate { it.number to it.ayahCount })
        }.also { catalog = it }
    }

    /** The plans offered to the user. */
    suspend fun definitions(): List<PlanDefinition> = allDefinitions().filter { it.approved && (it.kind == PlanKind.KHATMAH || it.segments.isNotEmpty()) }

    suspend fun definition(id: String): PlanDefinition? = definitions().firstOrNull { it.id == id }

    suspend fun state(planId: String): PlanState? = dao.state(planId)?.toModel()

    val overview: Flow<List<PlanOverview>> = combine(dao.observeStates(), dao.observeCompletions(), khatmat.all) { states, completions, khatmahStatuses ->
        val today = time.now().toLocalDate()
        definitions().map { plan ->
            val state = states.firstOrNull { it.planId == plan.id }?.toModel()
            val history = completions.filter { it.planId == plan.id }.map { it.toModel() }
            val khatmah = state?.khatmahId?.let { id -> khatmahStatuses.firstOrNull { it.khatmah.id == id } }
            PlanOverview(
                plan = plan,
                state = state,
                streak = if (plan.kind == PlanKind.KHATMAH) khatmah?.streak ?: 0 else PlanProgress.streak(plan, history.map { it.day }.toSet(), today),
                doneToday = if (plan.kind == PlanKind.KHATMAH) khatmah?.portion?.doneToday == true else history.any { it.day == today.toEpochDay() },
                dueToday = PlanSchedule.isDue(plan, today),
                history = history,
                khatmah = khatmah,
                ramadan = if (plan.rhythm == PlanRhythm.RAMADAN) UmmAlQura.period(today, state?.moonAdjustment ?: 0) else null,
                readingPage = if (state?.enabled == true) readingPage(plan.id) else null,
            )
        }
    }

    /** Switches a plan on with the given choices (the catalog's defaults when null). Returns the saved state. */
    suspend fun enable(planId: String, choices: PlanState? = null): PlanState? {
        val plan = definition(planId) ?: return null
        val before = dao.state(planId)?.toModel()
        var state = (choices ?: before ?: PlanState(planId, true, false, time.today(), plan.reminderTimes))
            .copy(planId = planId, enabled = true, paused = false, enabledDay = time.today())
        if (plan.rhythm == PlanRhythm.RAMADAN) state = state.copy(khatmahId = startRamadanKhatmah(plan, state, replace = before?.khatmahId))
        dao.saveState(state.toEntity())
        return state
    }

    suspend fun update(state: PlanState) {
        dao.saveState(state.toEntity())
    }

    suspend fun setPaused(planId: String, paused: Boolean) {
        dao.state(planId)?.let { dao.saveState(it.copy(paused = paused)) }
    }

    /** Switches a plan off. Its history and choices are kept. */
    suspend fun remove(planId: String) {
        dao.state(planId)?.let { dao.saveState(it.copy(enabled = false, paused = false)) }
    }

    /** Creates the khatmah for the Ramadan the plan is set for. An unfinished earlier one of this plan is replaced. */
    private suspend fun startRamadanKhatmah(plan: PlanDefinition, state: PlanState, replace: Long?): Long {
        val today = time.now().toLocalDate()
        val period = UmmAlQura.period(today, state.moonAdjustment)
        replace?.let { old -> khatmat.status(old)?.takeIf { !it.khatmah.finished && it.khatmah.pagesRead == 0 }?.let { khatmat.delete(old) } }
        return khatmat.create(
            name = if (isArabic()) plan.titleAr else plan.titleEn,
            goalDays = RamadanPlanner.goalDays(period, today, state.ramadanPace, state.customDays),
            startDay = RamadanPlanner.startDay(period, today).toEpochDay(),
        )
    }

    /**
     * Keeps the Ramadan plan going: when the first of two khatmat is finished inside the month,
     * the second is started over the days that remain.
     */
    suspend fun continueRamadan() {
        val plan = definitions().firstOrNull { it.rhythm == PlanRhythm.RAMADAN } ?: return
        val state = state(plan.id)?.takeIf { it.active && it.ramadanPace == RamadanPace.TWO_KHATMAT } ?: return
        val status = state.khatmahId?.let { khatmat.status(it) } ?: return
        val today = time.now().toLocalDate()
        val period = UmmAlQura.period(today, state.moonAdjustment)
        if (!status.khatmah.finished || today !in period || status.khatmah.startDay < period.firstDay.toEpochDay().let { minOf(it, state.enabledDay) }) return
        // Only one follow-up: the second khatmah is recognised by starting after the first ended.
        if ((status.khatmah.completedDay ?: return) < status.khatmah.startDay) return
        val remaining = period.lengthDays - period.dayNumber(today) + 1
        if (remaining < 1 || secondStarted) return
        secondStarted = true
        val id = khatmat.create(if (isArabic()) plan.titleAr else plan.titleEn, remaining, startDay = today.toEpochDay())
        dao.saveState(state.copy(khatmahId = id).toEntity())
    }
    private var secondStarted = false

    // ---------------------------------------------------------------- playlists and reading

    /** What to recite for a plan now. For a khatmah: the pages of today's portion. */
    suspend fun playlist(planId: String): List<PlanSegment> {
        val plan = definition(planId) ?: return emptyList()
        val state = state(planId)
        if (plan.kind == PlanKind.RECITATION) return PlanProgress.playlist(plan, state)
        val portion = state?.khatmahId?.let { khatmat.status(it) }?.portion ?: return emptyList()
        val from = portion.fromPage ?: return emptyList()
        val to = portion.toPage ?: return emptyList()
        val mushafId = preferences.preferences.first().mushaf
        val firstId = mushaf.page(mushafId, from)?.firstAyahId ?: return emptyList()
        val lastId = (mushaf.page(mushafId, to + 1)?.firstAyahId ?: (LAST_AYAH_ID + 1)) - 1
        val start = quran.keyOf(firstId) ?: return emptyList()
        val end = quran.keyOf(lastId) ?: return emptyList()
        return listOf(PlanSegment(start, end))
    }

    /** The page a plan's reading opens on. */
    suspend fun readingPage(planId: String): Int? {
        val plan = definition(planId) ?: return null
        if (plan.kind == PlanKind.KHATMAH) return state(planId)?.khatmahId?.let { khatmat.status(it) }?.let { it.portion.fromPage ?: it.khatmah.currentPage.coerceAtMost(it.khatmah.endPage) }
        return neededPages(plan).minOrNull()
    }

    private suspend fun neededPages(plan: PlanDefinition): Set<Int> {
        val mushafId = preferences.preferences.first().mushaf
        val pages = HashSet<Int>()
        for (s in plan.segments) {
            val first = quran.ayahId(s.from) ?: continue
            val last = quran.ayahId(s.to) ?: continue
            for (p in mushaf.pageOfAyah(mushafId, first)..mushaf.pageOfAyah(mushafId, last)) pages += p
        }
        return pages
    }

    /**
     * The reader showed [page]. Every running recitation plan due today that includes the page
     * notes it, and is recorded as read once all its pages have been shown today.
     * @return ids of plans completed by this page
     */
    suspend fun onPageShown(page: Int): List<String> = withContext(io) {
        val today = time.today()
        val date = LocalDate.ofEpochDay(today)
        val done = ArrayList<String>()
        for (plan in definitions()) {
            if (plan.kind != PlanKind.RECITATION || !PlanSchedule.isDue(plan, date)) continue
            if (dao.state(plan.id)?.toModel()?.active != true) continue
            val needed = neededPages(plan)
            if (page !in needed) continue
            dao.addReading(listOf(PlanReadingEntity(plan.id, today, page)))
            val seen = dao.readingPages(plan.id, today).toSet()
            if (PlanProgress.readingComplete(needed, seen) && dao.completions(plan.id).none { it.day == today && it.source == CompletionSource.READ.ordinal }) {
                dao.addCompletion(PlanCompletionEntity(planId = plan.id, day = today, source = CompletionSource.READ.ordinal, at = nowMillis()))
                done += plan.id
            }
        }
        dao.deleteReadingBefore(today)
        done
    }

    /** The plan's playlist was heard to its end. Listening on a day the plan is not due is still recorded. */
    suspend fun onListened(planId: String) = withContext(io) {
        if (definition(planId)?.kind != PlanKind.RECITATION) return@withContext
        dao.addCompletion(PlanCompletionEntity(planId = planId, day = time.today(), source = CompletionSource.LISTENED.ordinal, at = nowMillis()))
    }

    suspend fun doneToday(planId: String): Boolean = dao.completionsOn(planId, time.today()) > 0

    private fun nowMillis() = time.now().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun isArabic() = context.resources.configuration.locales[0].language == "ar"

    private fun PlanStateEntity.toModel() = PlanState(
        planId = planId, enabled = enabled, paused = paused, enabledDay = enabledDay,
        reminderTimes = reminderTimes.split(',').mapNotNull { it.trim().toIntOrNull() },
        repeatOverride = repeatOverride, loop = loop,
        ramadanPace = RamadanPace.entries.getOrElse(ramadanPace) { RamadanPace.ONE_KHATMAH },
        customDays = customDays, moonAdjustment = moonAdjustment, khatmahId = khatmahId,
    )

    private fun PlanState.toEntity() = PlanStateEntity(
        planId, enabled, paused, enabledDay, reminderTimes.joinToString(","), repeatOverride, loop,
        ramadanPace.ordinal, customDays, moonAdjustment.coerceIn(-1, 1), khatmahId,
    )

    private fun PlanCompletionEntity.toModel() =
        PlanCompletion(planId, day, CompletionSource.entries.getOrElse(source) { CompletionSource.READ }, at)

    companion object {
        const val LAST_AYAH_ID = 6236
        private val json = Json { ignoreUnknownKeys = true }

        /** Reads a catalog. A segment without ayah numbers is the whole surah; a broken entry is dropped. */
        fun parse(text: String, ayahCounts: Map<Int, Int>): List<PlanDefinition> = json.decodeFromString<PlanCatalogDto>(text).plans.mapNotNull { p ->
            val kind = when (p.kind.lowercase()) {
                "khatmah" -> PlanKind.KHATMAH
                "recitation" -> PlanKind.RECITATION
                else -> return@mapNotNull null
            }
            val rhythm = when (p.rhythm.lowercase()) {
                "ramadan" -> PlanRhythm.RAMADAN
                "weekly" -> PlanRhythm.WEEKLY
                "daily" -> PlanRhythm.DAILY
                else -> return@mapNotNull null
            }
            val segments = p.segments.map { s ->
                val count = ayahCounts[s.surah] ?: return@mapNotNull null
                val from = s.from ?: 1
                val to = s.to ?: count
                if (from !in 1..count || to !in from..count) return@mapNotNull null
                PlanSegment(AyahKey(s.surah, from), AyahKey(s.surah, to), s.repeat.coerceIn(1, 99))
            }
            PlanDefinition(
                id = p.id, kind = kind, rhythm = rhythm, titleAr = p.titleAr, titleEn = p.titleEn,
                descriptionAr = p.descriptionAr, descriptionEn = p.descriptionEn, segments = segments,
                weekday = p.weekday?.let { w -> DayOfWeek.entries.firstOrNull { it.name.equals(w, ignoreCase = true) } },
                reminderTimes = p.reminderTimes.mapNotNull { t ->
                    val parts = t.split(':').mapNotNull { it.toIntOrNull() }
                    if (parts.size == 2 && parts[0] in 0..23 && parts[1] in 0..59) parts[0] * 60 + parts[1] else null
                },
                sleepMode = p.sleepMode, loopOption = p.loopOption, approved = p.approved, sortOrder = p.sortOrder,
            )
        }.sortedBy { it.sortOrder }
    }
}
