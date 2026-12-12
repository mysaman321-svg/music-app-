package com.mymusic.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// The player is given to every screen, so song rows can offer "Play next".
val LocalHolder = staticCompositionLocalOf<PlayerHolder?> { null }

// Small "..." button with Play next and Add to queue.
@Composable
fun QueueMenu(song: Song, tint: Color = Muted) {
    val holder = LocalHolder.current ?: return
    val haptic = rememberHaptic()
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { haptic.light(); open = true }, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Rounded.MoreVert, "More", tint = tint, modifier = Modifier.size(20.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text("Play next") },
                onClick = {
                    open = false
                    holder.playNext(song)
                }
            )
            DropdownMenuItem(
                text = { Text("Add to queue") },
                onClick = {
                    open = false
                    holder.addToQueue(song)
                }
            )
        }
    }
}

// Full screen list: what is playing now and what comes next.
@Composable
fun QueueScreen(holder: PlayerHolder, onClose: () -> Unit) {
    val queue = holder.queue
    val cur = holder.queueIndex
    val haptic = rememberHaptic()
    val upcoming = if (cur + 1 < queue.size) queue.subList(cur + 1, queue.size) else emptyList()
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xF2080809))
            .pointerInput(Unit) {}
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Queue", color = Color.White, fontSize = 30.sp,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, "Close", tint = Color.White)
                }
            }
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                if (queue.isEmpty()) {
                    item {
                        Text(
                            "Nothing is playing yet.", color = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                } else {
                    item { QueueLabel("Now playing") }
                    if (cur in queue.indices) {
                        item {
                            QueueRow(queue[cur], current = true, canUp = false, canDown = false,
                                onPlay = {}, onUp = {}, onDown = {}, onRemove = {})
                        }
                    }
                    item { QueueLabel("Up next") }
                    if (upcoming.isEmpty()) {
                        item {
                            Text(
                                "Nothing up next. Use \"Play next\" on any song.",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 14.sp,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                            )
                        }
                    }
                    itemsIndexed(upcoming) { k, s ->
                        val index = cur + 1 + k
                        QueueRow(
                            s, current = false,
                            canUp = k > 0,
                            canDown = k < upcoming.size - 1,
                            onPlay = { haptic.click(); holder.playQueueIndex(index) },
                            onUp = { haptic.light(); holder.moveInQueue(index, index - 1) },
                            onDown = { haptic.light(); holder.moveInQueue(index, index + 1) },
                            onRemove = { haptic.light(); holder.removeFromQueue(index) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueLabel(text: String) {
    Text(
        text.uppercase(), color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp,
        fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp,
        modifier = Modifier.padding(start = 20.dp, top = 18.dp, bottom = 6.dp)
    )
}

@Composable
private fun QueueRow(
    song: Song,
    current: Boolean,
    canUp: Boolean,
    canDown: Boolean,
    onPlay: () -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = !current, onClick = onPlay)
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArtImage(song, 48.dp, 12.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.title, color = if (current) Accent else Color.White, fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                song.artist, color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        if (!current) {
            IconButton(onClick = onUp, enabled = canUp, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Rounded.KeyboardArrowUp, "Move up",
                    tint = Color.White.copy(alpha = if (canUp) 0.9f else 0.25f)
                )
            }
            IconButton(onClick = onDown, enabled = canDown, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Rounded.KeyboardArrowDown, "Move down",
                    tint = Color.White.copy(alpha = if (canDown) 0.9f else 0.25f)
                )
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Close, "Remove", tint = Color.White.copy(alpha = 0.7f))
            }
        }
    }
}
