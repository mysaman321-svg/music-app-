package com.mymusic.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private const val JUMP_MS = 10_000L

// Double tap: left = back 10s, right = forward 10s, middle = like.
@Composable
fun DoubleTapBox(
    holder: PlayerHolder,
    store: Store,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var icon by remember { mutableStateOf<ImageVector?>(null) }
    var label by remember { mutableStateOf("") }
    var place by remember { mutableStateOf(Alignment.Center) }
    var hits by remember { mutableIntStateOf(0) }
    val pop = remember { Animatable(0f) }

    LaunchedEffect(hits) {
        if (hits > 0) {
            pop.snapTo(0f)
            pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
            delay(350)
            pop.animateTo(0f, tween(220))
        }
    }

    fun jump(by: Long) {
        var target = (holder.positionMs + by).coerceAtLeast(0L)
        if (holder.durationMs > 0) target = target.coerceAtMost(holder.durationMs)
        holder.seekTo(target)
    }

    Box(
        modifier.pointerInput(Unit) {
            detectTapGestures(
                onDoubleTap = { tap ->
                    val x = tap.x / size.width
                    if (x < 0.33f) {
                        jump(-JUMP_MS)
                        icon = Icons.Rounded.FastRewind
                        label = "-10 sec"
                        place = Alignment.CenterStart
                    } else if (x > 0.67f) {
                        jump(JUMP_MS)
                        icon = Icons.Rounded.FastForward
                        label = "+10 sec"
                        place = Alignment.CenterEnd
                    } else {
                        val song = holder.current
                        if (song != null) {
                            // Double tap only likes, it never removes a like.
                            if (song.id !in store.liked) store.toggleLike(song.id)
                            icon = Icons.Rounded.Favorite
                            label = ""
                            place = Alignment.Center
                        }
                    }
                    hits++
                }
            )
        },
        contentAlignment = Alignment.Center
    ) {
        content()
        val shown = icon
        if (shown != null) {
            Column(
                Modifier
                    .align(place)
                    .padding(24.dp)
                    .graphicsLayer {
                        alpha = pop.value.coerceIn(0f, 1f)
                        scaleX = 0.5f + 0.5f * pop.value
                        scaleY = 0.5f + 0.5f * pop.value
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val heart = label.isEmpty()
                Icon(
                    shown, null,
                    tint = if (heart) Color(0xFFFF5C8A) else Color.White,
                    modifier = Modifier.size(if (heart) 110.dp else 54.dp)
                )
                if (!heart) {
                    Text(label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
