package com.chuhari.village.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Scale
import java.io.File

private const val IMAGE_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36"

/**
 * Zero-overhead Coil image loader:
 * - Single AsyncImage node (no duplicate modifier / wrapper Box)
 * - Bounded pixel decode size (RGB_565 + Hardware bitmaps enabled globally in Application)
 * - No per-scroll crossfade alpha animation so recycled list items paint in 1 frame
 */
@Composable
fun VillageRemoteOrLocalImage(
    imageSource: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.FillBounds,
    preserveOriginalAspect: Boolean = false,
    maxSizePx: Int = if (preserveOriginalAspect) 640 else 540,
    fallback: @Composable () -> Unit
) {
    val clean = imageSource?.trim().orEmpty()
    if (clean.isBlank()) {
        fallback()
        return
    }

    val model: Any? = remember(clean) {
        if (clean.startsWith("http://", ignoreCase = true) ||
            clean.startsWith("https://", ignoreCase = true)
        ) {
            clean
        } else {
            val file = File(clean)
            if (file.exists()) file else null
        }
    }

    if (model == null) {
        fallback()
        return
    }

    val context = LocalContext.current
    val request = remember(model, maxSizePx) {
        ImageRequest.Builder(context)
            .data(model)
            .addHeader("User-Agent", IMAGE_USER_AGENT)
            .size(maxSizePx)
            .scale(Scale.FIT)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .allowRgb565(true)
            .crossfade(false)
            .build()
    }

    var loadFailed by remember(model) { mutableStateOf(false) }

    if (loadFailed) {
        fallback()
    } else {
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
            onError = { loadFailed = true }
        )
    }
}
