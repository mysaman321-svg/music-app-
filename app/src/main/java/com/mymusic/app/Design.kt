package com.mymusic.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

// ---------- Design system: Brutalism + Skeuomorphism + Spatial ----------
object DS {
    val Ink: Color get() = Palettes.cur.ink
    val Panel: Color get() = Palettes.cur.panel
    val Paper: Color get() = Palettes.cur.paper
    val Acid: Color get() = Palettes.cur.accent
    val AcidEdge: Color get() = Palettes.cur.accentEdge
    val Violet: Color get() = Palettes.cur.violet
    val Pink: Color get() = Palettes.cur.pink
    val Muted: Color get() = Palettes.cur.muted
}

// Brutalism: moti border + hard offset shadow. Shadow ke liye end/bottom me jagah chhodta hai.
fun Modifier.slab(
    radius: Dp = 16.dp,
    fill: Color = DS.Panel,
    border: Color = DS.Paper,
    borderWidth: Dp = 2.dp,
    shadow: Color = DS.Acid,
    offset: Dp = 5.dp
): Modifier {
    val shape = RoundedCornerShape(radius)
    return this
        .padding(end = offset, bottom = offset)
        .drawBehind {
            val o = offset.toPx()
            drawRoundRect(shadow, topLeft = Offset(o, o), size = size, cornerRadius = CornerRadius(radius.toPx()))
        }
        .clip(shape)
        .background(fill)
        .border(borderWidth, border, shape)
}

// Spatial: tairta hua glass panel (upar halki chamak, neeche gehri parchhai).
fun Modifier.glass(radius: Dp = 24.dp, level: Float = 1f): Modifier {
    val shape = RoundedCornerShape(radius)
    return this
        .shadow(18.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
        .clip(shape)
        .background(DS.Panel.copy(alpha = 0.88f))
        .background(
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.16f * level), Color.White.copy(alpha = 0.04f * level))
            )
        )
        .border(
            1.dp,
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.06f))),
            shape
        )
}

// Skeuomorphism: asli ubhra hua key. Dabane par neeche dhans jata hai.
@Composable
fun KeyCap(
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    face: Color = DS.Paper,
    edge: Color = Color(0xFF8E8A7E),
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    var down by remember { mutableStateOf(false) }
    val travel by animateDpAsState(if (down) 0.dp else 5.dp, spring(dampingRatio = 0.7f, stiffness = 900f), label = "key")
    val shape = RoundedCornerShape(size / 3)
    val click by rememberUpdatedState(onClick)
    Box(
        modifier
            .size(size + 5.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        down = true
                        tryAwaitRelease()
                        down = false
                    },
                    onTap = { click() }
                )
            }
    ) {
        Box(Modifier.align(Alignment.BottomStart).size(size).clip(shape).background(edge))
        Box(
            Modifier
                .align(Alignment.TopStart)
                .offset(y = 5.dp - travel)
                .size(size)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(lerp(face, Color.White, 0.35f), face)))
                .border(1.dp, Color.White.copy(alpha = 0.45f), shape),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

@Composable
fun KeyButton(
    icon: ImageVector,
    size: Dp = 44.dp,
    face: Color = DS.Paper,
    edge: Color = Color(0xFF8E8A7E),
    tint: Color = DS.Ink,
    onClick: () -> Unit
) {
    KeyCap(size = size, face = face, edge = edge, onClick = onClick) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

// Touch par card thoda dabta hai aur touch ki taraf jhukta hai (3D feel).
@Composable
fun Modifier.tactile(tilt: Float = 5f, onClick: () -> Unit): Modifier {
    var down by remember { mutableStateOf(false) }
    var px by remember { mutableFloatStateOf(0.5f) }
    var py by remember { mutableFloatStateOf(0.5f) }
    var w by remember { mutableFloatStateOf(1f) }
    var h by remember { mutableFloatStateOf(1f) }
    val sc by animateFloatAsState(if (down) 0.97f else 1f, spring(dampingRatio = 0.6f, stiffness = 700f), label = "sc")
    val rx by animateFloatAsState(if (down) (0.5f - py) * tilt * 2f else 0f, spring(dampingRatio = 0.6f, stiffness = 500f), label = "rx")
    val ry by animateFloatAsState(if (down) (px - 0.5f) * tilt * 2f else 0f, spring(dampingRatio = 0.6f, stiffness = 500f), label = "ry")
    val click by rememberUpdatedState(onClick)
    return this
        .onSizeChanged {
            w = it.width.toFloat().coerceAtLeast(1f)
            h = it.height.toFloat().coerceAtLeast(1f)
        }
        .graphicsLayer {
            scaleX = sc
            scaleY = sc
            rotationX = rx
            rotationY = ry
            cameraDistance = 18f * density
        }
        .pointerInput(Unit) {
            detectTapGestures(
                onPress = { o ->
                    px = o.x / w
                    py = o.y / h
                    down = true
                    tryAwaitRelease()
                    down = false
                },
                onTap = { click() }
            )
        }
}

@Composable
fun MonoLabel(
    text: String,
    color: Color = DS.Paper.copy(alpha = 0.7f),
    size: Int = 11,
    modifier: Modifier = Modifier
) {
    Text(
        text.uppercase(), color = color, fontSize = size.sp, fontFamily = FontFamily.Monospace,
        letterSpacing = 1.4.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = modifier
    )
}

// Peeche: graph-paper grid + dheere ghoomte rang ke orbs (depth ka feel).
@Composable
fun SpatialBackdrop() {
    val t = rememberInfiniteTransition(label = "bd")
    val a = t.animateFloat(0f, 1f, infiniteRepeatable(tween(16000, easing = LinearEasing)), label = "a")
    Canvas(Modifier.fillMaxSize()) {
        drawRect(DS.Ink)
        val w = size.width
        val h = size.height
        val ang = (if (AppSettings.motion) a.value else 0f) * 6.2831855f
        if (AppSettings.palette != 0) {
            drawScenery(AppSettings.palette, ang)
            return@Canvas
        }
        val o1 = Offset(w * (0.15f + 0.12f * sin(ang)), h * (0.12f + 0.06f * cos(ang)))
        val o2 = Offset(w * (0.9f - 0.12f * cos(ang)), h * (0.55f + 0.08f * sin(ang)))
        val o3 = Offset(w * (0.3f + 0.1f * cos(ang)), h * (0.95f - 0.05f * sin(ang)))
        drawCircle(
            Brush.radialGradient(listOf(DS.Violet.copy(alpha = 0.30f), Color.Transparent), center = o1, radius = w * 0.9f),
            radius = w * 0.9f, center = o1
        )
        drawCircle(
            Brush.radialGradient(listOf(DS.Acid.copy(alpha = 0.10f), Color.Transparent), center = o2, radius = w * 0.8f),
            radius = w * 0.8f, center = o2
        )
        drawCircle(
            Brush.radialGradient(listOf(DS.Pink.copy(alpha = 0.14f), Color.Transparent), center = o3, radius = w * 0.8f),
            radius = w * 0.8f, center = o3
        )
        val step = 44.dp.toPx()
        var x = 0f
        while (x < w) {
            drawLine(DS.Paper.copy(alpha = 0.05f), Offset(x, 0f), Offset(x, h), 1f)
            x += step
        }
        var y = 0f
        while (y < h) {
            drawLine(DS.Paper.copy(alpha = 0.05f), Offset(0f, y), Offset(w, y), 1f)
            y += step
        }
    }
}

// LED jaisi progress bar
@Composable
fun LedBar(progress: Float, segments: Int = 28) {
    val lit = (progress * segments).toInt()
    Row(Modifier.fillMaxWidth().height(5.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        for (i in 0 until segments) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(1.dp))
                    .background(if (i < lit) DS.Acid else DS.Paper.copy(alpha = 0.14f))
            )
        }
    }
}

@Composable
fun DockBar(selected: Int, onSelect: (Int) -> Unit) {
    val items = listOf(
        Icons.Rounded.Home to "Home",
        Icons.Rounded.Search to "Find",
        Icons.Rounded.LibraryMusic to "Library",
        Icons.Rounded.Person to "You"
    )
    val haptic = rememberHaptic()
    Row(
        Modifier.fillMaxWidth().glass(30.dp).padding(7.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items.forEachIndexed { i, (icon, label) ->
            val sel = i == selected
            val bg by animateColorAsState(if (sel) DS.Acid else Color.Transparent, tween(220), label = "dock")
            val fg = if (sel) DS.Ink else DS.Paper.copy(alpha = 0.75f)
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(bg)
                    .clickable {
                        haptic.light()
                        onSelect(i)
                    }
                    .padding(vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(icon, null, tint = fg, modifier = Modifier.size(24.dp))
                MonoLabel(label, fg, 9)
            }
        }
    }
}

@Composable
fun DeckMini(holder: PlayerHolder, onOpen: () -> Unit) {
    val s = holder.current ?: return
    val prog = (holder.positionMs.toFloat() / maxOf(holder.durationMs, 1L)).coerceIn(0f, 1f)
    Column(
        Modifier
            .fillMaxWidth()
            .tactile(2f, onOpen)
            .glass(24.dp)
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.slab(radius = 10.dp, shadow = DS.Acid, offset = 3.dp)) {
                ArtImage(s, 47.dp, 0.dp)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    s.title, color = DS.Paper, fontSize = 15.sp, fontWeight = FontWeight.Black,
                    maxLines = 1
                )
                MonoLabel(s.artist, Muted, 10)
            }
            KeyButton(
                if (holder.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                size = 42.dp, face = DS.Acid, edge = DS.AcidEdge
            ) { holder.toggle() }
            Spacer(Modifier.width(8.dp))
            KeyButton(Icons.Rounded.SkipNext, size = 42.dp) { holder.next() }
        }
        Spacer(Modifier.height(10.dp))
        LedBar(prog)
    }
}

@Composable
fun HeartKey(liked: Boolean, onClick: () -> Unit) {
    KeyButton(
        Icons.Rounded.Favorite, size = 34.dp,
        face = if (liked) DS.Pink else DS.Paper,
        edge = if (liked) Color(0xFF9C2A4F) else Color(0xFF8E8A7E),
        tint = if (liked) Color.White else Color(0xFF9A9AA8),
        onClick = onClick
    )
}
