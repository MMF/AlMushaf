package com.mfouad.almushaf.feature.index

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.Hairline
import com.mfouad.almushaf.core.designsystem.MarkerColors
import com.mfouad.almushaf.core.designsystem.displayName
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.designsystem.R as DesignR

@Composable
internal fun BookmarksTab(
    data: BookmarksData,
    viewModel: IndexViewModel,
    onOpenPage: (Int) -> Unit,
    onOpenAyah: (Int, Int) -> Unit,
) {
    // null = all, otherwise a folder id.
    var folderFilter by rememberSaveable { mutableStateOf<Long?>(null) }
    var showNewFolder by rememberSaveable { mutableStateOf(false) }
    val shown = data.bookmarks.filter { folderFilter == null || it.bookmark.folderId == folderFilter }

    if (data.bookmarks.isEmpty() && data.notes.isEmpty()) {
        EmptyState(
            icon = { Icon(Icons.Outlined.BookmarkBorder, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant) },
            title = stringResource(R.string.index_bookmarks_empty_title),
            body = stringResource(R.string.index_bookmarks_empty_body),
        )
        return
    }

    LazyColumn(Modifier.fillMaxSize().testTag("bookmark_list"), contentPadding = PaddingValues(bottom = 24.dp)) {
        item(key = "folders") {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = AppTheme.spacing.lg, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = folderFilter == null,
                    onClick = { folderFilter = null },
                    label = { Text(stringResource(R.string.index_bookmarks_all)) },
                )
                data.folders.forEach { folder ->
                    FilterChip(
                        selected = folderFilter == folder.id,
                        onClick = { folderFilter = if (folderFilter == folder.id) null else folder.id },
                        label = { Text(folder.name) },
                    )
                }
                IconButton(onClick = { showNewFolder = true }, modifier = Modifier.testTag("new_folder")) {
                    Icon(Icons.Outlined.Add, stringResource(R.string.index_folder_new))
                }
            }
        }
        items(shown, key = { "b${it.bookmark.id}" }) { row ->
            BookmarkItem(row, data, viewModel, onOpenPage, onOpenAyah)
        }
        if (folderFilter != null) {
            item(key = "delete_folder") {
                TextButton(
                    onClick = {
                        folderFilter?.let(viewModel::deleteFolder)
                        folderFilter = null
                    },
                    modifier = Modifier.padding(horizontal = AppTheme.spacing.md),
                ) {
                    Icon(Icons.Outlined.DeleteOutline, null)
                    Text(stringResource(R.string.index_folder_delete), Modifier.padding(start = 8.dp))
                }
            }
        }
        if (data.notes.isNotEmpty() && folderFilter == null) {
            item(key = "notes_header") {
                Text(
                    stringResource(R.string.index_notes),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(start = AppTheme.spacing.gutter, end = AppTheme.spacing.gutter, top = 20.dp, bottom = 4.dp)
                        .semantics { heading() },
                )
            }
            items(data.notes, key = { "n${it.note.ayah}" }) { row ->
                Column(
                    Modifier
                        .clickable(role = Role.Button) { onOpenAyah(row.note.ayah.surah, row.note.ayah.ayah) }
                        .testTag("note_${row.note.ayah}"),
                ) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(start = AppTheme.spacing.gutter, end = 4.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.EditNote, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                            Text(
                                stringResource(DesignR.string.common_surah_ayah, row.surah.displayName(), localizedNumber(row.note.ayah.ayah)),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                row.note.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = { viewModel.deleteNote(row.note.ayah) }) {
                            Icon(Icons.Outlined.DeleteOutline, stringResource(DesignR.string.common_delete))
                        }
                    }
                    Hairline(Modifier.padding(start = 58.dp))
                }
            }
        }
    }

    if (showNewFolder) {
        var name by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolder = false },
            title = { Text(stringResource(R.string.index_folder_new)) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.index_folder_name)) },
                    modifier = Modifier.testTag("folder_name"),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        viewModel.createFolder(name)
                        showNewFolder = false
                    },
                ) { Text(stringResource(DesignR.string.common_save)) }
            },
            dismissButton = { TextButton(onClick = { showNewFolder = false }) { Text(stringResource(DesignR.string.common_cancel)) } },
        )
    }
}

@Composable
private fun BookmarkItem(
    row: BookmarkRow,
    data: BookmarksData,
    viewModel: IndexViewModel,
    onOpenPage: (Int) -> Unit,
    onOpenAyah: (Int, Int) -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val b = row.bookmark
    Column(
        Modifier
            .clickable(role = Role.Button) { if (b.isPage) onOpenPage(row.page) else onOpenAyah(b.ayah.surah, b.ayah.ayah) }
            .testTag("bookmark_${b.id}"),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(start = AppTheme.spacing.gutter, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Bookmark, null, tint = MarkerColors.bookmark(b.color), modifier = Modifier.size(28.dp))
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(
                    text = if (b.isPage) {
                        stringResource(DesignR.string.common_page, localizedNumber(row.page))
                    } else {
                        stringResource(DesignR.string.common_surah_ayah, row.surah.displayName(), localizedNumber(b.ayah.ayah))
                    },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val folder = data.folders.firstOrNull { it.id == b.folderId }?.name
                Text(
                    text = listOfNotNull(
                        if (b.isPage) row.surah.displayName() else stringResource(DesignR.string.common_page, localizedNumber(row.page)),
                        folder,
                    ).joinToString("  ·  "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Box {
                IconButton(onClick = { menu = true }, modifier = Modifier.testTag("bookmark_menu_${b.id}")) {
                    Icon(Icons.Outlined.MoreVert, stringResource(R.string.index_bookmark_options))
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    Row(Modifier.padding(horizontal = 8.dp)) {
                        MarkerColors.bookmark.forEachIndexed { i, color ->
                            val label = stringResource(R.string.index_bookmark_color, localizedNumber(i + 1))
                            Box(
                                Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable(onClickLabel = label) {
                                        viewModel.recolorBookmark(b.id, i)
                                        menu = false
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    if (b.color == i) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                    label, tint = color,
                                )
                            }
                        }
                    }
                    HorizontalDivider()
                    if (b.folderId != null) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.index_folder_none)) },
                            onClick = {
                                viewModel.moveBookmark(b.id, null)
                                menu = false
                            },
                        )
                    }
                    data.folders.filter { it.id != b.folderId }.forEach { folder ->
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.index_folder_move_to, folder.name)) },
                            onClick = {
                                viewModel.moveBookmark(b.id, folder.id)
                                menu = false
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(DesignR.string.common_delete)) },
                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null) },
                        onClick = {
                            viewModel.deleteBookmark(b.id)
                            menu = false
                        },
                    )
                }
            }
        }
        Hairline(Modifier.padding(start = 62.dp))
    }
}

@Composable
internal fun EmptyState(icon: @Composable () -> Unit, title: String, body: String) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        icon()
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp), textAlign = TextAlign.Center)
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}
