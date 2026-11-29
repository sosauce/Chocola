package com.sosauce.chocola.feature.playing.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.kmpalette.color
import com.kmpalette.rememberDominantColorState

@Composable
fun AnimatedArtworkBackground(artUri: Any?, modifier: Modifier = Modifier) {
    val fallbackColor = MaterialTheme.colorScheme.surface
    val color = artworkColor(artUri) ?: fallbackColor
    Box(modifier.fillMaxSize()) {
        AnimatedGradientBackground(color = color)
    }
}

@Composable
private fun artworkColor(artUri: Any?): Color? = key(artUri) {
    val context = LocalContext.current
    val state = rememberDominantColorState()
    LaunchedEffect(artUri) {
        if (artUri != null) {
            val result = SingletonImageLoader.get(context).execute(
                ImageRequest.Builder(context).data(artUri).size(96).allowHardware(false).build()
            )
            result.image?.toBitmap()?.let { state.updateFrom(it.asImageBitmap()) }
        }
    }
    val palette = state.result?.paletteOrNull
    palette?.vibrantSwatch?.color ?: palette?.dominantSwatch?.color ?: palette?.mutedSwatch?.color
}
