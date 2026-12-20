package com.shiny.music.ui.liquid.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import com.shiny.music.lyrics.LyricsEntry
import com.shiny.music.ui.liquid.LiquidPrefs
import com.shiny.music.utils.PreferencesSnapshot
import com.shiny.music.utils.rememberEnumPreference

/** How synced lyrics reveal the currently sung line. */
enum class LyricsHighlightMode(val label: String) {
    Auto("Auto"),
    WordByWord("Word by word"),
    LineByLine("Line by line");

    fun usesWordTiming(lines: List<LyricsEntry>): Boolean = when (this) {
        Auto -> lines.any { !it.words.isNullOrEmpty() }
        WordByWord -> true
        LineByLine -> false
    }

    internal fun usesWordTiming(timeline: LyricTimeline): Boolean = when (this) {
        Auto -> timeline.hasRealWordTimings
        WordByWord -> true
        LineByLine -> false
    }
}

/** Migrates an explicitly saved legacy boolean; installations without one start in Auto. */
@Composable
fun rememberLyricsHighlightMode(): MutableState<LyricsHighlightMode> {
    val legacyWasSet = PreferencesSnapshot.contains(LiquidPrefs.WordByWord)
    val legacyValue = PreferencesSnapshot.read(LiquidPrefs.WordByWord, true)
    val defaultMode = when {
        legacyWasSet && legacyValue -> LyricsHighlightMode.WordByWord
        legacyWasSet -> LyricsHighlightMode.LineByLine
        else -> LyricsHighlightMode.Auto
    }
    return rememberEnumPreference(LiquidPrefs.LyricsHighlightMode, defaultMode)
}
