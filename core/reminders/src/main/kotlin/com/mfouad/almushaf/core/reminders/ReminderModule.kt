package com.mfouad.almushaf.core.reminders

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class ReminderModule {
    @Binds
    abstract fun alarmScheduler(impl: SystemAlarmScheduler): AlarmScheduler
}
