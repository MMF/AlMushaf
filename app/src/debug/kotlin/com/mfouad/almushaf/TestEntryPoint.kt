package com.mfouad.almushaf

import com.mfouad.almushaf.core.data.AnnotationRepository
import com.mfouad.almushaf.core.data.ReadingRepository
import com.mfouad.almushaf.core.database.user.UserDatabase
import com.mfouad.almushaf.core.datastore.UserPreferencesStore
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Debug builds only: lets instrumented tests reach the app's own singletons to arrange state
 * and check results. Lives here, not in androidTest, because Hilt builds the app component
 * from the app's sources.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface TestEntryPoint {
    fun preferences(): UserPreferencesStore
    fun userDatabase(): UserDatabase
    fun annotations(): AnnotationRepository
    fun reading(): ReadingRepository
    fun readingStats(): com.mfouad.almushaf.core.data.ReadingStatsRepository
    fun readingStatsDao(): com.mfouad.almushaf.core.database.user.ReadingStatsDao
    fun khatmat(): com.mfouad.almushaf.core.data.KhatmahRepository
    fun engine(): com.mfouad.almushaf.core.audio.PlaybackEngine
    fun library(): com.mfouad.almushaf.core.audio.ListeningLibrary
    fun playlist(): com.mfouad.almushaf.core.audio.PlaylistPlayer
    fun plans(): com.mfouad.almushaf.core.data.PlanRepository
    fun planManager(): com.mfouad.almushaf.core.reminders.PlanManager
    fun reminders(): com.mfouad.almushaf.core.reminders.ReminderRepository
}
