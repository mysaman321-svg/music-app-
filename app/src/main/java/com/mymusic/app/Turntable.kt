package com.mymusic.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun Turntable(song: Song?, playing: Boolean, boxSize: Dp) {
    // Disc spins while playing and stays at the same angle on pause.
    val angle = remember { Animatable(0f) }
    LaunchedEffect(playing) {
        while (playing) {
            angle.snapTo(angle.value % 360f)
            angle.animateTo(angle.value + 360f, tween(8000, easing = LinearEasing))
        }
    }
    // Needle moves onto the disc on play, and back on pause.
    val arm by animateFloatAsState(
        if (playing) 18f else 0f,
        tween(700, easing = FastOutSlowInEasing),
        label = "arm"
    )
    val disc = boxSize * 0.9f
    val label = disc * 0.56f

    Box(Modifier.size(boxSize)) {
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .size(disc)
                .graphicsLayer { rotationZ = angle.value },
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                drawCircle(Color(0xFF0B0B0D), r)
                for (i in 0..6) {
                    drawCircle(
                        Color.White.copy(alpha = 0.07f),
                        radius = r * (0.62f + i * 0.055f),
                        style = Stroke(1.dp.toPx())
                    )
                }
            }
            ArtImage(song, label, label / 2)
            Canvas(Modifier.size(10.dp)) { drawCircle(Color(0xFFDDDDDD)) }
        }
        Canvas(Modifier.fillMaxSize()) {
            val pivot = Offset(size.width * 0.92f, size.height * 0.08f)
            val tip = Offset(pivot.x, pivot.y + size.width * 0.62f)
            rotate(arm, pivot) {
                drawLine(Color(0xFFBFC0C4), pivot, tip, 6.dp.toPx(), StrokeCap.Round)
                drawLine(
                    Color(0xFF55565C), Offset(tip.x, tip.y - 24.dp.toPx()), tip,
                    16.dp.toPx(), StrokeCap.Round
                )
            }
            drawCircle(Color(0xFF2A2B30), 18.dp.toPx(), pivot)
            drawCircle(Color(0xFFBFC0C4), 7.dp.toPx(), pivot)
        }
    }
}
