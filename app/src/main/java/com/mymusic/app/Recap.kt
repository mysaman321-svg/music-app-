package com.mymusic.app

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val NpInk = Color(0xFF1C1C22)

private enum class NpSlide { HELLO, TIME, DAY, MONTH, WALL, ARTIST, SONG, RECEIPT }

// Kahani jaisa recap. Tap: agla/pichla. Double tap: roko/chalao.
@Composable
internal fun NpRecap(holder: PlayerHolder, current: NpStats, onClose: () -> Unit) {
    // Recap ke gaane bhi count hote hain, isliye shuru ke stats pakad kar rakhte hain.
    val stats = remember { current }
    val slides = remember {
        buildList {
            add(NpSlide.HELLO)
            add(NpSlide.TIME)
            if (stats.favDay != null) add(NpSlide.DAY)
            add(NpSlide.MONTH)
            if (stats.topSongs.size >= 3) add(NpSlide.WALL)
            if (stats.topArtists.isNotEmpty()) add(NpSlide.ARTIST)
            if (stats.topSongs.isNotEmpty()) add(NpSlide.SONG)
            add(NpSlide.RECEIPT)
        }
    }
    var page by remember { mutableIntStateOf(0) }
    var progress by remember { mutableFloatStateOf(0f) }
    var paused by remember { mutableStateOf(false) }
    var resumeMusic by remember { mutableStateOf(false) }
    val slide = slides[page.coerceIn(0, slides.lastIndex)]

    // Kis slide par kaunsa gaana bajega.
    val slideSong = when (slide) {
        NpSlide.WALL -> stats.topSongs.getOrNull(1)?.song
        NpSlide.ARTIST -> stats.topArtists.firstOrNull()?.song
        NpSlide.SONG -> stats.topSongs.firstOrNull()?.song
        else -> null
    }

    LaunchedEffect(page) {
        val s = slideSong
        if (s != null) {
            if (holder.current?.id != s.id) {
                val rest = stats.topSongs.map { it.song }.filter { it.id != s.id }
                holder.playFrom(listOf(s) + rest, 0)
            } else if (!holder.isPlaying) {
                holder.toggle()
            }
        }
    }

    LaunchedEffect(page, paused) {
        if (paused || slide == NpSlide.RECEIPT) return@LaunchedEffect
        val length = if (slideSong != null) 8000f else 4500f
        var last = withFrameMillis { it }
        while (progress < 1f) {
            val now = withFrameMillis { it }
            progress = (progress + (now - last) / length).coerceAtMost(1f)
            last = now
        }
        if (page < slides.lastIndex) {
            progress = 0f
            page++
        }
    }

    fun go(to: Int) {
        if (to in slides.indices) {
            progress = 0f
            paused = false
            page = to
        }
    }

    fun togglePause() {
        if (!paused) {
            resumeMusic = holder.isPlaying
            if (resumeMusic) holder.toggle()
        } else if (resumeMusic && !holder.isPlaying) {
            holder.toggle()
        }
        paused = !paused
    }

    val art = rememberArt(slideSong, 300)
    val base = when (slide) {
        NpSlide.HELLO -> Color(0xFF3B2590)
        NpSlide.TIME -> Color(0xFF0E6E73)
        NpSlide.DAY -> Color(0xFF8A3A12)
        NpSlide.MONTH -> Color(0xFF1B6B3A)
        NpSlide.RECEIPT -> Color(0xFF1E3566)
        else -> art?.let { dominantColor(it) } ?: Color(0xFF7A2048)
    }
    val colour by animateColorAsState(base, tween(800), label = "recapColour")

    NpFullScreen(onClose) {
        NpGlow(colour)
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(page, slide) {
                    if (slide != NpSlide.RECEIPT) {
                        detectTapGestures(
                            onDoubleTap = { togglePause() },
                            onTap = { go(if (it.x < size.width * 0.3f) page - 1 else page + 1) }
                        )
                    }
                }
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 64.dp, start = 26.dp, end = 26.dp, bottom = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            key(page) {
                when (slide) {
                    NpSlide.HELLO -> NpHello()
                    NpSlide.TIME -> NpTime(stats)
                    NpSlide.DAY -> NpDay(stats)
                    NpSlide.MONTH -> NpMonth(stats)
                    NpSlide.WALL -> NpWall(stats)
                    NpSlide.ARTIST -> NpTopArtist(stats, holder.isPlaying)
                    NpSlide.SONG -> NpTopSong(stats, holder.isPlaying)
                    NpSlide.RECEIPT -> NpReceipt(holder, stats, onClose)
                }
            }
        }
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp)) {
            NpSegments(slides.size, page) { progress }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (paused) "Ruka hua • double tap" else "MELODY RECAP",
                    color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, "Band karo", tint = Color.White)
                }
            }
        }
    }
}

// Upar ki patti: kitni slide ho gayi.
@Composable
private fun NpSegments(count: Int, page: Int, progress: () -> Float) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (i in 0 until count) {
            val fill = if (i < page) 1f else if (i == page) progress() else 0f
            Box(
                Modifier
                    .weight(1f)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.25f))
            ) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(fill).background(Color.White))
            }
        }
    }
}

@Composable
private fun NpGlow(colour: Color) {
    val t = rememberInfiniteTransition(label = "glow")
    val a by t.animateFloat(
        0f, 6.2831855f, infiniteRepeatable(tween(11000, easing = LinearEasing)), label = "glowAngle"
    )
    Canvas(Modifier.fillMaxSize()) {
        val c = Offset(size.width * (0.5f + 0.35f * cos(a)), size.height * (0.35f + 0.2f * sin(a)))
        drawRect(colour.copy(alpha = 0.35f))
        drawCircle(
            Brush.radialGradient(listOf(colour, Color.Transparent), c, size.height * 0.6f),
            size.height * 0.6f, c
        )
        drawRect(
            Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f)))
        )
    }
}

// Neeche se uchhal kar aane wali line.
@Composable
private fun NpRise(step: Int, content: @Composable () -> Unit) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(step * 350L)
        a.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow))
    }
    Box(
        Modifier.graphicsLayer {
            alpha = a.value.coerceIn(0f, 1f)
            translationY = (1f - a.value) * 90.dp.toPx()
        }
    ) { content() }
}

@Composable
private fun NpBig(text: String, size: Int, color: Color = Color.White) {
    Text(
        text, color = color, fontSize = size.sp, fontWeight = FontWeight.Black,
        lineHeight = (size * 1.08f).sp, textAlign = TextAlign.Center, letterSpacing = (-1).sp
    )
}

@Composable
private fun NpSmall(text: String) {
    Text(
        text, color = Color.White.copy(alpha = 0.8f), fontSize = 17.sp, textAlign = TextAlign.Center
    )
}

@Composable
private fun NpHello() {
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
        NpRise(1) { NpBig("Hey ${MelodyAccount.name.ifBlank { "dost" }}!", 34) }
        Spacer(Modifier.height(10.dp))
        NpRise(2) { NpSmall("Chalo tumhari music kahani dekhte hain") }
    }
}

@Composable
private fun NpTime(stats: NpStats) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        NpRise(0) { NpSmall("Tumne ab tak suna") }
        NpRise(1) { NpCount(stats.minutes.toInt(), 96) }
        NpRise(2) { NpBig("minute", 36) }
        Spacer(Modifier.height(24.dp))
        NpRise(3) { NpSmall("yaani ${stats.minutes / 60}h ${stats.minutes % 60}m aur ${stats.plays} plays") }
    }
}

@Composable
private fun NpDay(stats: NpStats) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        NpRise(0) { NpSmall("Tumhara sabse musical din") }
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
        NpRise(4) { NpSmall("is din ${stats.favDayPlays} plays hue") }
    }
}

@Composable
private fun NpMonth(stats: NpStats) {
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
                NpSmall("minute")
            }
        }
        Spacer(Modifier.height(24.dp))
        NpRise(2) {
            NpSmall("${stats.monthPlays} plays • tumhare total ka ${(share * 100).toInt()}%")
        }
    }
}

@Composable
private fun NpWall(stats: NpStats) {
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
        NpRise(2) { NpBig("Baar baar.\nLagataar.", 34) }
    }
}

@Composable
private fun NpTopArtist(stats: NpStats, playing: Boolean) {
    val artist = stats.topArtists.firstOrNull() ?: return
    val t = rememberInfiniteTransition(label = "artist")
    val spin by t.animateFloat(
        0f, 360f, infiniteRepeatable(tween(10000, easing = LinearEasing)), label = "artistSpin"
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        NpRise(0) { NpSmall("Tumhara #1 artist") }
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
private fun NpTopSong(stats: NpStats, playing: Boolean) {
    val top = stats.topSongs.firstOrNull() ?: return
    val spinIn = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        spinIn.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessVeryLow))
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        NpRise(0) { NpSmall("Aur tumhara top gaana hai...") }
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
        NpRise(4) { NpBig("${top.plays} baar", 36, NpMint) }
        Spacer(Modifier.height(12.dp))
        NpBars(playing, Color.White, Modifier.size(80.dp, 32.dp))
    }
}

@Composable
private fun NpReceipt(holder: PlayerHolder, stats: NpStats, onClose: () -> Unit) {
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
                    NpLine("TOP GAANE (tap = play)", "", true)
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
                    appendLine("Mera Melody Recap")
                    appendLine("${stats.minutes} minute, ${stats.plays} plays")
                    stats.topSongs.take(3).forEachIndexed { i, t ->
                        appendLine("${i + 1}. ${t.song.title} - ${t.song.artist}")
                    }
                }
                val send = Intent(Intent.ACTION_SEND)
                    .setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, text)
                context.startActivity(Intent.createChooser(send, "Share recap"))
            }
            NpButton("Ho gaya", true, onClose)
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
