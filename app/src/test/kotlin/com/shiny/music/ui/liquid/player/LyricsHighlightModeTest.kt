package com.shiny.music.ui.liquid.player

import com.shiny.music.lyrics.LyricsEntry
import com.shiny.music.lyrics.WordTimestamp
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsHighlightModeTest {
    private val lineOnly = listOf(LyricsEntry(0L, "A line without word timing"))
    private val wordTimed = listOf(LyricsEntry(0L, "A timed line", words = listOf(WordTimestamp("A", 0.0, 0.2))))

    @Test fun autoUsesWordTimingOnlyWhenProviderSuppliesIt() {
        assertFalse(LyricsHighlightMode.Auto.usesWordTiming(lineOnly))
        assertTrue(LyricsHighlightMode.Auto.usesWordTiming(wordTimed))
    }

    @Test fun wordByWordKeepsEstimatedTimingForLineOnlyLyrics() {
        assertTrue(LyricsHighlightMode.WordByWord.usesWordTiming(lineOnly))
    }

    @Test fun lineByLineAlwaysDisablesWordTiming() {
        assertFalse(LyricsHighlightMode.LineByLine.usesWordTiming(wordTimed))
        assertFalse(LyricsHighlightMode.LineByLine.usesWordTiming(lineOnly))
    }

    @Test fun autoChoosesOneModeForTheWholeSongWhenAnyLineHasWordTiming() {
        assertTrue(LyricsHighlightMode.Auto.usesWordTiming(lineOnly + wordTimed))
    }

    @Test fun timelineRetainsWhetherAnyLineHadRealWordTimings() {
        val timeline = buildTimeline(lineOnly + wordTimed)
        assertTrue(timeline.hasRealWordTimings)
        assertTrue(LyricsHighlightMode.Auto.usesWordTiming(timeline))
    }
}
