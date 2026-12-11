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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

class DiscoverRow(val title: String, val songs: List<Song>)

private class RowDef(
    val title: String,
    val order: String,
    val tags: String? = null,
    val fuzzy: Boolean = false
)

private val HOME_ROWS = listOf(
    RowDef("Popular this week", "popularity_week"),
    RowDef("All time hits", "popularity_total"),
    RowDef("New releases", "releasedate"),
    RowDef("Desi vibes", "popularity_month", "indian+hindi+bollywood", true),
    RowDef("Hip-Hop", "popularity_month", "hiphop"),
    RowDef("Lofi", "popularity_month", "lofi"),
    RowDef("Chill", "popularity_month", "chillout"),
    RowDef("Electronic", "popularity_month", "electronic"),
    RowDef("Pop", "popularity_month", "pop"),
    RowDef("Rock", "popularity_month", "rock"),
    RowDef("Indie", "popularity_month", "indie"),
    RowDef("Romantic", "popularity_month", "romantic+love", true),
    RowDef("Workout", "popularity_month", "energetic+workout", true),
    RowDef("Audius Trending", "popularity_week", "audius:"),
    RowDef("Hindi on Audius", "popularity_week", "audius-search:hindi"),
    RowDef("Punjabi on Audius", "popularity_week", "audius-search:punjabi"),
    RowDef("Hip-Hop on Audius", "popularity_month", "audius:Hip-Hop/Rap"),
    RowDef("Electronic on Audius", "popularity_month", "audius:Electronic"),
    RowDef("Lo-Fi on Audius", "popularity_month", "audius:Lo-Fi"),
    RowDef("Pop on Audius", "popularity_month", "audius:Pop")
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
                        "Online songs load nahi hue. Internet check karo.",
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
                    listOf(Color.Black.copy(alpha = 0.25f), Color.Transparent, DS.Ink)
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
            MelodyLogo(44.dp)
            Spacer(Modifier.weight(1f))
            KeyButton(Icons.Rounded.Person, size = 44.dp, face = DS.Acid, edge = DS.AcidEdge) { onProfile() }
        }
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = 24.dp, end = 24.dp, bottom = 26.dp)
        ) {
            Box(Modifier.background(DS.Acid).padding(horizontal = 8.dp, vertical = 3.dp)) {
                MonoLabel(label, DS.Ink, 11)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                song?.title ?: "",
                color = DS.Paper, fontSize = 36.sp, fontWeight = FontWeight.Black,
                lineHeight = 38.sp, letterSpacing = (-1).sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier
                    .tactile(3f, onPlay)
                    .slab(radius = 14.dp, fill = DS.Acid, border = DS.Ink, shadow = DS.Paper, offset = 4.dp)
                    .padding(horizontal = 22.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.PlayArrow, null, tint = DS.Ink, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(6.dp))
                Text("PLAY", color = DS.Ink, fontSize = 18.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            }
        }
    }
}

@Composable
fun HomeHeader(title: String) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 30.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(12.dp).background(DS.Acid))
        Spacer(Modifier.width(10.dp))
        Text(
            title.uppercase(), color = DS.Paper, fontSize = 20.sp,
            fontWeight = FontWeight.Black, letterSpacing = (-0.3).sp
        )
        Spacer(Modifier.width(12.dp))
        Box(Modifier.weight(1f).height(2.dp).background(DS.Paper.copy(alpha = 0.22f)))
        Spacer(Modifier.width(8.dp))
        Icon(
            Icons.Rounded.KeyboardArrowRight, null,
            tint = Muted, modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun CoverCard(song: Song, size: Dp, onClick: () -> Unit) {
    val colors = listOf(DS.Acid, DS.Violet, DS.Pink)
    val sh = colors[(song.id.hashCode() and 0x7fffffff) % 3]
    Column(Modifier.width(size).tactile(4f, onClick)) {
        Box(Modifier.slab(radius = 18.dp, shadow = sh, offset = 5.dp)) {
            ArtImage(song, size - 5.dp, 0.dp)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            song.title, color = DS.Paper, fontSize = 16.sp,
            fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        MonoLabel(song.artist, Muted, 10)
    }
}

@Composable
fun RankRow(rank: Int, song: Song, liked: Boolean, onLike: () -> Unit, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .tactile(3f, onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "%02d".format(rank), color = DS.Acid, fontSize = 20.sp, fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace, modifier = Modifier.width(38.dp)
        )
        Box(Modifier.slab(radius = 12.dp, shadow = Color.Black, offset = 3.dp)) {
            ArtImage(song, 57.dp, 0.dp)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.title, color = DS.Paper, fontSize = 17.sp,
                fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            MonoLabel(song.artist, Muted, 10)
        }
        HeartKey(liked, onLike)
    }
}
