package com.shiny.music.ui.liquid.settings

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.shiny.music.R
import com.shiny.music.constants.AppLanguageKey
import com.shiny.music.constants.AudioQuality
import com.shiny.music.constants.AudioQualityKey
import com.shiny.music.constants.AutoSkipNextOnErrorKey
import com.shiny.music.constants.ContentCountryKey
import com.shiny.music.constants.ArtworkQuality
import com.shiny.music.constants.ArtworkQualityKey
import com.shiny.music.constants.CountryCodeToName
import com.shiny.music.constants.DataSaverEnabledKey
import com.shiny.music.constants.EnableHapticsKey
import com.shiny.music.constants.EnableHighRefreshRateKey
import com.shiny.music.constants.HistoryDuration
import com.shiny.music.constants.KeepScreenOn
import com.shiny.music.constants.LanguageCodeToName
import com.shiny.music.constants.SYSTEM_DEFAULT
import com.shiny.music.constants.SkipSilenceKey
import com.shiny.music.constants.StopMusicOnTaskClearKey
import com.shiny.music.ui.liquid.LiquidPrefs
import com.shiny.music.utils.rememberPreference
import kotlin.math.roundToInt

// the everyday switches in one place; each is the same setting the older pages used, so
// nothing changes for anyone who had set them before
@Composable
fun BehaviourSettingsScreen(navController: NavController) {
    val context = LocalContext.current
    var dataSaver by rememberPreference(DataSaverEnabledKey, false)
    var audioQualityName by rememberPreference(AudioQualityKey, AudioQuality.OPUS.name)
    var artworkQualityName by rememberPreference(ArtworkQualityKey, ArtworkQuality.AUTO.name)
    var localLyricsFromFile by rememberPreference(com.shiny.music.constants.LocalLyricsFromFileKey, true)
    var lockScreenPlayer by rememberPreference(com.shiny.music.constants.LockScreenPlayerKey, true)
    var skipSilence by rememberPreference(SkipSilenceKey, false)
    var historySeconds by rememberPreference(HistoryDuration, 30f)
    var skipOnError by rememberPreference(AutoSkipNextOnErrorKey, true)
    var stopOnTaskClear by rememberPreference(StopMusicOnTaskClearKey, false)
    var showVolume by rememberPreference(LiquidPrefs.ShowVolume, true)
    var keepScreenOn by rememberPreference(KeepScreenOn, false)
    var country by rememberPreference(ContentCountryKey, "system")
    var appLanguage by rememberPreference(AppLanguageKey, SYSTEM_DEFAULT)
    var highRefresh by rememberPreference(EnableHighRefreshRateKey, true)
    var haptics by rememberPreference(EnableHapticsKey, false)
    val systemDefault = stringResource(R.string.system_default)

    SettingsPage(title = "App Behaviour", navController = navController) {
        item(key = "playback") {
            SettingsSection(title = "Playback") {
                SettingsToggleRow(
                    title = "Data Saver",
                    subtitle = "Turns off preloading, animated covers and videos (bitrate is set below)",
                    checked = dataSaver,
                    onCheckedChange = { dataSaver = it },
                )
                SettingsChoiceRow(
                    title = "Bitrate",
                    subtitle = "Lower it to use less mobile data. Applies from the next song; downloads stay at best quality",
                    options = listOf(
                        AudioQuality.DATA_SAVER, AudioQuality.LOW, AudioQuality.NORMAL,
                        AudioQuality.HIGH, AudioQuality.MAX, AudioQuality.AUTO,
                    ),
                    selected = AudioQuality.entries.firstOrNull { it.name == audioQualityName }
                        .let { if (it == null || it == AudioQuality.OPUS) AudioQuality.MAX else it },
                    label = { it.label },
                    optionSubtitle = { "${it.approxKbps} · ${it.approxMbPerHour}" },
                    onSelect = { audioQualityName = it.name },
                )
                SettingsChoiceRow(
                    title = "Artwork quality",
                    subtitle = "Smaller covers use less data. Applies to covers as they load",
                    options = ArtworkQuality.entries.toList(),
                    selected = ArtworkQuality.entries.firstOrNull { it.name == artworkQualityName } ?: ArtworkQuality.AUTO,
                    label = { it.label },
                    optionSubtitle = { it.note },
                    onSelect = { artworkQualityName = it.name },
                )
                SettingsToggleRow(
                    title = "Local songs: lyrics from files",
                    subtitle = "On: songs on this device use the .lrc file saved beside them, no data used. " +
                        "Off: their lyrics are looked up online, like any other song",
                    checked = localLyricsFromFile,
                    onCheckedChange = { localLyricsFromFile = it },
                )
                // What the last library scan found, to see at a glance why a song has no lyrics.
                val lyricsReport = remember {
                    runCatching {
                        context.getSharedPreferences("local_lyrics_index", android.content.Context.MODE_PRIVATE)
                            .getString("_report", null)
                    }.getOrNull()
                }
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R && lyricsReport != null) {
                    SettingsValueRow(title = "Lyric files (.lrc)", value = "", subtitle = lyricsReport)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    // Local songs read the .lrc file saved beside them; Android 11+ needs this switch.
                    SettingsNavRow(
                        title = "Lyric files (.lrc)",
                        subtitle = (if (android.os.Environment.isExternalStorageManager()) {
                            "Allowed: lyrics saved next to local songs are used"
                        } else {
                            "Allow all files access so lyrics saved next to local songs can be read"
                        }) + (lyricsReport?.let { "\n$it" } ?: ""),
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, "package:${context.packageName}".toUri()),
                                )
                            }
                        },
                    )
                }
                SettingsToggleRow(
                    title = "Player on the lock screen",
                    subtitle = "While music plays, waking the phone shows the full-screen player with lyrics and buttons. " +
                        "Newer Android versions may ask you to allow full-screen notifications for this app",
                    checked = lockScreenPlayer,
                    onCheckedChange = { lockScreenPlayer = it },
                )
                SettingsToggleRow(
                    title = "Skip silence",
                    subtitle = "Jump over quiet gaps in a song",
                    checked = skipSilence,
                    onCheckedChange = { skipSilence = it },
                )
                SettingsSliderRow(
                    title = "Count songs after",
                    subtitle = "How long before a song counts as listened",
                    value = historySeconds,
                    onValueChange = { historySeconds = it },
                    valueRange = 0f..120f,
                    steps = 23,
                    valueLabel = secondsLabel(historySeconds.roundToInt()),
                )
                SettingsToggleRow(
                    title = "Skip tracks that fail",
                    subtitle = "Move on when a song can't be played",
                    checked = skipOnError,
                    onCheckedChange = { skipOnError = it },
                )
                SettingsToggleRow(
                    title = "Stop when SHINY is swiped away",
                    subtitle = "Clearing it from recents stops the music",
                    checked = stopOnTaskClear,
                    onCheckedChange = { stopOnTaskClear = it },
                    divider = false,
                )
            }
        }
        item(key = "player") {
            SettingsSection(title = "Player") {
                SettingsToggleRow(
                    title = "Volume slider",
                    subtitle = "Show a volume slider in Now Playing",
                    checked = showVolume,
                    onCheckedChange = { showVolume = it },
                )
                SettingsToggleRow(
                    title = "Keep screen on while playing",
                    subtitle = "The screen stays awake with the player open",
                    checked = keepScreenOn,
                    onCheckedChange = { keepScreenOn = it },
                    divider = false,
                )
            }
        }
        item(key = "region") {
            SettingsSection(title = "Region & language") {
                SettingsChoiceRow(
                    title = "Default country",
                    subtitle = "Charts and recommendations follow it",
                    options = listOf(SYSTEM_DEFAULT) + CountryCodeToName.keys.toList(),
                    selected = if (country in CountryCodeToName) country else SYSTEM_DEFAULT,
                    label = { CountryCodeToName[it] ?: systemDefault },
                    onSelect = { country = it },
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    // android keeps the app's language itself from 13 on
                    SettingsNavRow(
                        title = stringResource(R.string.app_language),
                        subtitle = stringResource(R.string.app_language_desc),
                        onClick = {
                            context.startActivity(Intent(Settings.ACTION_APP_LOCALE_SETTINGS, "package:${context.packageName}".toUri()))
                        },
                        divider = false,
                    )
                } else {
                    SettingsChoiceRow(
                        title = stringResource(R.string.app_language),
                        options = listOf(SYSTEM_DEFAULT) + LanguageCodeToName.keys.toList(),
                        selected = if (appLanguage in LanguageCodeToName) appLanguage else SYSTEM_DEFAULT,
                        label = { LanguageCodeToName[it] ?: systemDefault },
                        onSelect = { appLanguage = it },
                        divider = false,
                    )
                }
            }
        }
        item(key = "feel") {
            SettingsSection(title = "Feel") {
                SettingsToggleRow(
                    title = "High refresh rate",
                    checked = highRefresh,
                    onCheckedChange = { highRefresh = it },
                )
                SettingsToggleRow(
                    title = "Haptics",
                    checked = haptics,
                    onCheckedChange = { haptics = it },
                    divider = false,
                )
            }
        }
        item(key = "tail") { SettingsTailSpace(40.dp) }
    }
}

private fun secondsLabel(seconds: Int): String = when {
    seconds <= 0 -> "Right away"
    seconds < 60 -> "${seconds}s"
    seconds % 60 == 0 -> "${seconds / 60} min"
    else -> "${seconds / 60}m ${seconds % 60}s"
}
