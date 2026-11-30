package com.mymusic.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun NpAurora(tint: Color) {
    val move = if (AppSettings.motion) {
        val t = rememberInfiniteTransition(label = "aurora")
        val v by t.animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(9000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "auroraMove"
        )
        v
    } else {
        0.5f
    }
    Canvas(Modifier.fillMaxSize()) {
        fun blob(color: Color, center: Offset, radius: Float) {
            drawCircle(
                Brush.radialGradient(listOf(color, Color.Transparent), center, radius),
                radius, center
            )
        }
        blob(tint.copy(alpha = 0.5f), Offset(size.width * (0.1f + 0.6f * move), size.height * 0.08f), size.width)
        blob(
            NpPink.copy(alpha = 0.18f),
            Offset(size.width * (1f - 0.5f * move), size.height * (0.4f + 0.15f * move)),
            size.width * 0.8f
        )
    }
}

// Tap to flip, drag sideways to swing.
@Composable
internal fun NpFlipCard(stats: NpStats, onPhoto: () -> Unit, modifier: Modifier) {
    var flipped by remember { mutableStateOf(false) }
    var tilt by remember { mutableFloatStateOf(0f) }
    var holding by remember { mutableStateOf(false) }
    val turn by animateFloatAsState(
        if (flipped) 180f else 0f,
        spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessLow),
        label = "flip"
    )
    val tiltSpec: AnimationSpec<Float> =
        if (holding) snap() else spring(dampingRatio = 0.25f, stiffness = Spring.StiffnessLow)
    val swing by animateFloatAsState(tilt, tiltSpec, label = "swing")

    // Shine on the card. The value is read only while drawing, which keeps it smooth.
    val shineAnim = rememberInfiniteTransition(label = "shine")
    val shine = shineAnim.animateFloat(
        -1f, 2f,
        infiniteRepeatable(tween(3600, easing = LinearEasing)),
        label = "shineMove"
    )

    Box(
        modifier
            .fillMaxWidth()
            .graphicsLayer {
                rotationY = turn + swing
                rotationZ = swing * 0.08f
                cameraDistance = 14f * density
            }
            .pointerInput(Unit) { detectTapGestures { flipped = !flipped } }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { holding = true },
                    onDragEnd = {
                        holding = false
                        tilt = 0f
                    },
                    onDragCancel = {
                        holding = false
                        tilt = 0f
                    }
                ) { change, dx ->
                    change.consume()
                    tilt = (tilt + dx * 0.12f).coerceIn(-35f, 35f)
                }
            }
            .clip(RoundedCornerShape(22.dp))
            .drawWithContent {
                drawContent()
                if (AppSettings.motion) {
                    val x = size.width * shine.value
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.12f), Color.Transparent),
                            start = Offset(x, 0f),
                            end = Offset(x + size.width * 0.35f, size.height)
                        )
                    )
                }
            }
    ) {
        if (turn <= 90f) {
            AccountIdCard(
                name = MelodyAccount.name,
                usr = MelodyAccount.usr,
                joinedAt = MelodyAccount.joinedAt,
                avatar = MelodyAccount.avatar,
                silver = false,
                onAvatarClick = onPhoto
            )
        } else {
            Column(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.75f)
                    .graphicsLayer { rotationY = 180f }
                    .background(Brush.linearGradient(listOf(Color(0xFF3A2A7A), Color(0xFF1C1633))))
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("MELODY PASS", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                    Text("${stats.plays} PLAYS", color = NpMint, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                }
                Text(
                    "#1  ${stats.topArtists.firstOrNull()?.name ?: "No artist yet"}",
                    color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                NpBarcode(MelodyAccount.usr, Color.White, Modifier.fillMaxWidth().height(40.dp))
                Text(
                    "${MelodyAccount.usr}  •  since ${accountDate(MelodyAccount.joinedAt)}",
                    color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
internal fun NpPullHandle(
    pull: Float,
    trigger: Float,
    onDrag: (Float) -> Unit,
    onRelease: () -> Unit,
    onTap: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val armed = pull >= trigger
    LaunchedEffect(armed) {
        if (armed) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    val t = rememberInfiniteTransition(label = "hint")
    val bob by t.animateFloat(
        0f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "bob"
    )
    val drag by rememberUpdatedState(onDrag)
    val release by rememberUpdatedState(onRelease)

    Column(
        Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = { release() },
                    onDragCancel = { release() }
                ) { change, dy ->
                    change.consume()
                    drag(dy)
                }
            }
            .clickable(onClick = onTap)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            if (armed) "release!" else "pull down • recap pass",
            color = if (armed) NpMint else NpSoft, fontSize = 13.sp, fontFamily = FontFamily.Monospace
        )
        Icon(
            Icons.Rounded.KeyboardArrowDown, null,
            tint = if (armed) NpMint else NpSoft,
            modifier = Modifier
                .size(28.dp)
                .graphicsLayer {
                    translationY = bob * 6.dp.toPx()
                    rotationZ = (pull / trigger).coerceIn(0f, 1f) * 180f
                }
        )
    }
}

@Composable
internal fun NpChip(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.1f))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, color = Color.White, fontSize = 13.sp)
    }
}
