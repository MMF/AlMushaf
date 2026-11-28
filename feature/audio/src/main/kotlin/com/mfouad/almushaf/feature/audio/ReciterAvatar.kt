package com.mfouad.almushaf.feature.audio

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mfouad.almushaf.core.audio.Reciter
import com.mfouad.almushaf.core.designsystem.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The reciter's photograph in a circle. Reciters for whom no photograph with a clear licence
 * is bundled show a plain figure instead; the app never fetches pictures from the network.
 */
@Composable
fun ReciterAvatar(reciter: Reciter?, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    val context = LocalContext.current
    val path = reciter?.image
    val bitmap by produceState<ImageBitmap?>(null, path) {
        value = if (path == null) null else withContext(Dispatchers.IO) {
            runCatching { context.assets.open(path).use(BitmapFactory::decodeStream)?.asImageBitmap() }.getOrNull()
        }
    }
    Box(
        modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, AppTheme.extra.hairline, CircleShape)
            .testTag(if (path != null) "reciter_photo" else "reciter_no_photo"),
        contentAlignment = Alignment.Center,
    ) {
        val b = bitmap
        if (b != null) {
            // The name is always written beside the picture, so the picture itself is not announced.
            Image(bitmap = b, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(size))
        } else {
            Icon(Icons.Outlined.Person, null, Modifier.size(size * 0.55f), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
