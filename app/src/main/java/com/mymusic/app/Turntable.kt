package com.mymusic.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun Turntable(song: Song?, playing: Boolean, boxSize: Dp) {
    val bmp = rememberArt(song, 500)
    val tint = remember(bmp) { bmp?.let { dominantColor(it) } ?: Color(0xFF7A4A2A) }

    // The record speeds up on play and slows down softly on pause.
    var angle by remember { mutableFloatStateOf(0f) }
    var speed by remember { mutableFloatStateOf(0f) }
    val pace = if (AppSettings.motion) AppSettings.recordSpeed else 0f
    LaunchedEffect(playing, pace) {
        val target = if (playing) 110f * pace else 0f
        var last = withFrameNanos { it }
        while (target > 0f || speed > 0f) {
            val now = withFrameNanos { it }
            val dt = (now - last) / 1_000_000_000f
            last = now
            speed = if (speed < target) minOf(target, speed + 140f * dt)
            else maxOf(target, speed - 90f * dt)
            angle = (angle + speed * dt) % 360f
        }
    }

    val arm by animateFloatAsState(
        if (playing) 17f else 0f,
        spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessVeryLow),
        label = "arm"
    )
    val motion = rememberInfiniteTransition(label = "deck")
    val pulse by motion.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val disc = boxSize * 0.94f
    val label = disc * 0.58f

    Box(Modifier.size(boxSize)) {
        // Coloured glow behind the record.
        Canvas(
            Modifier.fillMaxSize().graphicsLayer {
                val s = if (playing) 1f + 0.08f * pulse else 0.95f
                scaleX = s
                scaleY = s
            }
        ) {
            val c = Offset(size.width * 0.47f, size.height * 0.5f)
            val r = size.width * 0.62f
            drawCircle(
                Brush.radialGradient(
                    0.55f to tint.copy(alpha = 0.85f), 1f to Color.Transparent,
                    center = c, radius = r
                ),
                r, c
            )
        }

        Box(
            Modifier.align(Alignment.CenterStart).size(disc),
            contentAlignment = Alignment.Center
        ) {
            // Spinning part: vinyl, grooves, edge dots and the art.
            Box(
                Modifier.fillMaxSize().graphicsLayer { rotationZ = angle },
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2f
                    drawCircle(Color(0xFF050506), r)
                    drawCircle(Color(0xFF8E9096), r * 0.985f, style = Stroke(1.5.dp.toPx()))
                    for (i in 0 until 60) {
                        val a = Math.toRadians(i * 6.0)
                        drawCircle(
                            Color.White.copy(alpha = 0.55f), 1.3.dp.toPx(),
                            Offset(
                                center.x + (r * 0.955f) * cos(a).toFloat(),
                                center.y + (r * 0.955f) * sin(a).toFloat()
                            )
                        )
                    }
                    for (i in 0..16) {
                        drawCircle(
                            Color.White.copy(alpha = if (i % 5 == 0) 0.16f else 0.06f),
                            radius = r * (0.61f + i * 0.019f),
                            style = Stroke(0.8.dp.toPx())
                        )
                    }
                }
                Box(Modifier.size(label).clip(CircleShape)) {
                    if (bmp != null) {
                        Image(
                            bmp.asImageBitmap(), null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        ArtImage(song, label, label / 2)
                    }
                }
            }
            // Light reflection that stays still while the record turns.
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val clear = Color.Transparent
                val shine = Color.White.copy(alpha = 0.22f)
                drawCircle(
                    Brush.sweepGradient(
                        listOf(clear, shine, clear, clear, clear, shine, clear, clear, clear),
                        center
                    ),
                    radius = r * 0.78f,
                    style = Stroke(r * 0.33f)
                )
                drawCircle(Color.Black.copy(alpha = 0.5f), r * 0.595f, style = Stroke(4.dp.toPx()))
                drawCircle(Color(0xFFE8E8EC), 7.dp.toPx())
                drawCircle(Color(0xFF55575E), 3.dp.toPx())
            }
        }

        // Tone arm.
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val pivot = Offset(w * 0.92f, w * 0.10f)
            val tip = Offset(pivot.x, pivot.y + w * 0.66f)
            val wobble = if (playing) (pulse - 0.5f) * 0.6f else 0f
            val metal = Brush.horizontalGradient(
                listOf(Color(0xFF6E7077), Color(0xFFF4F4F6), Color(0xFF84868D)),
                startX = pivot.x - 5.dp.toPx(), endX = pivot.x + 5.dp.toPx()
            )
            drawCircle(Color.Black.copy(alpha = 0.45f), 27.dp.toPx(), pivot + Offset(3.dp.toPx(), 6.dp.toPx()))
            drawCircle(Color(0xFF2B2C31), 25.dp.toPx(), pivot)
            drawCircle(Color(0xFF9A9CA3), 25.dp.toPx(), pivot, style = Stroke(1.5.dp.toPx()))
            rotate(arm + wobble, pivot) {
                val shadow = Offset(6.dp.toPx(), 4.dp.toPx())
                drawLine(Color.Black.copy(alpha = 0.35f), pivot + shadow, tip + shadow, 8.dp.toPx(), StrokeCap.Round)
                drawLine(
                    Color(0xFF4A4C52), Offset(pivot.x, pivot.y - 30.dp.toPx()),
                    Offset(pivot.x, pivot.y - 14.dp.toPx()), 20.dp.toPx(), StrokeCap.Round
                )
                drawLine(metal, Offset(pivot.x, pivot.y - 18.dp.toPx()), tip, 7.dp.toPx(), StrokeCap.Round)
                drawLine(
                    Color(0xFF1D1E22), Offset(tip.x, tip.y - 22.dp.toPx()), tip,
                    18.dp.toPx(), StrokeCap.Round
                )
                drawCircle(Color(0xFFFF5C5C), 2.5.dp.toPx(), tip)
            }
            drawCircle(Color(0xFFE5E6EA), 10.dp.toPx(), pivot)
            drawCircle(Color(0xFF55575E), 4.dp.toPx(), pivot)
        }
    }
}
