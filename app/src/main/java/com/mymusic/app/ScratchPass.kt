package com.mymusic.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlin.math.hypot

private const val GRID_X = 20
private const val GRID_Y = 12
private const val REVEAL_AT = 0.4f

// Poori screen wali window (mini player aur nav bar ke bhi upar).
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun NpFullScreen(onClose: () -> Unit, content: @Composable () -> Unit) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(Modifier.fillMaxSize().background(Color(0xFF07070A))) { content() }
    }
}

// Scratch karo, barcode nikalta hai, scan hota hai aur Recap khul jaata hai.
@Composable
internal fun NpScratchPass(onClose: () -> Unit, onRecap: () -> Unit) {
    var done by remember { mutableStateOf(false) }

    NpFullScreen(onClose) {
        NpRings()
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "RECAP PASS", color = Color.White, fontSize = 14.sp,
                    fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, "Band karo", tint = Color.White)
                }
            }
            Spacer(Modifier.weight(1f))
            val screen = LocalConfiguration.current
            val width = minOf(
                screen.screenWidthDp.dp - 48.dp,
                (screen.screenHeightDp * 0.8f).dp,
                360.dp
            )
            NpScratchCard(width, done, { done = true }, onRecap)
            Spacer(Modifier.height(36.dp))
            val t = rememberInfiniteTransition(label = "scratchHint")
            val pulse by t.animateFloat(
                0.9f, 1.12f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "pulse"
            )
            Text(
                if (done) "scan ho raha hai..." else "scratch karo!",
                color = if (done) NpMint else Color.White,
                fontSize = 22.sp, fontWeight = FontWeight.Black,
                modifier = Modifier.graphicsLayer {
                    scaleX = pulse
                    scaleY = pulse
                }
            )
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
internal fun NpButton(label: String, filled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(CircleShape)
            .background(if (filled) Color.White else Color.White.copy(alpha = 0.15f))
            .clickable(onClick = onClick)
            .padding(horizontal = 26.dp, vertical = 14.dp)
    ) {
        Text(
            label, color = if (filled) Color.Black else Color.White,
            fontSize = 15.sp, fontWeight = FontWeight.Bold
        )
    }
}

// Peeche ghoomte hue record jaise gol.
@Composable
private fun NpRings() {
    val t = rememberInfiniteTransition(label = "rings")
    val spin by t.animateFloat(
        0f, 360f, infiniteRepeatable(tween(14000, easing = LinearEasing)), label = "ringSpin"
    )
    Canvas(Modifier.fillMaxSize().graphicsLayer { rotationZ = if (AppSettings.motion) spin else 0f }) {
        drawCircle(
            Brush.radialGradient(
                listOf(NpViolet.copy(alpha = 0.35f), Color.Transparent), center, size.width
            ),
            size.width
        )
        for (i in 1..9) {
            val r = size.width * 0.14f * i
            drawArc(
                color = Color.White.copy(alpha = 0.07f),
                startAngle = i * 47f,
                sweepAngle = 250f,
                useCenter = false,
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2, r * 2),
                style = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun NpScratchCard(width: Dp, done: Boolean, onScratched: () -> Unit, onScanned: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val path = remember { Path() }
    val cells = remember { HashSet<Int>() }
    var strokes by remember { mutableIntStateOf(0) }
    val scratched by rememberUpdatedState(onScratched)
    val scanned by rememberUpdatedState(onScanned)

    // Card ek patli line se palat kar saamne aata hai.
    val entry = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        entry.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessVeryLow))
    }
    val foil by animateFloatAsState(if (done) 0f else 1f, tween(500), label = "foil")
    val frame = remember { Animatable(0f) }
    val sweep = remember { Animatable(0f) }
    val leave = remember { Animatable(0f) }

    // Scratch ke baad: hara frame, scan line, phir zoom hokar Recap.
    LaunchedEffect(done) {
        if (done) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            delay(450)
            frame.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
            sweep.animateTo(1f, tween(650))
            sweep.animateTo(0f, tween(650))
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            delay(150)
            leave.animateTo(1f, tween(450, easing = FastOutLinearInEasing))
            scanned()
        }
    }

    Box(
        Modifier
            .size(width, width * 0.62f)
            .graphicsLayer {
                rotationY = (1f - entry.value) * 90f
                val s = 0.7f + 0.3f * entry.value + leave.value * 1.8f
                scaleX = s
                scaleY = s
                alpha = 1f - leave.value
                cameraDistance = 14f * density
            }
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF2C2158), Color(0xFF14121F))))
            .padding(16.dp)
    ) {
        // Foil ke neeche chhupa hua barcode.
        Column(
            Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "MELODY PASS", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp,
                fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace
            )
            NpBarcode(MelodyAccount.usr, Color.White, Modifier.fillMaxWidth().height(width * 0.22f))
            Text(
                MelodyAccount.usr, color = Color.White, fontSize = 12.sp,
                fontFamily = FontFamily.Monospace, letterSpacing = 3.sp, maxLines = 1
            )
        }

        if (foil > 0.01f) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                        alpha = foil
                    }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            down.consume()
                            val radius = 26.dp.toPx()
                            fun mark(p: Offset) {
                                for (gx in 0 until GRID_X) {
                                    for (gy in 0 until GRID_Y) {
                                        val cx = (gx + 0.5f) * size.width / GRID_X
                                        val cy = (gy + 0.5f) * size.height / GRID_Y
                                        if (hypot(cx - p.x, cy - p.y) <= radius) {
                                            cells.add(gy * GRID_X + gx)
                                        }
                                    }
                                }
                            }
                            var last = down.position
                            path.moveTo(last.x, last.y)
                            path.lineTo(last.x + 0.1f, last.y)
                            mark(last)
                            strokes++
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                val now = change.position
                                change.consume()
                                path.lineTo(now.x, now.y)
                                // Tez ungli par beech ke hisse bhi ginte hain.
                                val steps = (hypot(now.x - last.x, now.y - last.y) / (radius / 2)).toInt() + 1
                                for (i in 1..steps) mark(last + (now - last) * (i.toFloat() / steps))
                                last = now
                                strokes++
                                if (cells.size >= GRID_X * GRID_Y * REVEAL_AT) scratched()
                            }
                            if (cells.size >= GRID_X * GRID_Y * REVEAL_AT) scratched()
                        }
                    }
            ) {
                // Har nayi ragad par dobara draw.
                val redraw = strokes
                drawRect(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFFE9E4FF), Color(0xFF9F95C9), Color(0xFFFFF1F7),
                            Color(0xFF8FB8C4), Color(0xFFD9D4EE)
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                )
                drawIntoCanvas { canvas ->
                    val paint = android.graphics.Paint().apply {
                        isAntiAlias = true
                        color = android.graphics.Color.argb(70, 40, 30, 80)
                        textSize = 15.dp.toPx()
                        typeface = android.graphics.Typeface.create(
                            android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD
                        )
                    }
                    val native = canvas.nativeCanvas
                    native.save()
                    native.rotate(-24f, size.width / 2, size.height / 2)
                    var y = -size.height * 0.3f
                    var row = 0
                    while (y < size.height * 1.3f) {
                        native.drawText(
                            "MELODY ♪ SCRATCH ♪ ".repeat(4),
                            -size.width * 0.6f + (row % 3) * 40.dp.toPx(), y, paint
                        )
                        y += 34.dp.toPx()
                        row++
                    }
                    native.restore()
                }
                if (redraw > 0) {
                    drawPath(
                        path,
                        Color.Transparent,
                        style = Stroke(52.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                        blendMode = BlendMode.Clear
                    )
                }
            }
        }

        // Scan wala hara frame aur chalti hui line.
        if (frame.value > 0f) {
            Canvas(Modifier.fillMaxSize()) {
                val k = frame.value
                val gap = 18.dp.toPx() * (1f - k)
                val len = 26.dp.toPx()
                val thick = 4.dp.toPx()
                val colour = NpMint.copy(alpha = k.coerceIn(0f, 1f))
                val left = 6.dp.toPx() - gap
                val top = 6.dp.toPx() - gap
                val right = size.width - left
                val bottom = size.height - top
                fun corner(x: Float, y: Float, dx: Float, dy: Float) {
                    drawLine(colour, Offset(x, y), Offset(x + dx * len, y), thick, StrokeCap.Round)
                    drawLine(colour, Offset(x, y), Offset(x, y + dy * len), thick, StrokeCap.Round)
                }
                corner(left, top, 1f, 1f)
                corner(right, top, -1f, 1f)
                corner(left, bottom, 1f, -1f)
                corner(right, bottom, -1f, -1f)
                val y = top + (bottom - top) * sweep.value
                drawLine(colour, Offset(left, y), Offset(right, y), 2.dp.toPx())
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, NpMint.copy(alpha = 0.25f * k.coerceIn(0f, 1f)), Color.Transparent),
                        startY = y - 24.dp.toPx(),
                        endY = y + 24.dp.toPx()
                    ),
                    topLeft = Offset(left, y - 24.dp.toPx()),
                    size = Size(right - left, 48.dp.toPx())
                )
            }
        }
    }
}
