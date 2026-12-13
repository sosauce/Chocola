package com.sosauce.chocola.feature.playlists.presentation.components

import android.net.Uri
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.LayoutDirection
import coil3.compose.AsyncImage
import com.skydoves.cloudy.cloudy

private val FadeMask = listOf(Color.Transparent, Color.Black)

@Composable
fun bannerTextShadow(banner: Uri?): Shadow? = banner?.let {
    Shadow(color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f), blurRadius = 12f)
}

@Composable
fun PlaylistBanner(
    banner: Uri,
    modifier: Modifier = Modifier,
    vertical: Boolean = false
) {
    AsyncImage(
        model = banner,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                val brush = when {
                    vertical -> Brush.verticalGradient(FadeMask)
                    layoutDirection == LayoutDirection.Rtl -> Brush.horizontalGradient(FadeMask.reversed())
                    else -> Brush.horizontalGradient(FadeMask)
                }
                drawRect(brush = brush, blendMode = BlendMode.DstIn)
            }
            .cloudy(8)
    )
}
