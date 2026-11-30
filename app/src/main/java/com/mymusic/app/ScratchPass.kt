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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private const val GRID_X = 16
private const val GRID_Y = 20
private const val REVEAL_AT = 0.42f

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

// Scratch karo, ek gaana nikalta hai aur turant bajne lagta hai.
@Composable
internal fun NpScratchPass(
    holder: PlayerHolder,
    pool: List<Song>,
    onClose: () -> Unit,
    onRecap: () -> Unit
) {
    // Window khulte waqt ki list rakhte hain, taaki beech me gaana na badle.
    val songs = remember { pool }
    var song by remember { mutableStateOf(songs.take(30).randomOrNull()) }
    var round by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }

    NpFullScreen(onClose) {
        NpRings()
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "MYSTERY PASS", color = Color.White, fontSize = 14.sp,
                    fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, "Band karo", tint = Color.White)
                }
            }
            Spacer(Modifier.weight(1f))
            val picked = song
            if (picked == null) {
                Text(
                    "Abhi koi gaana nahi mila.\nPehle kuch gaane chalao, phir yahan aao.",
                    color = Color.White, fontSize = 17.sp, textAlign = TextAlign.Center
                )
                Spacer(Modifier.weight(1f))
            } else {
                val screen = LocalConfiguration.current
                val width = minOf(
                    screen.screenWidthDp.dp - 56.dp,
                    (screen.screenHeightDp * 0.5f).dp,
                    340.dp
                )
                key(round) {
                    NpScratchCard(picked, width) {
                        revealed = true
                        val queue = listOf(picked) + songs.filter { it.id != picked.id }.shuffled().take(25)
                        holder.playFrom(queue, 0)
                    }
                }
                Spacer(Modifier.height(22.dp))
                if (!revealed) {
                    val t = rememberInfiniteTransition(label = "scratchHint")
                    val pulse by t.animateFloat(
                        0.9f, 1.12f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "pulse"
                    )
                    Text(
                        "scratch karo!", color = Color.White, fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.graphicsLayer {
                            scaleX = pulse
                            scaleY = pulse
                        }
                    )
                } else {
                    val playing = holder.current?.id == picked.id && holder.isPlaying
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NpBars(playing, NpMint, Modifier.size(30.dp, 24.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            if (playing) "Ab baj raha hai" else "Gaana ruka hua hai / load ho raha hai",
                            color = NpMint, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { holder.toggle() }
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                if (revealed) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        NpButton("Ek aur", false) {
                            val others = songs.take(30).filter { it.id != picked.id }
                            song = others.randomOrNull() ?: picked
                            revealed = false
                            round++
                        }
                        NpButton("Recap dekho", true, onRecap)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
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
                size = androidx.compose.ui.geometry.Size(r * 2, r * 2),
                style = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun NpScratchCard(song: Song, width: Dp, onReveal: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val path = remember { Path() }
    val cells = remember { HashSet<Int>() }
    var strokes by remember { mutableIntStateOf(0) }
    var done by remember { mutableStateOf(false) }
    val reveal by rememberUpdatedState(onReveal)

    // Card ek patli line se palat kar saamne aata hai.
    val entry = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        entry.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessVeryLow))
    }
    val foil by animateFloatAsState(if (done) 0f else 1f, tween(600), label = "foil")
    val burst = remember { Animatable(0f) }
    LaunchedEffect(done) {
        if (done) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            reveal()
            burst.animateTo(1f, tween(1100, easing = LinearOutSlowInEasing))
        }
    }

    Box(
        Modifier
            .size(width, width * 1.25f)
            .graphicsLayer {
                rotationY = (1f - entry.value) * 90f
                val s = 0.7f + 0.3f * entry.value
                scaleX = s
                scaleY = s
                cameraDistance = 14f * density
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(30.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF241A4A), Color(0xFF101016))))
        ) {
            // Foil ke neeche chhupa hua gaana.
            Column(
                Modifier.fillMaxSize().padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                val pop by animateFloatAsState(
                    if (done) 1f else 0.9f,
                    spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessLow),
                    label = "artPop"
                )
                Box(
                    Modifier.graphicsLayer {
                        scaleX = pop
                        scaleY = pop
                    }
                ) {
                    ArtImage(song, width * 0.66f, 22.dp)
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    song.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    song.artist, color = NpSoft, fontSize = 13.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(10.dp))
                NpBarcode(
                    "${song.id}", Color.White.copy(alpha = 0.7f),
                    Modifier.fillMaxWidth(0.7f).height(22.dp)
                )
            }

            if (foil > 0.01f) {
                Canvas(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            compositingStrategy = CompositingStrategy.Offscreen
                            alpha = foil
                        }
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                down.consume()
                                val radius = 30.dp.toPx()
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
                                    if (cells.size >= GRID_X * GRID_Y * REVEAL_AT) done = true
                                }
                                if (cells.size >= GRID_X * GRID_Y * REVEAL_AT) done = true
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
                    drawCircle(Color.White.copy(alpha = 0.85f), 46.dp.toPx())
                    drawCircle(Color(0xFF3B2F66), 40.dp.toPx(), style = Stroke(3.dp.toPx()))
                    drawIntoCanvas { canvas ->
                        val q = android.graphics.Paint().apply {
                            isAntiAlias = true
                            color = android.graphics.Color.rgb(59, 47, 102)
                            textSize = 46.dp.toPx()
                            textAlign = android.graphics.Paint.Align.CENTER
                            isFakeBoldText = true
                        }
                        canvas.nativeCanvas.drawText("?", center.x, center.y + 16.dp.toPx(), q)
                    }
                    if (redraw > 0) {
                        drawPath(
                            path,
                            Color.Transparent,
                            style = Stroke(60.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                            blendMode = BlendMode.Clear
                        )
                    }
                }
            }
        }

        // Gaana khulte hi chhote chhote tukde udte hain.
        if (burst.value > 0f && burst.value < 1f) {
            Canvas(Modifier.fillMaxSize()) {
                val colors = listOf(NpMint, NpPink, NpViolet, Color(0xFFFFD166))
                for (i in 0 until 48) {
                    val angle = (i / 48f) * 2f * PI.toFloat()
                    val reach = size.width * (0.45f + (i % 5) * 0.11f) * burst.value
                    val p = Offset(
                        center.x + cos(angle) * reach,
                        center.y + sin(angle) * reach + 120.dp.toPx() * burst.value * burst.value
                    )
                    drawCircle(
                        colors[i % colors.size].copy(alpha = 1f - burst.value),
                        (3 + i % 4).dp.toPx(), p
                    )
                }
            }
        }
    }
}
