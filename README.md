# Music

**Music is a personal Android music player.** It streams songs from YouTube Music, plays songs stored on the phone, and shows lyrics. It has a Liquid Glass look and a Reels-style Now Playing screen. It is a modified copy of [Shiny](https://github.com/lastdaytheOG/Shiny) by lastdaytheOG.

> **Personal use only.** This copy is made for one person's own phone. No builds or APKs are distributed or published, and it is not offered for sale or monetisation of any kind. It is not affiliated with or endorsed by the Shiny project, Google, YouTube, Spotify, Discord or Shazam.

## Licence and credits

Shiny is licensed under **GPL-3.0**, and so is this modified copy. See [LICENSE](LICENSE) and [NOTICE](NOTICE) for the original copyright and the projects Shiny builds on (InnerTune, Metrolist, ArchiveTune and others). All of Shiny's copyright notices are kept. Everything not listed below is Shiny's work and works as it does upstream.

## What this app is

Music keeps Shiny's engine: YouTube Music browsing and playback, word-by-word lyrics from several providers, downloads, Listen Together, local songs, playlists and the Liquid Glass interface. On top of it, it changes how Now Playing works, how audio quality and data use are controlled, and how lyrics are found for songs stored on the phone.

Built with Kotlin and Jetpack Compose. Real glass blur needs Android 12 or newer and lens refraction needs Android 13 or newer. Older phones get a simpler glass look (see Added below).

## How it differs from Shiny

| | Shiny | Music |
|---|---|---|
| Name, icon, launch screen | Shiny | Music, own icon, plain black launch screen with the icon centred |
| Now Playing | Seven player styles, default is the standard card player | Reels player is the default; the other styles are still there |
| Audio quality | One quality choice, highest bitrate always picked | Six bitrate tiers, plus a separate artwork quality setting |
| Local song lyrics | Only online providers | Reads `.lrc` files beside the songs, with a switch to use online lyrics instead |
| Lyric highlight | Word by word only (a switch for whole lines) | Auto, Word by word or Line by line, one rule for every song |
| Some settings | Lyrics, Advanced and Playback logs hidden | Visible and reachable from Settings |
| Updates | Checks and notifies about Shiny releases | Switched off, since Shiny updates would replace these changes |

## Added

**Reels player (default Now Playing)**
- Full-screen cropped cover. Hold on it for one second, then drag sideways to reframe it. The position is saved per song.
- Swipe up for the next song, swipe down for the previous one (the same next/previous functions as before). Tap to play or pause, with a brief play/pause symbol.
- Title and artist at the bottom. Tap the artist to open the artist page. Like and Queue sit beside the title, above the seek bar.
- A collapsible volume slider under the seek bar, with Cast next to it. The three-dots menu is at the top right and includes Start radio. A chevron at the top left closes the player, because swiping down now means "previous".
- Lyrics block in the top half: five lines (the current one highlighted), left-aligned, with the current line highlighted and scrolling on its own. Tap it to open Shiny's own full lyrics page. Plain lyrics show without highlighting, and "Lyrics unavailable" shows when nothing exists.
- Optional floating lyrics (Poster 2 style) and a "Reels player" switch under Now Playing → Controls to go back to the old players.
- **Lock screen player:** with music playing, waking the locked phone opens the same player full screen over the lock screen, with lyrics and Previous / Play-Pause / Next buttons instead of swiping. It starts through a full-screen notification, so newer Android versions may ask you to allow full-screen notifications for this app. Switch: App Behaviour → Player on the lock screen. The phone's own lock-screen media controls are not replaced.

**Audio and data**
- App Behaviour → **Bitrate**: Data saver, Low, Normal, High, Maximum and Auto, each with an estimate of data used per hour.
- App Behaviour → **Artwork quality**: Auto, Low, Medium, High, Original.
- App Behaviour → **Local songs: lyrics from files**: on uses the `.lrc` beside the song and no data; off looks lyrics up online for local songs too.

**Lyrics**
- One check decides what a song's lyrics are: word timings first, then line timings, then plain text, then none. The reels block, the full lyrics page and the other player styles all follow it.
- Now Playing → Lyrics → **Highlight**: Auto, Word by word or Line by line.
- Local `.lrc` files are paired with songs during the library scan: exact name, then a cleaned-up name (case, punctuation, brackets, "official video" tags and `_private` ignored), then the closest name, then a leftover pairing. Results are saved, so playback does no searching. A report of the last scan appears under App Behaviour → Lyric files (.lrc).
- Timestamps like `[mm:ss,xx]` are accepted. A title line or hidden mark before the first timestamp no longer makes a timed file look plain.
- Lyrics are fetched even with Data Saver on.

**Appearance**
- A Light, Dark or Automatic theme choice.
- On phones older than Android 12: tint, opacity and an edge highlight for surfaces, and an optional blurred-artwork backdrop. Nothing changes until one is chosen.

**Other**
- Settings → More settings: Now Playing (with lyrics), Playback, Content & lyrics and Advanced, which the app already contained but could not reach. They are also found by Settings search.
- Listening profile: buttons to save a CSV of songs with plays and minutes, and a day-by-day log.
- An About page for Music with origin, licence and personal-use notes.

## Changed

- Data Saver does not touch the audio quality (it never did in Shiny, which had one quality only). It turns off preloading, animated covers and videos, and with Artwork quality on Auto it picks smaller covers. Bitrate alone controls the audio quality.
- Downloads follow the Bitrate setting while on mobile data and take the best stream on Wi-Fi (Shiny always took the best).
- Stream links saved from an earlier session under a different bitrate are no longer reused, which could make a song play at the old bitrate.
- A song's last lyric word now finishes filling before the next line.
- A "no lyrics" result saved while offline is no longer kept, so the song is tried again.
- The README opens with this notice and no longer carries Shiny's download buttons and release badges.

## Removed or switched off

- Automatic updates, update notifications, "Check for updates" and "What's New".
- Shiny's name, icon and launch artwork in the app and README.

## Fixed

- A crash on Android 11 and older when opening "Edit player" (a missing graphics constant).
- A crash on Android 12 and older in the Poster 2 player (a shader that needs Android 13).

## Known gaps

- The reels player uses the standard cover, not Apple-style posters.
- Some playlist songs can start the wrong song, and some songs stay unplayable. This looks like YouTube restrictions and has not been fixed.
- Choosing several content languages at once is not supported.
- The "Soft" player look still cannot be selected, as in Shiny 1.3.3.
- Audio data use also includes cover art, lyrics and the home feed, which Bitrate does not change. Artwork quality and Data Saver reduce the covers.

## Building

Build only for your own use. In GitHub: Actions → Android CI → Run workflow. It produces a debug APK in the run's artifacts, which installs next to any other build. Do not upload it as a release.
