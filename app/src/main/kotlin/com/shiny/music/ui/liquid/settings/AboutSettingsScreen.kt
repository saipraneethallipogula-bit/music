package com.shiny.music.ui.liquid.settings

import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.shiny.music.BuildConfig
import com.shiny.music.shinymusic.updater.getAutoUpdateCheckSetting
import com.shiny.music.shinymusic.updater.getLastCheckedTime
import com.shiny.music.shinymusic.updater.getUpdateAvailableState
import com.shiny.music.shinymusic.updater.getUpdateNotificationsSetting
import com.shiny.music.shinymusic.updater.saveAutoUpdateCheckSetting
import com.shiny.music.shinymusic.updater.saveUpdateNotificationsSetting
import com.shiny.music.ui.liquid.Liquid
import com.shiny.music.ui.liquid.LiquidTypography

/**
 * About Shiny: the name, the version, how it stays up to date, and what it has to say.
 *
 * The wordmark is the page's one large thing. It sits close under the page title with the
 * version tucked beneath it, and the room goes *after* it, so the rows below read as the
 * product's details rather than a settings list. Rows carry no supporting lines: each name
 * already says what it does.
 *
 * "Include beta builds" is gone: the preference was saved but the updater only ever asks for
 * the latest stable release, so the switch changed nothing. The build type and ABI only show
 * in debug builds, where they are the first thing a developer needs.
 *
 * The licence, the notices and the third-party licences are read in the repository, not here:
 * "Source code" opens it, and the same files travel inside the APK under assets/legal
 * (LICENSE_COMPLIANCE.md). The address comes from gradle.properties `shiny.sourceCodeUrl`.
 */
@Composable
fun AboutSettingsScreen(navController: NavController) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val colors = Liquid.colors


    SettingsPage(title = "About", navController = navController) {
        item(key = "identity") {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SettingsGutter)
                    .padding(top = 6.dp, bottom = 22.dp),
            ) {
                Text(
                    text = "MUSIC",
                    style = LiquidTypography.largeTitle.copy(
                        fontSize = 64.sp,
                        lineHeight = 64.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp,
                    ),
                    color = colors.label,
                )
                Text(
                    text = "Version ${BuildConfig.VERSION_NAME}",
                    style = LiquidTypography.subheadline,
                    color = colors.secondaryLabel,
                    modifier = Modifier.padding(top = 6.dp),
                )
                if (BuildConfig.DEBUG) {
                    Text(
                        text = "Debug build ${BuildConfig.VERSION_CODE} · ${BuildConfig.FLAVOR}",
                        style = LiquidTypography.footnote,
                        color = colors.tertiaryLabel,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }

        item(key = "about_music") {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SettingsGutter)
                    .padding(bottom = 22.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
            ) {
                listOf(
                    "Music is a personal music player, made by changing Shiny, an open-source app by lastdaytheOG. The player, lyrics, bitrate and other changes are this app's own; the rest comes from Shiny and the projects it builds on.",
                    "It is for personal use only. It is not published or shared, and it is not affiliated with or endorsed by Shiny, Google, YouTube or any music service. Songs, lyrics and artwork belong to their owners and come from third-party services.",
                    "Shiny is licensed under the GNU General Public License v3.0, and this app keeps that licence. The licence, and the credits for the projects Shiny builds on, are in the app's source code (the LICENSE and NOTICE files). If a copy of this app is ever given to someone, its source code must be given with it.",
                ).forEach { paragraph ->
                    Text(text = paragraph, style = LiquidTypography.footnote, color = colors.secondaryLabel)
                }
            }
        }

        item(key = "updates") {
            SettingsSection(
                title = "Updates",
                footer = "Updates are off on purpose. An update from Shiny would replace the changes made here. They can be turned on later, once updates come from this app's own repository.",
            ) {
                SettingsValueRow(title = "Automatic updates", value = "Off")
                SettingsValueRow(title = "Update notifications", value = "Off", divider = false)
            }
        }

        item(key = "information") {
            SettingsSection(title = "Original project") {
                SettingsNavRow(
                    title = "Shiny by lastdaytheOG",
                    value = "GitHub",
                    onClick = { uriHandler.openUri("https://github.com/lastdaytheOG/Shiny") },
                )
                SettingsNavRow(
                    title = "Licence",
                    value = "GPL-3.0",
                    onClick = { uriHandler.openUri("https://www.gnu.org/licenses/gpl-3.0.html") },
                    divider = false,
                )
            }
        }

        item(key = "tail") { SettingsTailSpace() }
    }
}
