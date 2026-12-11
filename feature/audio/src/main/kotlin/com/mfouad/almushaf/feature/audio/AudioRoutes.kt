package com.mfouad.almushaf.feature.audio

import kotlinx.serialization.Serializable

/** Reciters. */
@Serializable
data object AudioRoute

/** One reciter's surahs: play, download, delete. */
@Serializable
data class ReciterRoute(val reciterId: Int)

/** Download queue and storage. */
@Serializable
data object DownloadsRoute

/**
 * Listening to a chosen passage, with repeats.
 * @param surah with [ayah], the passage to start with (that one ayah); 0 = where listening last was
 */
@Serializable
data class ListenRoute(val surah: Int = 0, val ayah: Int = 0)
