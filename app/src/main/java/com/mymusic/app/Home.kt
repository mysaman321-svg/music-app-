package com.mymusic.app

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

private val HOME_ROWS = listOf(
            RowDef("English hits", "q", "english hits", true),
    RowDef("Ed Sheeran", "q", "ed sheeran"),
    RowDef("The Weeknd", "q", "the weeknd"),
    RowDef("Taylor Swift", "q", "taylor swift"),
    RowDef("Justin Bieber", "q", "justin bieber"),
    RowDef("Dua Lipa", "q", "dua lipa"),
    RowDef("Billie Eilish", "q", "billie eilish"),
    RowDef("Imagine Dragons", "q", "imagine dragons"),
    RowDef("Eminem", "q", "eminem"),
    RowDef("Coldplay", "q", "coldplay"),
    RowDef("English chill", "q", "english chill songs", true),
    RowDef("Pop", "q", "english pop", true),
    RowDef("Hip-Hop", "q", "hip hop", true),
    RowDef("Bollywood hits", "q", "bollywood hits", true),
    RowDef("Punjabi hits", "q", "punjabi hits", true)
)
class DiscoverRow(val title: String, val songs: List<Song>)

private class RowDef(
    val title: String,
    val order: String,
    val tags: String? = null,
    val fuzzy: Boolean = false
)

@Composable
fun HomeV2(holder: PlayerHolder, store: Store, onProfile: () -> Unit) {
    val local = holder.songs
    val byId = remember(local, store.onlineSongs) { local.associateBy { it.id } + store.onlineSongs }
    val recentAll = store.recent.mapNotNull { byId[it] }
    val most = store.counts.entries
        .sortedByDescending { it.value }
        .mapNotNull { byId[it.key] }
        .take(9)
    val currentId = holder.current?.id

    val got = remember { mutableStateMapOf<Int, DiscoverRow>() }
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val gate = Semaphore(4)
        coroutineScope {
            HOME_ROWS.forEachIndexed { idx, d ->
                launch {
                    val songs = gate.withPermit {
                        Sources.row(d.order, d.tags, d.fuzzy)
                    }
                    if (songs.isNotEmpty()) got[idx] = DiscoverRow(d.title, songs)
                }
            }
        }
        loaded = true
    }
    val rows = got.entries.sortedBy { it.key }.map { it.value }

    val heroSong = recentAll.firstOrNull() ?: rows.firstOrNull()?.songs?.firstOrNull() ?: local.firstOrNull()
    val heroQueue = if (recentAll.isNotEmpty()) recentAll
    else if (rows.isNotEmpty()) rows[0].songs
    else local
    val heroLabel = if (recentAll.isNotEmpty()) "Continue" else "Discover"

    val listState = rememberLazyListState()
    val scrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 700 }
    }
    val pageW = LocalConfiguration.current.screenWidthDp.dp - 56.dp

    // Random Roll: picks from online rows, history and songs on the phone.
    var rolling by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(bottom = 220.dp)
        ) {
            item {
                Hero(heroSong, heroLabel, onProfile) {
                    if (heroSong != null) holder.playFrom(heroQueue, heroQueue.indexOf(heroSong).coerceAtLeast(0))
                }
            }
            item {
                RandomRollCard(Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp)) {
                    rolling = true
                }
            }
            if (recentAll.isNotEmpty()) {
                item { HomeHeader("Recently Played") }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        itemsIndexed(recentAll) { i, s ->
                            CoverCard(s, 160.dp) { holder.playFrom(recentAll, i) }
                        }
                    }
                }
            }
            if (most.isNotEmpty()) {
                item { HomeHeader("Most Played") }
                item {
                    val pages = most.chunked(3)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        itemsIndexed(pages) { p, page ->
                            Column(Modifier.width(pageW)) {
                                page.forEachIndexed { i, s ->
                                    RankRow(
                                        rank = p * 3 + i + 1,
                                        song = s,
                                        liked = s.id in store.liked,
                                        onLike = { store.toggleLike(s.id) },
                                        onClick = { holder.playFrom(most, p * 3 + i) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            for (row in rows) {
                item { HomeHeader(row.title) }
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        itemsIndexed(row.songs) { i, s ->
                            CoverCard(s, 150.dp) { holder.playFrom(row.songs, i) }
                        }
                    }
                }
            }
            if (loaded && rows.isEmpty()) {
                item {
                    Text(
                        "Couldn't load online songs. Check your internet.",
                        color = Muted, fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                    )
                }
            }
            if (local.isNotEmpty()) {
                item { HomeHeader("On this phone") }
                itemsIndexed(local, key = { _, s -> s.id }) { i, s ->
                    SongRow(s, null, currentId == s.id) { holder.playFrom(local, i) }
                }
            }
        }
        AnimatedVisibility(
            visible = scrolled,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopStart)
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Black, Color.Transparent)))
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp)
            ) {
                Text("Home", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (rolling) {
        val pool = (rows.flatMap { it.songs } + recentAll + most + local).distinctBy { it.id }
        RandomRoll(holder, pool) { rolling = false }
    }
}

@Composable
fun Hero(song: Song?, label: String, onProfile: () -> Unit, onPlay: () -> Unit) {
    val bmp = rememberArt(song, 400)
    val tint = remember(bmp) { bmp?.let { dominantColor(it) } ?: Color(0xFF1B1B26) }
    val tiny = remember(bmp) {
        bmp?.let { Bitmap.createScaledBitmap(it, 24, 24, true).asImageBitmap() }
    }
    Box(Modifier.fillMaxWidth().height(440.dp)) {
        Box(Modifier.fillMaxSize().background(tint.copy(alpha = 0.6f)))
        if (tiny != null) {
            Image(
                bitmap = tiny,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.High,
                alpha = 0.85f,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.25f), Color.Transparent, Color.Black)
                )
            )
        )
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.Album, null,
                tint = Color.White, modifier = Modifier.size(40.dp)
            )
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF4B2BB8))
                    .clickable(onClick = onProfile),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Person, null, tint = Color.White, modifier = Modifier.size(26.dp))
            }
        }
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = 24.dp, end = 24.dp, bottom = 26.dp)
        ) {
            Text(label, color = Color.White.copy(alpha = 0.8f), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text(
                song?.title ?: "",
                color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold,
                lineHeight = 36.sp, letterSpacing = (-0.5).sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f))
                    .clickable(onClick = onPlay)
                    .padding(horizontal = 22.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(6.dp))
                Text("Play", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun HomeHeader(title: String) {
    Row(
        Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title, color = Color.White, fontSize = 24.sp,
            fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp
        )
        Spacer(Modifier.width(6.dp))
        Icon(
            Icons.Rounded.KeyboardArrowRight, null,
            tint = Muted, modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
fun CoverCard(song: Song, size: Dp, onClick: () -> Unit) {
    Column(Modifier.width(size).clickable(onClick = onClick)) {
        ArtImage(song, size, 28.dp)
        Spacer(Modifier.height(10.dp))
        Text(
            song.title, color = Color.White, fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        Text(
            song.artist, color = Muted, fontSize = 14.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun RankRow(rank: Int, song: Song, liked: Boolean, onLike: () -> Unit, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "$rank", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.width(34.dp)
        )
        ArtImage(song, 60.dp, 14.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.title, color = Color.White, fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                song.artist, color = Muted, fontSize = 14.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
                .clickable(onClick = onLike),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null,
                tint = if (liked) Color(0xFFFF5C8A) else Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
