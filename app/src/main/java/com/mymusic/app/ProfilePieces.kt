package com.mymusic.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// Each block waits a little, then bounces in from below.
@Composable
internal fun NpEnter(index: Int, content: @Composable ColumnScope.() -> Unit) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index * 90L)
        a.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessLow))
    }
    Column(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = a.value.coerceIn(0f, 1f)
                translationY = (1f - a.value) * 70.dp.toPx()
            },
        content = content
    )
}

// Counts up from 0.
@Composable
internal fun NpCount(value: Int, size: Int, color: Color = Color.White) {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val shown by animateIntAsState(
        if (go) value else 0, tween(1500, easing = FastOutSlowInEasing), label = "count"
    )
    Text("$shown", color = color, fontSize = size.sp, fontWeight = FontWeight.Black, maxLines = 1)
}

@Composable
internal fun NpTile(value: Int, label: String, color: Color, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(NpPanel.copy(alpha = 0.92f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NpCount(value, 28, color)
        Text(label, color = NpSoft, fontSize = 12.sp)
    }
}

@Composable
internal fun NpWeekChart(week: List<Pair<String, Long>>) {
    val grow = remember { Animatable(0f) }
    LaunchedEffect(week) {
        grow.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessVeryLow))
    }
    val max = maxOf(week.maxOfOrNull { it.second } ?: 0L, 1L)
    Row(
        Modifier.fillMaxWidth().padding(top = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        week.forEach { (day, minutes) ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${minutes}m", color = NpSoft, fontSize = 10.sp, maxLines = 1)
                Spacer(Modifier.height(4.dp))
                val h = (6f + 90f * (minutes.toFloat() / max) * grow.value).coerceAtLeast(6f)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(h.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Brush.verticalGradient(listOf(NpMint, NpViolet)))
                )
                Spacer(Modifier.height(4.dp))
                Text(day, color = Color.White, fontSize = 11.sp)
            }
        }
    }
}

// Lines that bounce while a song plays.
@Composable
internal fun NpBars(active: Boolean, color: Color, modifier: Modifier) {
    val t = rememberInfiniteTransition(label = "bars")
    val phase by t.animateFloat(
        0f, 6.2831855f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "barsPhase"
    )
    Canvas(modifier) {
        val n = 5
        val w = size.width / (n * 2 - 1)
        for (i in 0 until n) {
            val level = if (active) {
                0.25f + 0.75f * kotlin.math.abs(kotlin.math.sin(phase + i * 1.3f))
            } else {
                0.2f
            }
            val h = size.height * level
            drawRect(color, Offset(i * w * 2, size.height - h), Size(w, h))
        }
    }
}

@Composable
internal fun NpBarcode(seed: String, color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val random = kotlin.random.Random(seed.hashCode())
        val unit = size.width / 150f
        var x = 0f
        while (x < size.width) {
            val w = unit * random.nextInt(1, 4)
            drawRect(color, Offset(x, 0f), Size(minOf(w, size.width - x), size.height))
            x += w + unit * random.nextInt(1, 3)
        }
    }
}
