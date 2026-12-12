package com.mymusic.app

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun MiniPlayer(holder: PlayerHolder, onOpen: () -> Unit) {
    val s = holder.current ?: return
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Glass)
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape)
            .clickable(onClick = onOpen)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArtImage(s, 46.dp, 12.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                s.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                s.artist, color = Muted, fontSize = 12.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = { holder.toggle() }) {
            Icon(
                if (holder.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null,
                tint = Color.White, modifier = Modifier.size(32.dp)
            )
        }
        IconButton(onClick = { holder.next() }) {
            Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(30.dp))
        }
    }
}

@Composable
fun NavBar(selected: Int, onSelect: (Int) -> Unit) {
    val icons = listOf(
        Icons.Rounded.Home, Icons.Rounded.Search, Icons.Rounded.LibraryMusic, Icons.Rounded.Person
    )
    val shape = RoundedCornerShape(30.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Glass)
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        icons.forEachIndexed { i, icon ->
            val sel = i == selected
            val bg by animateColorAsState(
                if (sel) Color.White.copy(alpha = 0.14f) else Color.Transparent,
                tween(250), label = "nav"
            )
            Box(
                Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(bg)
                    .clickable { onSelect(i) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon, null,
                    tint = if (sel) Color.White else Muted, modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
fun NowPlaying(holder: PlayerHolder, store: Store, onClose: () -> Unit) {
    if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE) {
        LandscapePlayer(holder, store, onClose)
        return
    }
    val context = LocalContext.current
    var style by AppSettings.styleState
    var editing by remember { mutableStateOf(false) }
    var sleepOpen by remember { mutableStateOf(false) }
    var queueOpen by remember { mutableStateOf(false) }
    BackHandler(enabled = queueOpen) { queueOpen = false }
    var shareOpen by remember { mutableStateOf(false) }
    BackHandler(enabled = shareOpen) { shareOpen = false }
    val haptic = rememberHaptic()
    if (style == 5) {
        PosterPlayer(holder, store, onClose, editing, { editing = it }) {
            StylePicker(style) {
                style = it
                AppSettings.save()
            }
        }
        return
    }
    val song = holder.current
    val bmp = rememberArt(song, 700)
    val tintTarget = remember(bmp) { bmp?.let { dominantColor(it) } ?: Color(0xFF1B1B26) }
    val tint by animateColorAsState(tintTarget, tween(700), label = "tint")
    val tiny = remember(bmp) {
        bmp?.let { Bitmap.createScaledBitmap(it, 24, 24, true).asImageBitmap() }
    }
    var drag by remember { mutableFloatStateOf(0f) }
    var showLyrics by remember { mutableStateOf(false) }

    // Edit settings, saved separately for each style.
    val look = remember { context.getSharedPreferences("player_look", 0) }
    var stageSize by remember(style) { mutableFloatStateOf(look.getFloat("size$style", 1f)) }
    var colour by remember(style) { mutableFloatStateOf(look.getFloat("colour$style", 1f)) }
    var showLike by remember(style) { mutableStateOf(look.getBoolean("like$style", true)) }
    var showTime by remember(style) { mutableStateOf(look.getBoolean("time$style", true)) }
    fun save() {
        look.edit()
            .putFloat("size$style", stageSize).putFloat("colour$style", colour)
            .putBoolean("like$style", showLike).putBoolean("time$style", showTime)
            .apply()
    }
    val artSize = minOf(LocalConfiguration.current.screenWidthDp.dp - 56.dp, 340.dp) * stageSize
    val liked = song != null && song.id in store.liked
    // Like button pops when it changes.
    val likePop = remember { Animatable(1f) }
    LaunchedEffect(liked) {
        if (AppSettings.motion) {
            likePop.snapTo(0.55f)
            likePop.animateTo(1f, spring(dampingRatio = 0.3f, stiffness = Spring.StiffnessMedium))
        }
    }
    val duration = maxOf(holder.durationMs, 1L)

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (drag > 220f && !editing) onClose()
                        drag = 0f
                    },
                    onDragCancel = { drag = 0f }
                ) { _, amount -> drag += amount }
            }
    ) {
        Box(Modifier.fillMaxSize().background(tint.copy(alpha = 0.55f * colour)))
        if (tiny != null && AppSettings.blur) {
            Image(
                bitmap = tiny,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.High,
                alpha = 0.7f * colour,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)))
            )
        )
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        Icons.Rounded.KeyboardArrowDown, null,
                        tint = Color.White, modifier = Modifier.size(34.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.4f))
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { haptic.light(); shareOpen = true }) {
                    Icon(Icons.Rounded.Share, "Share lyrics", tint = Color.White, modifier = Modifier.size(22.dp))
                }
                IconButton(onClick = { haptic.light(); queueOpen = true }) {
                    Icon(Icons.Rounded.QueueMusic, "Queue", tint = Color.White, modifier = Modifier.size(24.dp))
                }
                SleepChip(onClick = { haptic.light(); sleepOpen = true })
                IconButton(onClick = { haptic.light(); sleepOpen = true }) {
                    Icon(Icons.Rounded.Timer, "Sleep timer", tint = Color.White, modifier = Modifier.size(24.dp))
                }
                Box(
                    Modifier
                        .height(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (showLyrics) 0.35f else 0.15f))
                        .clickable { showLyrics = !showLyrics }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Lyrics", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.weight(1f))
            DoubleTapBox(holder, store, Modifier.onHold { haptic.long(); editing = true }) {
                if (showLyrics) {
                    LyricsPanel(
                        song, holder.positionMs,
                        Modifier.fillMaxWidth().height(artSize)
                    ) { holder.seekTo(it) }
                } else {
                    Crossfade(style, animationSpec = tween(400), label = "style") { st ->
                        when (st) {
                            1 -> Turntable(song, holder.isPlaying, artSize)
                            2 -> LyricsStage(song, holder.positionMs, artSize) { holder.seekTo(it) }
                            3 -> BedsideStage(song, holder.isPlaying, artSize)
                            4 -> TimelineStage(song, holder.positionMs, duration, artSize) { holder.seekTo(it) }
                            else -> FlagshipStage(song, holder.isPlaying, artSize)
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Crossfade(song, Modifier.weight(1f), animationSpec = tween(350), label = "title") { s ->
                    Column {
                        Text(
                            s?.title ?: "", color = Color.White, fontSize = 23.sp,
                            fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            s?.artist ?: "", color = Color.White.copy(alpha = 0.7f), fontSize = 16.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (showLike) {
                    IconButton(onClick = {
                        haptic.click()
                        if (song != null) store.toggleLike(song.id)
                    }) {
                        Icon(
                            if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null,
                            tint = if (liked) Color(0xFFFF5C8A) else Color.White,
                            modifier = Modifier.size(28.dp).scale(likePop.value)
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Slider(
                value = holder.positionMs.toFloat().coerceIn(0f, duration.toFloat()),
                onValueChange = { holder.seekTo(it.toLong()) },
                valueRange = 0f..duration.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                )
            )
            if (showTime) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(fmt(holder.positionMs), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                    Text(fmt(duration), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { haptic.light(); holder.prev() }, modifier = Modifier.size(64.dp)) {
                    Icon(
                        Icons.Rounded.SkipPrevious, null,
                        tint = Color.White, modifier = Modifier.size(46.dp)
                    )
                }
                val press = remember { MutableInteractionSource() }
                val pressed by press.collectIsPressedAsState()
                val playScale by animateFloatAsState(
                    if (pressed) 0.82f else 1f,
                    spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium),
                    label = "play"
                )
                Box(
                    Modifier
                        .size(78.dp)
                        .scale(playScale)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(interactionSource = press, indication = null) {
                            haptic.click()
                            holder.toggle()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Crossfade(holder.isPlaying, label = "icon") { playing ->
                        Icon(
                            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null,
                            tint = Color.Black, modifier = Modifier.size(46.dp)
                        )
                    }
                }
                IconButton(onClick = { haptic.light(); holder.next() }, modifier = Modifier.size(64.dp)) {
                    Icon(
                        Icons.Rounded.SkipNext, null,
                        tint = Color.White, modifier = Modifier.size(46.dp)
                    )
                }
            }
            Spacer(Modifier.height(28.dp))
        }
        EditSheet(
            visible = sleepOpen,
            onClose = { sleepOpen = false },
            onReset = { SleepTimer.cancel() }
        ) {
            SleepPickerBody(holder) { sleepOpen = false }
        }
        EditSheet(
            visible = editing,
            onClose = { editing = false },
            onReset = {
                stageSize = 1f
                colour = 1f
                showLike = true
                showTime = true
                save()
            }
        ) {
            StylePicker(style) {
                style = it
                showLyrics = false
                AppSettings.save()
            }
            Spacer(Modifier.height(12.dp))
            EditSlider("Style size", stageSize, 0.65f..1f, { stageSize = it }) { save() }
            EditSlider("Background colour", colour, 0f..1f, { colour = it }) { save() }
            EditSwitch("Like button", showLike) { showLike = it; save() }
            EditSwitch("Song time", showTime) { showTime = it; save() }
        }
        AnimatedVisibility(
            visible = queueOpen,
            enter = fadeIn(tween(250)) + slideInVertically(tween(300)) { it / 8 },
            exit = fadeOut(tween(200))
        ) {
            QueueScreen(holder) { queueOpen = false }
        }
        AnimatedVisibility(
            visible = shareOpen,
            enter = fadeIn(tween(250)) + slideInVertically(tween(300)) { it / 8 },
            exit = fadeOut(tween(200))
        ) {
            LyricsShareScreen(holder) { shareOpen = false }
        }
    }
}
