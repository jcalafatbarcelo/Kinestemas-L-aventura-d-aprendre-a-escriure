package com.kitsuneproject.lletresmagiques.ui.components

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import com.kitsuneproject.lletresmagiques.Difficulty

/** Validated shield artwork per level; always fit whole, never cropped. */
@Composable
internal fun ShieldIcon(difficulty: Difficulty, modifier: Modifier = Modifier) {
    AssetTexture(
        when (difficulty) {
            Difficulty.EASY -> "art/shield-easy.webp"
            Difficulty.MEDIUM -> "art/shield-medium.webp"
            Difficulty.HARD -> "art/shield-hard.webp"
        },
        modifier.aspectRatio(0.83f),
        ContentScale.Fit,
    )
}
