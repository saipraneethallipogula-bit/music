package com.shiny.music.lyrics

import java.io.File

/**
 * Pairs the songs in one folder with the `.lrc` files in that folder.
 *
 * Pure Kotlin (no Android types), so it can run during a library scan. Order of preference:
 * 1. exact file name, 2. cleaned-up name (case, punctuation, brackets, "official video" tags and
 * "_private" ignored; "Artist - Title" and the tag title also tried), 3. the closest name,
 * 4. whatever is left over: a lone song and a lone file are paired whatever they are called;
 * several leftovers are paired by best score above a low floor.
 * One file is never given to two songs.
 */
object LocalLrcMatcher {
    data class Song(val id: String, val base: String, val title: String?, val artist: String?)

    private const val CLOSE_SCORE = 0.6
    private const val LEFTOVER_FLOOR = 0.3
    private const val MAX_LEN = 120

    private val Noise = setOf("official", "video", "audio", "lyric", "lyrics", "hd", "hq", "4k", "private", "mp3")
    private val Brackets = Regex("""\([^)]*\)|\[[^]]*]|\{[^}]*}""")

    fun match(songs: List<Song>, files: List<File>): Map<String, File> {
        if (songs.isEmpty() || files.isEmpty()) return emptyMap()
        val result = LinkedHashMap<String, File>()
        val songsLeft = songs.toMutableList()
        val filesLeft = files.toMutableList()

        fun claim(song: Song, file: File) {
            result[song.id] = file
            songsLeft.remove(song)
            filesLeft.remove(file)
        }

        // 1. Exact name, ignoring case.
        for (song in songs) {
            val file = filesLeft.firstOrNull { stem(it).equals(song.base.trim(), ignoreCase = true) } ?: continue
            claim(song, file)
        }
        // 2. Cleaned name; the tag title and "Artist - Title" count as names of the song too.
        for (song in songsLeft.toList()) {
            val names = namesOf(song).map(::normalize).filter { it.isNotEmpty() }.toSet()
            val file = filesLeft.firstOrNull { normalize(stem(it)) in names } ?: continue
            claim(song, file)
        }
        // 3. Closest name, best pairs first.
        pairByScore(songsLeft, filesLeft, CLOSE_SCORE, ::claim)
        // 4. Left over.
        if (songsLeft.size == 1 && filesLeft.size == 1) {
            claim(songsLeft.first(), filesLeft.first())
        } else {
            pairByScore(songsLeft, filesLeft, LEFTOVER_FLOOR, ::claim)
        }
        return result
    }

    private fun pairByScore(
        songs: List<Song>,
        files: List<File>,
        floor: Double,
        claim: (Song, File) -> Unit,
    ) {
        if (songs.isEmpty() || files.isEmpty()) return
        val scored = ArrayList<Triple<Double, Song, File>>()
        for (song in songs) {
            val names = namesOf(song).map(::normalize).filter { it.isNotEmpty() }
            for (file in files) {
                val fileName = normalize(stem(file))
                val score = names.maxOfOrNull { similarity(it, fileName) } ?: 0.0
                if (score >= floor) scored += Triple(score, song, file)
            }
        }
        val usedSongs = HashSet<String>()
        val usedFiles = HashSet<File>()
        for ((_, song, file) in scored.sortedByDescending { it.first }) {
            if (song.id in usedSongs || file in usedFiles) continue
            usedSongs += song.id
            usedFiles += file
            claim(song, file)
        }
    }

    private fun namesOf(song: Song): List<String> = buildList {
        add(song.base)
        song.title?.takeIf { it.isNotBlank() }?.let { title ->
            add(title)
            song.artist?.takeIf { it.isNotBlank() }?.let { add("$it - $title") }
        }
    }

    private fun stem(file: File): String = file.name.dropLast(4).trim()

    /** Lower case, no brackets or tags like "official video", only letters and digits, single spaces. */
    fun normalize(name: String): String {
        val lower = name.lowercase()
        val unbracketed = Brackets.replace(lower, " ").takeIf { it.any(Char::isLetterOrDigit) } ?: lower
        val words = buildString {
            for (c in unbracketed) append(if (c.isLetterOrDigit()) c else ' ')
        }.split(' ').filter { it.isNotEmpty() && it !in Noise }
        return words.joinToString(" ").take(MAX_LEN)
    }

    /** 0.0 (nothing alike) to 1.0 (same): the best of word overlap, containment and edit distance. */
    fun similarity(a: String, b: String): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        if (a == b) return 1.0
        val ta = a.split(' ').toSet()
        val tb = b.split(' ').toSet()
        val jaccard = ta.intersect(tb).size.toDouble() / ta.union(tb).size
        val contain = if (a.contains(b) || b.contains(a)) minOf(a.length, b.length).toDouble() / maxOf(a.length, b.length) else 0.0
        val edit = 1.0 - editDistance(a, b).toDouble() / maxOf(a.length, b.length)
        return maxOf(jaccard, contain, edit)
    }

    private fun editDistance(a: String, b: String): Int {
        var prev = IntArray(b.length + 1) { it }
        var cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + cost)
            }
            val t = prev; prev = cur; cur = t
        }
        return prev[b.length]
    }
}
