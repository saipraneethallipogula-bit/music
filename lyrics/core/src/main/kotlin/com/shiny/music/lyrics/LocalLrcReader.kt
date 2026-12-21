package com.shiny.music.lyrics

import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import java.io.File

/**
 * Lyrics for songs that live on the device: the `.lrc` file saved next to the audio file.
 *
 * Local songs are identified by their MediaStore `content://` uri. The file is found through the
 * song's own path, so it needs no network and works offline. Reading a file that is not audio
 * needs storage access (legacy storage on Android 10, "All files access" on Android 11+), so
 * every failure here simply means "no local lyrics" and the normal providers take over.
 */
object LocalLrcReader {
    const val PROVIDER_NAME = "Local file"
    private const val MAX_BYTES = 2L * 1024 * 1024

    fun isLocalId(mediaId: String): Boolean = mediaId.startsWith("content://")

    fun read(context: Context, mediaId: String, title: String?, artist: String?): String? {
        if (!isLocalId(mediaId)) return null
        return runCatching {
            val audio = audioFile(context, mediaId) ?: return null
            val dir = audio.parentFile ?: return null
            val file = pickLrc(dir, audio.nameWithoutExtension, title, artist) ?: return null
            decode(file.readBytes()).takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    /**
     * Finds the `.lrc` beside the song. Names are compared without case. In order: `<name>.lrc`,
     * `<name>_private.lrc`, `Artist - Title.lrc`, then any `<name>` followed by a separator
     * (`_`, `-`, `.`, `(` or `[`), such as `<name>_private2.lrc`. A space is not a separator, so
     * "Love.mp3" never takes "Love Story.lrc". Ties go to the newest file.
     */
    private fun pickLrc(dir: File, base: String, title: String?, artist: String?): File? {
        val name = base.trim().lowercase()
        if (name.isEmpty()) return null
        val byTitle = if (!title.isNullOrBlank() && !artist.isNullOrBlank()) "$artist - $title".trim().lowercase() else null
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".lrc", ignoreCase = true) } ?: return null
        return files
            .filter { it.canRead() && it.length() in 1..MAX_BYTES }
            .mapNotNull { f ->
                val stem = f.name.dropLast(4).trim().lowercase()
                val rank = when {
                    stem == name -> 0
                    stem == "${name}_private" -> 1
                    byTitle != null && stem == byTitle -> 2
                    stem.startsWith(name) && stem[name.length] in SEPARATORS -> 3
                    else -> return@mapNotNull null
                }
                rank to f
            }
            .minWithOrNull(compareBy<Pair<Int, File>> { it.first }.thenByDescending { it.second.lastModified() })
            ?.second
    }

    private val SEPARATORS = charArrayOf('_', '-', '.', '(', '[')

    @Suppress("DEPRECATION")
    private fun audioFile(context: Context, mediaId: String): File? =
        context.contentResolver
            .query(Uri.parse(mediaId), arrayOf(MediaStore.MediaColumns.DATA), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0)?.let(::File) else null
            }

    private fun decode(bytes: ByteArray): String {
        if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        }
        val utf8 = String(bytes, Charsets.UTF_8)
        // Older files are often Latin-1 style; a replacement character means it was not UTF-8.
        return if ('\uFFFD' in utf8) String(bytes, charset("windows-1252")) else utf8
    }
}
