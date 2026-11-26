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
    BackHandler(enabled = showPlayer) { showPlayer = false }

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
                    0 -> HomeScreen(holder, store)
                    1 -> SearchScreen(holder)
                    2 -> LibraryScreen(holder, store)
                    else -> ProfileScreen(holder, store)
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
fun HomeScreen(holder: PlayerHolder, store: Store) {
    val songs = holder.songs
    val byId = remember(songs) { songs.associateBy { it.id } }
    val recent = store.recent.mapNotNull { byId[it] }
    val most = store.counts.entries
        .sortedByDescending { it.value }
        .mapNotNull { byId[it.key] }
        .take(6)
    val currentId = holder.current?.id

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 210.dp)
    ) {
        item { ScreenTitle("Home") }
        if (recent.isNotEmpty()) {
            item { SectionTitle("Recently Played") }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    itemsIndexed(recent) { i, s -> BigCard(s) { holder.playFrom(recent, i) } }
                }
            }
        }
        if (most.isNotEmpty()) {
            item { SectionTitle("Most Played") }
            itemsIndexed(most) { i, s ->
                SongRow(s, i + 1, currentId == s.id) { holder.playFrom(most, i) }
            }
        }
        item { SectionTitle("All Songs") }
        if (songs.isEmpty()) {
            item {
                Text(
                    "No songs found on this phone.", color = Muted,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }
        itemsIndexed(songs, key = { _, s -> s.id }) { i, s ->
            SongRow(s, null, currentId == s.id) { holder.playFrom(songs, i) }
        }
    }
}

@Composable
fun SearchScreen(holder: PlayerHolder) {
    var q by remember { mutableStateOf("") }
    val songs = holder.songs
    val results = remember(q, songs) {
        if (q.isBlank()) emptyList()
        else songs.filter { it.title.contains(q, true) || it.artist.contains(q, true) }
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
            itemsIndexed(results, key = { _, s -> s.id }) { i, s ->
                SongRow(s, null, currentId == s.id) { holder.playFrom(results, i) }
            }
        }
    }
}

@Composable
fun LibraryScreen(holder: PlayerHolder, store: Store) {
    val liked = holder.songs.filter { it.id in store.liked }
    val currentId = holder.current?.id
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 210.dp)
    ) {
        item { ScreenTitle("Library") }
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { if (liked.isNotEmpty()) holder.playFrom(liked, 0) }
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(110.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(listOf(Color(0xFFB59A62), Color(0xFF6B5B3A)))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Favorite, null,
                        tint = Color.White, modifier = Modifier.size(48.dp)
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text("Liked songs", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("${liked.size} songs", color = Muted, fontSize = 14.sp)
                }
            }
        }
        if (liked.isEmpty()) {
            item {
                Text(
                    "Tap the heart on the player to like a song.", color = Muted,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }
        itemsIndexed(liked, key = { _, s -> s.id }) { i, s ->
            SongRow(s, null, currentId == s.id) { holder.playFrom(liked, i) }
        }
    }
}

@Composable
fun StatCard(modifier: Modifier, big: String, label: String) {
    Column(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(CardBg)
            .padding(18.dp)
    ) {
        Text(big, color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(label, color = Muted, fontSize = 13.sp)
    }
}

@Composable
fun ProfileScreen(holder: PlayerHolder, store: Store) {
    val ctx = LocalContext.current
    val h = store.seconds / 3600
    val m = (store.seconds % 3600) / 60
    val listening = if (h > 0) "${h}h ${m}m" else "${m}m"
    val totalPlays = store.counts.values.sum()

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 210.dp)
    ) {
        item {
            Text(
                "Hello again!", color = Color.White, fontSize = 30.sp,
                fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 18.dp)
            )
            Text("Melody", color = Muted, fontSize = 15.sp)
            Spacer(Modifier.height(18.dp))
            StatCard(Modifier.fillMaxWidth(), listening, "Total listening time")
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(Modifier.weight(1f), "$totalPlays", "Songs played")
                StatCard(Modifier.weight(1f), "${holder.songs.size}", "Songs on phone")
            }
            Spacer(Modifier.height(26.dp))
            Text("Socials", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF833AB4), Color(0xFFFD1D1D), Color(0xFFFCB045))
                        )
                    )
                    .clickable {
                        ctx.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://instagram.com/$INSTAGRAM_HANDLE")
                            )
                        )
                    }
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Instagram", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("@$INSTAGRAM_HANDLE", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
                }
                Icon(
                    Icons.Rounded.KeyboardArrowRight, null,
                    tint = Color.White, modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(26.dp))
            Text("About", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(CardBg)
                    .padding(18.dp)
            ) {
                Text("Melody 1.0", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text("Made by @$INSTAGRAM_HANDLE", color = Muted, fontSize = 14.sp)
            }
        }
    }
}

@Composable
fun MiniPlayer(holder: PlayerHolder, onOpen: () -> Unit) {
    val s = holder.current ?: return
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Glass)
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape)
            .clickable(onClick = onOpen)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArtImage(s, 46.dp, 12.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                s.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                s.artist, color = Muted, fontSize = 12.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = { holder.toggle() }) {
            Icon(
                if (holder.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null,
                tint = Color.White, modifier = Modifier.size(32.dp)
            )
        }
        IconButton(onClick = { holder.next() }) {
            Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(30.dp))
        }
    }
}

@Composable
fun NavBar(selected: Int, onSelect: (Int) -> Unit) {
    val icons = listOf(
        Icons.Rounded.Home, Icons.Rounded.Search, Icons.Rounded.LibraryMusic, Icons.Rounded.Person
    )
    val shape = RoundedCornerShape(30.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Glass)
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        icons.forEachIndexed { i, icon ->
            val sel = i == selected
            val bg by animateColorAsState(
                if (sel) Color.White.copy(alpha = 0.14f) else Color.Transparent,
                tween(250), label = "nav"
            )
            Box(
                Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(Roun
