package com.mymusic.app

import android.content.Intent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val NpInk = Color(0xFF1C1C22)

@Composable
internal fun NpReceipt(holder: PlayerHolder, stats: NpStats, onClose: () -> Unit) {
    val context = LocalContext.current
    val ink = NpInk
    val paper = Color(0xFFF3F0E8)
    val print = remember { Animatable(0f) }
    LaunchedEffect(Unit) { print.animateTo(1f, tween(1400, easing = LinearOutSlowInEasing)) }

    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .graphicsLayer { translationY = (1f - print.value) * 900.dp.toPx() }
        ) {
            NpZigzag(paper, true)
            Column(Modifier.fillMaxWidth().background(paper).padding(18.dp)) {
                Text(
                    "MELODY", color = ink, fontSize = 26.sp, fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "${MelodyAccount.name} • ${accountDate(System.currentTimeMillis())}",
                    color = ink.copy(alpha = 0.6f), fontSize = 11.sp, fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                )
                NpLine("--------------------------", "")
                if (stats.topSongs.isNotEmpty()) {
                    NpLine("TOP SONGS (tap to play)", "", true)
                    val list = stats.topSongs.map { it.song }
                    stats.topSongs.take(5).forEachIndexed { i, t ->
                        NpLine("${i + 1}. ${t.song.title}", "${t.plays}x") { holder.playFrom(list, i) }
                    }
                }
                if (stats.topArtists.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    NpLine("TOP ARTISTS", "", true)
                    stats.topArtists.take(5).forEachIndexed { i, a ->
                        NpLine("${i + 1}. ${a.name}", "${a.plays}x")
                    }
                }
                NpLine("--------------------------", "")
                NpLine("TOTAL", "${stats.minutes} MIN", true)
                NpLine("PLAYS", "${stats.plays}")
                NpLine("LIKED", "${stats.liked}")
                Spacer(Modifier.height(12.dp))
                NpBarcode(MelodyAccount.usr, ink, Modifier.fillMaxWidth().height(44.dp))
            }
            NpZigzag(paper, false)
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NpButton("Share", false) {
                val text = buildString {
                    appendLine("My Melody Recap")
                    appendLine("${stats.minutes} minutes, ${stats.plays} plays")
                    stats.topSongs.take(3).forEachIndexed { i, t ->
                        appendLine("${i + 1}. ${t.song.title} - ${t.song.artist}")
                    }
                }
                val send = Intent(Intent.ACTION_SEND)
                    .setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, text)
                context.startActivity(Intent.createChooser(send, "Share recap"))
            }
            NpButton("Done", true, onClose)
        }
    }
}

@Composable
private fun NpLine(left: String, right: String, bold: Boolean = false, onClick: (() -> Unit)? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 5.dp)
    ) {
        Text(
            left, color = NpInk, fontSize = 13.sp, fontFamily = FontFamily.Monospace,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(right, color = NpInk, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun NpZigzag(color: Color, top: Boolean) {
    Canvas(Modifier.fillMaxWidth().height(10.dp)) {
        val teeth = 24
        val w = size.width / teeth
        val flat = if (top) size.height else 0f
        val tip = if (top) 0f else size.height
        val path = Path().apply {
            moveTo(0f, flat)
            for (i in 0 until teeth) {
                lineTo(i * w + w / 2, tip)
                lineTo((i + 1) * w, flat)
            }
            close()
        }
        drawPath(path, color)
    }
}
