package com.mfouad.almushaf.core.data

import com.mfouad.almushaf.core.database.user.AnnotationDao
import com.mfouad.almushaf.core.database.user.BookmarkEntity
import com.mfouad.almushaf.core.database.user.BookmarkFolderEntity
import com.mfouad.almushaf.core.database.user.HighlightEntity
import com.mfouad.almushaf.core.model.AyahKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class Bookmark(
    val id: Long,
    val ayah: AyahKey,
    val isPage: Boolean,
    val color: Int,
    val folderId: Long?,
    val createdAt: Long,
)

data class BookmarkFolder(val id: Long, val name: String)

data class Note(val ayah: AyahKey, val text: String, val updatedAt: Long)

/** Bookmarks, notes and highlights. All keyed on canonical ayah keys. */
@Singleton
class AnnotationRepository @Inject constructor(
    private val dao: AnnotationDao,
) {
    val bookmarks: Flow<List<Bookmark>> = dao.observeBookmarks().map { list ->
        list.map { Bookmark(it.id, AyahKey(it.surah, it.ayah), it.isPage, it.color, it.folderId, it.createdAt) }
    }

    val folders: Flow<List<BookmarkFolder>> = dao.observeFolders().map { list ->
        list.map { BookmarkFolder(it.id, it.name) }
    }

    val notes: Flow<List<Note>> = dao.observeNotes().map { list ->
        list.map { Note(AyahKey(it.surah, it.ayah), it.text, it.updatedAt) }
    }

    /** Highlight colour index per ayah. */
    val highlights: Flow<Map<AyahKey, Int>> = dao.observeHighlights().map { list ->
        list.associate { AyahKey(it.surah, it.ayah) to it.color }
    }

    /** Adds the bookmark, or removes it when it already exists. Returns true when added. */
    suspend fun toggleBookmark(ayah: AyahKey, isPage: Boolean, color: Int = 0): Boolean {
        val existing = dao.bookmark(ayah.surah, ayah.ayah, isPage)
        return if (existing != null) {
            dao.deleteBookmarkById(existing.id)
            false
        } else {
            dao.insertBookmark(
                BookmarkEntity(
                    surah = ayah.surah, ayah = ayah.ayah, isPage = isPage, color = color,
                    folderId = null, createdAt = System.currentTimeMillis(),
                ),
            )
            true
        }
    }

    suspend fun deleteBookmark(id: Long) = dao.deleteBookmarkById(id)
    suspend fun moveBookmark(id: Long, folderId: Long?) = dao.moveBookmark(id, folderId)
    suspend fun recolorBookmark(id: Long, color: Int) = dao.recolorBookmark(id, color)

    suspend fun createFolder(name: String): Long =
        dao.insertFolder(BookmarkFolderEntity(name = name.trim(), createdAt = System.currentTimeMillis()))

    suspend fun renameFolder(id: Long, name: String) = dao.renameFolder(id, name.trim())
    suspend fun deleteFolder(id: Long) = dao.deleteFolder(id)

    suspend fun note(ayah: AyahKey): String? = dao.note(ayah.surah, ayah.ayah)?.text

    /** Saves the note; a blank text deletes it. */
    suspend fun saveNote(ayah: AyahKey, text: String) =
        dao.saveNote(ayah.surah, ayah.ayah, text.trim(), System.currentTimeMillis())

    /** Sets the highlight colour, or clears it when [color] is null. */
    suspend fun setHighlight(ayah: AyahKey, color: Int?) {
        if (color == null) {
            dao.deleteHighlight(ayah.surah, ayah.ayah)
        } else {
            dao.insertHighlight(
                HighlightEntity(surah = ayah.surah, ayah = ayah.ayah, color = color, createdAt = System.currentTimeMillis()),
            )
        }
    }
}
