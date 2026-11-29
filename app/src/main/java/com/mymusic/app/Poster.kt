package com.mymusic.app

import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin

// Full screen player. Long press to edit it. Swipe the art to change song.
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
    val bmp = rememberArt(song, 900)
    val tintTarget = remember(bmp) { bmp?.let { dominantColor(it) } ?: Color(0xFF6B3A1A) }
    val tint by androidx.compose.animation.animateColorAsState(tintTarget, tween(900), label = "tint")
    val tiny = remember(bmp) { bmp?.let { Bitmap.createScaledBitmap(it, 20, 20, true).asImageBitmap() } }
    val duration = maxOf(holder.durationMs, 1L)
    val liked = song != null && song.id in store.liked
    val config = LocalConfiguration.current
    var showLyrics by remember { mutableStateOf(false) }
    var drag by remember { mutableFloatStateOf(0f) }
    val shift by animateFloatAsState(drag, spring(dampingRatio = 0.7f), label = "shift")

    // Edit settings, saved on the phone.
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("poster_ui", 0) }
    var artPart by remember { mutableFloatStateOf(prefs.getFloat("art2", 0.50f)) }
    var fade by remember { mutableFloatStateOf(prefs.getFloat("fade", 0.4f)) }
    var colour by remember { mutableFloatStateOf(prefs.getFloat("colour2", 0.7f)) }
    var zoomOn by remember { mutableStateOf(prefs.getBoolean("zoom", true)) }
    var barsOn by remember { mutableStateOf(prefs.getBoolean("dots", true)) }
    var buttonsLeft by remember { mutableStateOf(prefs.getBoolean("left", false)) }
    fun save() {
        prefs.edit()
            .putFloat("art2", artPart).putFloat("fade", fade).putFloat("colour2", colour)
            .putBoolean("zoom", zoomOn).putBoolean("dots", barsOn).putBoolean("left", buttonsLeft)
            .apply()
    }
    val artHeight = config.screenHeightDp.dp * artPart

    val motion = rememberInfiniteTransition(label = "poster")
    val zoom by motion.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(8000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "zoom"
    )

    // Title slides up each time the song changes.
    val enter = remember { Animatable(0f) }
    LaunchedEffect(song?.id) {
        enter.snapTo(0f)
        enter.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow))
    }
    val rawTitle = song?.title ?: ""
    val title = rawTitle.replace(Regex("\\(.*?\\)|\\[.*?\\]"), "").trim().ifEmpty { rawTitle }

    Box(Modifier.fillMaxSize().background(Color.Black).clipToBounds()) {
        // Blurred background made from the art.
        if (tiny != null && AppSettings.blur) {
            Image(
                tiny, null,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.High,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    val s = 1.3f + if (AppSettings.motion) 0.2f * zoom else 0f
                    scaleX = s
                    scaleY = s
                }
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(tint.copy(alpha = colour * 0.85f), Color.Black.copy(alpha = 0.82f))
                )
            )
        )
        Column(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures(onLongPress = { onEditing(true) }) }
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
                        // The bottom of the art melts into the background.
                        .graphicsLayer {
                            compositingStrategy = CompositingStrategy.Offscreen
                            translationX = shift
                        }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                Brush.verticalGradient(
                                    (1f - fade) to Color.Black, 1f to Color.Transparent
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                        .clipToBounds()
                ) {
                    DoubleTapBox(holder, store, Modifier.fillMaxSize()) {
                        Crossfade(bmp, animationSpec = tween(700), label = "art") { shown ->
                            if (shown != null) {
                                Image(
                                    shown.asImageBitmap(), null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().graphicsLayer {
                                        val s = if (zoomOn && AppSettings.motion) 1f + 0.12f * zoom else 1f
                                        scaleX = s
                                        scaleY = s
                                    }
                                )
                            } else {
                                ArtImage(song, artHeight, 0.dp)
                            }
                        }
                    }
                }
                PosterButton(
                    Icons.Rounded.KeyboardArrowDown, 42.dp,
                    Modifier.statusBarsPadding().padding(12.dp), onClick = onClose
                )
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(start = 24.dp, end = 18.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                val buttons: @Composable () -> Unit = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PosterButton(
                            if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, 48.dp,
                            iconColor = if (liked) Color(0xFFFF5C8A) else Color.White
                        ) { if (song != null) store.toggleLike(song.id) }
                        PosterButton(Icons.Rounded.SkipPrevious, 48.dp) { holder.prev() }
                        PosterButton(
                            if (holder.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, 64.dp,
                            back = Color.White, iconColor = Color.Black
                        ) { holder.toggle() }
                        PosterButton(Icons.Rounded.SkipNext, 48.dp) { holder.next() }
                    }
                }
                if (buttonsLeft) {
                    buttons()
                    Spacer(Modifier.width(18.dp))
                }
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .onHold { onEditing(true) }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { showLyrics = !showLyrics },
                    contentAlignment = Alignment.BottomStart
                ) {
                    if (showLyrics) {
                        LyricsPanel(song, holder.positionMs, Modifier.fillMaxSize()) { holder.seekTo(it) }
                    } else {
                        Column(
                            Modifier.graphicsLayer {
                                alpha = enter.value.coerceIn(0f, 1f)
                                translationY = (1f - enter.value) * 90f
                            }
                        ) {
                            if (barsOn) {
                                SoundBars(holder.isPlaying)
                                Spacer(Modifier.height(18.dp))
                            }
                            Text(
                                title, color = Color.White, fontSize = 34.sp, lineHeight = 39.sp,
                                fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp,
                                maxLines = 3, overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                song?.artist ?: "", color = Color.White.copy(alpha = 0.7f),
                                fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (!buttonsLeft) {
                    Spacer(Modifier.width(18.dp))
                    buttons()
                }
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 18.dp)
            ) {
                GlowBar(holder.positionMs.toFloat() / duration, duration) {
                    holder.seekTo((it * duration).toLong())
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(fmt(holder.positionMs), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                    Text(fmt(duration), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                }
            }
        }

        EditSheet(
            visible = editing,
            onClose = { onEditing(false) },
            onReset = {
                artPart = 0.50f
                fade = 0.4f
                colour = 0.7f
                zoomOn = true
                barsOn = true
                buttonsLeft = false
                save()
            }
        ) {
            picker()
            Spacer(Modifier.height(12.dp))
            EditSlider("Art size", artPart, 0.40f..0.55f, { artPart = it }) { save() }
            EditSlider("Soft edge", fade, 0.05f..0.7f, { fade = it }) { save() }
            EditSlider("Background colour", colour, 0.2f..1f, { colour = it }) { save() }
            EditSwitch("Art zoom", zoomOn) { zoomOn = it; save() }
            EditSwitch("Sound bars", barsOn) { barsOn = it; save() }
            EditSwitch("Buttons on left", buttonsLeft) { buttonsLeft = it; save() }
        }
    }
}

// Decorative moving bars.
@Composable
private fun SoundBars(playing: Boolean) {
    val t = rememberInfiniteTransition(label = "sound")
    val phase = t.animateFloat(
        0f, (2 * PI).toFloat(),
        infiniteRepeatable(tween(1100, easing = LinearEasing)),
        label = "phase"
    )
    val strength by animateFloatAsState(if (playing) 1f else 0f, tween(500), label = "strength")
    Canvas(Modifier.width(46.dp).height(30.dp)) {
        val w = 5.dp.toPx()
        for (i in 0 until 5) {
            val wave = 0.5f + 0.5f * sin(phase.value * (1 + i % 3) + i * 1.7f)
            val h = (size.height - w) * wave * strength
            val x = w / 2 + i * (w + 4.dp.toPx())
            drawLine(
                Color.White, Offset(x, size.height - w / 2),
                Offset(x, size.height - w / 2 - h), w, StrokeCap.Round
            )
        }
    }
}

// Thin progress line with a soft glow. Tap or drag to seek.
@Composable
private fun GlowBar(progress: Float, key: Long, onSeek: (Float) -> Unit) {
    var held by remember { mutableStateOf<Float?>(null) }
    val shown = (held ?: progress).coerceIn(0f, 1f)
    val thumb by animateFloatAsState(if (held != null) 10f else 6f, label = "thumb")
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(30.dp)
            .pointerInput(key) {
                detectTapGestures { onSeek((it.x / size.width).coerceIn(0f, 1f)) }
            }
            .pointerInput(key) {
                detectHorizontalDragGestures(
                    onDragStart = { held = (it.x / size.width).coerceIn(0f, 1f) },
                    onDragEnd = {
                        held?.let(onSeek)
                        held = null
                    },
                    onDragCancel = { held = null }
                ) { change, _ -> held = (change.position.x / size.width).coerceIn(0f, 1f) }
            }
    ) {
        val y = size.height / 2
        val end = Offset(size.width * shown, y)
        drawLine(Color.White.copy(alpha = 0.22f), Offset(0f, y), Offset(size.width, y), 4.dp.toPx(), StrokeCap.Round)
        drawLine(Color.White, Offset(0f, y), end, 4.dp.toPx(), StrokeCap.Round)
        drawCircle(Color.White.copy(alpha = 0.25f), thumb.dp.toPx() * 2f, end)
        drawCircle(Color.White, thumb.dp.toPx(), end)
    }
}

// Round button that shrinks a little when pressed.
@Composable
private fun PosterButton(
    icon: ImageVector,
    buttonSize: Dp,
    modifier: Modifier = Modifier,
    back: Color = Color.White.copy(alpha = 0.14f),
    iconColor: Color = Color.White,
    onClick: () -> Unit
) {
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val s by animateFloatAsState(
        if (pressed) 0.8f else 1f,
        spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium),
        label = "button"
    )
    Box(
        modifier
            .size(buttonSize)
            .graphicsLayer {
                scaleX = s
                scaleY = s
            }
            .clip(CircleShape)
            .background(back)
            .clickable(interactionSource = press, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = iconColor, modifier = Modifier.size(buttonSize * 0.56f))
    }
}
