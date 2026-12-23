package com.shiny.music.lyrics

import com.shiny.music.db.entities.LyricsEntity.Companion.LYRICS_NOT_FOUND

/** What a piece of lyrics can show: word timings, line timings, plain text, or nothing. */
enum class LyricsKind { WORD, LINE, PLAIN, NONE }

/**
 * The one place that decides what kind of lyrics a text is, so the reels block, the full lyrics
 * page and the other styles all follow the same rule, for local and online songs alike:
 * word-by-word highlight if there are word timings, else line-by-line, else plain text, else none.
 */
object LyricsClassifier {
    /** `[mm:ss]`, `[mm:ss.xx]`, `[mm:ss.xxx]` or `[mm:ss:xx]`. Header tags such as `[ti:...]` don't match. */
    val TimeTag = Regex("""\[\d{1,3}:\d{2}(?:[.:]\d{1,3})?]""")

    /** Some tools write `[mm:ss,xx]`; the parser reads `[mm:ss.xx]`. */
    private val CommaTag = Regex("""\[(\d{1,3}):(\d{2}),(\d{1,3})]""")

    /**
     * Lyrics text ready to parse: no byte-order mark or zero-width characters, and no title or
     * credit lines in front of the first `[` line. A file that opens with a line of text is
     * otherwise taken for plain lyrics, and loses its highlighting.
     */
    fun clean(raw: String): String {
        val text = CommaTag.replace(
            raw.replace("\uFEFF", "").replace("\u200B", "").replace("\u200E", "").trim(),
            "[\$1:\$2.\$3]",
        )
        if (text.startsWith("[")) return text
        val lines = text.lines()
        val first = lines.indexOfFirst { it.trimStart().startsWith("[") && TimeTag.containsMatchIn(it) }
        return if (first > 0) lines.drop(first).joinToString("\n") else text
    }

    /** Whether the text carries line timings (after [clean]). */
    fun hasTimeTags(raw: String): Boolean = TimeTag.containsMatchIn(clean(raw))

    fun classify(raw: String?): LyricsKind {
        val text = raw?.let { clean(it) }.orEmpty()
        if (text.isBlank() || text == LYRICS_NOT_FOUND) return LyricsKind.NONE
        if (!TimeTag.containsMatchIn(text) || !LyricsPick.hasRealTimings(text)) return LyricsKind.PLAIN
        val lines = runCatching { LyricsUtils.parseLyrics(text) }.getOrNull().orEmpty()
        return if (lines.any { !it.words.isNullOrEmpty() }) LyricsKind.WORD else LyricsKind.LINE
    }
}
