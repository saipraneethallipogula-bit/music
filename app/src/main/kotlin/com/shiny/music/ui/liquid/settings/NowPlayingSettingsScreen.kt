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
    var highlightMode by com.shiny.music.ui.liquid.player.rememberLyricsHighlightMode()

    SettingsPage(title = "Lyrics", navController = navController) {
        item(key = "motion") {
            SettingsSection(
                title = "Timing",
                footer = "Auto uses word timing when the lyrics provide it. Word by word estimates timing when needed; Line by line highlights the whole sung line.",
            ) {
                SettingsChoiceRow(
                    title = "Highlight timing",
                    subtitle = "Choose how the current lyric is highlighted",
                    options = listOf(
                        com.shiny.music.ui.liquid.player.LyricsHighlightMode.Auto,
                        com.shiny.music.ui.liquid.player.LyricsHighlightMode.WordByWord,
                        com.shiny.music.ui.liquid.player.LyricsHighlightMode.LineByLine,
                    ),
                    selected = highlightMode,
                    label = { it.label },
                    onSelect = { highlightMode = it },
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
