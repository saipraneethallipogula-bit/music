package com.shiny.music.ui.liquid.player.styles

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import com.shiny.music.LocalPlayerConnection
import com.shiny.music.ui.liquid.Artwork
import com.shiny.music.ui.liquid.LiquidPrefs
import com.shiny.music.ui.liquid.player.NowPlayingBackground
import com.shiny.music.ui.liquid.player.rememberAppleCover
import com.shiny.music.ui.liquid.player.rememberNowPlayingBackdrop
import com.shiny.music.artwork.ArtworkMatcher
import com.shiny.music.utils.rememberPreference
import com.shiny.music.ui.utils.resize

/**
 * Reels player presentation.
 *
 * Phase B establishes the edge-to-edge artwork stage and Shiny's existing artwork scrims.
 * Playback, gestures, lyrics and controls are intentionally added in later phases.
 */
@Composable
internal fun ReelsPlayer() {
    val playerConnection = LocalPlayerConnection.current ?: return
    val metadata by playerConnection.mediaMetadata.collectAsState()
    val artworkUrl = metadata?.thumbnailUrl
    val context = LocalContext.current

    // Match the full-screen artwork resolution used by Shiny's original Now Playing stage.
    val screenPx = remember(context) {
        context.resources.displayMetrics.let { minOf(it.widthPixels, it.heightPixels) }
    }
    val coverPx = remember(screenPx) { ArtworkMatcher.sizeFor(screenPx) }
    val appleCoversEnabled by rememberPreference(LiquidPrefs.AppleCovers, true)
    val appleCover = rememberAppleCover(
        metadata = metadata,
        next = {
            val player = playerConnection.player
            val index = player.nextMediaItemIndex
            if (index in 0 until player.mediaItemCount) player.getMediaItemAt(index).metadata else null
        },
        enabled = appleCoversEnabled,
        sizePx = coverPx,
    )
    val artworkModel = remember(artworkUrl, appleCover) {
        appleCover?.large ?: artworkUrl?.resize(1080, 1080) ?: artworkUrl
    }

    // Keep Shiny's artwork-derived background alive behind the cover while it loads.
    val backdropUrl = appleCover?.small ?: artworkUrl
    val backdrop = rememberNowPlayingBackdrop(backdropUrl)
    val isPlaying by playerConnection.isPlaying.collectAsState()

    Box(Modifier.fillMaxSize()) {
        NowPlayingBackground(
            backdrop = backdrop,
            playing = isPlaying,
            modifier = Modifier.fillMaxSize(),
        )

        Artwork(
            model = artworkModel,
            fallbackModel = artworkUrl,
            shape = RectangleShape,
            hairline = false,
            scaleCorners = false,
            contentDescription = metadata?.title?.let { "$it artwork" },
            modifier = Modifier.fillMaxSize(),
        )

        // Top scrim: preserves contrast for the forthcoming close and menu controls.
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.38f)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.58f),
                        0.55f to Color.Black.copy(alpha = 0.20f),
                        1f to Color.Transparent,
                    )
                )
        )

        // Bottom scrim: preserves contrast for the forthcoming title and control block.
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.48f)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.28f to Color.Black.copy(alpha = 0.16f),
                        1f to Color.Black.copy(alpha = 0.78f),
                    )
                )
        )
    }
}
