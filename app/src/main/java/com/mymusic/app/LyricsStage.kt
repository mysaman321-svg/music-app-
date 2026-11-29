package com.mymusic.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Small art on top, lyrics below.
@Composable
fun LyricsStage(song: Song?, positionMs: Long, boxSize: Dp, onSeek: (Long) -> Unit) {
    Column(Modifier.fillMaxWidth().height(boxSize)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ArtImage(song, 52.dp, 12.dp)
            Spacer(Modifier.width(12.dp))
            Text(
                song?.title ?: "", color = Color.White, fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(10.dp))
        LyricsPanel(song, positionMs, Modifier.fillMaxWidth().weight(1f)) { onSeek(it) }
    }
}
