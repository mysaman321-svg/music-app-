package com.mymusic.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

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

// Taken from the play history: favourite artists and last played song ids.
private data class NhLog(
    val artists: List<String> = emptyList(),
    val history: List<Long> = emptyList()
)

private val LIVE_WORDS = Regex("\\b(live|unplugged)\\b", RegexOption.IGNORE_CASE)

@Composable
fun HomeV2(holder: PlayerHolder, store: Store, onProfile: () -> Unit) {
    val local = holder.songs
    val byId = remember(local, store.onlineSongs) { local.associateBy { it.id } + store.onlineSongs }
    val recentAll = store.recent.mapNotNull { byId[it] }
    val most = store.counts.entries
        .sortedByDescending { it.value }
        .mapNotNull { byId[it.key] }
        .take(12)
    val currentId = holder.current?.id

    val log by produceState(NhLog(), store.counts) {
        value = withContext(Dispatchers.IO) {
            val events = store.playLog()
            NhLog(
                artists = events
                    .groupingBy { it.artist.split(",", "&").first().trim() }
                    .eachCount()
                    .entries
                    .sortedByDescending { it.value }
                    .map { it.key }
                    .filter { it.isNotEmpty() && it != "Unknown artist" }
                    .take(5),
                history = events.asReversed().map { it.songId }.distinct().take(18)
            )
        }
    }
    val history = log.history.mapNotNull { byId[it] }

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

    // Songs for your favourite artists, plus their live versions.
    val artistSongs = remember { mutableStateMapOf<String, List<Song>>() }
    val liveSongs = remember { mutableStateMapOf<String, List<Song>>() }
    LaunchedEffect(log.artists) {
        for (name in log.artists) {
            if (name !in artistSongs) {
                val found = Sources.row("q", name, false)
                if (found.isNotEmpty()) artistSongs[name] = found
            }
        }
        for (name in log.artists.take(3)) {
            if (name !in liveSongs) {
                val found = Sources.search("$name live").filter {
                    LIVE_WORDS.containsMatchIn(it.title) && it.artist.contains(name, true)
                }
                if (found.isNotEmpty()) liveSongs[name] = found
            }
        }
    }
    val favourites = log.artists.filter { it in artistSongs }
    val heard = history.map { it.id }.toSet()
    fun unheard(name: String): List<Song> {
        val all = artistSongs[name].orEmpty()
        return all.filter { it.id !in heard }.ifEmpty { all }
    }
    val live = log.artists.flatMap { liveSongs[it].orEmpty() }.distinctBy { it.id }.take(8)
    val fresh = favourites.flatMap { unheard(it).drop(1).take(3) }.distinctBy { it.id }

    var rolling by remember { mutableStateOf(false) }

    // ---------- Top banner pages ----------
    val heroSong = recentAll.firstOrNull() ?: rows.firstOrNull()?.songs?.firstOrNull() ?: local.firstOrNull()
    val heroQueue = if (recentAll.isNotEmpty()) recentAll
    else if (rows.isNotEmpty()) rows[0].songs
    else local
    val covers = (most + recentAll + rows.flatMap { it.songs.take(3) }).distinctBy { it.id }.take(12)

    val pages = ArrayList<NhPage>()
    pages.add(
        NhPage(
            NhKind.ART, if (recentAll.isNotEmpty()) "Continue" else "Discover",
            heroSong?.title ?: "", "Play", heroSong
        ) {
            if (heroSong != null) holder.playFrom(heroQueue, heroQueue.indexOf(heroSong).coerceAtLeast(0))
        }
    )
    if (covers.size >= 4) {
        pages.add(
            NhPage(NhKind.WALL, "Your favourites in one tap", "Quick mix", "Start", covers.first(), covers) {
                holder.playFrom(covers.shuffled(), 0)
            }
        )
    }
    pages.add(
        NhPage(NhKind.ROLL, "Feeling lucky?", "Random plays", "Roll", covers.getOrNull(1), covers.take(3)) {
            rolling = true
        }
    )
    favourites.take(2).forEach { name ->
        val list = unheard(name)
        val first = list.firstOrNull()
        if (first != null) {
            pages.add(
                NhPage(NhKind.ART, "Because you listen to $name", first.title, "Play", first) {
                    holder.playFrom(list, 0)
                }
            )
        }
    }

    val listState = rememberLazyListState()
    val scrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 700 }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        LazyColumn(
            Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(bottom = 220.dp)
        ) {
            item(key = "hero") { NhCarousel(pages, onProfile) }

            if (recentAll.isNotEmpty()) {
                item(key = "recent") {
                    HomeHeader("Recently Played")
                    NhCoverRow(recentAll, holder)
                }
            }
            if (most.isNotEmpty()) {
                item(key = "most") {
                    HomeHeader("Most Played")
                    NhSongColumns(most, true, holder, store)
                }
            }
            val first = favourites.getOrNull(0)
            if (first != null) {
                item(key = "like") {
                    NhArtistHeader("More like", first, artistSongs[first]?.firstOrNull())
                    NhCoverRow(unheard(first), holder)
                }
            }
            if (history.isNotEmpty()) {
                item(key = "history") {
                    HomeHeader("History")
                    NhSongColumns(history, false, holder, store)
                }
            }
            val second = favourites.getOrNull(1)
            if (second != null) {
                item(key = "because") {
                    NhArtistHeader("Because you listen to", second, artistSongs[second]?.firstOrNull())
                    NhCoverRow(unheard(second), holder)
                }
            }
            if (live.isNotEmpty()) {
                item(key = "live") {
                    HomeHeader("Live Shows")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        itemsIndexed(live) { i, s -> NhWideCard(s) { holder.playFrom(live, i) } }
                    }
                }
            }
            if (fresh.isNotEmpty()) {
                item(key = "fresh") {
                    HomeHeader("More from your artists")
                    NhCoverRow(fresh, holder)
                }
            }
            if (favourites.isNotEmpty()) {
                item(key = "mixes") {
                    HomeHeader("Artist Mixes")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        itemsIndexed(favourites) { _, name ->
                            val list = artistSongs[name].orEmpty()
                            NhMixCard(name, list) { index -> holder.playFrom(list, index) }
                        }
                    }
                }
            }
            for (row in rows) {
                item(key = "row_${row.title}") {
                    HomeHeader(row.title)
                    NhCoverRow(row.songs, holder)
                }
            }
            if (loaded && rows.isEmpty()) {
                item(key = "offline") {
                    Text(
                        "Couldn't load online songs. Check your internet.",
                        color = Muted, fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                    )
                }
            }
            if (local.isNotEmpty()) {
                item(key = "phone") { HomeHeader("On this phone") }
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
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black, Color.Black.copy(alpha = 0.85f), Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Home", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                NhAvatar(onProfile)
            }
        }
    }

    if (rolling) {
        val pool = (rows.flatMap { it.songs } + recentAll + most + local).distinctBy { it.id }
        RandomRoll(holder, pool) { rolling = false }
    }
}
