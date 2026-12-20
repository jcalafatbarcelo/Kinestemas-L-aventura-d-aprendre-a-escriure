package com.kitsuneproject.lletresmagiques.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.kitsuneproject.lletresmagiques.ui.theme.Wood

@Composable
internal fun AssetTexture(asset: String, modifier: Modifier, scale: ContentScale) {
    val context = LocalContext.current
    val bitmap = remember(asset) {
        runCatching {
            context.assets.open(asset).use { BitmapFactory.decodeStream(it) }
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(), contentDescription = null,
            contentScale = scale, modifier = modifier,
        )
    } else {
        Box(modifier.background(Wood))
    }
}
