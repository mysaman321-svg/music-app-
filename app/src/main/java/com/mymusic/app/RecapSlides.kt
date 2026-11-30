package com.mymusic.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun NpHello() {
    val pop = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessLow))
    }
    val t = rememberInfiniteTransition(label = "orbit")
    val spin by t.animateFloat(
        0f, 360f, infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "orbitSpin"
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(210.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize().graphicsLayer { rotationZ = spin }) {
                drawCircle(Color.White.copy(alpha = 0.2f), size.width * 0.45f, style = Stroke(1.dp.toPx()))
                drawCircle(NpMint, 8.dp.toPx(), Offset(center.x, center.y - size.width * 0.45f))
                drawCircle(NpPink, 6.dp.toPx(), Offset(center.x, center.y + size.width * 0.45f))
            }
            Box(
                Modifier
                    .size(130.dp)
                    .graphicsLayer {
                        scaleX = pop.value
                        scaleY = pop.value
                    }
                    .clip(CircleShape)
                    .background(NpViolet),
                contentAlignment = Alignment.Center
            ) {
                val photo = MelodyAccount.avatar
                if (photo != null) {
                    Image(
                        photo.asImageBitmap(), null,
                        contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
                    )
                } else {
                    NpBig(MelodyAccount.name.take(1).uppercase().ifEmpty { "M" }, 58)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        NpRise(1) { NpBig("Hey ${MelodyAccount.name.ifBlank { "there" }}!", 34) }
        Spacer(Modifier.height(10.dp))
        NpRise(2) { NpSmall("Let's look at your music story") }
    }
}

@Composable
internal fun NpTime(stats: NpStats) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        NpRise(0) { NpSmall("So far you've listened for") }
        NpRise(1) { NpCount(stats.minutes.toInt(), 96) }
        NpRise(2) { NpBig("minutes", 36) }
        Spacer(Modifier.height(24.dp))
        NpRise(3) { NpSmall("that's ${stats.minutes / 60}h ${stats.minutes % 60}m and ${stats.plays} plays") }
    }
}

@Composable
internal fun NpDay(stats: NpStats) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        NpRise(0) { NpSmall("Your most musical day") }
        Spacer(Modifier.height(16.dp))
        val day = (stats.favDay ?: "").uppercase()
        val width = LocalConfiguration.current.screenWidthDp
        val letter = ((width - 60) / maxOf(day.length, 1) * 1.15f).toInt().coerceIn(24, 64)
        Row {
            day.forEachIndexed { i, ch ->
                val a = remember { Animatable(0f) }
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(400L + i * 90L)
                    a.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessLow))
                }
                Text(
                    ch.toString(), color = Color.White, fontSize = letter.sp, fontWeight = FontWeight.Black,
                    modifier = Modifier.graphicsLayer {
                        alpha = a.value.coerceIn(0f, 1f)
                        translationY = (1f - a.value) * -120.dp.toPx()
                    }
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        NpRise(4) { NpSmall("${stats.favDayPlays} plays on this day") }
    }
}

@Composable
internal fun NpMonth(stats: NpStats) {
    val share = if (stats.minutes > 0) {
        (stats.monthMinutes.toFloat() / stats.minutes).coerceIn(0f, 1f)
    } else {
        0f
    }
    val sweep = remember { Animatable(0f) }
    LaunchedEffect(Unit) { sweep.animateTo(share, tween(1800, 300, FastOutSlowInEasing)) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        NpRise(0) { NpBig(stats.monthName, 44) }
        Spacer(Modifier.height(24.dp))
        Box(Modifier.size(250.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize().padding(12.dp)) {
                val line = Stroke(22.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(Color.White.copy(alpha = 0.15f), style = line)
                drawArc(NpMint, -90f, 360f * sweep.value, false, style = line)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                NpCount(stats.monthMinutes.toInt(), 58)
                NpSmall("minutes")
            }
        }
        Spacer(Modifier.height(24.dp))
        NpRise(2) {
            NpSmall("${stats.monthPlays} plays • ${(share * 100).toInt()}% of your total")
        }
    }
}

@Composable
internal fun NpWall(stats: NpStats) {
    val t = rememberInfiniteTransition(label = "wall")
    val a by t.animateFloat(
        0f, 6.2831855f, infiniteRepeatable(tween(12000, easing = LinearEasing)), label = "wallAngle"
    )
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val covers = stats.topSongs.take(6)
        covers.forEachIndexed { i, top ->
            val grow = remember { Animatable(0f) }
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(i * 220L)
                grow.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow))
            }
            Box(
                Modifier.graphicsLayer {
                    val angle = a + i * (2f * PI.toFloat() / covers.size)
                    translationX = cos(angle) * 125.dp.toPx()
                    translationY = sin(angle) * 210.dp.toPx()
                    scaleX = grow.value
                    scaleY = grow.value
                }
            ) {
                ArtImage(top.song, 96.dp, 48.dp)
            }
        }
        NpRise(2) { NpBig("Again.\nAnd again.", 34) }
    }
}

@Composable
internal fun NpTopArtist(stats: NpStats, playing: Boolean) {
    val artist = stats.topArtists.firstOrNull() ?: return
    val t = rememberInfiniteTransition(label = "artist")
    val spin by t.animateFloat(
        0f, 360f, infiniteRepeatable(tween(10000, easing = LinearEasing)), label = "artistSpin"
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        NpRise(0) { NpSmall("Your #1 artist") }
        Spacer(Modifier.height(22.dp))
        NpRise(1) {
            Box(
                Modifier
                    .size(250.dp)
                    .graphicsLayer { rotationZ = if (playing) spin else 0f }
                    .clip(CircleShape)
                    .background(NpPanel),
                contentAlignment = Alignment.Center
            ) {
                if (artist.song != null) ArtImage(artist.song, 250.dp, 125.dp)
                else NpBig(artist.name.take(1), 80)
            }
        }
        Spacer(Modifier.height(22.dp))
        NpRise(2) { NpBig(artist.name, 34) }
        NpRise(3) { NpSmall("${artist.plays} plays") }
        Spacer(Modifier.height(16.dp))
        NpBars(playing, Color.White, Modifier.size(80.dp, 32.dp))
    }
}

@Composable
internal fun NpTopSong(stats: NpStats, playing: Boolean) {
    val top = stats.topSongs.firstOrNull() ?: return
    val spinIn = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        spinIn.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessVeryLow))
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        NpRise(0) { NpSmall("And your top song is...") }
        Spacer(Modifier.height(22.dp))
        Box(
            Modifier.graphicsLayer {
                rotationZ = (1f - spinIn.value) * -180f
                scaleX = spinIn.value.coerceAtLeast(0f)
                scaleY = spinIn.value.coerceAtLeast(0f)
            }
        ) {
            ArtImage(top.song, 260.dp, 30.dp)
        }
        Spacer(Modifier.height(22.dp))
        NpRise(2) { NpBig(top.song.title, 28) }
        NpRise(3) { NpSmall(top.song.artist) }
        Spacer(Modifier.height(14.dp))
        NpRise(4) { NpBig("${top.plays} plays", 36, NpMint) }
        Spacer(Modifier.height(12.dp))
        NpBars(playing, Color.White, Modifier.size(80.dp, 32.dp))
    }
}
