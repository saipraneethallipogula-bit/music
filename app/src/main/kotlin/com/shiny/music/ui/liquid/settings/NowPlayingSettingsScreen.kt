package com.shiny.music.ui.liquid.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.navigation.NavController
import com.shiny.music.constants.KeepScreenOn
import com.shiny.music.ui.liquid.LiquidPrefs
import com.shiny.music.utils.rememberPreference

@Composable
fun NowPlayingSettingsScreen(navController: NavController) {
    var motionCovers by rememberPreference(LiquidPrefs.MotionArtwork, true)
    var appleCovers by rememberPreference(LiquidPrefs.AppleCovers, true)
    var showVolume by rememberPreference(LiquidPrefs.ShowVolume, true)
    var reelsPlayer by rememberPreference(LiquidPrefs.ReelsPlayer, true)
    var floatingLyrics by rememberPreference(LiquidPrefs.ReelsLyricsFloating, false)
    var keepScreenOn by rememberPreference(KeepScreenOn, false)

    SettingsPage(title = "Now Playing", navController = navController) {
        item(key = "motion") {
            SettingsSection(
                title = "Artwork",
                footer = "Off while Data Saver is on.",
            ) {
                SettingsToggleRow(
                    title = "Official covers",
                    subtitle = "Replace video stills with the album cover",
                    checked = appleCovers,
                    onCheckedChange = { appleCovers = it },
                )
                SettingsToggleRow(
                    title = "Animated covers",
                    subtitle = "When the album has one",
                    checked = motionCovers,
                    onCheckedChange = { motionCovers = it },
                    divider = false,
                )
            }
        }

        item(key = "controls") {
            SettingsSection(title = "Controls") {
                SettingsToggleRow(
                    title = "Reels player",
                    subtitle = "Full-screen cover: swipe up or down to change song, tap to play or pause",
                    checked = reelsPlayer,
                    onCheckedChange = { reelsPlayer = it },
                )
                SettingsToggleRow(
                    title = "Floating lyrics",
                    subtitle = "Reels player: lyrics move and grow with the words, as in Poster 2. Tapping still opens the full lyrics",
                    checked = floatingLyrics,
                    enabled = reelsPlayer,
                    onCheckedChange = { floatingLyrics = it },
                )
                SettingsToggleRow(
                    title = "Volume slider",
                    checked = showVolume,
                    onCheckedChange = { showVolume = it },
                )
                SettingsToggleRow(
                    title = "Keep the screen on",
                    subtitle = "While playing",
                    checked = keepScreenOn,
                    onCheckedChange = { keepScreenOn = it },
                    divider = false,
                )
            }
        }

        if (SettingsVisibility.LYRICS) {
            item(key = "lyrics") {
                SettingsSection(title = "Lyrics") {
                    SettingsNavRow(
                        title = "Lyrics",
                        subtitle = "Word timing, focus and pronunciation",
                        onClick = { navController.navigate("settings/lyrics") },
                        divider = false,
                    )
                }
            }
        }

        item(key = "tail") { SettingsTailSpace() }
    }
}

/**
 * Lyrics, for both places Shiny shows them: the Now Playing pane and the full-screen
 * ambient view. They are one renderer, so this is one set of controls.
 */
@Composable
fun LyricsSettingsScreen(navController: NavController) {
    var wordByWord by rememberPreference(LiquidPrefs.WordByWord, true)
    var highlight by rememberPreference(LiquidPrefs.LyricHighlight, "")

    SettingsPage(title = "Lyrics", navController = navController) {
        item(key = "motion") {
            SettingsSection(
                title = "Timing",
                footer = "Auto fills word by word when the song has word timings and lights the whole line " +
                    "when it only has line timings, like a plain .lrc file.",
            ) {
                SettingsChoiceRow(
                    title = "Highlight",
                    subtitle = "How the sung lyric lights up",
                    options = listOf("auto", "word", "line"),
                    selected = when (highlight) {
                        "auto", "word", "line" -> highlight
                        else -> if (wordByWord) "auto" else "line"
                    },
                    label = { mode ->
                        when (mode) {
                            "word" -> "Word by word"
                            "line" -> "Line by line"
                            else -> "Auto"
                        }
                    },
                    optionSubtitle = { mode ->
                        when (mode) {
                            "word" -> "Fills each word, estimating the pace when the song has no word timings"
                            "line" -> "Lights the whole line while it is sung"
                            else -> "Word by word when the lyrics have word timings, otherwise line by line"
                        }
                    },
                    onSelect = { highlight = it },
                    divider = false,
                )
            }
        }

        item(key = "language") {
            SettingsSection(
                title = "Language",
                footer = "Romanisation appears under the original line for the scripts you choose.",
            ) {
                SettingsNavRow(
                    title = "Pronunciation",
                    subtitle = "Romanise Japanese, Korean, Chinese, Cyrillic and more",
                    onClick = { navController.navigate("settings/content/romanization") },
                )
                SettingsNavRow(
                    title = "Lyrics sources",
                    subtitle = "Which providers to search, and in what order",
                    onClick = { navController.navigate("settings/content") },
                    divider = false,
                )
            }
        }

        item(key = "tail") { SettingsTailSpace() }
    }
}
