package com.mfouad.almushaf.core.reminders

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.mfouad.almushaf.core.data.TimeSource
import com.mfouad.almushaf.core.database.user.UserDatabase
import com.mfouad.almushaf.core.model.Reminder
import com.mfouad.almushaf.core.model.ReminderSchedule
import com.mfouad.almushaf.core.model.ReminderType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneId

private class FakeScheduler : AlarmScheduler {
    val scheduled = HashMap<Long, Long>()
    var exact = true
    override fun canScheduleExact() = exact
    override fun schedule(reminderId: Long, triggerAtMillis: Long) {
        scheduled[reminderId] = triggerAtMillis
    }
    override fun cancel(reminderId: Long) {
        scheduled.remove(reminderId)
    }
}

@RunWith(AndroidJUnit4::class)
class ReminderRepositoryTest {
    private lateinit var db: UserDatabase
    private lateinit var repo: ReminderRepository
    private val scheduler = FakeScheduler()
    // A Wednesday morning.
    private var now = LocalDateTime.of(2026, 11, 25, 7, 0)
    private val time = object : TimeSource {
        override fun now() = now
    }

    private fun millis(t: LocalDateTime) = t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), UserDatabase::class.java).build()
        repo = ReminderRepository(db.reminderDao(), scheduler, time)
    }

    @After fun tearDown() = db.close()

    @Test fun savingADailyReminderSetsTheAlarmForItsNextTime() = runTest {
        val id = repo.save(Reminder(0, ReminderType.WIRD, 20, 30, ReminderSchedule.EVERY_DAY, enabled = true))
        assertThat(id).isGreaterThan(0)
        assertThat(scheduler.scheduled[id]).isEqualTo(millis(LocalDateTime.of(2026, 11, 25, 20, 30)))
        assertThat(repo.reminders.first().single().hour).isEqualTo(20)

        // Changing the time moves the alarm instead of adding a second one.
        repo.save(repo.get(id)!!.copy(hour = 6, minute = 0))
        assertThat(scheduler.scheduled).hasSize(1)
        assertThat(scheduler.scheduled[id]).isEqualTo(millis(LocalDateTime.of(2026, 11, 26, 6, 0)))
    }

    @Test fun kahfReminderAlwaysRingsOnFriday() = runTest {
        val id = repo.save(Reminder(0, ReminderType.KAHF, 9, 0, ReminderSchedule.EVERY_DAY, enabled = true))
        assertThat(repo.get(id)!!.days).containsExactly(DayOfWeek.FRIDAY)
        assertThat(scheduler.scheduled[id]).isEqualTo(millis(LocalDateTime.of(2026, 11, 27, 9, 0)))
    }

    @Test fun turningOffCancelsAndTurningOnSchedulesAgain() = runTest {
        val id = repo.save(Reminder(0, ReminderType.REVIEW, 18, 0, ReminderSchedule.EVERY_DAY, enabled = true))
        repo.setEnabled(id, false)
        assertThat(scheduler.scheduled).isEmpty()
        repo.setEnabled(id, true)
        assertThat(scheduler.scheduled).containsKey(id)
        repo.delete(id)
        assertThat(scheduler.scheduled).isEmpty()
        assertThat(repo.reminders.first()).isEmpty()
    }

    @Test fun afterRingingTheNextOccurrenceIsScheduled() = runTest {
        val id = repo.save(Reminder(0, ReminderType.WIRD, 20, 30, ReminderSchedule.EVERY_DAY, enabled = true))
        now = LocalDateTime.of(2026, 11, 25, 20, 30, 5)
        repo.scheduleNext(id)
        assertThat(scheduler.scheduled[id]).isEqualTo(millis(LocalDateTime.of(2026, 11, 26, 20, 30)))
    }

    @Test fun rebootRestoresEveryEnabledAlarm() = runTest {
        val a = repo.save(Reminder(0, ReminderType.WIRD, 5, 0, ReminderSchedule.EVERY_DAY, enabled = true))
        val b = repo.save(Reminder(0, ReminderType.KAHF, 9, 0, setOf(DayOfWeek.FRIDAY), enabled = true))
        val off = repo.save(Reminder(0, ReminderType.REVIEW, 9, 0, ReminderSchedule.EVERY_DAY, enabled = false))
        scheduler.scheduled.clear() // what a reboot does
        repo.rescheduleAll()
        assertThat(scheduler.scheduled.keys).containsExactly(a, b)
        assertThat(scheduler.scheduled).doesNotContainKey(off)
    }

    @Test fun reportsWhetherExactAlarmsAreAllowed() {
        scheduler.exact = false
        assertThat(repo.exactAlarmsAllowed).isFalse()
    }
}
