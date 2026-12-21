package com.shiny.music.ui.liquid

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.shiny.music.utils.rememberPreference

/**
 * Surface looks for phones without real glass (Android 11 and older, where blur behind a panel
 * needs Android 12). They only change how the existing flat fallback panel is filled, so nothing
 * here runs on a phone that has glass, and [LegacySurfaceStyle.Solid] is exactly the old look.
 */
enum class LegacySurfaceStyle(val label: String, val note: String) {
    Solid("Solid", "The flat panels the app has always used"),
    Tinted("Tinted", "See-through panels in a neutral tint"),
    Accent("Accent tint", "See-through panels with a touch of the accent colour"),
}

enum class LegacyOpacity(val label: String, val alpha: Float) {
    Light("Light", 0.55f),
    Medium("Medium", 0.75f),
    Strong("Strong", 0.9f),
}

val LegacySurfaceStyleKey = stringPreferencesKey("legacySurfaceStyle")
val LegacyOpacityKey = stringPreferencesKey("legacySurfaceOpacity")
val LegacyRimKey = booleanPreferencesKey("legacySurfaceRim")

/** The live values, read while a panel is drawn so a change shows at once. */
object LegacySurface {
    var style by mutableStateOf(LegacySurfaceStyle.Solid)
    var opacity by mutableFloatStateOf(LegacyOpacity.Medium.alpha)
    var rim by mutableStateOf(true)
}

/** Copies the saved choices into [LegacySurface]. Does nothing on a phone with real glass. */
@Composable
fun LegacySurfaceSync() {
    if (GlassSupported) return
    val styleName by rememberPreference(LegacySurfaceStyleKey, LegacySurfaceStyle.Solid.name)
    val opacityName by rememberPreference(LegacyOpacityKey, LegacyOpacity.Medium.name)
    val rim by rememberPreference(LegacyRimKey, true)
    SideEffect {
        LegacySurface.style = LegacySurfaceStyle.entries.firstOrNull { it.name == styleName } ?: LegacySurfaceStyle.Solid
        LegacySurface.opacity = (LegacyOpacity.entries.firstOrNull { it.name == opacityName } ?: LegacyOpacity.Medium).alpha
        LegacySurface.rim = rim
    }
}
