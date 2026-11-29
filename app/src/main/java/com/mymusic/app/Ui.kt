package com.mymusic.app

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

val Bg = Color.Black
val CardBg = Color(0xFF17171B)
val Glass = Color(0xE6202026)
val Muted = Color(0xFF9A9AA8)
val Accent = Color(0xFF9B84FF)

const val INSTAGRAM_HANDLE = "_aman538"

fun fmt(ms: Long): String {
    val total = (ms / 1000).toInt()
    val s = total % 60
    return "${total / 60}:${if (s < 10) "0" else ""}$s"
}

@Composable
fun MelodyApp(holder: PlayerHolder, store: Store, granted: Boolean, onAllow: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    var showPlayer by remember { mutableStateOf(false) }
    var showStats by remember { mutableStateOf(false) }
    var showRecap by remember { mutableStateOf(false) }
    BackHandler(enabled = showPlayer) { showPlayer = false }
    BackHandler(enabled = showStats) { showStats = false }
    BackHandler(enabled = showRecap) { showRecap = false }

    LaunchedEffect(granted) {
        if (granted) holder.loadSongs()
    }
    LaunchedEffect(Unit) {
        while (true) {
            holder.tick()
            delay(250)
        }
    }

    Box(Modifier.fillMaxSize().background(Bg)) {
        if (!granted) {
            PermissionScreen(onAllow)
        } else {
            Crossfade(targetState = tab, animationSpec = tween(250), label = "tab") { t ->
                when (t) {
                    0 -> HomeV2(holder, store) { tab = 3 }
                    1 -> SearchScreen(holder)
                    2 -> LibraryScreen(holder, store)
                    else -> ProfileScreen(holder, store,.clickable { onStats() }  , { showRecap = true })
                }
            }
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                AnimatedVisibility(
                    visible = holder.current != null,
                    enter = slideInVertically(tween(380)) { it } + fadeIn(tween(380)),
                    exit = fadeOut(tween(200))
                ) {
                    Column {
                        MiniPlayer(holder) { showPlayer = true }
                        Spacer(Modifier.height(8.dp))
                    }
                }
                NavBar(tab) { tab = it }
            }
            AnimatedVisibility(
                visible = showStats,
                enter = fadeIn(tween(250)) + slideInVertically(tween(350)) { it / 8 },
                exit = fadeOut(tween(200))
            ) {
                StatsScreen(holder, store) { showStats = false }
            }
            AnimatedVisibility(
                visible = showRecap,
                enter = fadeIn(tween(300)),
                exit = fadeOut(tween(200))
            ) {
                RecapScreen(holder, store) { showRecap = false }
            }
            AnimatedVisibility(
                visible = showPlayer,
                enter = slideInVertically(tween(420, easing = FastOutSlowInEasing)) { it } +
                    fadeIn(tween(300)),
                exit = slideOutVertically(tween(320)) { it } + fadeOut(tween(250))
            ) {
                NowPlaying(holder, store) { showPlayer = false }
            }
        }
    }
}

@Composable
fun PermissionScreen(onAllow: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Melody needs access to your music to show your songs.",
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
                        Row(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                        .riseIn(300)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFF3B2A8F), Color(0xFF6C4DE0))))
                        .clickable(onClick = onRecap)
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Monthly recap", color = Color.White, fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Scratch your card to see this month",
                            color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp
                        )
                    }
                    Icon(
                        Icons.Rounded.KeyboardArrowRight, null,
                        tint = Color.White, modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
        Button(onClick = onAllow) { Text("Allow") }
    }
}

@Composable
fun rememberArt(song: Song?, px: Int): Bitmap? {
    val context = LocalContext.current.applicationContext
    val state = produceState<Bitmap?>(
        initialValue = song?.let { ArtCache.get(it, px) }, song?.id, px
    ) {
        value = if (song == null) null else ArtCache.load(context, song, px)
    }
    return state.value
}

@Composable
fun ArtImage(song: Song?, size: Dp, corner: Dp, modifier: Modifier = Modifier) {
    val px = with(LocalDensity.current) { size.roundToPx() }.coerceIn(96, 800)
    val bmp = rememberArt(song, px)
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(Brush.linearGradient(listOf(Color(0xFF2A2640), Color(0xFF14141A)))),
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                Icons.Rounded.MusicNote, null,
                tint = Muted, modifier = Modifier.size(size * 0.5f)
            )
        }
    }
}

@Composable
fun ScreenTitle(t: String) {
    Text(
        t, color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 6.dp)
    )
}

@Composable
fun SectionTitle(t: String) {
    Text(
        t, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 20.dp, top = 22.dp, bottom = 10.dp)
    )
}

@Composable
fun BigCard(song: Song, onClick: () -> Unit) {
    Column(Modifier.width(140.dp).clickable(onClick = onClick)) {
        ArtImage(song, 140.dp, 20.dp)
        Spacer(Modifier.height(8.dp))
        Text(
            song.title, color = Color.White, fontSize = 14.sp,
            fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        Text(
            song.artist, color = Muted, fontSize = 12.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SongRow(song: Song, rank: Int?, active: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(
        if (active) Color(0xFF23202F) else Color.Transparent, tween(300), label = "row"
    )
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (rank != null) {
            Text(
                "$rank", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.width(30.dp), textAlign = TextAlign.Center
            )
        }
        ArtImage(song, 52.dp, 10.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.title,
                color = if (active) Accent else Color.White,
                fontSize = 16.sp, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                song.artist, color = Muted, fontSize = 13.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SearchScreen(holder: PlayerHolder) {
    var q by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf<Mood?>(null) }
    BackHandler(enabled = mood != null) { mood = null }
    val songs = holder.songs
    val local = remember(q, songs) {
        if (q.isBlank()) emptyList()
        else songs.filter { it.title.contains(q, true) || it.artist.contains(q, true) }
    }
    var online by remember { mutableStateOf<List<Song>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    LaunchedEffect(q) {
        val query = q.trim()
        if (query.length < 2) {
            online = emptyList()
            loading = false
            return@LaunchedEffect
        }
        loading = true
        delay(350)
        online = Sources.search(query)
        loading = false
    }
    val currentId = holder.current?.id
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        ScreenTitle("Search")
        BasicTextField(
            value = q,
            onValueChange = { q = it },
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
            cursorBrush = SolidColor(Accent),
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardBg)
                .padding(16.dp),
            decorationBox = { inner ->
                Box {
                    if (q.isEmpty()) Text("Songs or artists", color = Muted, fontSize = 16.sp)
                    inner()
                }
            }
        )
        LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = 210.dp)) {
            if (q.isBlank()) {
                val m = mood
                if (m == null) {
                    item { SectionTitle("Moods & moments") }
                    itemsIndexed(MOODS.chunked(2)) { _, pair ->
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { x -> MoodTile(x, Modifier.weight(1f)) { mood = x } }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                } else {
                    val ms = moodSongs(m, songs)
                    item { SectionTitle(m.name) }
                    if (ms.isEmpty()) {
                        item {
                            Text(
                                "No songs on your phone match this mood yet.", color = Muted,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                            )
                        }
                    }
                    itemsIndexed(ms, key = { _, s -> "m${s.id}" }) { i, s ->
                        SongRow(s, null, currentId == s.id) { holder.playFrom(ms, i) }
                    }
                }
            }
            if (local.isNotEmpty()) {
                item { SectionTitle("On this phone") }
                itemsIndexed(local, key = { _, s -> "l${s.id}" }) { i, s ->
                    SongRow(s, null, currentId == s.id) { holder.playFrom(local, i) }
                }
            }
            if (online.isNotEmpty()) {
                item { SectionTitle("Online") }
                itemsIndexed(online, key = { _, s -> "o${s.id}" }) { i, s ->
                    SongRow(s, null, currentId == s.id) { holder.playFrom(online, i) }
                }
            }
            if (loading) {
                item {
                    Text(
                        "Searching...", color = Muted, fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                    )
                }
            } else if (q.trim().length >= 2 && local.isEmpty() && online.isEmpty()) {
                item {
                    Text(
                        "No results", color = Muted, fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                    )
                }
            }
        }
    }
}
