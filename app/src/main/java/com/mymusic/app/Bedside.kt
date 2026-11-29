package com.mymusic.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

// Portrait: shown in place of the album art. Swipe left or right.
@Composable
fun BedsideStage(song: Song?, playing: Boolean, boxSize: Dp) {
    BedsidePanels(playing, vertical = false, modifier = Modifier.size(boxSize))
}

// Swipeable pages: digital clock, analog clock, bars, and lyrics if given.
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BedsidePanels(
    playing: Boolean,
    vertical: Boolean,
    modifier: Modifier = Modifier,
    lyrics: (@Composable () -> Unit)? = null
) {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(1000)
        }
    }
    val count = if (lyrics != null) 4 else 3
    val pager = rememberPagerState(pageCount = { count })
    val scope = rememberCoroutineScope()

    val page: @Composable (Int) -> Unit = { i ->
        Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            when (i) {
                0 -> DigitalClock(now)
                1 -> AnalogClock(now)
                2 -> Bars(now, playing)
                else -> lyrics?.invoke()
            }
        }
    }
    val dot: @Composable (Int) -> Unit = { i ->
        Box(
            Modifier
                .size(18.dp)
                .clickable { scope.launch { pager.animateScrollToPage(i) } },
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(if (pager.currentPage == i) 8.dp else 5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (pager.currentPage == i) 1f else 0.35f))
            )
        }
    }

    if (vertical) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically) {
            VerticalPager(pager, Modifier.weight(1f).fillMaxHeight()) { page(it) }
            Column { repeat(count) { dot(it) } }
        }
    } else {
        Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
            HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { page(it) }
            Row { repeat(count) { dot(it) } }
        }
    }
}

@Composable
private fun DigitalClock(now: Date) {
    val hour = SimpleDateFormat("hh", Locale.getDefault()).format(now)
    val minute = SimpleDateFormat("mm", Locale.getDefault()).format(now)
    val date = SimpleDateFormat("EEE d", Locale.getDefault()).format(now)
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val big = with(LocalDensity.current) { minOf(maxHeight * 0.36f, maxWidth * 0.5f).toSp() }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(date, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(hour, color = Color.White, fontSize = big, lineHeight = big, fontWeight = FontWeight.Bold)
            Text(minute, color = Color.White, fontSize = big, lineHeight = big, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AnalogClock(now: Date) {
    val c = Calendar.getInstance().apply { time = now }
    val minute = c.get(Calendar.MINUTE)
    val second = c.get(Calendar.SECOND)
    val hourAngle = (c.get(Calendar.HOUR) + minute / 60f) * 30f
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(minOf(maxWidth, maxHeight) * 0.85f)) {
            val r = size.minDimension / 2f
            for (i in 0 until 60) {
                val major = i % 5 == 0
                rotate(i * 6f) {
                    drawLine(
                        Color.White.copy(alpha = if (major) 1f else 0.4f),
                        Offset(center.x, center.y - r),
                        Offset(center.x, center.y - r * if (major) 0.86f else 0.92f),
                        if (major) 3.dp.toPx() else 1.5.dp.toPx(),
                        StrokeCap.Round
                    )
                }
            }
            fun hand(angle: Float, length: Float, width: Float, color: Color) {
                rotate(angle) {
                    drawLine(color, center, Offset(center.x, center.y - r * length), width, StrokeCap.Round)
                }
            }
            hand(hourAngle, 0.48f, 7.dp.toPx(), Color.White)
            hand(minute * 6f, 0.72f, 5.dp.toPx(), Color.White)
            hand(second * 6f, 0.78f, 2.dp.toPx(), Color(0xFFFF5C8A))
            drawCircle(Color.White, 5.dp.toPx())
        }
    }
}

// Decorative bars. They are not linked to the real audio.
@Composable
private fun Bars(now: Date, playing: Boolean) {
    val t = rememberInfiniteTransition(label = "bars")
    val phase = t.animateFloat(
        0f, (2 * PI).toFloat(),
        infiniteRepeatable(tween(1600, easing = LinearEasing)),
        label = "phase"
    )
    val strength by animateFloatAsState(if (playing) 1f else 0.1f, tween(500), label = "strength")
    Column(Modifier.fillMaxSize()) {
        Text(
            SimpleDateFormat("h:mm", Locale.getDefault()).format(now),
            color = Color.White, fontSize = 30.sp, lineHeight = 36.sp,
            fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.End)
        )
        Canvas(Modifier.weight(1f).fillMaxWidth()) {
            val n = 12
            val slot = size.width / n
            val w = slot * 0.5f
            for (i in 0 until n) {
                val p = phase.value
                val wave = 0.5f * sin(p * 2 + i * 0.7f) + 0.5f * sin(p * 3 + i * 1.9f)
                val h = maxOf(w, size.height * 0.8f * (0.55f + 0.4f * wave) * strength)
                drawRoundRect(
                    Color.White,
                    topLeft = Offset(i * slot + (slot - w) / 2f, size.height - h),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(w / 2f)
                )
            }
        }
    }
}
