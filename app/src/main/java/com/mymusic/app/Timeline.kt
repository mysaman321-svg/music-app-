package com.mymusic.app

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// The card fills from top to bottom as the song plays. Tap to seek.
@Composable
fun TimelineStage(
    song: Song?,
    positionMs: Long,
    durationMs: Long,
    boxSize: Dp,
    onSeek: (Long) -> Unit
) {
    val bmp = rememberArt(song, 200)
    val tint = remember(bmp) { bmp?.let { dominantColor(it) } ?: Color(0xFF6B4A66) }
    val progress by animateFloatAsState(
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f),
        tween(500, easing = LinearEasing),
        label = "progress"
    )
    Box(
        Modifier
            .size(boxSize)
            .clip(RoundedCornerShape(30.dp))
            .background(tint.copy(alpha = 0.35f))
            .pointerInput(durationMs) {
                detectTapGestures { tap ->
                    onSeek((tap.y / size.height * durationMs).toLong())
                }
            }
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(progress)
                .background(Color.White.copy(alpha = 0.22f))
        )
        Column(Modifier.align(Alignment.CenterStart).padding(24.dp)) {
            Text(fmt(positionMs), color = Color.White, fontSize = 72.sp, fontWeight = FontWeight.Bold)
            Text(
                fmt(durationMs), color = Color.White.copy(alpha = 0.55f),
                fontSize = 48.sp, fontWeight = FontWeight.Bold
            )
        }
    }
}
