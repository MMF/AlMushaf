package com.mfouad.almushaf.feature.search

import kotlinx.serialization.Serializable

/**
 * @param query search to run on opening
 * @param mode ordinal of [com.mfouad.almushaf.core.data.SearchMode] to start in
 */
@Serializable
data class SearchRoute(val query: String = "", val mode: Int = 0)
