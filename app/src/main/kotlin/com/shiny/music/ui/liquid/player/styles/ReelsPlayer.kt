package com.shiny.music.ui.liquid.player.styles

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * Phase A entry point for the Reels player.
 *
 * Kept deliberately shader-free so the default player can open on Android 10.
 * The actual Liquid Glass presentation and interactions are added in later phases.
 */
@Composable
internal fun ReelsPlayer() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    )
}
