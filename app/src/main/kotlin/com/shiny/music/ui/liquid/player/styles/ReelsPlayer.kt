package com.shiny.music.ui.liquid.player.styles

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.shiny.music.LocalPlayerConnection
import com.shiny.music.extensions.metadata
import com.shiny.music.R
import com.shiny.music.constants.KeepScreenOn
import com.shiny.music.constants.TogetherPlayerReactionsKey
import com.shiny.music.shinymusic.AudioDeviceBottomSheet
import com.shiny.music.together.TogetherSession
import com.shiny.music.ui.component.BottomSheetState
import com.shiny.music.ui.component.LocalMenuState
import com.shiny.music.ui.component.backdrop.backdrops.layerBackdrop
import com.shiny.music.ui.component.backdrop.backdrops.rememberLayerBackdrop
import com.shiny.music.ui.liquid.Artwork
import com.shiny.music.ui.liquid.GlassCapsule
import com.shiny.music.ui.liquid.GlassKind
import com.shiny.music.ui.liquid.LiquidIcons
import com.shiny.music.ui.liquid.LiquidPrefs
import com.shiny.music.ui.liquid.LocalLiquidBackdrop
import com.shiny.music.ui.liquid.player.LiquidScrubber
import com.shiny.music.ui.liquid.player.LiquidLyricsPane
import com.shiny.music.ui.liquid.player.LiquidLyricsPreview
import com.shiny.music.ui.liquid.player.LiquidVolumeSlider
import com.shiny.music.ui.liquid.player.NowPlayingInk
import com.shiny.music.ui.liquid.player.PlayerType
import com.shiny.music.ui.liquid.player.StageGlassButton
import com.shiny.music.ui.liquid.player.LiquidQueuePane
import com.shiny.music.ui.liquid.player.rememberQueueNeighbours
import com.shiny.music.ui.liquid.player.rememberAppleCover
import com.shiny.music.ui.liquid.player.rememberNowPlayingBackdrop
import com.shiny.music.ui.liquid.player.NowPlayingBackground
import com.shiny.music.ui.liquid.player.SongVideoState
import com.shiny.music.ui.liquid.player.VideoView
import com.shiny.music.ui.liquid.player.rememberSongVideo
import com.shiny.music.ui.liquid.player.rememberVideoTrack
import com.shiny.music.ui.liquid.player.SongVideoSurface
import com.shiny.music.ui.liquid.player.FullVideo
import com.shiny.music.ui.menu.PlayerMenu
import com.shiny.music.ui.liquid.together.LocalTogether
import com.shiny.music.ui.liquid.together.TogetherPlayerBadge
import com.shiny.music.ui.liquid.together.TogetherReactionsLayer
import com.shiny.music.artwork.ArtworkMatcher
import com.shiny.music.utils.rememberPreference
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.compose.ui.graphics.vector.ImageVector
import com.shiny.music.ui.utils.resize
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first

/**
 * Reels player presentation.
 *
 * Reuses Shiny's artwork and controls. Vertical gestures page through adjacent queue
 * items; tapping unoccupied artwork toggles playback.
 */
@Composable
internal fun ReelsPlayer(
    sheet: BottomSheetState,
    navController: NavController,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val menuState = LocalMenuState.current
    val metadata by playerConnection.mediaMetadata.collectAsState()
    val currentSong by playerConnection.currentSong.collectAsState()
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val keepScreenOn by rememberPreference(KeepScreenOn, false)
    val together = LocalTogether.current
    val togetherState by (together?.state?.collectAsState() ?: remember { mutableStateOf(TogetherSession.State()) })
    val controlsEnabled = !(togetherState.isGuest && !togetherState.canControl && !togetherState.following)
    val floatReactions by rememberPreference(TogetherPlayerReactionsKey, true)
    val openTogether = {
        sheet.collapseSoft()
        navController.navigate("together")
    }
    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()
    val neighbours = rememberQueueNeighbours(playerConnection)
    val canSwipePrevious = controlsEnabled && canSkipPrevious && neighbours.first != null
    val canSwipeNext = controlsEnabled && canSkipNext && neighbours.second != null
    val dragOffset = remember { androidx.compose.animation.core.Animatable(0f) }
    val dragScope = androidx.compose.runtime.rememberCoroutineScope()
    var dragHeightPx by remember { mutableFloatStateOf(1f) }

    val artworkUrl = metadata?.thumbnailUrl
    val context = LocalContext.current
    DisposableEffect(keepScreenOn, isPlaying, sheet.isExpanded) {
        val window = (context as? android.app.Activity)?.window
        if (keepScreenOn && isPlaying && sheet.isExpanded) {
            window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
    val haptics = LocalHapticFeedback.current
    val cropXKey = remember(metadata?.id) {
        floatPreferencesKey("reelsCropX_${metadata?.id ?: "unknown"}")
    }
    val cropYKey = remember(metadata?.id) {
        floatPreferencesKey("reelsCropY_${metadata?.id ?: "unknown"}")
    }
    var savedCropX by rememberPreference(cropXKey, 0f)
    var savedCropY by rememberPreference(cropYKey, 0f)
    var cropX by remember(metadata?.id) { mutableFloatStateOf(savedCropX) }
    var cropY by remember(metadata?.id) { mutableFloatStateOf(savedCropY) }
    var cropMode by remember(metadata?.id) { mutableStateOf(false) }
    LaunchedEffect(metadata?.id, savedCropX, savedCropY) {
        if (!cropMode) {
            cropX = savedCropX
            cropY = savedCropY
        }
    }

    // Match the full-screen artwork resolution used by Shiny's original Now Playing stage.
    val screenPx = remember(context) {
        context.resources.displayMetrics.let { minOf(it.widthPixels, it.heightPixels) }
    }
    val coverPx = remember(screenPx) { ArtworkMatcher.sizeFor(screenPx) }
    val appleCoversEnabled by rememberPreference(LiquidPrefs.AppleCovers, true)
    val appleCover = rememberAppleCover(
        metadata = metadata,
        next = {
            val player = playerConnection.player
            val index = player.nextMediaItemIndex
            if (index in 0 until player.mediaItemCount) player.getMediaItemAt(index).metadata else null
        },
        enabled = appleCoversEnabled,
        sizePx = coverPx,
    )
    val artworkModel = remember(artworkUrl, appleCover) {
        appleCover?.large ?: artworkUrl?.resize(1080, 1080) ?: artworkUrl
    }

    val backdropUrl = appleCover?.small ?: artworkUrl
    val backdrop = rememberNowPlayingBackdrop(backdropUrl)
    val playerBackdrop = rememberLayerBackdrop()
    val songVideo = rememberSongVideo(metadata)
    val videoTrack = rememberVideoTrack(songVideo)
    BackHandler(enabled = sheet.isExpanded && SongVideoState.view == VideoView.Full) {
        SongVideoState.view = VideoView.Inline
    }

    // The player remains the single source of truth for seek position and duration.
    val position = remember { mutableLongStateOf(0L) }
    val duration = remember { mutableLongStateOf(0L) }
    LaunchedEffect(metadata?.id, isPlaying) {
        while (true) {
            position.longValue = playerConnection.player.currentPosition.coerceAtLeast(0L)
            duration.longValue = playerConnection.player.duration.takeIf { it > 0L } ?: 0L
            delay(if (isPlaying) 200L else 500L)
        }
    }
    val positionProvider = remember { { position.longValue } }
    val durationProvider = remember { { duration.longValue } }

    val liked = currentSong?.song?.liked == true
    val showVolume by rememberPreference(LiquidPrefs.ShowVolume, true)
    var volumeExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(volumeExpanded) {
        if (volumeExpanded) {
            delay(4_500L)
            volumeExpanded = false
        }
    }

    var showOutputSheet by remember { mutableStateOf(false) }
    var queueOpen by remember { mutableStateOf(false) }
    var lyricsOpen by remember { mutableStateOf(false) }
    BackHandler(enabled = sheet.isExpanded && queueOpen) { queueOpen = false }
    BackHandler(enabled = sheet.isExpanded && lyricsOpen) { lyricsOpen = false }
    BackHandler(enabled = sheet.isExpanded && cropMode) { cropMode = false }
    BackHandler(
        enabled = sheet.isExpanded && !queueOpen && !lyricsOpen && !cropMode && SongVideoState.view != VideoView.Full,
    ) { sheet.collapseSoft() }

    androidx.compose.runtime.CompositionLocalProvider(LocalLiquidBackdrop provides playerBackdrop) {
    Box(Modifier.fillMaxSize().layerBackdrop(playerBackdrop)) {
        NowPlayingBackground(
            backdrop = backdrop,
            playing = isPlaying,
            modifier = Modifier.fillMaxSize(),
        )

        // Adjacent queue covers are the two neighbouring pages in the vertical pager.
        // They sit just outside the viewport and follow the current cover during a drag.
        neighbours.first?.model?.let { previousArtwork ->
            Artwork(
                model = previousArtwork,
                shape = RectangleShape,
                hairline = false,
                scaleCorners = false,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { translationY = dragOffset.value - dragHeightPx },
            )
        }
        neighbours.second?.model?.let { nextArtwork ->
            Artwork(
                model = nextArtwork,
                shape = RectangleShape,
                hairline = false,
                scaleCorners = false,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { translationY = dragOffset.value + dragHeightPx },
            )
        }
        Artwork(
            model = artworkModel,
            fallbackModel = artworkUrl,
            shape = RectangleShape,
            hairline = false,
            scaleCorners = false,
            contentDescription = metadata?.title?.let { "$it artwork" },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val zoom = if (cropMode || cropX != 0f || cropY != 0f) 1.2f else 1f
                    scaleX = zoom
                    scaleY = zoom
                    translationX = cropX * size.width
                    translationY = dragOffset.value + cropY * size.height
                }
                .pointerInput(metadata?.id) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = {
                            cropMode = true
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        onDrag = { change, amount ->
                            change.consume()
                            cropX = (cropX + amount.x / size.width * 0.45f).coerceIn(-0.10f, 0.10f)
                            cropY = (cropY + amount.y / size.height * 0.45f).coerceIn(-0.10f, 0.10f)
                        },
                        onDragEnd = {
                            savedCropX = cropX
                            savedCropY = cropY
                            cropMode = false
                        },
                        onDragCancel = {
                            savedCropX = cropX
                            savedCropY = cropY
                            cropMode = false
                        },
                    )
                }
                .pointerInput(controlsEnabled, canSwipePrevious, canSwipeNext, metadata?.id, cropMode) {
                    if (cropMode) return@pointerInput
                    dragHeightPx = size.height.toFloat().coerceAtLeast(1f)
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, amount ->
                            change.consume()
                            val min = if (canSwipeNext) -size.height.toFloat() else -size.height * 0.28f
                            val max = if (canSwipePrevious) size.height.toFloat() else size.height * 0.28f
                            dragScope.launch {
                                dragOffset.snapTo((dragOffset.value + amount).coerceIn(min, max))
                            }
                        },
                        onDragCancel = {
                            dragScope.launch { dragOffset.animateTo(0f) }
                        },
                        onDragEnd = {
                            val distance = dragOffset.value
                            val threshold = size.height * 0.18f
                            val next = distance < -threshold && canSwipeNext
                            val previous = distance > threshold && canSwipePrevious
                            dragScope.launch {
                                if (next || previous) {
                                    val target = if (next) -size.height.toFloat() else size.height.toFloat()
                                    dragOffset.animateTo(target)
                                    val previousId = metadata?.id
                                    if (next) playerConnection.seekToNext() else playerConnection.seekToPrevious()
                                    withTimeoutOrNull(1_500L) {
                                        playerConnection.mediaMetadata.first { it?.id != previousId }
                                    }
                                }
                                dragOffset.animateTo(0f)
                            }
                        },
                    )
                }
                .pointerInput(controlsEnabled, metadata?.id, cropMode) {
                    if (cropMode) return@pointerInput
                    detectTapGestures(
                        onTap = {
                            if (controlsEnabled) playerConnection.togglePlayPause()
                        },
                    )
                },
        )

        if (videoTrack != null && SongVideoState.view == VideoView.Inline) {
            SongVideoSurface(
                track = videoTrack,
                slot = com.shiny.music.ui.liquid.player.VideoSlot.Inline,
                leader = { playerConnection.player },
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Top scrim: preserves contrast for the close and menu controls.
        if (cropMode) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 20.dp)
            ) {
                GlassCapsule(
                    kind = GlassKind.Clear,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = "Adjust artwork framing",
                        color = Color.White,
                        style = PlayerType.stageArtist,
                    )
                }
            }
        }

        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.38f)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.58f),
                        0.55f to Color.Black.copy(alpha = 0.20f),
                        1f to Color.Transparent,
                    )
                )
        )

        // Bottom scrim: preserves contrast for the title and control block.
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.48f)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.28f to Color.Black.copy(alpha = 0.16f),
                        1f to Color.Black.copy(alpha = 0.78f),
                    )
                )
        )

        // Three-line lyrics preview, placed in the upper half of the artwork.
        if (!lyricsOpen && !cropMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 100.dp, start = 24.dp, end = 24.dp)
                    .height(170.dp)
                    .clickable {
                        queueOpen = false
                        lyricsOpen = true
                    },
                contentAlignment = Alignment.CenterStart,
            ) {
                LiquidLyricsPreview(
                    metadata = metadata,
                    positionProvider = positionProvider,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (!cropMode) Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StageGlassButton(
                icon = Icons.Rounded.KeyboardArrowDown,
                label = "Close player",
                iconSize = 24.dp,
                onClick = { sheet.collapseSoft() },
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                StageGlassButton(
                    icon = Icons.Rounded.VideoLibrary,
                    label = when (SongVideoState.view) {
                        VideoView.Off -> "Show video"
                        VideoView.Inline -> "Expand video"
                        VideoView.Full -> "Hide video"
                    },
                    iconSize = 21.dp,
                    onClick = {
                        SongVideoState.view = when (SongVideoState.view) {
                            VideoView.Off -> VideoView.Inline
                            VideoView.Inline -> VideoView.Full
                            VideoView.Full -> VideoView.Off
                        }
                    },
                )
                Spacer(Modifier.width(4.dp))
                StageGlassButton(
                    icon = ImageVector.vectorResource(R.drawable.radio),
                    label = "Start radio",
                    iconSize = 21.dp,
                    onClick = { if (controlsEnabled) playerConnection.startRadioSeamlessly() },
                )
                Spacer(Modifier.width(4.dp))
                StageGlassButton(
                    icon = Icons.Rounded.MoreHoriz,
                    label = "More options",
                    iconSize = 23.dp,
                    onClick = {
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
        }

        if (!cropMode && togetherState.isLive && together != null) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 52.dp)
            ) {
                TogetherPlayerBadge(
                    session = together,
                    state = togetherState,
                    onOpen = openTogether,
                )
            }
        }

        if (!cropMode) Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = metadata?.title.orEmpty(),
                        style = PlayerType.stageTitle,
                        color = NowPlayingInk.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = metadata?.artists?.joinToString { it.name }.orEmpty(),
                        style = PlayerType.stageArtist,
                        color = NowPlayingInk.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable {
                            metadata?.artists?.firstOrNull()?.id?.let { artistId ->
                                sheet.collapseSoft()
                                navController.navigate("artist/$artistId")
                            }
                        },
                    )
                }
                StageGlassButton(
                    icon = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    label = if (liked) "Unlike" else "Like",
                    iconSize = 20.dp,
                    onClick = { if (controlsEnabled) playerConnection.toggleLike() },
                )
                Spacer(Modifier.width(4.dp))
                StageGlassButton(
                    icon = LiquidIcons.Queue,
                    label = "Queue",
                    iconSize = 20.dp,
                    onClick = { lyricsOpen = false; queueOpen = !queueOpen },
                )
            }

            Spacer(Modifier.height(14.dp))
            androidx.compose.runtime.key(metadata?.id) {
                LiquidScrubber(
                    positionProvider = positionProvider,
                    durationProvider = durationProvider,
                    onSeek = { if (controlsEnabled) playerConnection.seekTo(it) },
                    enabled = controlsEnabled,
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start,
            ) {
                if (showVolume) {
                    StageGlassButton(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        label = if (volumeExpanded) "Hide volume" else "Show volume",
                        iconSize = 20.dp,
                        onClick = { volumeExpanded = !volumeExpanded },
                    )
                    AnimatedVisibility(
                        visible = volumeExpanded,
                        enter = fadeIn(tween(180)) + expandHorizontally(tween(220)),
                        exit = fadeOut(tween(140)) + shrinkHorizontally(tween(180)),
                    ) {
                        Box(Modifier.width(140.dp).padding(start = 8.dp)) {
                            LiquidVolumeSlider()
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                StageGlassButton(
                    icon = LiquidIcons.Output,
                    label = "Audio output",
                    iconSize = 21.dp,
                    onClick = { showOutputSheet = true },
                )
            }
        }

        if (lyricsOpen && !cropMode) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
            ) {
                LiquidLyricsPane(
                    metadata = metadata,
                    positionProvider = positionProvider,
                    onSeek = { if (controlsEnabled) playerConnection.seekTo(it) },
                    contentPadding = PaddingValues(top = 18.dp, bottom = 42.dp),
                    nestedScrollConnection = remember {
                        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {}
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 72.dp, bottom = 20.dp),
                    horizontalPadding = 24.dp,
                )
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(start = 16.dp, top = 8.dp)
                ) {
                    StageGlassButton(
                        icon = Icons.Rounded.KeyboardArrowDown,
                        label = "Close lyrics",
                        iconSize = 23.dp,
                        onClick = { lyricsOpen = false },
                    )
                }
            }
        }

        if (queueOpen && !cropMode) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.62f))
            ) {
                LiquidQueuePane(
                    contentPadding = PaddingValues(top = 72.dp, bottom = 28.dp),
                    nestedScrollConnection = remember { object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {} },
                    backdrop = playerBackdrop,
                    modifier = Modifier.fillMaxSize(),
                    enabled = controlsEnabled,
                    compact = true,
                )
                Box(Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 8.dp, end = 16.dp)) {
                    StageGlassButton(
                        icon = Icons.Rounded.KeyboardArrowDown,
                        label = "Close queue",
                        iconSize = 23.dp,
                        onClick = { queueOpen = false },
                    )
                }
            }
        }

        if (togetherState.isLive && floatReactions && together != null && !cropMode) {
            TogetherReactionsLayer(
                session = together,
                modifier = Modifier.fillMaxSize(),
            )
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = videoTrack != null && SongVideoState.view == VideoView.Full && !cropMode,
            enter = fadeIn(tween(320)) + androidx.compose.animation.scaleIn(tween(320), initialScale = 0.96f),
            exit = fadeOut(tween(240)) + androidx.compose.animation.scaleOut(tween(240), targetScale = 0.96f),
        ) {
            val shown = remember { mutableStateOf(videoTrack) }
            videoTrack?.let { shown.value = it }
            FullVideo(
                track = shown.value ?: return@AnimatedVisibility,
                leader = { playerConnection.player },
                onClose = { SongVideoState.view = VideoView.Inline },
            )
        }
    }

    if (showOutputSheet && !cropMode) {
        AudioDeviceBottomSheet(onDismiss = { showOutputSheet = false })
    }
    }
}
