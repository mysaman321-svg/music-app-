package com.mymusic.app

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2

private fun dropOf(rounding: Float): Float = (rounding / 200f).coerceIn(0f, 0.35f)

private fun arcPts(w: Float, h: Float, d: Float, drop: Float): Array<Offset> {
    val inset = 18f * d
    return arrayOf(
        Offset(14f * d, h - inset),
        Offset(w * 0.55f, h - inset),
        Offset(w - 16f * d, h * (1f - drop) - inset)
    )
}

private fun bez(t: Float, p: Array<Offset>): Offset {
    val u = 1f - t
    return Offset(
        u * u * p[0].x + 2f * u * t * p[1].x + t * t * p[2].x,
        u * u * p[0].y + 2f * u * t * p[1].y + t * t * p[2].y
    )
}

@Composable
private fun rememberSmoothPos(holder: PlayerHolder): State<Long> {
    val s = remember { mutableLongStateOf(holder.positionMs) }
    LaunchedEffect(holder.positionMs, holder.isPlaying) {
        val base = holder.positionMs
        s.longValue = base
        if (holder.isPlaying) {
            val t0 = System.nanoTime()
            while (true) {
                withFrameNanos { }
                s.longValue = base + (System.nanoTime() - t0) / 1_000_000L
            }
        }
    }
    return s
}

@Composable
fun ArcPosterPlayer(holder: PlayerHolder, store: Store, onClose: () -> Unit) {
    val song = holder.current
    val bmp = rememberArt(song, 800)
    val tint = remember(bmp) { bmp?.let { dominantColor(it) } ?: Color(0xFF3A3530) }
    val tiny = remember(bmp) {
        bmp?.let { Bitmap.createScaledBitmap(it, 24, 24, true).asImageBitmap() }
    }
    val lyrics = rememberPLyrics(song)
    val pos = rememberSmoothPos(holder)
    val liked = song != null && song.id in store.liked
    val duration = maxOf(holder.durationMs, 1L)
    val durNow by rememberUpdatedState(duration)
    var drag by remember { mutableFloatStateOf(0f) }
    var box by remember { mutableStateOf(IntSize.Zero) }
    var editing by remember { mutableStateOf(false) }
    val drop = dropOf(AppSettings.rounding)
    val shape = remember(drop) {
        GenericShape { size, _ ->
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height * (1f - drop))
            quadraticBezierTo(size.width * 0.55f, size.height, 0f, size.height)
            close()
        }
    }
    val posterH = (LocalConfiguration.current.screenHeightDp * 0.55f).dp

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (drag > 220f) onClose()
                        drag = 0f
                    },
                    onDragCancel = { drag = 0f }
                ) { _, amount -> drag += amount }
            }
            .onHold { editing = true }
    ) {
        Box(Modifier.fillMaxSize().background(tint.copy(alpha = if (AppSettings.blur) 0.5f else 0.8f)))
        if (tiny != null && AppSettings.blur) {
            Image(
                bitmap = tiny,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.High,
                alpha = 0.9f,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.38f)))

        Column(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(posterH)
                    .clip(shape)
                    .background(Color(0xFF222226))
                    .onSizeChanged { box = it }
            ) {
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.MusicNote, null, tint = Muted, modifier = Modifier.size(80.dp))
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.4f), Color.Transparent)))
                )
                Canvas(
                    Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures { o ->
                                holder.seekTo((o.x / size.width * durNow).toLong().coerceIn(0L, durNow))
                            }
                        }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures { change, _ ->
                                holder.seekTo((change.position.x / size.width * durNow).toLong().coerceIn(0L, durNow))
                            }
                        }
                ) {
                    val p = arcPts(size.width, size.height, density, dropOf(AppSettings.rounding))
                    val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    val track = Path().apply {
                        moveTo(p[0].x, p[0].y)
                        quadraticBezierTo(p[1].x, p[1].y, p[2].x, p[2].y)
                    }
                    drawPath(track, Color.White.copy(alpha = 0.35f), style = stroke)
                    val t = (pos.value.toFloat() / durNow).coerceIn(0f, 1f)
                    val ctrl = Offset(p[0].x + (p[1].x - p[0].x) * t, p[0].y + (p[1].y - p[0].y) * t)
                    val head = bez(t, p)
                    val done = Path().apply {
                        moveTo(p[0].x, p[0].y)
                        quadraticBezierTo(ctrl.x, ctrl.y, head.x, head.y)
                    }
                    drawPath(done, Color.White, style = stroke)
                }
                ArcLabels(pos, duration, box, drop)
                Row(
                    Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TopBtn(Icons.Rounded.KeyboardArrowDown) { onClose() }
                    TopBtn(Icons.Rounded.Tune) { editing = true }
                }
            }
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 84.dp, top = 12.dp)
            ) {
                LyricsPane(lyrics, pos)
            }
        }

        Column(
            Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 90.dp, bottom = 28.dp)
        ) {
            Text(
                song?.artist ?: "", color = Color.White.copy(alpha = 0.7f), fontSize = 15.sp,
                maxLines = 1
            )
            Text(
                song?.title ?: "", color = Color.White.copy(alpha = 0.88f), fontSize = 24.sp,
                fontWeight = FontWeight.Bold, maxLines = 1
            )
        }
        Column(
            Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlassBtn(
                if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                if (liked) Color(0xFFFF5C8A) else Color.White
            ) { if (song != null) store.toggleLike(song.id) }
            GlassBtn(Icons.Rounded.FastRewind, Color.White) { holder.prev() }
            GlassBtn(if (holder.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, Color.White) { holder.toggle() }
            GlassBtn(Icons.Rounded.FastForward, Color.White) { holder.next() }
        }

        EditSheet(
            visible = editing,
            onClose = { editing = false },
            onReset = { AppSettings.reset() }
        ) {
            EditChoice(
                "Lyrics style", listOf("Karaoke", "Lines", "Focus"), AppSettings.lyricsStyle
            ) {
                AppSettings.lyricsStyle = it
                AppSettings.save()
            }
            Spacer(Modifier.height(10.dp))
            EditSwitch("Blur", AppSettings.blur) {
                AppSettings.blur = it
                AppSettings.save()
            }
            EditSwitch("Motion", AppSettings.motion) {
                AppSettings.motion = it
                AppSettings.save()
            }
            EditSlider(
                "Poster curve", AppSettings.rounding, 0f..60f,
                { AppSettings.rounding = it }, { AppSettings.save() }
            )
        }
    }
}

@Composable
private fun EditChoice(name: String, options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Text(name, color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, label ->
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(if (i == selected) Color.White else Color.White.copy(alpha = 0.12f))
                    .clickable { onSelect(i) }
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    label,
                    color = if (i == selected) Color.Black else Color.White,
                    fontSize = 15.sp, fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun TopBtn(icon: ImageVector, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.25f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun GlassBtn(icon: ImageVector, tint: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.16f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun ArcLabels(pos: State<Long>, duration: Long, box: IntSize, drop: Float) {
    if (box.width == 0) return
    val d = LocalDensity.current.density
    val p = arcPts(box.width.toFloat(), box.height.toFloat(), d, drop)
    val k = 180f / Math.PI.toFloat()
    val a0 = atan2(p[1].y - p[0].y, p[1].x - p[0].x) * k
    val a2 = atan2(p[2].y - p[1].y, p[2].x - p[1].x) * k
    Box(Modifier.fillMaxSize()) {
        Text(
            fmt(pos.value), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .offset { IntOffset(p[0].x.toInt(), (p[0].y - 26f * d).toInt()) }
                .graphicsLayer { rotationZ = a0 }
        )
        Text(
            fmt(duration), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .offset { IntOffset((p[2].x - 34f * d).toInt(), (p[2].y - 30f * d).toInt()) }
                .graphicsLayer { rotationZ = a2 }
        )
    }
}
