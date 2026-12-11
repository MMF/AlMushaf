package com.mfouad.almushaf

import android.app.NotificationManager
import android.app.job.JobScheduler
import android.content.Context
import android.content.pm.ShortcutManager
import android.os.Build
import android.util.Log
import java.io.File
import kotlin.concurrent.thread

/**
 * This app is published as an update of an older app with the same package (com.Quran.Tajweed,
 * a Xamarin build up to versionCode 4). Nothing of that app's is carried over. Its data stays
 * on the phone after the update, and an Auto Backup of it can come back on a new phone, so the
 * first launch clears it once, before any of this app's code reads or writes a file:
 *
 * - every file and folder in the app's storage (databases, shared_prefs, files, no_backup,
 *   cache, app_* folders) is moved aside at once and deleted on a background thread;
 * - the old app's notification channels, scheduled jobs and pinned shortcuts are removed.
 *
 * This app's own files have names the old one never used (almushaf_*), and the step runs once:
 * a marker in this app's own preferences records it. If that marker comes back with an Auto
 * Backup of this app, the data is this app's own and is kept.
 */
internal object LegacyCleanup {
    private const val PREFS = "almushaf_install"
    private const val DONE = "legacy_cleared"
    private const val TRASH = "almushaf_legacy_trash"

    /** Library files that may be written before the Application starts: kept. */
    private val keep = listOf("profileinstaller", "androidx.profileinstaller")

    fun runOnce(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(DONE, false)) {
            // A previous run may have been killed before the trash was emptied.
            emptyTrash(context)
            return
        }
        runCatching { clearStorage(context) }.onFailure { Log.w(TAG, "clearing old files failed", it) }
        runCatching { clearSystemState(context) }.onFailure { Log.w(TAG, "clearing old system state failed", it) }
        // commit, not apply: the marker must be on disk before anything else runs.
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(DONE, true).commit()
        emptyTrash(context)
    }

    private fun dataDir(context: Context): File =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) context.dataDir else context.filesDir.parentFile!!

    /** Moves everything in the app's storage into the trash folder: a rename, so it is instant. */
    private fun clearStorage(context: Context) {
        val root = dataDir(context)
        val trash = File(root, TRASH).apply { mkdirs() }
        var moved = 0
        val folders = listOf("databases", "shared_prefs", "files", "no_backup", "cache") +
            root.list().orEmpty().filter { it.startsWith("app_") }
        for (name in folders) {
            val folder = File(root, name)
            for (entry in folder.listFiles().orEmpty()) {
                if (keep.any { entry.name.startsWith(it) }) continue
                // Our own marker is written after this; nothing else of ours exists yet.
                val target = File(trash, "$name-${entry.name}-${System.nanoTime()}")
                if (entry.renameTo(target) || entry.deleteRecursively()) moved++
            }
        }
        if (moved > 0) Log.i(TAG, "cleared $moved entries left by the previous app")
    }

    private fun clearSystemState(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notifications = context.getSystemService(NotificationManager::class.java)
            notifications?.notificationChannels?.forEach { notifications.deleteNotificationChannel(it.id) }
            notifications?.notificationChannelGroups?.forEach { notifications.deleteNotificationChannelGroup(it.id) }
        }
        // The old app's scheduled jobs point at classes that no longer exist. (This app's own
        // jobs belong to WorkManager, which has not started yet and reschedules its work.)
        context.getSystemService(JobScheduler::class.java)?.cancelAll()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            val shortcuts = context.getSystemService(ShortcutManager::class.java)
            shortcuts?.removeAllDynamicShortcuts()
            shortcuts?.pinnedShortcuts?.map { it.id }?.takeIf { it.isNotEmpty() }?.let { shortcuts.disableShortcuts(it) }
        }
    }

    private fun emptyTrash(context: Context) {
        val trash = File(dataDir(context), TRASH)
        if (!trash.exists()) return
        thread(name = "legacy-cleanup", isDaemon = true) { trash.deleteRecursively() }
    }

    private const val TAG = "LegacyCleanup"
}
