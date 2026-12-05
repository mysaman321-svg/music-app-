package com.mymusic.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.sin

private fun lineIndex(lines: List<PLine>, pos: Long): Int {
    var idx = -1
    for (i in lines.indices) {
        if (lines[i].timeMs <= pos + 150L) idx = i else break
    }
    return idx
}

// -1 = dots dikhao (intro ya lamba instrumental), warna current line ka index
private fun lyricKey(lines: List<PLine>, pos: Long): Int {
    val idx = lineIndex(lines, pos)
    if (idx < 0) return -1
    val next = lines.getOrNull(idx + 1) ?: return idx
    val cur = lines[idx]
    val end = cur.timeMs + cur.text.length * 85L + 2500L
    return if (pos > end + 1000L && next.timeMs - pos > 2500L && next.timeMs - end > 6000L) -1 else idx
}

private fun dotsProgress(lines: List<PLine>, pos: Long): Float {
    val idx = lineIndex(lines, pos)
    val start = if (idx < 0) 0L else lines[idx].timeMs + lines[idx].text.length * 85L + 2500L
    val end = (lines.getOrNull(idx + 1) ?: lines.first()).timeMs
    return ((pos - start).toFloat() / (end - start).coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
}

@Composable
fun LyricsPane(lines: List<PLine>?, pos: State<Long>) {
    if (lines == null) {
        LyricDots(0f)
        return
    }
    if (lines.isEmpty()) {
        Text(
            "No synced lyrics for this one. just vibe.",
            color = Color.White.copy(alpha = 0.55f), fontSize = 18.sp, fontWeight = FontWeight.SemiBold
        )
        return
    }
    val key by remember(lines) { derivedStateOf { lyricKey(lines, pos.value) } }
    val idx by remember(lines) { derivedStateOf { maxOf(lineIndex(lines, pos.value), 0) } }
    val state = rememberLazyListState()
    val motion = AppSettings.motion
    LaunchedEffect(idx, motion) {
        if (motion) state.animateScrollToItem(idx) else state.scrollToItem(idx)
    }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = state,
            userScrollEnabled = false,
            modifier = Modifier.fillMaxSize().alpha(if (key < 0) 0f else 1f),
            contentPadding = PaddingValues(bottom = 420.dp)
        ) {
            itemsIndexed(lines) { i, l ->
                LyricItem(l, i - idx, lines.getOrNull(i + 1)?.timeMs ?: (l.timeMs + 6000L), pos)
            }
        }
        if (key < 0) DotsFromPos(lines, pos)
    }
}

@Composable
private fun DotsFromPos(lines: List<PLine>, pos: State<Long>) {
    LyricDots(dotsProgress(lines, pos.value))
}

@Composable
private fun LyricDots(p: Float) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
        for (i in 0 until 3) {
            val on = p >= (i + 1) / 3f - 0.05f
            Box(
                Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (on) 1f else 0.3f))
            )
        }
    }
}

@Composable
private fun LyricItem(line: PLine, dist: Int, nextTime: Long, pos: State<Long>) {
    val style = AppSettings.lyricsStyle
    val motion = AppSettings.motion
    val blurOn = AppSettings.blur
    val targetAlpha = when {
        style == 2 && dist != 0 -> 0f
        dist == 0 -> 1f
        dist < 0 -> if (dist == -1) 0.28f else 0f
        else -> (0.46f - 0.12f * (dist - 1)).coerceAtLeast(0.12f)
    }
    val ms = if (motion) 420 else 0
    val alpha by animateFloatAsState(targetAlpha, tween(ms), label = "a")
    val targetBlur = if (dist == 0) 0f else 2f + 2.5f * minOf(abs(dist), 4)
    val blurR by animateFloatAsState(targetBlur, tween(ms), label = "b")
    val mod = Modifier
        .fillMaxWidth()
        .padding(vertical = 7.dp)
        .alpha(alpha)
        .then(if (blurOn && blurR > 0.5f) Modifier.blur(blurR.dp) else Modifier)
    Box(mod) {
        if (dist == 0 && style == 0) {
            KaraokeText(line, nextTime, pos, motion)
        } else {
            Text(
                line.text,
                color = Color.White,
                fontSize = if (dist == 0) 38.sp else 30.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = if (dist == 0) 44.sp else 36.sp,
                letterSpacing = (-0.5).sp
            )
        }
    }
}

// Words ke saath-saath har letter bhi dheere dheere white hota hai, aur gaya hua word thoda bada hota hai.
@Composable
private fun KaraokeText(line: PLine, nextTime: Long, pos: State<Long>, motion: Boolean) {
    val words = remember(line) { line.text.split(" ").filter { it.isNotEmpty() } }
    val total = remember(line) { words.sumOf { it.length + 1 }.coerceAtLeast(1) }
    val complex = remember(line) { line.text.any { it.code > 0x24F } }
    val span = minOf(nextTime - line.timeMs, 7000L).coerceAtLeast(1200L)
    val p = ((pos.value - line.timeMs).toFloat() / (span * 0.9f)).coerceIn(0f, 1f)
    val done = p * total
    val text = buildAnnotatedString {
        var acc = 0
        words.forEachIndexed { wi, w ->
            val start = acc
            acc += w.length + 1
            val wp = ((done - start) / (w.length + 1f)).coerceIn(0f, 1f)
            val bump = if (motion) sin(Math.PI * wp).toFloat() else 0f
            val size = 32f + 10f * bump
            if (complex) {
                val a = 0.40f + 0.60f * wp
                withStyle(SpanStyle(color = Color.White.copy(alpha = a), fontSize = size.sp, fontWeight = FontWeight.Bold)) {
                    append(w)
                }
            } else {
                for ((ci, ch) in w.withIndex()) {
                    val cp = (done - start - ci).coerceIn(0f, 1f)
                    val a = 0.40f + 0.60f * cp
                    withStyle(SpanStyle(color = Color.White.copy(alpha = a), fontSize = size.sp, fontWeight = FontWeight.Bold)) {
                        append(ch)
                    }
                }
            }
            if (wi < words.size - 1) append(" ")
        }
    }
    Text(text, lineHeight = 46.sp, letterSpacing = (-0.5).sp)
}
