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
       val names = listOf(
        "Sunday", "Monday", "Tuesday",
        "Wednesday", "Thursday",
        "Friday", "Saturday"
    )
    val dayName = names[dow - 1]
    val uid = (store.joinedAt % 100000000L).toString().padStart(8, '0')
    val ok = need == 0
    return RecapData(
        monthName = SimpleDateFormat("MMMM", Locale.ENGLISH).format(Date()),
        joined = SimpleDateFormat("dd-MMM-yyyy", Locale.ENGLISH).format(Date(store.joinedAt)),
        totalMins = (store.seconds / 60).toInt(),
        pct = now.get(Calendar.DAY_OF_MONTH) * 100 / now.getActualMaximum(Calendar.DAY_OF_MONTH),
        dayName = dayName, dayMins = ((best?.value ?: 0L) / 60).toInt(),
        topArtist = topArtist?.first ?: "-", topArtistPlays = topArtist?.second ?: 0,
        topArtistSong = topArtist?.let { a -> log.lastOrNull { artistOf(it.artist) == a.first }?.let { byId[it.songId] } },
        topSong = topEv?.let { byId[it.songId] }, topSongTitle = topEv?.title ?: "-",
        topSongArtist = topEv?.artist ?: "-", topSongPlays = songs.firstOrNull()?.value ?: 0,
        artists = artists,
        songs = songs.mapNotNull { e -> log.lastOrNull { it.songId == e.key }?.let { it.title to e.value } },
        plays = log.size, distinct = distinct, need = need,
        code = if (ok) "NFY" + SimpleDateFormat("yyyy-MM", Locale.US).format(Date()) + " " + uid else "NFY-NOTYET $uid"
    )
}

@Composable
fun RecapScreen(holder: PlayerHolder, store: Store, onClose: () -> Unit) {
    val d = remember { buildRecap(holder, store) }
    var stories by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) {}) {
        if (stories) Stories(d, onClose) else ScratchStage(d, onClose) { stories = true }
    }
}

@Composable
fun ScratchLayer(modifier: Modifier, onRevealed: () -> Unit) {
    var pts by remember { mutableStateOf(listOf<Offset>()) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    var hit by remember { mutableStateOf(setOf<Int>()) }
    var done by remember { mutableStateOf(false) }
    Canvas(
        modifier
            .onSizeChanged { size = it }
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val p = change.position
                    if (pts.isEmpty() || (pts.last() - p).getDistance() > 10f) {
                        pts = pts + p
                        hit = hit + ((p.x / 60).toInt() * 1000 + (p.y / 60).toInt())
                    }
                }
            }
    ) {
        drawRect(Brush.linearGradient(listOf(Color(0xFFE8E8EE), Color(0xFF9A9AA6), Color(0xFFD9D9E0))))
        for (p in pts) drawCircle(Color.Transparent, radius = 44f, center = p, blendMode = BlendMode.Clear)
    }
    val total = maxOf(1, (size.width / 60) * (size.height / 60))
    LaunchedEffect(hit.size) {
        if (!done && hit.size > total * 0.3f) {
            done = true
            onRevealed()
        }
    }
}

@Composable
fun Barcode(code: String, modifier: Modifier, color: Color) {
    Canvas(modifier) {
        val rnd = java.util.Random(code.hashCode().toLong())
        var x = 0f
        var bar = true
        while (x < size.width) {
            val w = (1 + rnd.nextInt(4)) * 2.5f
            if (bar) drawRect(color, Offset(x, 0f), Size(minOf(w, size.width - x), size.height))
            x += w
            bar = !bar
        }
    }
}

@Composable
fun ScratchStage(d: RecapData, onClose: () -> Unit, onStories: () -> Unit) {
    var revealed by remember { mutableStateOf(false) }
    var stamped by remember { mutableStateOf(false) }
    LaunchedEffect(revealed) {
        if (revealed) {
            delay(1900)
            stamped = true
        }
    }
    val ok = d.need == 0
    val green = Color(0xFF3DDC84)
    val red = Color(0xFFFF4D4D)
    val tr = rememberInfiniteTransition(label = "scan")
    val sy by tr.animateFloat(0f, 1f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "sy")
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .pointerInput(stamped) { detectTapGestures { if (stamped && ok) onStories() } }
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFF2E2E34))) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 26.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Barcode(
                    d.code, Modifier.fillMaxWidth().weight(1f),
                    if (!stamped) Color.White else if (ok) green else red
                )
                Spacer(Modifier.height(8.dp))
                Text(d.code, color = Muted, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
            }
            if (revealed && !stamped) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .offset { IntOffset(0, (sy * 170.dp.toPx()).roundToInt()) }
                        .background(green)
                )
            }
            if (stamped) {
                Text(
                    if (ok) "VERIFIED" else "INVALID",
                    color = if (ok) green else red,
                    fontSize = 32.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .rotate(-8f)
                        .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                        .border(3.dp, if (ok) green else red, RoundedCornerShape(6.dp))
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                )
            }
            if (!revealed) ScratchLayer(Modifier.fillMaxSize()) { revealed = true }
        }
        Spacer(Modifier.height(22.dp))
        when {
            !revealed -> Text("scratch!", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            !stamped -> Text("scanning...", color = Muted, fontFamily = FontFamily.Monospace)
            ok -> Text("tap to continue", color = Muted, fontFamily = FontFamily.Monospace)
            else -> {
                Text("come back later", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(
                    "when you've played ${d.need} more song${if (d.need == 1) "" else "s"} this month",
                    color = Muted, textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                TextButton(onClick = onClose) { Text("Close") }
            }
        }
    }
    Box(Modifier.statusBarsPadding().padding(8.dp)) {
        IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
    }
}

@Composable
fun FadeIn(delayMs: Int = 0, content: @Composable () -> Unit) {
    var on by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(delayMs.toLong())
        on = true
    }
    val a by animateFloatAsState(if (on) 1f else 0f, tween(600), label = "fi")
    val y by animateFloatAsState(if (on) 0f else 24f, tween(600), label = "fy")
    Box(Modifier.graphicsLayer { alpha = a; translationY = y }) { content() }
}

@Composable
fun RT(text: String, size: Int, weight: FontWeight = FontWeight.Bold, color: Color = Color.White) {
    Text(text, color = color, fontSize = size.sp, fontWeight = weight, lineHeight = (size + 6).sp)
    Spacer(Modifier.height(10.dp))
}

@Composable
fun RollText(target: Int, size: Int, fmt: (Int) -> String) {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val v by animateIntAsState(if (go) target else 0, tween(1400), label = "roll")
    RT(fmt(v), size)
}

@Composable
fun Stories(d: RecapData, onClose: () -> Unit) {
    var page by remember { mutableIntStateOf(0) }
    val last = 7
    val c1 = when (page) {
        4 -> Color(0xFF1B3A6B)
        5, 6, 7 -> Color(0xFF6B2A2A)
        else -> Color(0xFF151515)
    }
    val c2 = when (page) {
        4 -> Color(0xFF0B1B3A)
        5, 6, 7 -> Color(0xFF2A1010)
        else -> Color.Black
    }
    val top by animateColorAsState(c1, tween(600), label = "t")
    val bot by animateColorAsState(c2, tween(600), label = "b")
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(top, bot)))
            .pointerInput(Unit) { detectTapGestures { if (page < last) page++ else onClose() } }
    ) {
        Crossfade(page, animationSpec = tween(400), label = "page") { p ->
            Column(
                Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(28.dp),
                verticalArrangement = Arrangement.Center
            ) {
                when (p) {
                    0 -> FadeIn { RT("hey, $USER_NAME!", 36) }
                    1 -> {
                        FadeIn { RT("$USER_NAME you started your journey in Melody on", 20) }
                        FadeIn(300) { RT(d.joined, 36) }
                        FadeIn(800) { RT("and you have been listening to music in total time of", 20) }
                        FadeIn(1300) { RollText(d.totalMins, 36) { "${it / 60}h ${it % 60}m" } }
                        FadeIn(2000) { RT("so long, partners!", 18, FontWeight.Medium, Muted) }
                    }
                    2 -> {
                        FadeIn { RT("${d.monthName} is", 26) }
                        FadeIn(300) { RollText(d.pct, 68) { "$it%" } }
                        FadeIn(900) {
                            val p2 by animateFloatAsState(d.pct / 100f, tween(1400), label = "pb")
                            Column {
                                Box(Modifier.fillMaxWidth().height(14.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f))) {
                                    Box(
                                        Modifier.fillMaxWidth(p2).fillMaxHeight().clip(CircleShape)
                                            .background(Brush.horizontalGradient(listOf(Color(0xFF3DDC84), Color(0xFFD7F36B))))
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text("out of 100%", color = Muted, fontSize = 13.sp)
                            }
                        }
                    }
                    3 -> {
                        FadeIn { RT("and at this time,", 22) }
                        FadeIn(300) { RT(d.dayName.uppercase(), 44, FontWeight.Black) }
                        FadeIn(800) { RT("is your favourite day to listen to music", 18, FontWeight.Medium, Muted) }
                        FadeIn(1400) { RT("${d.dayMins} minutes", 26) }
                        FadeIn(1800) { RT("nothing else comes close!", 18, FontWeight.Medium, Muted) }
                    }
                    4 -> {
                        FadeIn { ArtImage(d.topArtistSong, 170.dp, 85.dp) }
                        Spacer(Modifier.height(20.dp))
                        FadeIn(300) { RT("Recognize this artist?", 28) }
                        FadeIn(700) { RT("that's your favorite this month!", 16, FontWeight.Medium, Muted) }
                        FadeIn(1100) { RT(d.topArtist, 40) }
                        FadeIn(1400) { RT("${d.topArtistPlays} x Plays", 20) }
                    }
                    5 -> {
                        FadeIn { RT("Hear the melody..", 28) }
                        FadeIn(300) { ArtImage(d.topSong, 220.dp, 28.dp) }
                        Spacer(Modifier.height(16.dp))
                        FadeIn(700) { RT("${d.topSongTitle} by ${d.topSongArtist}", 24) }
                        FadeIn(1200) { RT("${d.topSongPlays} Plays!", 34) }
                        FadeIn(1500) { RT("Your favourite song this month!!!", 16, FontWeight.Medium, Muted) }
                    }
                    6 -> {
                        RT("Let's see your bill", 26)
                        val ink = Color(0xFF222222)
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFEFEBDD)).padding(18.dp)
                        ) {
                            val mono = FontFamily.Monospace
                            Text("MELODY", color = ink, fontFamily = mono, fontSize = 12.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                            Text("${d.monthName} recap", color = ink, fontFamily = mono, fontSize = 12.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                            Text("--------------------------------", color = ink, fontFamily = mono, fontSize = 12.sp, maxLines = 1)
                            Text("Top Artist", color = ink, fontFamily = mono, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            d.artists.take(7).forEachIndexed { i, a ->
                                Row {
                                    Text("${i + 1}x ${a.first}", color = ink, fontFamily = mono, fontSize = 12.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${a.second} plays", color = ink, fontFamily = mono, fontSize = 12.sp)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("Top Music", color = ink, fontFamily = mono, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            d.songs.take(7).forEachIndexed { i, s ->
                                Row {
                                    Text("${i + 1}x ${s.first}", color = ink, fontFamily = mono, fontSize = 12.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${s.second} plays", color = ink, fontFamily = mono, fontSize = 12.sp)
                                }
                            }
                            Text("--------------------------------", color = ink, fontFamily = mono, fontSize = 12.sp, maxLines = 1)
                            Text("Total : ${d.totalMins / 60}h ${d.totalMins % 60}m playtime", color = ink, fontFamily = mono, fontSize = 12.sp)
                            Text("${d.plays} plays - ${d.distinct} songs - ${d.artists.size} artists", color = Color(0xFF777777), fontFamily = mono, fontSize = 11.sp)
                            Text("END OF LINE", color = ink, fontFamily = mono, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), textAlign = TextAlign.Center)
                        }
                    }
                    else -> {
                        FadeIn { RT("That's your ${d.monthName} recap!", 38) }
                        FadeIn(800) { RT("TAP TO FINISH", 14, FontWeight.Medium, Muted) }
                    }
                }
            }
        }
    }
}
