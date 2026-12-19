package com.dd3boh.outertune.ui.component.items

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import com.dd3boh.outertune.R
import com.dd3boh.outertune.constants.ThumbnailCornerRadius
import com.zionhuang.innertube.models.PlaylistItem
import com.zionhuang.innertube.models.YTItem

// The server localizes the title. Match the reserved playlist ID, never a user's title.
internal val YTItem.isFavoritesPlaylist: Boolean
    get() = this is PlaylistItem && (id == "LM" || id == "VLLM")

@Composable
internal fun YTItem.displayTitle(): String =
    if (isFavoritesPlaylist) stringResource(R.string.liked_songs) else title

@Composable
internal fun FavoritesCover(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier.clip(RoundedCornerShape(ThumbnailCornerRadius)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val side = size.minDimension
            drawRect(Brush.linearGradient(listOf(colors.tertiaryContainer, colors.primaryContainer)))
            // A twelve-petal tonal badge, sized to stay clear of the corners at list size.
            repeat(12) { petal ->
                rotate(petal * 30f) {
                    drawCircle(colors.primary, side * .145f, center - Offset(0f, side * .236f))
                }
            }
            drawCircle(colors.primary, side * .27f)
        }
        Icon(
            imageVector = Icons.Rounded.Favorite,
            contentDescription = null,
            tint = colors.onPrimary,
            modifier = Modifier.fillMaxSize(.45f),
        )
    }
}
