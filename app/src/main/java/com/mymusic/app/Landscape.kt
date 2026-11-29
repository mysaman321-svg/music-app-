package com.mymusic.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Shown when the phone is rotated: song on the left, bedside panels on the right.
@Composable
fun LandscapePlayer(holder: PlayerHolder, store: Store, onClose: () -> Unit) {
    val song = holder.current
    val duration = maxOf(holder.durationMs, 1L)
    val liked = song != null && song.id in store.liked

    var editing by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("landscape_ui", 0) }
    var swap by remember { mutableStateOf(prefs.getBoolean("swap", false)) }
    var dim by remember { mutableFloatStateOf(prefs.getFloat("dim", 0.92f)) }
    fun save() {
        prefs.edit().putBoolean("swap", swap).putFloat("dim", dim).apply()
    }

    val songSide: @Composable RowScope.() -> Unit = {
        BoxWithConstraints(
            Modifier.weight(1f).fillMaxHeight().clipToBounds(),
            contentAlignment = Alignment.Center
        ) {
            ArtImage(song, maxOf(maxWidth, maxHeight), 0.dp)
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = dim)))
                    )
            )
            DoubleTapBox(holder, store, Modifier.fillMaxSize().onHold { editing = true }) {}
            IconButton(onClick = onClose, modifier = Modifier.align(Alignment.TopStart)) {
                Icon(Icons.Rounded.KeyboardArrowDown, null, tint = Color.White)
            }
            Column(Modifier.align(Alignment.BottomCenter).padding(horizontal = 20.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            song?.title ?: "", color = Color.White, fontSize = 18.sp,
                            fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            song?.artist ?: "", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { if (song != null) store.toggleLike(song.id) }) {
                        Icon(
                            if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null,
                            tint = if (liked) Color(0xFFFF5C8A) else Color.White
                        )
                    }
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
                        Icon(Icons.Rounded.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(36.dp))
                    }
                    IconButton(onClick = { holder.toggle() }) {
                        Icon(
                            if (holder.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null,
                            tint = Color.White, modifier = Modifier.size(36.dp)
                        )
                    }
                    IconButton(onClick = { holder.next() }) {
                        Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(36.dp))
                    }
                }
            }
        }
    }
    val panelSide: @Composable RowScope.() -> Unit = {
        BedsidePanels(
            holder.isPlaying,
            vertical = true,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(horizontal = 8.dp)
                .onHold { editing = true }
        ) {
            LyricsPanel(song, holder.positionMs, Modifier.fillMaxSize()) { holder.seekTo(it) }
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Row(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            if (swap) {
                panelSide()
                songSide()
            } else {
                songSide()
                panelSide()
            }
        }
        EditSheet(
            visible = editing,
            onClose = { editing = false },
            onReset = {
                swap = false
                dim = 0.92f
                save()
            }
        ) {
            EditSwitch("Panels on left", swap) { swap = it; save() }
            EditSlider("Art darkness", dim, 0.4f..1f, { dim = it }) { save() }
        }
    }
}
