package com.mfouad.almushaf.feature.reader

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.res.ResourcesCompat
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.model.Surah
import com.mfouad.almushaf.core.mushaf.AyahImageRenderer
import com.mfouad.almushaf.core.mushaf.MushafTypefaces
import com.mfouad.almushaf.core.mushaf.ShareBackground
import com.mfouad.almushaf.core.mushaf.ShareImageSpec
import com.mfouad.almushaf.core.mushaf.ShareSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.mfouad.almushaf.core.designsystem.R as DesignR

/** Longest passage that can be shared as one image. */
private const val MAX_RANGE = 12

/**
 * Preview of an ayah (or a short passage) as a mushaf-style image, with the choices that
 * change it: where the passage ends, the paper, the shape, an optional translation line.
 */
@Composable
internal fun ShareImageDialog(viewModel: ReaderViewModel, surah: Surah, startAyah: Int, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var endAyah by rememberSaveable { mutableIntStateOf(startAyah) }
    var background by rememberSaveable { mutableStateOf(ShareBackground.PAPER) }
    var size by rememberSaveable { mutableStateOf(ShareSize.SQUARE) }
    var withTranslation by rememberSaveable { mutableStateOf(false) }
    val lastAllowed = minOf(surah.ayahCount, startAyah + MAX_RANGE - 1)

    val reference = if (endAyah == startAyah) {
        stringResource(DesignR.string.common_ayah, localizedNumber(startAyah))
    } else {
        stringResource(R.string.reader_share_ayat_range, localizedNumber(startAyah), localizedNumber(endAyah))
    }
    val mark = stringResource(R.string.reader_share_mark)
    val shareTitle = stringResource(R.string.reader_share)
    val savedText = stringResource(R.string.reader_share_saved)
    val failedText = stringResource(R.string.reader_share_save_failed)

    // Rendered off the main thread, again whenever a choice changes.
    val bitmap by produceState<Bitmap?>(null, endAyah, background, size, withTranslation, reference) {
        value = null
        value = withContext(Dispatchers.Default) {
            val first = surah.firstAyahId + startAyah - 1
            val words = viewModel.shareWords(first, first + (endAyah - startAyah))
            if (words.isEmpty()) return@withContext null
            AyahImageRenderer.render(
                ShareImageSpec(
                    words = words,
                    size = size,
                    background = background,
                    surahNameGlyphs = MushafTypefaces.surahNameGlyph(surah.number) + MushafTypefaces.SURAH_WORD_GLYPH,
                    surahNameFont = viewModel.surahNameTypeface,
                    reference = reference,
                    mark = mark,
                    labelFont = ResourcesCompat.getFont(context, DesignR.font.ibm_plex_sans_arabic_medium) ?: android.graphics.Typeface.DEFAULT,
                    translation = if (withTranslation) viewModel.translationRange(surah.number, startAyah, endAyah) else null,
                ),
            )
        }
    }
    // Below Android 10 saving to the gallery needs a storage permission; the system file picker does not.
    val saveAs = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        val b = bitmap
        if (uri != null && b != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching { context.contentResolver.openOutputStream(uri)?.use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }.isSuccess
                }
                Toast.makeText(context, if (ok) savedText else failedText, Toast.LENGTH_SHORT).show()
            }
        }
    }
    val fileName = "almushaf-${surah.number}-$startAyah" + (if (endAyah != startAyah) "-$endAyah" else "") + ".png"

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().safeDrawingPadding().testTag("share_image")) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, stringResource(DesignR.string.common_close)) }
                    Text(stringResource(R.string.reader_share), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f).padding(start = 8.dp))
                    TextButton(
                        onClick = {
                            scope.launch {
                                val text = viewModel.shareTextRange(surah.number, startAyah, endAyah)
                                val suffix = if (endAyah == startAyah) "$startAyah" else "$startAyah-$endAyah"
                                ShareUtils.shareText(context, "﴿$text﴾ [${surah.nameArabic}: $suffix]", shareTitle)
                            }
                        },
                        modifier = Modifier.testTag("share_as_text"),
                    ) { Text(stringResource(R.string.reader_share_as_text)) }
                }
                Box(Modifier.weight(1f).fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    val b = bitmap
                    if (b == null) {
                        CircularProgressIndicator(Modifier.size(32.dp))
                    } else {
                        Image(
                            bitmap = b.asImageBitmap(),
                            contentDescription = stringResource(R.string.reader_share_preview),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().testTag("share_preview"),
                        )
                    }
                }
                if (lastAllowed > startAyah) {
                    Row(Modifier.padding(horizontal = AppTheme.spacing.gutter), verticalAlignment = Alignment.CenterVertically) {
                        val count = endAyah - startAyah + 1
                        Text(
                            pluralStringResource(DesignR.plurals.common_ayah_count, count, localizedNumber(count)),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { endAyah-- }, enabled = endAyah > startAyah, modifier = Modifier.testTag("share_fewer")) {
                            Icon(Icons.Filled.Remove, stringResource(R.string.reader_share_fewer))
                        }
                        IconButton(onClick = { endAyah++ }, enabled = endAyah < lastAllowed, modifier = Modifier.testTag("share_more")) {
                            Icon(Icons.Filled.Add, stringResource(R.string.reader_share_more))
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = AppTheme.spacing.gutter),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ShareBackground.entries.forEach { bg ->
                        FilterChip(
                            selected = background == bg,
                            onClick = { background = bg },
                            label = {
                                Text(
                                    stringResource(
                                        when (bg) {
                                            ShareBackground.PAPER -> R.string.reader_share_bg_paper
                                            ShareBackground.WHITE -> R.string.reader_bg_white
                                            ShareBackground.DARK -> R.string.reader_bg_dark
                                        },
                                    ),
                                )
                            },
                            modifier = Modifier.testTag("share_bg_${bg.name}"),
                        )
                    }
                    ShareSize.entries.forEach { s ->
                        FilterChip(
                            selected = size == s,
                            onClick = { size = s },
                            label = {
                                Text(
                                    stringResource(
                                        when (s) {
                                            ShareSize.SQUARE -> R.string.reader_share_size_square
                                            ShareSize.STORY -> R.string.reader_share_size_story
                                            ShareSize.LANDSCAPE -> R.string.reader_share_size_landscape
                                        },
                                    ),
                                )
                            },
                            modifier = Modifier.testTag("share_size_${s.name}"),
                        )
                    }
                }
                Row(Modifier.padding(horizontal = AppTheme.spacing.gutter, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.reader_share_translation), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Switch(checked = withTranslation, onCheckedChange = { withTranslation = it }, modifier = Modifier.testTag("share_translation"))
                }
                Row(Modifier.fillMaxWidth().padding(AppTheme.spacing.gutter), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        enabled = bitmap != null,
                        onClick = {
                            val b = bitmap ?: return@OutlinedButton
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { saveToGallery(context, b, fileName) }
                                    Toast.makeText(context, if (ok) savedText else failedText, Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                saveAs.launch(fileName)
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("share_save"),
                    ) { Text(stringResource(R.string.reader_share_save)) }
                    Button(
                        enabled = bitmap != null,
                        onClick = { bitmap?.let { b -> scope.launch { ShareUtils.shareBitmap(context, b, shareTitle) } } },
                        modifier = Modifier.weight(1f).testTag("share_send"),
                    ) { Text(stringResource(R.string.reader_action_share)) }
                }
            }
        }
    }
}

/** Adds the image to the device's pictures (Android 10 and later; needs no permission). */
private fun saveToGallery(context: Context, bitmap: Bitmap, name: String): Boolean = runCatching {
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, name)
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/AlMushaf")
    }
    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
    context.contentResolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } ?: return false
    true
}.getOrDefault(false)
