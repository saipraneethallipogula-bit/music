package com.shiny.music.ui.liquid

import android.content.Context
import android.net.ConnectivityManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.shiny.music.constants.ArtworkQuality
import com.shiny.music.constants.ArtworkQualityKey
import com.shiny.music.constants.DataSaverEnabledKey
import com.shiny.music.utils.rememberPreference

/**
 * The cover size, in pixels, to request for a picture that would otherwise ask for [requested].
 * It follows Settings → App Behaviour → Artwork quality. Auto means Low with Data Saver on or on
 * mobile data, and High otherwise. A setting never asks for more than [requested], except Original.
 */
@Composable
fun rememberArtworkPx(requested: Int): Int {
    val context = LocalContext.current
    val quality by rememberPreference(ArtworkQualityKey, ArtworkQuality.AUTO.name)
    val dataSaver by rememberPreference(DataSaverEnabledKey, false)
    val metered = remember {
        runCatching {
            (context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager).isActiveNetworkMetered
        }.getOrDefault(false)
    }
    val chosen = ArtworkQuality.entries.firstOrNull { it.name == quality } ?: ArtworkQuality.AUTO
    val cap = when (chosen) {
        ArtworkQuality.AUTO -> if (dataSaver || metered) 400 else 1080
        ArtworkQuality.ORIGINAL -> return maxOf(requested, 1600)
        else -> chosen.maxPx ?: 1080
    }
    return minOf(requested, cap)
}
