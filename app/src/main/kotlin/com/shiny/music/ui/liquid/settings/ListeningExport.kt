package com.shiny.music.ui.liquid.settings

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.shiny.music.LocalDatabase
import com.shiny.music.db.MusicDatabase
import com.shiny.music.ui.liquid.GlassKind
import com.shiny.music.ui.liquid.Liquid
import com.shiny.music.ui.liquid.LiquidTypography
import com.shiny.music.ui.liquid.liquidGlass
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Two buttons on the profile that save the listening history as a spreadsheet file: one row per
 * song (plays and minutes, all time) and one row per song per day. The history is read from the
 * play log the app already keeps, so a file is always up to date as of the moment it is saved.
 */
@Composable
fun ListeningExportCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val scope = rememberCoroutineScope()

    fun save(uri: Uri?, daily: Boolean) {
        if (uri == null) return
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val csv = if (daily) dailyCsv(database) else summaryCsv(database)
                    val stream = context.contentResolver.openOutputStream(uri, "wt") ?: error("no stream")
                    stream.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
                }.isSuccess
            }
            Toast.makeText(context, if (ok) "Listening history saved" else "Could not save the file", Toast.LENGTH_SHORT).show()
        }
    }

    val summaryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { save(it, false) }
    val dailyLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { save(it, true) }
    val today = remember { LocalDate.now().toString() }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Listening history", style = LiquidTypography.title2, color = Liquid.colors.label)
        Text(
            "Save every song you played, how many times and how many minutes, as a CSV file for a spreadsheet.",
            style = LiquidTypography.footnote,
            color = Liquid.colors.secondaryLabel,
        )
        ExportButton("Save songs summary (CSV)") { summaryLauncher.launch("music_listening_summary_$today.csv") }
        ExportButton("Save day-by-day log (CSV)") { dailyLauncher.launch("music_listening_daily_$today.csv") }
    }
}

@Composable
private fun ExportButton(label: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Text(
        text = label,
        style = LiquidTypography.subheadline,
        color = Liquid.colors.label,
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(shape, kind = GlassKind.Clear)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    )
}

private fun cell(value: String): String {
    // A leading = + - @ makes a spreadsheet read the cell as a formula, so those get a quote mark.
    val safe = if (value.isNotEmpty() && value[0] in "=+-@") "'$value" else value
    return if (safe.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
        "\"" + safe.replace("\"", "\"\"") + "\""
    } else {
        safe
    }
}

private fun minutes(ms: Long): String = String.format(Locale.US, "%.2f", ms / 60000.0)

private fun stamp(ms: Long): String =
    Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))

private fun summaryCsv(database: MusicDatabase): String = buildString {
    append("song_id,title,plays,minutes,first_played,last_played\r\n")
    database.listeningBySong().forEach {
        append(cell(it.songId)).append(',').append(cell(it.title)).append(',')
            .append(it.plays).append(',').append(minutes(it.totalMs)).append(',')
            .append(stamp(it.firstPlayed)).append(',').append(stamp(it.lastPlayed)).append("\r\n")
    }
}

private fun dailyCsv(database: MusicDatabase): String = buildString {
    append("date,song_id,title,plays,minutes\r\n")
    database.listeningByDay().forEach {
        append(it.day).append(',').append(cell(it.songId)).append(',').append(cell(it.title)).append(',')
            .append(it.plays).append(',').append(minutes(it.totalMs)).append("\r\n")
    }
}
