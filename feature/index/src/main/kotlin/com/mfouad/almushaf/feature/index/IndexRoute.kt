package com.mfouad.almushaf.feature.index

import kotlinx.serialization.Serializable

/**
 * @param tab index of the tab to open on; see [IndexTab]
 * @param jump open the "go to" dialog straight away
 */
@Serializable
data class IndexRoute(val tab: Int = 0, val jump: Boolean = false)

enum class IndexTab { SURAHS, JUZ, QUARTERS, PAGES, SAJDAS, BOOKMARKS }
