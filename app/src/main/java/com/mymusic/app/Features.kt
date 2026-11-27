package com.mymusic.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

// Change this to your name; it shows in the recap.
const val USER_NAME = "Aman"
const val RECAP_MIN_SONGS = 10

fun artistOf(a: String): String = a.split(",", "&", ";").first().trim()

// ---------- swipe left/right to change song ----------
fun Modifier.swipeSong(holder: PlayerHolder, threshold: Float = 110f): Modifier = composed {
    var dx by remember { mutableFloatStateOf(0f) }
    this
        .offset { IntOffset((dx * 0.35f).roundToInt(), 0) }
        .pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragEnd = {
                    if (dx < -threshold) holder.next() else if (dx > threshold) holder.prev()
                    dx = 0f
                },
                onDragCancel = { dx = 0f }
            ) { _, amount -> dx += amount }
        }
}

// ---------- moods (matches words in titles/artists of songs on this phone) ----------
class Mood(val name: String, val hue: Float, val words: List<String>)

val MOODS = listOf(
    Mood("Chill", 210f, listOf("chill", "lofi", "slow", "calm", "easy", "relax", "sukoon", "raat")),
    Mood("Commute", 40f, listOf("drive", "road", "highway", "travel", "safar", "ride", "city")),
    Mood("Energize", 25f, listOf("energy", "fire", "power", "bass", "jump", "beast", "mood")),
    Mood("Feel good", 120f, listOf("happy", "good", "sunshine", "smile", "khushi", "dil")),
    Mood("Focus", 260f, listOf("focus", "study", "instrumental", "piano", "work")),
    Mood("Party", 300f, listOf("party", "dj", "club", "remix", "dance", "nacho", "bhangra")),
    Mood("Romance", 345f, listOf("love", "pyar", "ishq", "tum", "tera", "heart", "mohabbat")),
    Mood("Sad", 220f, listOf("sad", "alone", "tears", "dard", "bewafa", "judaa", "miss", "alvida", "broken")),
    Mood("Workout", 5f, listOf("gym", "run", "workout", "power", "beast", "fire"))
)

fun moodSongs(m: Mood, songs: List<Song>): List<Song> =
    songs.filter { s -> m.words.any { w -> s.title.contains(w, true) || s.artist.contains(w, true) } }

@Composable
fun MoodTile(m: Mood, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(72.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color.hsv(m.hue, 0.35f, 0.42f), Color.hsv(m.hue, 0.4f, 0.22f))
                )
            )
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Text(m.name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}

// ---------- library with filters + playlists ----------
@Composable
fun MChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text, color = if (selected) Color.Black else Color.White,
        fontSize = 14.sp, fontWeight = FontWeight.Medium,
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) Color.White else CardBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
fun NameField(value: String, hint: String, onChange: (String) -> Unit) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
        cursorBrush = SolidColor(Accent),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF26262C))
            .padding(14.dp),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) Text(hint, color = Muted, fontSize = 16.sp)
                inner()
            }
        }
    )
}

@Composable
fun NewPlaylistDialog(onCreate: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBg,
        title = { Text("New playlist", color = Color.White) },
        text = { NameField(name, "Playlist name") { name = it } },
        confirmButton = { TextButton(onClick = { onCreate(name) }) { Text("Create") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AddToPlaylistDialog(store: Store, song: Song, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBg,
        title = { Text("Add to playlist", color = Color.White) },
        text = {
            Column {
                store.playlists.forEach { (pn, ids) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { store.addToPlaylist(pn, song.id); onDismiss() }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(pn, color = Color.White, modifier = Modifier.weight(1f))
                        if (song.id in ids) Icon(Icons.Rounded.Check, null, tint = Accent)
                    }
                }
                Spacer(Modifier.height(10.dp))
                NameField(name, "New playlist") { name = it }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                store.createPlaylist(name)?.let { store.addToPlaylist(it, song.id) }
                onDismiss()
            }) { Text("Create & add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun LibraryScreen(holder: PlayerHolder, store: Store) {
    val byId = remember(holder.songs, store.onlineSongs) { holder.songs.associateBy { it.id } + store.onlineSongs }
    val currentId = holder.current?.id
    val filters = listOf("All", "Liked", "Playlists", "Local", "History")
    var filter by remember { mutableStateOf("All") }
    var open by remember { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(false) }
    BackHandler(enabled = open != null) { open = null }
    val list: List<Song> = when (filter) {
        "Liked" -> store.liked.mapNotNull { byId[it] }
        "Local" -> holder.songs
        "History" -> store.recent.mapNotNull { byId[it] }
        else -> (holder.songs + store.onlineSongs.values).distinctBy { it.id }
    }
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 210.dp)
    ) {
        item { ScreenTitle("Library") }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(filters) { _, f -> MChip(f, f == filter) { filter = f; open = null } }
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
        if (filter == "Playlists") {
            val name = open
            if (name == null) {
                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { creating = true }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = Accent)
                        Spacer(Modifier.width(12.dp))
                        Text("New playlist", color = Accent, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                itemsIndexed(store.playlists.entries.toList()) { _, e ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { open = e.key }
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(listOf(Color(0xFF6C4DE0), Color(0xFF3B2A8F)))),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Rounded.LibraryMusic, null, tint = Color.White) }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(e.key, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                            Text("${e.value.size} songs", color = Muted, fontSize = 13.sp)
                        }
                    }
                }
            } else {
                val songs = (store.playlists[name] ?: emptyList()).mapNotNull { byId[it] }
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(name, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            Text("${songs.size} songs", color = Muted, fontSize = 13.sp)
                        }
                        IconButton(onClick = { if (songs.isNotEmpty()) holder.playFrom(songs, 0) }) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                        IconButton(onClick = { store.deletePlaylist(name); open = null }) {
                            Icon(Icons.Rounded.Delete, null, tint = Muted)
                        }
                    }
                }
                itemsIndexed(songs, key = { _, s -> "p${s.id}" }) { i, s ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            SongRow(s, null, currentId == s.id) { holder.playFrom(songs, i) }
                        }
                        IconButton(onClick = { store.removeFromPlaylist(name, s.id) }) {
                            Icon(Icons.Rounded.Close, null, tint = Muted)
                        }
                    }
                }
            }
        } else {
            if (list.isEmpty()) {
                item {
                    Text(
                        "Nothing here yet.", color = Muted,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                    )
                }
            }
            itemsIndexed(list, key = { _, s -> "l${s.id}" }) { i, s ->
                SongRow(s, null, currentId == s.id) { holder.playFrom(list, i) }
            }
        }
    }
    if (creating) {
        NewPlaylistDialog(
            onCreate = { store.createPlaylist(it); creating = false },
            onDismiss = { creating = false }
        )
    }
}

// ---------- stats ----------
@Composable
fun StatsScreen(holder: PlayerHolder, store: Store, onClose: () -> Unit) {
    val byId = remember(holder.songs, store.onlineSongs) { holder.songs.associateBy { it.id } + store.onlineSongs }
    val log = remember { store.playLog() }
    val h = store.seconds / 3600
    val m = (store.seconds % 3600) / 60
    val topArtists = remember(log) {
        log.groupingBy { artistOf(it.artist) }.eachCount().entries.sortedByDescending { it.value }.take(5)
    }
    val topSongs = store.counts.entries.sortedByDescending { it.value }
        .mapNotNull { e -> byId[e.key]?.let { it to e.value } }.take(5)
    val days = remember(store.daySeconds) {
        val keyF = SimpleDateFormat("yyyyMMdd", Locale.US)
        val lblF = SimpleDateFormat("EEE", Locale.getDefault())
        (6 downTo 0).map { i ->
            val c = Calendar.getInstance()
            c.add(Calendar.DAY_OF_YEAR, -i)
            lblF.format(c.time).take(3) to (store.daySeconds[keyF.format(c.time)] ?: 0L)
        }
    }
    val mx = maxOf(1L, days.maxOf { it.second })
    Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) {}) {
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 40.dp)
        ) {
            item {
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
                    Text("Stats", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
                StatCard(Modifier.fillMaxWidth(), if (h > 0) "${h}h ${m}m" else "${m}m", "Total listening time")
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(Modifier.weight(1f), "${store.counts.values.sum()}", "Songs played")
                    StatCard(Modifier.weight(1f), "${store.counts.size}", "Different songs")
                }
                Spacer(Modifier.height(22.dp))
                Text("Last 7 days", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(20.dp)).background(CardBg).padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    days.forEach { (label, secs) ->
                        val f by animateFloatAsState(secs.toFloat() / mx, tween(700), label = "bar")
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(maxOf(4f, 90f * f).dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Accent)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(label, color = Muted, fontSize = 11.sp)
                        }
                    }
                }
                if (topArtists.isNotEmpty()) {
                    Spacer(Modifier.height(22.dp))
                    Text("Top artists", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    topArtists.forEachIndexed { i, e -> StatLine(i + 1, e.key, "${e.value} plays") }
                }
                if (topSongs.isNotEmpty()) {
                    Spacer(Modifier.height(22.dp))
                    Text("Top songs", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    topSongs.forEachIndexed { i, p -> StatLine(i + 1, p.first.title, "${p.second} plays") }
                }
            }
        }
    }
}

@Composable
fun StatLine(rank: Int, name: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("$rank", color = Muted, modifier = Modifier.width(28.dp))
        Text(name, color = Color.White, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, color = Muted, fontSize = 13.sp)
    }
}

// ---------- monthly recap: scratch card + stories ----------
class RecapData(
    val monthName: String, val joined: String, val totalMins: Int, val pct: Int,
    val dayName: String, val dayMins: Int,
    val topArtist: String, val topArtistPlays: Int, val topArtistSong: Song?,
    val topSong: Song?, val topSongTitle: String, val topSongArtist: String, val topSongPlays: Int,
    val artists: List<Pair<String, Int>>, val songs: List<Pair<String, Int>>,
    val plays: Int, val distinct: Int, val need: Int, val code: String
)

fun buildRecap(holder: PlayerHolder, store: Store): RecapData {
    val byId = holder.songs.associateBy { it.id } + store.onlineSongs
    val now = Calendar.getInstance()
    val start = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val log = store.playLog().filter { it.ts >= start }
    val distinct = log.map { it.songId }.toSet().size
    val need = maxOf(0, RECAP_MIN_SONGS - distinct)
    val artists = log.groupingBy { artistOf(it.artist) }.eachCount().entries
        .sortedByDescending { it.value }.map { it.key to it.value }
    val songs = log.groupingBy { it.songId }.eachCount().entries.sortedByDescending { it.value }
    val topEv = songs.firstOrNull()?.let { e -> log.last { it.songId == e.key } }
    val topArtist = artists.firstOrNull()
    val prefix = SimpleDateFormat("yyyyMM", Locale.US).format(Date())
    val keyF = SimpleDateFormat("yyyyMMdd", Locale.US)
    val perDay = HashMap<Int, Long>()
    for ((k, v) in store.daySeconds) {
        if (!k.startsWith(prefix)) continue
        val d = (try { keyF.parse(k) } catch (e: Exception) { null }) ?: continue
        val w = Calendar.getInstance().apply { time = d }.get(Calendar.DAY_OF_WEEK)
        perDay[w] = (perDay[w] ?: 0L) + v
    }
    val best = perDay.maxByOrNull { it.value }
    val dow = best?.key ?: 1
    val names = listO
