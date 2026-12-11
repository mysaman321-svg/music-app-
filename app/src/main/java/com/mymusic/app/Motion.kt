package com.mymusic.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

// Fades and slides a card up the first time it appears. index staggers the start.
@Composable
fun Modifier.popIn(index: Int = 0): Modifier {
    val p = remember { Animatable(if (AppSettings.motion) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (p.value < 1f) {
            delay(index.coerceIn(0, 6) * 60L)
            p.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
        }
    }
    return this.graphicsLayer {
        alpha = p.value
        translationY = (1f - p.value) * 32.dp.toPx()
        val s = 0.94f + 0.06f * p.value
        scaleX = s
        scaleY = s
    }
}

// Click that squishes a little while pressed and springs back.
@Composable
fun Modifier.bounceClick(onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed && AppSettings.motion) 0.94f else 1f,
        spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "bounce"
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(interactionSource = source, indication = null, onClick = onClick)
}
