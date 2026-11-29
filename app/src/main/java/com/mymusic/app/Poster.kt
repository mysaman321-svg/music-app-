package com.mymusic.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Full screen: big art on top, moving dots, buttons on the right.
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PosterPlayer(
    holder: PlayerHolder,
    store: Store,
    onClose: () -> Unit,
    picker: @Composable () -> Unit
) {
    val song = holder.current
    val bmp = rememberArt(song, 700)
    val tint = remember(bmp) { bmp?.let { dominantColor(it) } ?: Color(0xFF6B5A3A) }
    val duration = maxOf(holder.durationMs, 1L)
    val liked = song != null && song.id in store.liked
    val config = LocalConfiguration.current
    val artSize = minOf(config.screenWidthDp.dp, config.screenHeightDp.dp * 0.48f)
    var showLyrics by remember { mutableStateOf(false) }

    val motion = rememberInfiniteTransition(label = "poster")
    val zoom by motion.animateFloat(
        1f, 1.08f,
        infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse),
        label = "zoom"
    )

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .background(Brush.verticalGradient(listOf(tint, tint.copy(alpha = 0.35f)))),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            Box(
                Modifier
                    .size(artSize)
                    .clip(RoundedCornerShape(bottomStart = 56.dp, bottomEnd = 56.dp))
            ) {
                ArtImage(
                    song, artSize, 0.dp,
                    Modifier.graphicsLayer {
                        val s = if (holder.isPlaying) zoom else 1f
                        scaleX = s
                        scaleY = s
                    }
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.statusBarsPadding().padding(8.dp)
                    .clip(CircleShape).background(Color.Black.copy(alpha = 0.35f))
            ) {
                Icon(Icons.Rounded.KeyboardArrowDown, null, tint = Color.White)
            }
        }
        Box(Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp)) { picker() }
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clickable { showLyrics = !showLyrics }
                .padding(horizontal = 28.dp, vertical = 8.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (showLyrics) {
                LyricsPanel(song, holder.positionMs, Modifier.fillMaxSize()) { holder.seekTo(it) }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    repeat(3) { i ->
                        val a by motion.animateFloat(
                            0.25f, 1f,
                            infiniteRepeatable(
                                tween(700), RepeatMode.Reverse,
                                initialStartOffset = StartOffset(i * 220)
                            ),
                            label = "dot$i"
                        )
                        Box(
                            Modifier
                                .size(14.dp)
                                .graphicsLayer { alpha = if (holder.isPlaying) a else 0.35f }
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                    }
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    song?.artist ?: "", color = Color.White.copy(alpha = 0.7f),
                    fontSize = 14.sp, maxLines = 1
                )
                Text(
                    song?.title ?: "", color = Color.White, fontSize = 22.sp,
                    fontWeight = FontWeight.Bold, maxLines = 1,
                    modifier = Modifier.basicMarquee()
                )
                Slider(
                    value = holder.positionMs.toFloat().coerceIn(0f, duration.toFloat()),
                    onValueChange = { holder.seekTo(it.toLong()) },
                    valueRange = 0f..duration.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                    )
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(fmt(holder.positionMs), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                    Text(fmt(duration), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PosterButton(if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder) {
                    if (song != null) store.toggleLike(song.id)
                }
                PosterButton(Icons.Rounded.SkipPrevious) { holder.prev() }
                PosterButton(if (holder.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow) {
                    holder.toggle()
                }
                PosterButton(Icons.Rounded.SkipNext) { holder.next() }
            }
        }
    }
}

@Composable
private fun PosterButton(icon: ImageVector, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(26.dp))
    }
}
