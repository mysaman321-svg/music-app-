package com.mymusic.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Shown automatically when the phone is rotated.
@Composable
fun LandscapePlayer(holder: PlayerHolder, store: Store, onClose: () -> Unit) {
    val song = holder.current
    val bmp = rememberArt(song, 400)
    val tint = remember(bmp) { bmp?.let { dominantColor(it) } ?: Color(0xFF1B1B26) }
    val duration = maxOf(holder.durationMs, 1L)
    val artSize = minOf(LocalConfiguration.current.screenHeightDp.dp - 80.dp, 300.dp)
    val liked = song != null && song.id in store.liked
    var showLyrics by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(Color.Black).background(tint.copy(alpha = 0.45f))) {
        Row(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArtImage(song, artSize, 24.dp)
            Spacer(Modifier.width(24.dp))
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.KeyboardArrowDown, null, tint = Color.White)
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { showLyrics = !showLyrics }) {
                        Text("Lyrics", color = Color.White)
                    }
                    IconButton(onClick = { if (song != null) store.toggleLike(song.id) }) {
                        Icon(
                            if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null,
                            tint = if (liked) Color(0xFFFF5C8A) else Color.White
                        )
                    }
                }
                if (showLyrics) {
                    LyricsPanel(song, holder.positionMs, Modifier.fillMaxWidth().weight(1f)) {
                        holder.seekTo(it)
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                    Text(
                        song?.title ?: "", color = Color.White, fontSize = 22.sp,
                        fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        song?.artist ?: "", color = Color.White.copy(alpha = 0.7f), fontSize = 15.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.weight(1f))
                }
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
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    IconButton(onClick = { holder.prev() }) {
                        Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(40.dp))
                    }
                    IconButton(onClick = { holder.toggle() }) {
                        Icon(
                            if (holder.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null,
                            tint = Color.White, modifier = Modifier.size(40.dp)
                        )
                    }
                    IconButton(onClick = { holder.next() }) {
                        Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(40.dp))
                    }
                }
            }
        }
    }
}
