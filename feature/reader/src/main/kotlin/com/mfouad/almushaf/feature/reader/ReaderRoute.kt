package com.mfouad.almushaf.feature.reader

import kotlinx.serialization.Serializable

/**
 * Opens the reader. With no arguments it resumes at the last read page; [page] opens a page;
 * [surah] (+ optional [ayah]) opens the page holding that ayah and marks it.
 */
@Serializable
data class ReaderRoute(val page: Int = 0, val surah: Int = 0, val ayah: Int = 0)
