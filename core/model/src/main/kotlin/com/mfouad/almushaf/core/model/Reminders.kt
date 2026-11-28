package com.mfouad.almushaf.core.model

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime

enum class ReminderType {
    /** Daily reading portion. */
    WIRD,
    /** Surat al-Kahf on Friday. */
    KAHF,
    /** Memorisation review. */
    REVIEW,
    /** A ready-made plan (see [PlanDefinition]). */
    PLAN,
}

data class Reminder(
    val id: Long,
    val type: ReminderType,
    val hour: Int,
    val minute: Int,
    /** Days it rings on; all seven for a daily reminder. */
    val days: Set<DayOfWeek>,
    val enabled: Boolean,
    /** Khatmah a wird reminder belongs to, if any. */
    val khatmahId: Long? = null,
    /** Plan a [ReminderType.PLAN] reminder belongs to. */
    val planId: String? = null,
)

object ReminderSchedule {
    val EVERY_DAY: Set<DayOfWeek> = DayOfWeek.entries.toSet()

    /** Bit 0 = Monday ... bit 6 = Sunday. */
    fun toMask(days: Set<DayOfWeek>): Int = days.fold(0) { mask, day -> mask or (1 shl (day.value - 1)) }

    fun fromMask(mask: Int): Set<DayOfWeek> = DayOfWeek.entries.filter { mask and (1 shl (it.value - 1)) != 0 }.toSet()

    /** The next moment strictly after [now] at which the reminder rings; null when it never does. */
    fun next(reminder: Reminder, now: LocalDateTime): LocalDateTime? {
        if (!reminder.enabled || reminder.days.isEmpty()) return null
        val time = LocalTime.of(reminder.hour.coerceIn(0, 23), reminder.minute.coerceIn(0, 59))
        for (offset in 0..7) {
            val candidate = now.toLocalDate().plusDays(offset.toLong()).atTime(time)
            if (candidate.isAfter(now) && candidate.dayOfWeek in reminder.days) return candidate
        }
        return null
    }
}
