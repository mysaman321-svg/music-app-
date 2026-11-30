package com.mymusic.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

private enum class NpSlide { HELLO, TIME, DAY, MONTH, WALL, ARTIST, SONG, RECEIPT }

// Story style recap. Tap: next or previous. Double tap: pause or resume.
@Composable
internal fun NpRecap(holder: PlayerHolder, current: NpStats, onClose: () -> Unit) {
    // Recap songs also count as plays, so keep the stats from the start.
    val stats = remember { current }
    val slides = remember {
        buildList {
            add(NpSlide.HELLO)
            add(NpSlide.TIME)
            if (stats.favDay != null) add(NpSlide.DAY)
            add(NpSlide.MONTH)
            if (stats.topSongs.size >= 3) add(NpSlide.WALL)
            if (stats.topArtists.isNotEmpty()) add(NpSlide.ARTIST)
            if (stats.topSongs.isNotEmpty()) add(NpSlide.SONG)
            add(NpSlide.RECEIPT)
        }
    }
    var page by remember { mutableIntStateOf(0) }
    var progress by remember { mutableFloatStateOf(0f) }
    var paused by remember { mutableStateOf(false) }
    var resumeMusic by remember { mutableStateOf(false) }
    val slide = slides[page.coerceIn(0, slides.lastIndex)]

    // Which song plays on which slide.
    val slideSong = when (slide) {
        NpSlide.WALL -> stats.topSongs.getOrNull(1)?.song
        NpSlide.ARTIST -> stats.topArtists.firstOrNull()?.song
        NpSlide.SONG -> stats.topSongs.firstOrNull()?.song
        else -> null
    }

    LaunchedEffect(page) {
        val s = slideSong
        if (s != null) {
            if (holder.current?.id != s.id) {
                val rest = stats.topSongs.map { it.song }.filter { it.id != s.id }
                holder.playFrom(listOf(s) + rest, 0)
            } else if (!holder.isPlaying) {
                holder.toggle()
            }
        }
    }

    LaunchedEffect(page, paused) {
        if (paused || slide == NpSlide.RECEIPT) return@LaunchedEffect
        val length = if (slideSong != null) 8000f else 4500f
        var last = withFrameMillis { it }
        while (progress < 1f) {
            val now = withFrameMillis { it }
            progress = (progress + (now - last) / length).coerceAtMost(1f)
            last = now
        }
        if (page < slides.lastIndex) {
            progress = 0f
            page++
        }
    }

    fun go(to: Int) {
        if (to in slides.indices) {
            progress = 0f
            paused = false
            page = to
        }
    }

    fun togglePause() {
        if (!paused) {
            resumeMusic = holder.isPlaying
            if (resumeMusic) holder.toggle()
        } else if (resumeMusic && !holder.isPlaying) {
            holder.toggle()
        }
        paused = !paused
    }

    val art = rememberArt(slideSong, 300)
    val base = when (slide) {
        NpSlide.HELLO -> Color(0xFF3B2590)
        NpSlide.TIME -> Color(0xFF0E6E73)
        NpSlide.DAY -> Color(0xFF8A3A12)
        NpSlide.MONTH -> Color(0xFF1B6B3A)
        NpSlide.RECEIPT -> Color(0xFF1E3566)
        else -> art?.let { dominantColor(it) } ?: Color(0xFF7A2048)
    }
    val colour by animateColorAsState(base, tween(800), label = "recapColour")

    NpFullScreen(onClose) {
        NpGlow(colour)
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(page, slide) {
                    if (slide != NpSlide.RECEIPT) {
                        detectTapGestures(
                            onDoubleTap = { togglePause() },
                            onTap = { go(if (it.x < size.width * 0.3f) page - 1 else page + 1) }
                        )
                    }
                }
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 64.dp, start = 26.dp, end = 26.dp, bottom = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            key(page) {
                when (slide) {
                    NpSlide.HELLO -> NpHello()
                    NpSlide.TIME -> NpTime(stats)
                    NpSlide.DAY -> NpDay(stats)
                    NpSlide.MONTH -> NpMonth(stats)
                    NpSlide.WALL -> NpWall(stats)
                    NpSlide.ARTIST -> NpTopArtist(stats, holder.isPlaying)
                    NpSlide.SONG -> NpTopSong(stats, holder.isPlaying)
                    NpSlide.RECEIPT -> NpReceipt(holder, stats, onClose)
                }
            }
        }
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp)) {
            NpSegments(slides.size, page) { progress }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (paused) "Paused • double tap" else "MELODY RECAP",
                    color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, "Close", tint = Color.White)
                }
            }
        }
    }
}

// Top bar: shows how many slides are done.
@Composable
private fun NpSegments(count: Int, page: Int, progress: () -> Float) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (i in 0 until count) {
            val fill = if (i < page) 1f else if (i == page) progress() else 0f
            Box(
                Modifier
                    .weight(1f)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.25f))
            ) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(fill).background(Color.White))
            }
        }
    }
}

@Composable
private fun NpGlow(colour: Color) {
    val t = rememberInfiniteTransition(label = "glow")
    val a by t.animateFloat(
        0f, 6.2831855f, infiniteRepeatable(tween(11000, easing = LinearEasing)), label = "glowAngle"
    )
    Canvas(Modifier.fillMaxSize()) {
        val c = Offset(size.width * (0.5f + 0.35f * cos(a)), size.height * (0.35f + 0.2f * sin(a)))
        drawRect(colour.copy(alpha = 0.35f))
        drawCircle(
            Brush.radialGradient(listOf(colour, Color.Transparent), c, size.height * 0.6f),
            size.height * 0.6f, c
        )
        drawRect(
            Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f)))
        )
    }
}

// A line that bounces in from below.
@Composable
internal fun NpRise(step: Int, content: @Composable () -> Unit) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(step * 350L)
        a.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow))
    }
    Box(
        Modifier.graphicsLayer {
            alpha = a.value.coerceIn(0f, 1f)
            translationY = (1f - a.value) * 90.dp.toPx()
        }
    ) { content() }
}

@Composable
internal fun NpBig(text: String, size: Int, color: Color = Color.White) {
    Text(
        text, color = color, fontSize = size.sp, fontWeight = FontWeight.Black,
        lineHeight = (size * 1.08f).sp, textAlign = TextAlign.Center, letterSpacing = (-1).sp
    )
}

@Composable
internal fun NpSmall(text: String) {
    Text(
        text, color = Color.White.copy(alpha = 0.8f), fontSize = 17.sp, textAlign = TextAlign.Center
    )
}
