package com.mfouad.almushaf.core.data

import com.mfouad.almushaf.core.model.AyahKey

/*
 * Features whose data does not exist yet as a verified, licensed dataset. Each is an interface
 * with an "unavailable" implementation, so screens can be built against it and the feature
 * appears the moment a real implementation is bound. Nothing here is ever filled with invented
 * data. See docs/content-status.md.
 */

/** A variant reading of a word, with those who read it so. */
data class Qiraah(val reading: String, val readers: List<String>)

/** Variant readings (qira'at) per word. No open, verified per-word dataset has been found. */
interface QiraatRepository {
    val available: Boolean
    suspend fun variants(ayahId: Int, wordPosition: Int): List<Qiraah>

    object Unavailable : QiraatRepository {
        override val available = false
        override suspend fun variants(ayahId: Int, wordPosition: Int) = emptyList<Qiraah>()
    }
}

/** Full syntactic analysis (i'rab) of a word. Only prose i'rab books exist; none is word-aligned and licensed. */
interface IrabRepository {
    val available: Boolean
    suspend fun irab(ayahId: Int, wordPosition: Int): String?

    object Unavailable : IrabRepository {
        override val available = false
        override suspend fun irab(ayahId: Int, wordPosition: Int): String? = null
    }
}

/** Arabic meaning of a word (gharib / mufradat). No licensed word-aligned dataset has been obtained. */
interface ArabicWordMeanings {
    val available: Boolean
    suspend fun meaning(ayahId: Int, wordPosition: Int): String?

    object Unavailable : ArabicWordMeanings {
        override val available = false
        override suspend fun meaning(ayahId: Int, wordPosition: Int): String? = null
    }
}

data class Topic(val id: Int, val parentId: Int?, val name: String)

/** A passage belonging to a topic. */
data class TopicSegment(val topicId: Int, val from: AyahKey, val to: AyahKey)

/** Thematic classification of the Quran. The printed thematic mushaf is under copyright. */
interface TopicRepository {
    val available: Boolean
    suspend fun topics(): List<Topic>
    suspend fun segments(topicId: Int): List<TopicSegment>
    suspend fun segmentsOnPage(firstAyahId: Int, lastAyahId: Int): List<TopicSegment>

    /** The topics an ayah is classified under, most specific first. */
    suspend fun topicsOf(key: AyahKey): List<Topic>

    object Unavailable : TopicRepository {
        override val available = false
        override suspend fun topics() = emptyList<Topic>()
        override suspend fun segments(topicId: Int) = emptyList<TopicSegment>()
        override suspend fun segmentsOnPage(firstAyahId: Int, lastAyahId: Int) = emptyList<TopicSegment>()
        override suspend fun topicsOf(key: AyahKey) = emptyList<Topic>()
    }
}

/** Binds the unavailable implementations. Replace a binding here when its dataset arrives. */
@dagger.Module
@dagger.hilt.InstallIn(dagger.hilt.components.SingletonComponent::class)
object PendingContentModule {
    @dagger.Provides fun topics(): TopicRepository = TopicRepository.Unavailable
    @dagger.Provides fun qiraat(): QiraatRepository = QiraatRepository.Unavailable
    @dagger.Provides fun irab(): IrabRepository = IrabRepository.Unavailable
    @dagger.Provides fun arabicMeanings(): ArabicWordMeanings = ArabicWordMeanings.Unavailable
}
