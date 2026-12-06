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

/** Listening to a chosen passage, with repeats. */
@Serializable
data object ListenRoute
