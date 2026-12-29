package com.shiny.music.ui.liquid.player

import androidx.activity.compose.BackHandler
import com.shiny.music.LocalDatabase
import com.shiny.music.LocalSyncUtils
import timber.log.Timber
import androidx.compose.animation.core.Animatable
import com.shiny.music.lyrics.LyricsClassifier
import com.shiny.music.lyrics.LyricsKind
import com.shiny.music.ui.liquid.player.styles.ring.ExpressiveLyrics
import com.shiny.music.ui.liquid.player.styles.ring.LocalRingShowing
import com.shiny.music.ui.liquid.player.styles.ring.rememberLivePosition
import com.shiny.music.ui.liquid.player.styles.ring.withLyricsOffset
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.delay
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.shiny.music.LocalPlayerConnection
import com.shiny.music.R
import com.shiny.music.lyrics.LyricsEntry
import com.shiny.music.lyrics.LyricsUtils
import com.shiny.music.shinymusic.AudioDeviceBottomSheet
import com.shiny.music.ui.component.BottomSheetState
import com.shiny.music.ui.component.LocalMenuState
import com.shiny.music.ui.liquid.LiquidIcons
import com.shiny.music.ui.liquid.LiquidPrefs
import com.shiny.music.ui.liquid.player.styles.rememberStyleClock
import com.shiny.music.ui.liquid.player.styles.rememberStyleTones
import com.shiny.music.ui.menu.PlayerMenu
import com.shiny.music.ui.utils.resize
import com.shiny.music.utils.dataStore
import com.shiny.music.utils.rememberPreference
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The reels-style Now Playing: the cover fills the screen, a swipe up or down moves to the next
 * or previous song, a tap plays or pauses, and the sung lyrics sit in the top half.
 *
 * Nothing here is new playback: a swipe calls the same `seekToNext()` / `seekToPrevious()` the
 * transport buttons call, the tap calls `togglePlayPause()`, and like, queue, output, the
 * seek bar, the volume slider and the song menu are the player's own components moved around.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ReelsPlayer(
    sheet: BottomSheetState,
    navController: NavController,
    swipeAnywhere: Boolean = true,
    /** Shown over the lock screen: no swipe to change songs, transport buttons instead, no menus. */
    lockScreen: Boolean = false,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val context = LocalContext.current
    val menuState = LocalMenuState.current
    val haptics = LocalHapticFeedback.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    val metadata by playerConnection.mediaMetadata.collectAsState()
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val canPrevious by playerConnection.canSkipPrevious.collectAsState()
    val canNext by playerConnection.canSkipNext.collectAsState()
    val currentSong by playerConnection.currentSong.collectAsState()
    val lyricsEntity by playerConnection.currentLyrics.collectAsState()
    val liked = currentSong?.song?.liked == true
    val database = LocalDatabase.current
    val syncUtils = LocalSyncUtils.current
    // Likes the way the song menu does: update the saved song, then sync it. The playing song's own
    // row is used, and every step is logged, so a failure shows in Settings → Content → Playback logs.
    val onLike: () -> Unit = {
        val song = currentSong?.song
        if (song == null) {
            Timber.tag("ReelsLike").w("Like tapped, but there is no current song yet")
        } else {
            val toggled = song.toggleLike()
            database.query { update(toggled) }
            syncUtils.likeSong(toggled)
            Timber.tag("ReelsLike").i("Like %s: %s -> %s", song.id, song.liked, toggled.liked)
        }
    }
    val neighbours = rememberQueueNeighbours(playerConnection)
    val showVolume by rememberPreference(LiquidPrefs.ShowVolume, true)
    val highlightPref by rememberPreference(LiquidPrefs.LyricHighlight, "")
    val legacyWord by rememberPreference(LiquidPrefs.WordByWord, true)
    val floatingPref by rememberPreference(LiquidPrefs.ReelsLyricsFloating, false)

    // Same fetch the old lyrics pane started when it appeared; it retries a saved "not found" once.
    RequestLyricsIfMissing(metadata, lyricsEntity)

    val coverPx = com.shiny.music.ui.liquid.rememberArtworkPx(1080)
    val clock = rememberStyleClock(sheet.isExpanded, isPlaying, metadata, fast = true)
    val tones = rememberStyleTones(metadata?.thumbnailUrl)

    var showOutput by remember { mutableStateOf(false) }
    var moreOpen by remember { mutableStateOf(false) }
    var volumeOpen by remember { mutableStateOf(false) }
    var queueOpen by remember { mutableStateOf(false) }
    var lyricsOpen by remember { mutableStateOf(false) }
    var framing by remember { mutableStateOf(false) }

    // A play or pause symbol flashes in the middle after each tap. It is not a button.
    var tapPulse by remember { mutableIntStateOf(0) }
    var pulseShowsPlay by remember { mutableStateOf(true) }
    val pulseAlpha = remember { Animatable(0f) }
    val pulseScale = remember { Animatable(0.8f) }
    LaunchedEffect(tapPulse) {
        if (tapPulse == 0) return@LaunchedEffect
        pulseScale.snapTo(0.8f)
        pulseAlpha.snapTo(1f)
        launch { pulseScale.animateTo(1f, tween(220)) }
        delay(420)
        pulseAlpha.animateTo(0f, tween(260))
    }

    // Where the cover sits when it is wider than the screen: -1 shows its left edge, 1 its
    // right. Remembered per song.
    var cropBias by remember { mutableFloatStateOf(0f) }
    val cropKey = remember(metadata?.id) { floatPreferencesKey("reelsCrop_" + (metadata?.id ?: "none")) }
    LaunchedEffect(cropKey) {
        cropBias = runCatching { context.dataStore.data.first()[cropKey] }.getOrNull() ?: 0f
    }

    LaunchedEffect(sheet.isExpanded) {
        if (!sheet.isExpanded) {
            moreOpen = false
            volumeOpen = false
            queueOpen = false
            lyricsOpen = false
            framing = false
        }
    }
    BackHandler(enabled = sheet.isExpanded && framing) { framing = false }
    BackHandler(enabled = sheet.isExpanded && !framing && (queueOpen || lyricsOpen)) {
        queueOpen = false
        lyricsOpen = false
    }
    BackHandler(enabled = sheet.isExpanded && !framing && !queueOpen && !lyricsOpen) { sheet.collapseSoft() }

    // The cover fills the screen, so the status bar icons stay light over it.
    val applied = sheet.isExpanded
    DisposableEffect(applied) {
        val window = (context as? android.app.Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        val wasLight = controller?.isAppearanceLightStatusBars
        if (applied) controller?.isAppearanceLightStatusBars = false
        onDispose {
            if (wasLight != null && applied) controller.isAppearanceLightStatusBars = wasLight
        }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // Holding for a full second (not the usual 0.4 s) starts framing the cover.
    val baseConfig = LocalViewConfiguration.current
    val slowHold = remember(baseConfig) {
        object : ViewConfiguration by baseConfig {
            override val longPressTimeoutMillis: Long get() = 1000L
        }
    }

    val pager = rememberPagerState(initialPage = 1) { 3 }
    LaunchedEffect(pager, playerConnection) {
        snapshotFlow { pager.settledPage }.collect { page ->
            if (page == 1) return@collect
            val before = playerConnection.mediaMetadata.value?.id
            if (page == 2 && canNext) playerConnection.seekToNext()
            if (page == 0 && canPrevious) playerConnection.seekToPrevious()
            // Hold the neighbour's cover on screen until the new song has taken over, then
            // re-centre without a visible jump.
            withTimeoutOrNull(900) { playerConnection.mediaMetadata.first { it?.id != before } }
            pager.scrollToPage(1)
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(tones.light, tones.dark))),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val screenW = constraints.maxWidth.toFloat()
            val screenH = constraints.maxHeight.toFloat()
            val overflow = (screenH - screenW).coerceAtLeast(1f)

            CompositionLocalProvider(LocalViewConfiguration provides slowHold) {
                VerticalPager(
                    state = pager,
                    userScrollEnabled = !lockScreen && !framing && !queueOpen && !lyricsOpen && (canPrevious || canNext),
                    beyondViewportPageCount = 1,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(framing, queueOpen, lyricsOpen) {
                            detectTapGestures(
                                onTap = {
                                    if (!framing && !queueOpen && !lyricsOpen) {
                                        pulseShowsPlay = !playerConnection.isPlaying.value
                                        playerConnection.togglePlayPause()
                                        tapPulse++
                                    }
                                },
                                onLongPress = {
                                    if (!queueOpen && !lyricsOpen) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        framing = true
                                    }
                                },
                            )
                        },
                ) { page ->
                    val model: Any? = when (page) {
                        0 -> neighbours.first?.model
                        2 -> neighbours.second?.model
                        else -> metadata?.thumbnailUrl?.resize(coverPx, coverPx)
                    }
                    if (model != null) {
                        AsyncImage(
                            model = model,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alignment = BiasAlignment(if (page == 1) cropBias else 0f, 0f),
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            // Framing: drag sideways to slide the cover; the position is saved for this song.
            if (framing) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.25f))
                        .pointerInput(overflow) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    val bias = cropBias
                                    scope.launch { runCatching { context.dataStore.edit { it[cropKey] = bias } } }
                                },
                            ) { change, dragAmount ->
                                change.consume()
                                // Dragging right slides the picture right, so more of its left side shows.
                                cropBias = (cropBias - dragAmount / (overflow / 2f)).coerceIn(-1f, 1f)
                            }
                        },
                )
                Column(
                    Modifier
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { framing = false }
                        .padding(horizontal = 22.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Drag to move the cover", style = PlayerType.stageArtist, color = Color.White)
                    Spacer(Modifier.height(4.dp))
                    Text("Tap here when done", style = PlayerType.stageArtist, color = Color.White.copy(alpha = 0.7f))
                }
            }
        }

        // A little dimming over the whole cover, so bright artwork can't wash out the text.
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)))

        // Legibility scrims for the lyrics above and the controls below.
        Box(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.5f)
                .align(Alignment.TopCenter)
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent))),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.42f)
                .align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)))),
        )

        AnimatedVisibility(
            visible = !framing,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(Modifier.fillMaxSize()) {
                // Top bar: close at the left, the song menu at the right (not over the lock screen).
                if (!lockScreen) Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(top = statusTop + 6.dp, start = 12.dp),
                ) {
                    StageGlassButton(
                        icon = Icons.Rounded.KeyboardArrowDown,
                        label = "Close",
                        iconSize = 24.dp,
                        onClick = { sheet.collapseSoft() },
                    )
                }
                if (!lockScreen) Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = statusTop + 6.dp, end = 12.dp),
                ) {
                    StageGlassButton(
                        icon = Icons.Rounded.MoreHoriz,
                        label = stringResource(R.string.liquid_more_options),
                        iconSize = 22.dp,
                        onClick = { moreOpen = !moreOpen },
                    )
                    PlayerMoreMenu(
                        expanded = moreOpen,
                        onDismiss = { moreOpen = false },
                        onOtherMenu = {
                            menuState.show {
                                PlayerMenu(
                                    mediaMetadata = metadata,
                                    navController = navController,
                                    playerBottomSheetState = sheet,
                                    onDismiss = menuState::dismiss,
                                )
                            }
                        },
                    )
                }

                // Tap feedback: a glass-style circle with the new state's symbol, fading out.
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .size(92.dp)
                        .graphicsLayer {
                            alpha = pulseAlpha.value
                            scaleX = pulseScale.value
                            scaleY = pulseScale.value
                        }
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.dp, Color.White.copy(alpha = 0.38f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(if (pulseShowsPlay) R.drawable.play else R.drawable.pause),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(42.dp),
                    )
                }

                // Lyrics: five lines in the top half; a tap opens the full lyrics page.
                if (!queueOpen && !lyricsOpen) {
                    ReelsLyricsPreview(
                        raw = lyricsEntity?.lyrics?.trim(),
                        trackId = metadata?.id,
                        positionProvider = { clock.positionMs + (currentSong?.song?.lyricsOffset ?: 0).toLong() },
                        highlightPref = highlightPref,
                        legacyWord = legacyWord,
                        floating = floatingPref,
                        showing = { sheet.isExpanded },
                        onOpen = { lyricsOpen = true },
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(top = statusTop + 72.dp, start = 22.dp, end = 22.dp)
                            .fillMaxWidth()
                            .fillMaxHeight(0.4f),
                    )
                }

                // Bottom block: title and artist with like and queue, the seek bar, then volume and cast.
                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(start = 22.dp, end = 22.dp, bottom = navBottom + 18.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = metadata?.title.orEmpty(),
                                style = PlayerType.stageTitle.copy(fontSize = 22.sp, lineHeight = 27.sp),
                                color = NowPlayingInk.primary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = metadata?.artists?.joinToString { it.name }.orEmpty(),
                                style = PlayerType.stageArtist,
                                color = NowPlayingInk.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    // Same as the original player: close it, then open the first artist's page.
                                    metadata?.artists?.firstOrNull()?.id?.takeIf { !lockScreen }?.let { id ->
                                        sheet.collapseSoft()
                                        navController.navigate("artist/$id")
                                    }
                                },
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        StageGlassButton(
                            icon = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            label = stringResource(if (liked) R.string.liked else R.string.like),
                            iconSize = 20.dp,
                            onClick = onLike,
                        )
                        Spacer(Modifier.width(4.dp))
                        StageGlassButton(
                            icon = LiquidIcons.Queue,
                            label = stringResource(R.string.queue),
                            iconSize = 20.dp,
                            onClick = { queueOpen = true },
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    LiquidScrubber(
                        positionProvider = { clock.positionMs },
                        durationProvider = { clock.durationMs },
                        onSeek = { target ->
                            clock.moved(target)
                            playerConnection.seekTo(target)
                        },
                    )
                    Spacer(Modifier.height(10.dp))
                    if (lockScreen) {
                        // Over the lock screen the songs change with these buttons, not by swiping.
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StageGlassButton(
                                icon = Icons.Rounded.SkipPrevious,
                                label = "Previous",
                                iconSize = 28.dp,
                                onClick = { if (canPrevious) playerConnection.seekToPrevious() },
                            )
                            StageGlassButton(
                                icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                label = if (isPlaying) "Pause" else "Play",
                                iconSize = 32.dp,
                                onClick = { playerConnection.togglePlayPause() },
                            )
                            StageGlassButton(
                                icon = Icons.Rounded.SkipNext,
                                label = "Next",
                                iconSize = 28.dp,
                                onClick = { if (canNext) playerConnection.seekToNext() },
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (showVolume) {
                            StageGlassButton(
                                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                label = stringResource(R.string.volume),
                                iconSize = 20.dp,
                                onClick = { volumeOpen = !volumeOpen },
                            )
                            AnimatedVisibility(
                                visible = volumeOpen,
                                enter = fadeIn() + expandHorizontally(),
                                exit = fadeOut() + shrinkHorizontally(),
                                modifier = Modifier.weight(1f, fill = false),
                            ) {
                                LiquidVolumeSlider(Modifier.width(180.dp).padding(horizontal = 8.dp))
                            }
                        }
                        StageGlassButton(
                            icon = LiquidIcons.Output,
                            label = stringResource(R.string.liquid_audio_output),
                            iconSize = 20.dp,
                            onClick = { showOutput = true },
                        )
                    }
                }
            }
        }

        // Full lyrics and the queue open as Shiny's own panes over the cover.
        if (lyricsOpen || queueOpen) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(tones.dark.copy(alpha = 0.94f), Color.Black.copy(alpha = 0.96f))))
                    .pointerInput(Unit) { detectTapGestures { } },
            ) {
                val padding = androidx.compose.foundation.layout.PaddingValues(top = statusTop + 72.dp, bottom = navBottom + 24.dp)
                val noNestedScroll = remember { object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {} }
                if (lyricsOpen) {
                    LiquidLyricsPane(
                        metadata = metadata,
                        positionProvider = { clock.positionMs },
                        onSeek = { target ->
                            clock.moved(target)
                            playerConnection.seekTo(target)
                        },
                        contentPadding = padding,
                        nestedScrollConnection = noNestedScroll,
                        horizontalPadding = 8.dp,
                    )
                } else {
                    LiquidQueuePane(
                        contentPadding = padding,
                        nestedScrollConnection = noNestedScroll,
                        backdrop = null,
                        compact = true,
                    )
                }
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(top = statusTop + 6.dp, start = 12.dp),
                ) {
                    StageGlassButton(
                        icon = Icons.Rounded.KeyboardArrowDown,
                        label = "Close",
                        iconSize = 24.dp,
                        onClick = {
                            lyricsOpen = false
                            queueOpen = false
                        },
                    )
                }
            }
        }
    }

    if (showOutput) {
        AudioDeviceBottomSheet(onDismiss = { showOutput = false })
    }
}

/**
 * Five lyric lines, left-aligned: two before, the current one, two after. The current line is
 * bright and, when the lyrics carry real word timings (or the user asked for word by word),
 * fills word by word; otherwise the whole line is lit.
 *
 * What shows depends on what exists: synced lyrics play along; plain lyrics show their first
 * lines still; while the lookup runs a faint "Looking for lyrics" shows; and when nothing was
 * found a faint "Lyrics unavailable". Only the first two open the full lyrics page on a tap, so
 * a tap elsewhere keeps playing or pausing.
 */
@Composable
private fun ReelsLyricsPreview(
    raw: String?,
    trackId: String?,
    positionProvider: () -> Long,
    highlightPref: String,
    legacyWord: Boolean,
    floating: Boolean,
    showing: () -> Boolean,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // One rule for every song, local or online: word timings, else line timings, else plain text.
    val cleaned = remember(raw) { raw?.let { LyricsClassifier.clean(it) } }
    val kind = remember(cleaned) { LyricsClassifier.classify(cleaned) }
    val lines = remember(cleaned, kind) {
        if (kind == LyricsKind.WORD || kind == LyricsKind.LINE) {
            LyricsUtils.parseLyrics(cleaned.orEmpty()).filter { it.text.isNotBlank() }.sortedBy { it.time }
        } else {
            emptyList()
        }
    }
    // For the Playback logs: what was read, so a highlight that stops partway can be traced.
    LaunchedEffect(cleaned, kind) {
        val total = cleaned.orEmpty().lines().count { it.isNotBlank() }
        Timber.tag("LyricsParse").i(
            "kind=%s fileLines=%d parsed=%d first=%dms last=%dms",
            kind, total, lines.size, lines.firstOrNull()?.time ?: -1L, lines.lastOrNull()?.time ?: -1L,
        )
    }
    val plain = remember(cleaned, kind) {
        if (kind == LyricsKind.PLAIN) cleaned.orEmpty().lines().map { it.trim() }.filter { it.isNotEmpty() }.take(5) else emptyList()
    }

    // A lookup that never answers (offline, say) turns into "unavailable" instead of waiting forever.
    var timedOut by remember(trackId) { mutableStateOf(false) }
    LaunchedEffect(trackId, raw == null) {
        if (raw == null) {
            delay(12_000)
            timedOut = true
        }
    }

    val open = Modifier.clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onOpen,
    )

    when {
        // Poster 2's moving lyrics, only when asked for. A tap still opens the full lyrics page.
        lines.isNotEmpty() && floating -> {
            androidx.compose.runtime.CompositionLocalProvider(LocalRingShowing provides showing) {
                val position = rememberLivePosition().withLyricsOffset()
                Box(modifier.then(open)) {
                    ExpressiveLyrics(
                        lines = lines,
                        position = position,
                        color = NowPlayingInk.primary,
                        baseSize = 30.sp,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        lines.isNotEmpty() -> {
            // Word fill only for lyrics that carry word timings; line-timed lyrics light the whole line.
            val wordFill = kind == LyricsKind.WORD && when (highlightPref) {
                "line" -> false
                "word", "auto" -> true
                else -> legacyWord
            }
            val position = positionProvider()
            val index = LyricsUtils.findCurrentLineIndex(lines, position)
            Box(modifier.then(open), contentAlignment = Alignment.TopStart) {
                AnimatedContent(
                    targetState = index,
                    transitionSpec = {
                        (slideInVertically { it / 4 } + fadeIn()) togetherWith (slideOutVertically { -it / 4 } + fadeOut())
                    },
                    label = "reelsLyrics",
                ) { shown ->
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        lines.getOrNull(shown - 2)?.let { ReelsLine(it, LineState.Far, position, false) }
                        lines.getOrNull(shown - 1)?.let { ReelsLine(it, LineState.Near, position, false) }
                        lines.getOrNull(shown)?.let { ReelsLine(it, LineState.Current, position, wordFill) }
                        lines.getOrNull(shown + 1)?.let { ReelsLine(it, LineState.Near, position, false) }
                        lines.getOrNull(shown + 2)?.let { ReelsLine(it, LineState.Far, position, false) }
                    }
                }
            }
        }

        plain.isNotEmpty() -> {
            Box(modifier.then(open), contentAlignment = Alignment.TopStart) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    plain.forEach { line ->
                        Text(
                            text = line,
                            style = PlayerType.stageTitle.copy(fontSize = 19.sp, lineHeight = 23.sp, fontWeight = FontWeight.SemiBold),
                            color = NowPlayingInk.primary.copy(alpha = 0.7f),
                            textAlign = TextAlign.Start,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        raw == null && !timedOut -> ReelsLyricsNote("Looking for lyrics…", modifier)
        else -> ReelsLyricsNote("Lyrics unavailable", modifier)
    }
}

/** A faint, untouchable note in the lyrics spot, so a tap there still plays or pauses. */
@Composable
private fun ReelsLyricsNote(text: String, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.TopStart) {
        Text(
            text = text,
            style = PlayerType.stageTitle.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
            color = NowPlayingInk.primary.copy(alpha = 0.42f),
        )
    }
}


private enum class LineState { Far, Near, Current }

@Composable
private fun ReelsLine(entry: LyricsEntry, state: LineState, position: Long, wordFill: Boolean) {
    val bright = NowPlayingInk.primary
    val dim = bright.copy(alpha = if (state == LineState.Far) 0.26f else 0.42f)
    val size = when (state) {
        LineState.Current -> 26.sp
        LineState.Near -> 20.sp
        LineState.Far -> 17.sp
    }
    val text: AnnotatedString = if (state == LineState.Current && wordFill && !entry.words.isNullOrEmpty()) {
        buildAnnotatedString {
            entry.words.orEmpty().forEachIndexed { i, word ->
                val sung = position >= (word.startTime * 1000.0).toLong()
                withStyle(SpanStyle(color = if (sung) bright else dim)) {
                    append(word.text)
                    if (i < entry.words.orEmpty().lastIndex) append(" ")
                }
            }
        }
    } else {
        AnnotatedString(entry.text)
    }
    Text(
        text = text,
        style = PlayerType.stageTitle.copy(
            fontSize = size,
            lineHeight = size * 1.2f,
            fontWeight = if (state == LineState.Current) FontWeight.ExtraBold else FontWeight.SemiBold,
        ),
        color = if (state == LineState.Current) bright else dim,
        textAlign = TextAlign.Start,
        maxLines = when (state) {
            LineState.Current -> 3
            LineState.Near -> 2
            LineState.Far -> 1
        },
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth(),
    )
}
