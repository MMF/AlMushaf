package com.mfouad.almushaf.core.data

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.LocalDate
import java.time.LocalDateTime

/** The current date and time; replaced in tests so planning logic can be exercised on any day. */
interface TimeSource {
    /** Today as an epoch day in the device's time zone. */
    fun today(): Long = now().toLocalDate().toEpochDay()
    fun now(): LocalDateTime

    object System : TimeSource {
        override fun now(): LocalDateTime = LocalDateTime.now()
    }
}

fun epochDayToDate(day: Long): LocalDate = LocalDate.ofEpochDay(day)

@Module
@InstallIn(SingletonComponent::class)
object TimeModule {
    @Provides
    fun timeSource(): TimeSource = TimeSource.System
}
