package com.mfouad.almushaf.core.audio

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import android.os.Bundle
import androidx.media3.session.CommandButton
import androidx.media3.session.LibraryResult
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.ListenableFuture
import com.mfouad.almushaf.core.data.QuranRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.guava.future
import javax.inject.Inject

/**
 * Hosts the media session: background playback, the media notification, lock-screen and
 * headset controls, and a browsable library (reciters > surahs) for Android Auto.
 */
@AndroidEntryPoint
class PlaybackService : MediaLibraryService() {

    @Inject lateinit var engine: PlaybackEngine
    @Inject lateinit var reciters: ReciterRepository
    @Inject lateinit var quran: QuranRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var session: MediaLibrarySession? = null

    override fun onCreate() {
        super.onCreate()
        val builder = MediaLibrarySession.Builder(this, engine.sessionPlayer, LibraryCallback())
        packageManager.getLaunchIntentForPackage(packageName)?.let { launch ->
            builder.setSessionActivity(
                PendingIntent.getActivity(this, 0, launch, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT),
            )
        }
        // A Stop button in the notification and on the lock screen, beside play/pause and next/previous.
        builder.setMediaButtonPreferences(
            ImmutableList.of(
                CommandButton.Builder(CommandButton.ICON_STOP)
                    .setDisplayName(getString(R.string.audio_notification_stop))
                    .setSessionCommand(STOP_COMMAND)
                    .build(),
            ),
        )
        session = builder.build().also {
            // The app drives the player directly, so no controller connects to register the
            // session. Without this the service never shows the playback notification.
            addSession(it)
        }
        // Casting swaps the player; the session (notification, lock screen, headset) follows it.
        engine.onSessionPlayerChanged = { player -> session?.player = player }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep reciting when the app is swiped away, unless nothing is playing.
        if (!engine.state.value.playing) stopSelf()
    }

    override fun onDestroy() {
        engine.onSessionPlayerChanged = null
        session?.release()
        session = null
        engine.release()
        scope.cancel()
        super.onDestroy()
    }

    private inner class LibraryCallback : MediaLibrarySession.Callback {

        override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult {
            val defaults = MediaSession.ConnectionResult.AcceptedResultBuilder(session).build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(defaults.availableSessionCommands.buildUpon().add(STOP_COMMAND).build())
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            if (customCommand.customAction == STOP_COMMAND.customAction) {
                // Ends the recitation and removes the notification.
                engine.stop()
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
            return Futures.immediateFuture(SessionResult(SessionError.ERROR_NOT_SUPPORTED))
        }

        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<MediaItem>> = scope.future {
            LibraryResult.ofItem(folder(ROOT, getString(R.string.audio_browse_root)), params)
        }

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = scope.future {
            val items = if (parentId == ROOT) {
                reciters.reciters().map { folder("r/${it.id}", it.nameAr, it.nameEn) }
            } else {
                val reciter = parentId.removePrefix("r/").toIntOrNull()?.let { reciters.reciter(it) }
                if (reciter == null) {
                    emptyList()
                } else {
                    quran.surahs().map { surah ->
                        MediaItem.Builder()
                            .setMediaId("${reciter.id}/${surah.number}")
                            .setMediaMetadata(
                                MediaMetadata.Builder()
                                    .setTitle(surah.nameArabic)
                                    .setArtist(reciter.nameAr)
                                    .setIsBrowsable(false)
                                    .setIsPlayable(true)
                                    .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                                    .build(),
                            )
                            .build()
                    }
                }
            }
            val from = (page * pageSize).coerceAtMost(items.size)
            val to = (from + pageSize).coerceAtMost(items.size)
            LibraryResult.ofItemList(ImmutableList.copyOf(items.subList(from, to)), params)
        }

        /** A browser picked a surah: resolve the ids to playable files, continuing to the end of the Quran. */
        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: List<MediaItem>,
        ): ListenableFuture<List<MediaItem>> = scope.future {
            val first = mediaItems.firstOrNull() ?: return@future emptyList()
            val reciter = first.mediaId.substringBefore('/').toIntOrNull()?.let { reciters.reciter(it) }
            val surah = first.mediaId.substringAfter('/').toIntOrNull()
            if (reciter == null || surah == null || surah !in 1..114) return@future emptyList()
            val surahs = quran.surahs()
            // Only surahs already downloaded and verified can be played from a browser (car, watch).
            (surah..114).takeWhile { reciters.isDownloaded(reciter.id, it) }.map { s ->
                val local = reciters.audioFile(reciter.id, s)
                MediaItem.Builder()
                    .setMediaId("${reciter.id}/$s")
                    .setUri(Uri.fromFile(local))
                    .setMediaMetadata(
                        MediaMetadata.Builder().setTitle(surahs[s - 1].nameArabic).setArtist(reciter.nameAr)
                            .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC).build(),
                    )
                    .build()
            }
        }

        private fun folder(id: String, title: String, subtitle: String? = null): MediaItem = MediaItem.Builder()
            .setMediaId(id)
            .setMediaMetadata(
                MediaMetadata.Builder().setTitle(title).setSubtitle(subtitle).setIsBrowsable(true).setIsPlayable(false)
                    .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED).build(),
            )
            .build()
    }

    private companion object {
        val STOP_COMMAND = SessionCommand("com.almushaf.app.STOP", Bundle.EMPTY)
        const val ROOT = "root"
    }
}
