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
            val base = audio.nameWithoutExtension
            val names = linkedSetOf("$base.lrc", "$base.LRC", "$base.Lrc")
            if (!title.isNullOrBlank() && !artist.isNullOrBlank()) names += "$artist - $title.lrc"
            names.firstNotNullOfOrNull { name ->
                val file = File(dir, name)
                if (file.isFile && file.canRead() && file.length() in 1..MAX_BYTES) {
                    decode(file.readBytes()).takeIf { it.isNotBlank() }
                } else {
                    null
                }
            }
        }.getOrNull()
    }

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
