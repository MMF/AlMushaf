package com.mfouad.almushaf.feature.reader

import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import com.mfouad.almushaf.core.designsystem.AppIcons
import com.mfouad.almushaf.core.designsystem.AppFilterChip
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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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

    // The picture is being written out: it must not be let go meanwhile.
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    // Only ever one picture: the one before is let go at once, not when the collector gets to it.
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    DisposableEffect(Unit) { onDispose { if (!busy) bitmap?.recycle() } }

    // Rendered off the main thread, again whenever a choice changes.
    LaunchedEffect(endAyah, background, size, withTranslation, reference) {
        failed = false
        val before = bitmap
        bitmap = null
        if (before != null) {
            // Once it is off the screen.
            withFrameNanos { }
            withFrameNanos { }
            if (!busy) before.recycle()
        }
        val rendered = try {
            withContext(Dispatchers.Default) {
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
        } catch (_: OutOfMemoryError) {
            null
        }
        bitmap = rendered
        failed = rendered == null
    }
    /** Writes the picture out with [write]; says so in a toast when it could not be done. */
    fun export(write: suspend (Bitmap) -> Boolean, done: String?) {
        val b = bitmap ?: return
        if (busy) return
        busy = true
        scope.launch {
            val ok = try {
                write(b)
            } catch (_: OutOfMemoryError) {
                false
            } catch (_: java.io.IOException) {
                false
            } finally {
                busy = false
            }
            val text = if (ok) done else failedText
            if (text != null) Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
        }
    }
    // Below Android 10 saving to the gallery needs a storage permission; the system file picker does not.
    val saveAs = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        if (uri != null) {
            export({ b ->
                withContext(Dispatchers.IO) {
                    runCatching { context.contentResolver.openOutputStream(uri)?.use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }.getOrNull() == true
                }
            }, savedText)
        }
    }
    val fileName = "almushaf-${surah.number}-$startAyah" + (if (endAyah != startAyah) "-$endAyah" else "") + ".png"

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().safeDrawingPadding().testTag("share_image")) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) { Icon(AppIcons.Close, stringResource(DesignR.string.common_close)) }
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
                    if (failed) {
                        Text(
                            stringResource(R.string.reader_share_render_failed),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.testTag("share_failed"),
                        )
                    } else if (b == null) {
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
                            Icon(AppIcons.Minus, stringResource(R.string.reader_share_fewer))
                        }
                        IconButton(onClick = { endAyah++ }, enabled = endAyah < lastAllowed, modifier = Modifier.testTag("share_more")) {
                            Icon(AppIcons.Add, stringResource(R.string.reader_share_more))
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = AppTheme.spacing.gutter),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ShareBackground.entries.forEach { bg ->
                        AppFilterChip(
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
                        AppFilterChip(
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
                        enabled = bitmap != null && !busy,
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                export({ b -> withContext(Dispatchers.IO) { saveToGallery(context, b, fileName) } }, savedText)
                            } else {
                                saveAs.launch(fileName)
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("share_save"),
                    ) { Text(stringResource(R.string.reader_share_save)) }
                    Button(
                        enabled = bitmap != null && !busy,
                        onClick = {
                            export({ b ->
                                ShareUtils.shareBitmap(context, b, shareTitle)
                                true
                            }, done = null)
                        },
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
