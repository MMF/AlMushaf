package com.mfouad.almushaf.core.audio

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.CommandButton
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.guava.future
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Hosts the media session: background playback, the media notification, lock-screen and
 * headset controls, and the browsable library that Android Auto draws its screens from.
 * The library itself is [ListeningLibrary]; this class only translates it for media browsers.
 */
@AndroidEntryPoint
class PlaybackService : MediaLibraryService() {

    @Inject lateinit var engine: PlaybackEngine
    @Inject lateinit var reciters: ReciterRepository
    @Inject lateinit var library: ListeningLibrary

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var session: MediaLibrarySession? = null
    private var repeating = false

    override fun onCreate() {
        super.onCreate()
        val builder = MediaLibrarySession.Builder(this, engine.sessionPlayer, LibraryCallback())
        packageManager.getLaunchIntentForPackage(packageName)?.let { launch ->
            builder.setSessionActivity(
                PendingIntent.getActivity(this, 0, launch, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT),
            )
        }
        builder.setMediaButtonPreferences(buttons())
        session = builder.build().also {
            // The app drives the player directly, so no controller connects to register the
            // session. Without this the service never shows the playback notification.
            addSession(it)
        }
        // Casting swaps the player; the session (notification, lock screen, headset) follows it.
        engine.onSessionPlayerChanged = { player -> session?.player = player }
        scope.launch { library.warmUp() }
    }

    /** Beside play/pause and next/previous ayah: repeat, previous and next surah, change reciter, stop. */
    private fun buttons(): ImmutableList<CommandButton> = ImmutableList.of(
        button(if (repeating) CommandButton.ICON_REPEAT_ONE else CommandButton.ICON_REPEAT_OFF, R.string.library_action_repeat, REPEAT_COMMAND),
        button(CommandButton.ICON_REWIND, R.string.library_action_previous_surah, PREVIOUS_SURAH_COMMAND),
        button(CommandButton.ICON_FAST_FORWARD, R.string.library_action_next_surah, NEXT_SURAH_COMMAND),
        button(CommandButton.ICON_ARTIST, R.string.library_action_reciter, RECITER_COMMAND),
        button(CommandButton.ICON_STOP, R.string.audio_notification_stop, STOP_COMMAND),
    )

    private fun button(icon: Int, label: Int, command: SessionCommand) =
        CommandButton.Builder(icon).setDisplayName(getString(label)).setSessionCommand(command).build()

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
            val commands = defaults.availableSessionCommands.buildUpon()
            CUSTOM_COMMANDS.forEach { commands.add(it) }
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session).setAvailableSessionCommands(commands.build()).build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> = scope.future {
            when (customCommand.customAction) {
                // Ends the recitation and removes the notification.
                STOP_COMMAND.customAction -> engine.stop()
                REPEAT_COMMAND.customAction -> {
                    repeating = library.toggleRepeat()
                    this@PlaybackService.session?.setMediaButtonPreferences(buttons())
                }
                NEXT_SURAH_COMMAND.customAction -> library.nextSurah()
                PREVIOUS_SURAH_COMMAND.customAction -> library.previousSurah()
                RECITER_COMMAND.customAction -> library.nextReciter()
                else -> return@future SessionResult(SessionError.ERROR_NOT_SUPPORTED)
            }
            SessionResult(SessionResult.RESULT_SUCCESS)
        }

        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<MediaItem>> {
            // Tells Android Auto to draw folders and tracks as lists and that voice and typed search work.
            val extras = Bundle().apply {
                putInt(CONTENT_STYLE_BROWSABLE, CONTENT_STYLE_LIST)
                putInt(CONTENT_STYLE_PLAYABLE, CONTENT_STYLE_LIST)
                putBoolean(SEARCH_SUPPORTED, true)
            }
            val root = MediaItem.Builder().setMediaId(ListeningLibrary.ROOT)
                .setMediaMetadata(MediaMetadata.Builder().setTitle(getString(R.string.audio_browse_root)).setIsBrowsable(true).setIsPlayable(false).setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED).build())
                .build()
            return Futures.immediateFuture(LibraryResult.ofItem(root, LibraryParams.Builder().setExtras(extras).build()))
        }

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = scope.future {
            val items = library.children(parentId).map { it.toMediaItem() }
            LibraryResult.ofItemList(paged(items, page, pageSize), params)
        }

        override fun onGetItem(session: MediaLibrarySession, browser: MediaSession.ControllerInfo, mediaId: String): ListenableFuture<LibraryResult<MediaItem>> =
            scope.future { LibraryResult.ofItem(LibraryNode(mediaId, mediaId, playable = true).toMediaItem(), null) }

        override fun onSearch(session: MediaLibrarySession, browser: MediaSession.ControllerInfo, query: String, params: LibraryParams?): ListenableFuture<LibraryResult<Void>> =
            scope.future {
                session.notifySearchResultChanged(browser, query, library.search(query).size, params)
                LibraryResult.ofVoid()
            }

        override fun onGetSearchResult(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            query: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = scope.future {
            LibraryResult.ofItemList(paged(library.search(query).map { it.toMediaItem() }, page, pageSize), params)
        }

        /**
         * Something was chosen in a browser, or asked for by voice ("play Surah al-Kahf",
         * «شغّل سورة الكهف»). The item is resolved to a library id; the player then hands that
         * id to the library, which starts the right surah, juz or plan.
         */
        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: List<MediaItem>,
        ): ListenableFuture<List<MediaItem>> = scope.future {
            val first = mediaItems.firstOrNull() ?: return@future emptyList()
            val query = first.requestMetadata.searchQuery
            val id = if (first.mediaId.isNotEmpty() && query == null) first.mediaId else library.resolveVoiceRequest(query)
            listOfNotNull(id?.let { MediaItem.Builder().setMediaId(it).build() })
        }

        private fun paged(items: List<MediaItem>, page: Int, pageSize: Int): ImmutableList<MediaItem> {
            if (pageSize <= 0 || pageSize == Int.MAX_VALUE) return ImmutableList.copyOf(items)
            val from = (page.toLong() * pageSize).coerceAtMost(items.size.toLong()).toInt()
            return ImmutableList.copyOf(items.subList(from, minOf(items.size, from + pageSize)))
        }

        private suspend fun LibraryNode.toMediaItem(): MediaItem {
            val image = reciterId?.let { reciters.reciter(it)?.image }
            val art = if (browsable && reciterId == null) null else library.artwork(surah, reciterId, image)
            return MediaItem.Builder()
                .setMediaId(id)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(title)
                        .setSubtitle(subtitle)
                        .setArtist(subtitle)
                        .setIsBrowsable(browsable)
                        .setIsPlayable(playable)
                        .setMediaType(
                            when {
                                browsable -> MediaMetadata.MEDIA_TYPE_FOLDER_MIXED
                                id.startsWith("plan/") || id.startsWith("juz/") -> MediaMetadata.MEDIA_TYPE_PLAYLIST
                                else -> MediaMetadata.MEDIA_TYPE_MUSIC
                            },
                        )
                        .apply { art?.let { setArtworkData(it, MediaMetadata.PICTURE_TYPE_FRONT_COVER) } }
                        .build(),
                )
                .build()
        }
    }

    private companion object {
        val STOP_COMMAND = SessionCommand("com.almushaf.app.STOP", Bundle.EMPTY)
        val REPEAT_COMMAND = SessionCommand("com.almushaf.app.REPEAT", Bundle.EMPTY)
        val NEXT_SURAH_COMMAND = SessionCommand("com.almushaf.app.NEXT_SURAH", Bundle.EMPTY)
        val PREVIOUS_SURAH_COMMAND = SessionCommand("com.almushaf.app.PREVIOUS_SURAH", Bundle.EMPTY)
        val RECITER_COMMAND = SessionCommand("com.almushaf.app.RECITER", Bundle.EMPTY)
        val CUSTOM_COMMANDS = listOf(STOP_COMMAND, REPEAT_COMMAND, NEXT_SURAH_COMMAND, PREVIOUS_SURAH_COMMAND, RECITER_COMMAND)

        // Android Auto's content-style keys (androidx.media.utils.MediaConstants).
        const val CONTENT_STYLE_BROWSABLE = "android.media.browse.CONTENT_STYLE_BROWSABLE_HINT"
        const val CONTENT_STYLE_PLAYABLE = "android.media.browse.CONTENT_STYLE_PLAYABLE_HINT"
        const val CONTENT_STYLE_LIST = 1
        const val SEARCH_SUPPORTED = "android.media.browse.SEARCH_SUPPORTED"
    }
}
