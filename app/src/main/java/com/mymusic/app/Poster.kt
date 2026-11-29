package com.mymusic.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Full screen player. Long press to edit it. Swipe the art to change song.
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PosterPlayer(
    holder: PlayerHolder,
    store: Store,
    onClose: () -> Unit,
    editing: Boolean,
    onEditing: (Boolean) -> Unit,
    picker: @Composable () -> Unit
) {
    val song = holder.current
    val bmp = rememberArt(song, 700)
    val tint = remember(bmp) { bmp?.let { dominantColor(it) } ?: Color(0xFF6B5A3A) }
    val duration = maxOf(holder.durationMs, 1L)
    val liked = song != null && song.id in store.liked
    val config = LocalConfiguration.current
    var showLyrics by remember { mutableStateOf(false) }
    var drag by remember { mutableFloatStateOf(0f) }
    val shift by animateFloatAsState(drag, spring(stiffness = Spring.StiffnessMediumLow), label = "shift")

    // Edit settings, saved on the phone.
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("poster_ui", 0) }
    var artPart by remember { mutableFloatStateOf(prefs.getFloat("art", 0.46f)) }
    var corner by remember { mutableFloatStateOf(prefs.getFloat("corner", 56f)) }
    var colour by remember { mutableFloatStateOf(prefs.getFloat("colour", 1f)) }
    var zoomOn by remember { mutableStateOf(prefs.getBoolean("zoom", true)) }
    var dotsOn by remember { mutableStateOf(prefs.getBoolean("dots", true)) }
    var buttonsLeft by remember { mutableStateOf(prefs.getBoolean("left", false)) }
    fun save() {
        prefs.edit()
            .putFloat("art", artPart).putFloat("corner", corner).putFloat("colour", colour)
            .putBoolean("zoom", zoomOn).putBoolean("dots", dotsOn).putBoolean("left", buttonsLeft)
            .apply()
    }
    val artWidth = config.screenWidthDp.dp
    val artHeight = config.screenHeightDp.dp * artPart

    val motion = rememberInfiniteTransition(label = "poster")
    val zoom by motion.animateFloat(
        1f, 1.08f,
        infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse),
        label = "zoom"
    )

    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .background(
                Brush.verticalGradient(
                    listOf(tint.copy(alpha = colour), tint.copy(alpha = colour * 0.35f))
                )
            )
            .pointerInput(Unit) { detectTapGestures(onLongPress = { onEditing(true) }) },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(artHeight)
                    .onHold { onEditing(true) }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (drag < -180f) holder.next()
                                if (drag > 180f) holder.prev()
                                drag = 0f
                            },
                            onDragCancel = { drag = 0f }
                        ) { _, amount -> drag += amount }
                    }
                    .graphicsLayer { translationX = shift }
                    .clip(RoundedCornerShape(bottomStart = corner.dp, bottomEnd = corner.dp))
            ) {
                Crossfade(song, animationSpec = tween(500), label = "art") { shown ->
                    ArtImage(
                        shown, maxOf(artWidth, artHeight), 0.dp,
                        Modifier.graphicsLayer {
                            val z = if (zoomOn && holder.isPlaying) zoom else 1f
                            scaleX = z
                            scaleY = z
                        }
                    )
                }
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.statusBarsPadding().padding(8.dp)
                    .clip(CircleShape).background(Color.Black.copy(alpha = 0.35f))
            ) {
                Icon(Icons.Rounded.KeyboardArrowDown, null, tint = Color.White)
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .onHold { onEditing(true) }
                .clickable { showLyrics = !showLyrics }
                .padding(horizontal = 28.dp, vertical = 8.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (showLyrics) {
                LyricsPanel(song, holder.positionMs, Modifier.fillMaxSize()) { holder.seekTo(it) }
            } else if (dotsOn) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    repeat(3) { i ->
                        val a by motion.animateFloat(
                            0.25f, 1f,
                            infiniteRepeatable(
                                tween(700), RepeatMode.Reverse,
                                initialStartOffset = StartOffset(i * 220)
                            ),
                            label = "dot$i"
                        )
                        Box(
                            Modifier
                                .size(14.dp)
                                .graphicsLayer { alpha = if (holder.isPlaying) a else 0.35f }
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                    }
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            val buttons: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PosterButton(if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder) {
                        if (song != null) store.toggleLike(song.id)
                    }
                    PosterButton(Icons.Rounded.SkipPrevious) { holder.prev() }
                    PosterButton(if (holder.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow) {
                        holder.toggle()
                    }
                    PosterButton(Icons.Rounded.SkipNext) { holder.next() }
                }
            }
            if (buttonsLeft) {
                buttons()
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    song?.artist ?: "", color = Color.White.copy(alpha = 0.7f),
                    fontSize = 14.sp, maxLines = 1
                )
                Text(
                    song?.title ?: "", color = Color.White, fontSize = 22.sp,
                    fontWeight = FontWeight.Bold, maxLines = 1,
                    modifier = Modifier.basicMarquee()
                )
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
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(fmt(holder.positionMs), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                    Text(fmt(duration), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                }
            }
            if (!buttonsLeft) {
                Spacer(Modifier.width(14.dp))
                buttons()
            }
        }
    }

    EditSheet(
        visible = editing,
        onClose = { onEditing(false) },
        onReset = {
            artPart = 0.46f
            corner = 56f
            colour = 1f
            zoomOn = true
            dotsOn = true
            buttonsLeft = false
            save()
        }
    ) {
        picker()
        Spacer(Modifier.height(12.dp))
        EditSlider("Art size", artPart, 0.35f..0.55f, { artPart = it }) { save() }
        EditSlider("Corner round", corner, 0f..90f, { corner = it }) { save() }
        EditSlider("Background colour", colour, 0.2f..1f, { colour = it }) { save() }
        EditSwitch("Art zoom", zoomOn) { zoomOn = it; save() }
        EditSwitch("Moving dots", dotsOn) { dotsOn = it; save() }
        EditSwitch("Buttons on left", buttonsLeft) { buttonsLeft = it; save() }
    }
    }
}

@Composable
private fun PosterButton(icon: ImageVector, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(26.dp))
    }
}
