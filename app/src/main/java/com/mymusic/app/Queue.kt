package com.mymusic.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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

// Small bar at the bottom of the player. Swipe up or tap to open the queue sheet.
@Composable
fun UpNextPeek(holder: PlayerHolder, onOpen: () -> Unit) {
    val next = holder.queue.getOrNull(holder.queueIndex + 1)
    val haptic = rememberHaptic()
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .pointerInput(Unit) {
                var total = 0f
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (total < -40f) {
                            haptic.click()
                            onOpen()
                        }
                        total = 0f
                    },
                    onDragCancel = { total = 0f }
                ) { _, amount -> total += amount }
            }
            .clickable {
                haptic.light()
                onOpen()
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(width = 36.dp, height = 4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.White.copy(alpha = 0.4f))
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Rounded.KeyboardArrowUp, null,
                tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "UP NEXT", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp
            )
            Spacer(Modifier.width(10.dp))
            Text(
                next?.title ?: "Nothing queued", color = Color.White, fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

// The queue as a sheet that slides up from the bottom. Swipe it down or tap outside to close.
@Composable
fun QueueScreen(visible: Boolean, holder: PlayerHolder, onClose: () -> Unit) {
    val queue = holder.queue
    val cur = holder.queueIndex
    val haptic = rememberHaptic()
    val upcoming = if (cur + 1 < queue.size) queue.subList(cur + 1, queue.size) else emptyList()
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visible, enter = fadeIn(tween(250)), exit = fadeOut(tween(200))) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .pointerInput(Unit) { detectTapGestures { onClose() } }
            )
        }
        AnimatedVisibility(
            visible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(tween(320)) { it },
            exit = slideOutVertically(tween(260)) { it }
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.78f)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(Color(0xF2121216))
                    .pointerInput(Unit) { detectTapGestures { } }
                    .navigationBarsPadding()
            ) {
                // Grab area: swipe down here to close.
                Column(
                    Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            var total = 0f
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (total > 100f) onClose()
                                    total = 0f
                                },
                                onDragCancel = { total = 0f }
                            ) { _, amount -> total += amount }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier
                            .size(width = 40.dp, height = 4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.4f))
                    )
                    Row(
                        Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Queue", color = Color.White, fontSize = 24.sp,
                            fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onClose) {
                            Icon(Icons.Rounded.Close, "Close", tint = Color.White)
                        }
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
