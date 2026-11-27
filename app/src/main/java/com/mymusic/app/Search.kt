package com.mymusic.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val SearchField = Color(0xFF1A1A1F)

private fun norm(s: String): String =
    s.lowercase()
        .replace(Regex("\\(.*?\\)|\\[.*?\\]"), " ")
        .replace(Regex("[^\\p{L}\\p{N} ]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

private fun primaryArtist(a: String): String = a.split(",", "&").first().trim()

private fun dedupe(list: List<Song>): List<Song> {
    val seen = HashSet<String>()
    val out = ArrayList<Song>()
    for (s in list) {
        val key = norm(s.title.substringBefore(" - ")) + "|" + norm(primaryArtist(s.artist))
        if (seen.add(key)) out.add(s)
    }
    return out
}

private fun matchScore(s: Song, q: String): Int {
    val t = norm(s.title)
    val a = norm(s.artist)
    val nq = norm(q)
    if (nq.isEmpty()) return 0
    var sc = 0
    if (t == nq) sc += 6 else if (t.startsWith(nq)) sc += 4 else if (t.contains(nq)) sc += 2
    if (a.contains(nq)) sc += 1
    return sc
}

@Composable
fun SearchV2(holder: PlayerHolder, store: Store, onProfile: () -> Unit) {
    var q by remember { mutableStateOf("") }
    var filter by remember { mutableIntStateOf(0) }
    var online by remember { mutableStateOf<List<Song>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }

    LaunchedEffect(q) {
        val t = q.trim()
        if (t.length < 2) {
            online = emptyList()
            loading = false
            return@LaunchedEffect
        }
        loading = true
        delay(350)
        online = Sources.search(t)
        loading = false
    }

    val local = remember(q, holder.songs) {
        val t = q.trim()
        if (t.isEmpty()) emptyList()
        else holder.songs.filter { it.title.contains(t, true) || it.artist.contains(t, true) }
    }
    val all = remember(local, online) { dedupe(local + online) }
    val top = remember(all, q) { all.maxByOrNull { matchScore(it, q) } }
    val artists = remember(all) {
        all.groupBy { primaryArtist(it.artist) }.entries
            .sortedByDescending { it.value.size }
            .take(10)
    }
    val currentId = holder.current?.id

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(bottom = 240.dp)
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Search", color = Color.White, fontSize = 40.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = (-1).sp
                    )
                    Spacer(Modifier.weight(1f))
                    Box(
                        Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF4B2BB8))
                            .clickable(onClick = onProfile),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Person, null, tint = Color.White, modifier = Modifier.size(26.dp))
                    }
                }
            }
            item {
                Row(
                    Modifier
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(30.dp))
                        .background(SearchField)
                        .padding(horizontal = 20.dp, vertical = 17.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (q.isNotEmpty()) {
                        Icon(
                            Icons.Rounded.ArrowBack, null,
                            tint = Muted,
                            modifier = Modifier.size(24.dp).clickable { q = "" }
                        )
                        Spacer(Modifier.width(14.dp))
                    }
                    BasicTextField(
                        value = q,
                        onValueChange = { q = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium),
                        cursorBrush = SolidColor(Accent),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            Box {
                                if (q.isEmpty()) {
                                    Text("Songs, artists...", color = Muted, fontSize = 20.sp)
                                }
                                inner()
                            }
                        }
                    )
                }
            }
            item {
                Row(
                    Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf("All", "Songs", "Artists").forEachIndexed { i, label ->
                        SearchChip(label, filter == i) { filter = i }
                    }
                }
            }
            if (q.isBlank()) {
                item {
                    Text(
                        "Gaane ya artist ka naam likho.", color = Muted, fontSize = 16.sp,
                        modifier = Modifier.padding(start = 20.dp, top = 28.dp)
                    )
                }
            } else if (all.isEmpty()) {
                item {
                    Text(
                        if (loading) "Searching..." else "Kuch nahi mila.",
                        color = Muted, fontSize = 16.sp,
                        modifier = Modifier.padding(start = 20.dp, top = 28.dp)
                    )
                }
            } else {
                if (filter == 0 && top != null) {
                    item { SearchHeading("Top Results") }
                    item {
                        TopResultCard(top, currentId == top.id && holder.isPlaying) {
                            if (currentId == top.id) holder.toggle()
                            else holder.playFrom(all, all.indexOf(top).coerceAtLeast(0))
                        }
                    }
                }
                if (filter != 2) {
                    item { SearchHeading("Songs") }
                    itemsIndexed(all, key = { _, s -> s.id }) { i, s ->
                        SearchResultRow(
                            song = s,
                            active = currentId == s.id,
                            liked = s.id in store.liked,
                            onLike = { store.toggleLike(s.id) },
                            onClick = { holder.playFrom(all, i) }
                        )
                    }
                }
                if (filter != 1 && artists.isNotEmpty()) {
                    item { SearchHeading("Artists") }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            itemsIndexed(artists) { _, e ->
                                Column(
                                    Modifier.width(100.dp).clickable { holder.playFrom(e.value, 0) },
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    ArtImage(e.value.first(), 100.dp, 50.dp)
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        e.key, color = Color.White, fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium, maxLines = 2,
                                        overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(220.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
        )
    }
}

@Composable
private fun SearchChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(CircleShape)
            .background(if (selected) Color.White else SearchField)
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 13.dp)
    ) {
        Text(
            label,
            color = if (selected) Color.Black else Color.White,
            fontSize = 18.sp, fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SearchHeading(t: String) {
    Text(
        t, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 30.dp, bottom = 14.dp)
    )
}

@Composable
private fun TopResultCard(song: Song, playing: Boolean, onPlay: () -> Unit) {
    val bmp = rememberArt(song, 300)
    val tint = remember(bmp) { bmp?.let { dominantColor(it) } ?: Color(0xFF2A2640) }
    Box(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(Brush.verticalGradient(listOf(tint.copy(alpha = 0.55f), Color(0xFF0E0E12))))
    ) {
        Column(Modifier.padding(20.dp)) {
            ArtImage(song, 150.dp, 20.dp)
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        song.title, color = Color.White, fontSize = 28.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "Song \u2022 by ${song.artist} \u2022 ${fmt(song.durationMs)}",
                        color = Color.White.copy(alpha = 0.65f), fontSize = 16.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(12.dp))
                Box(
                    Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(onClick = onPlay),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null,
                        tint = Color.Black, modifier = Modifier.size(38.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    song: Song,
    active: Boolean,
    liked: Boolean,
    onLike: () -> Unit,
    onClick: () -> Unit
) {
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArtImage(song, 58.dp, 12.dp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    song.title,
                    color = if (active) Accent else Color.White,
                    fontSize = 19.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    song.artist, color = Muted, fontSize = 15.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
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
        Box(
            Modifier
                .padding(start = 94.dp, end = 20.dp)
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.06f))
        )
    }
}
