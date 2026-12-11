package com.mymusic.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Big album art with a soft glow that "breathes" while playing.
@Composable
fun FlagshipStage(song: Song?, playing: Boolean, boxSize: Dp) {
    val breath = rememberInfiniteTransition(label = "breath")
    val pulse by breath.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val base by animateFloatAsState(
        if (playing) 1f else 0.86f,
        spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow),
        label = "art"
    )
    // Cover bounces in when the song changes.
    val pop = remember(song?.id) { Animatable(if (AppSettings.motion) 0.82f else 1f) }
    LaunchedEffect(song?.id) {
        pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessLow))
    }
    Box(Modifier.size(boxSize), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = if (playing && AppSettings.motion) 0.4f + 0.6f * pulse else 0.2f
                    scaleX = 1.15f
                    scaleY = 1.15f
                }
                .background(
                    Brush.radialGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Transparent))
                )
        )
        ArtImage(
            song, boxSize * 0.94f, AppSettings.rounding.dp,
            Modifier.graphicsLayer {
                val s = (base + if (playing && AppSettings.motion) 0.025f * pulse else 0f) * pop.value
                scaleX = s
                scaleY = s
            }
        )
    }
}
