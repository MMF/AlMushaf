package com.mfouad.almushaf.core.reminders

import com.mfouad.almushaf.core.data.PlanRepository
import com.mfouad.almushaf.core.database.user.PlanDao
import com.mfouad.almushaf.core.model.PlanSchedule
import com.mfouad.almushaf.core.model.PlanState
import com.mfouad.almushaf.core.model.Reminder
import com.mfouad.almushaf.core.model.ReminderType
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Switches ready-made plans on and off and keeps their reminders in step. The reminders are
 * ordinary ones in the reminder system, so they ring at the exact time when allowed and are
 * set again after a reboot, an app update or a clock change like every other reminder.
 */
@Singleton
class PlanManager @Inject constructor(
    private val plans: PlanRepository,
    private val reminders: ReminderRepository,
    private val dao: PlanDao,
) {
    /** One tap: the plan starts with the catalog's defaults, or with [choices]. */
    suspend fun enable(planId: String, choices: PlanState? = null) {
        plans.enable(planId, choices)
        syncReminders(planId)
    }

    /** Saves changed choices (reminder times, repeat count, pace) of a running plan. */
    suspend fun update(state: PlanState) {
        val before = plans.state(state.planId)
        val paceChanged = before != null && (before.ramadanPace != state.ramadanPace || before.customDays != state.customDays || before.moonAdjustment != state.moonAdjustment)
        if (paceChanged && state.enabled) plans.enable(state.planId, state) else plans.update(state)
        syncReminders(state.planId)
    }

    suspend fun setPaused(planId: String, paused: Boolean) {
        plans.setPaused(planId, paused)
        syncReminders(planId)
    }

    /** Removes the plan from the home screen and silences it. Its history stays. */
    suspend fun remove(planId: String) {
        plans.remove(planId)
        syncReminders(planId)
    }

    /** Makes the plan's reminders match its state: one per chosen time while it runs, none otherwise. */
    suspend fun syncReminders(planId: String) {
        val plan = plans.definition(planId)
        val state = plans.state(planId)
        val existing = dao.reminders(planId)
        val wanted = if (plan != null && state?.active == true) state.reminderTimes.distinct().sorted() else emptyList()
        // Reuse rows where possible so alarm ids stay stable.
        existing.drop(wanted.size).forEach { reminders.delete(it.id) }
        wanted.forEachIndexed { index, minutes ->
            reminders.save(
                Reminder(
                    id = existing.getOrNull(index)?.id ?: 0L,
                    type = ReminderType.PLAN,
                    hour = minutes / 60,
                    minute = minutes % 60,
                    days = PlanSchedule.reminderDays(plan!!),
                    enabled = true,
                    planId = planId,
                ),
            )
        }
    }
}
