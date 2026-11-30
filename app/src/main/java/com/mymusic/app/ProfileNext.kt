package com.mymusic.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal val NpPanel = Color(0xFF17171C)
internal val NpSoft = Color(0xFF9A9AA6)
internal val NpViolet = Color(0xFF7B5CFF)
internal val NpPink = Color(0xFFFF5C8A)
internal val NpMint = Color(0xFF4DF0B4)

// ---------------- DATA ----------------

internal data class NpTop(val song: Song, val plays: Int)

internal data class NpArtist(val name: String, val plays: Int, val song: Song?)

internal data class NpStats(
    val minutes: Long = 0L,
    val plays: Int = 0,
    val liked: Int = 0,
    val streak: Int = 0,
    val week: List<Pair<String, Long>> = emptyList(),
    val topSongs: List<NpTop> = emptyList(),
    val topArtists: List<NpArtist> = emptyList(),
    val favDay: String? = null,
    val favDayPlays: Int = 0,
    val monthName: String = "",
    val monthMinutes: Long = 0L,
    val monthPlays: Int = 0,
    val pool: List<Song> = emptyList()
)

private fun npArtistName(s: String): String =
    s.split(",", "&").first().trim().ifEmpty { "Unknown artist" }

private fun npStats(store: Store, songs: List<Song>): NpStats {
    val byId = LinkedHashMap<Long, Song>()
    for (s in store.onlineSongs.values) byId[s.id] = s
    for (s in songs) byId[s.id] = s

    val events = store.playLog()
    val days = store.daySeconds
    val counts = store.counts

    val topSongs = counts.entries
        .sortedByDescending { it.value }
        .mapNotNull { e -> byId[e.key]?.let { NpTop(it, e.value) } }
        .take(8)

    val topArtists = events
        .groupBy { npArtistName(it.artist) }
        .entries
        .filter { it.key != "Unknown artist" }
        .sortedByDescending { it.value.size }
        .take(8)
        .map { group ->
            val best = group.value
                .groupingBy { it.songId }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .firstNotNullOfOrNull { byId[it.key] }
            NpArtist(group.key, group.value.size, best)
        }

    val dayName = SimpleDateFormat("EEEE", Locale.US)
    val fav = events.groupingBy { dayName.format(Date(it.ts)) }.eachCount()
        .entries.maxByOrNull { it.value }

    val dayKey = SimpleDateFormat("yyyyMMdd", Locale.US)
    val monthKey = SimpleDateFormat("yyyyMM", Locale.US)
    val shortName = SimpleDateFormat("EEE", Locale.US)
    val now = Date()
    val thisMonth = monthKey.format(now)

    val week = (6 downTo 0).map { back ->
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, -back)
        shortName.format(c.time) to ((days[dayKey.format(c.time)] ?: 0L) / 60)
    }

    var streak = 0
    val cursor = Calendar.getInstance()
    if ((days[dayKey.format(cursor.time)] ?: 0L) <= 0L) cursor.add(Calendar.DAY_OF_YEAR, -1)
    while ((days[dayKey.format(cursor.time)] ?: 0L) > 0L) {
        streak++
        cursor.add(Calendar.DAY_OF_YEAR, -1)
    }

    val pool = (topSongs.map { it.song } +
        store.liked.mapNotNull { byId[it] } +
        store.recent.mapNotNull { byId[it] } +
        byId.values).distinctBy { it.id }

    return NpStats(
        minutes = store.seconds / 60,
        plays = counts.values.sum(),
        liked = store.liked.size,
        streak = streak,
        week = week,
        topSongs = topSongs,
        topArtists = topArtists,
        favDay = fav?.key,
        favDayPlays = fav?.value ?: 0,
        monthName = SimpleDateFormat("MMMM", Locale.US).format(now),
        monthMinutes = days.filterKeys { it.startsWith(thisMonth) }.values.sum() / 60,
        monthPlays = events.count { monthKey.format(Date(it.ts)) == thisMonth },
        pool = pool
    )
}

// ---------------- PAGE ----------------

// Naya profile page. Ui.kt me purane profile ki jagah isse call karo.
@Composable
fun NextProfile(holder: PlayerHolder, store: Store) {
    val context = LocalContext.current
    val stats by produceState(
        NpStats(), holder.songs, store.counts, store.liked, store.seconds
    ) {
        value = withContext(Dispatchers.IO) { npStats(store, holder.songs) }
    }

    var showPass by remember { mutableStateOf(false) }
    var showRecap by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var openStats by remember { mutableStateOf(false) }
    var pull by remember { mutableFloatStateOf(0f) }
    var pulling by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val b = loadAvatarFrom(context, uri)
            if (b != null) MelodyAccount.setAvatar(b)
        }
    }

    val topArt = rememberArt(stats.topSongs.firstOrNull()?.song, 200)
    val tintTarget = remember(topArt) { topArt?.let { dominantColor(it) } ?: NpViolet }
    val tint by animateColorAsState(tintTarget, tween(900), label = "profileTint")

    val pullSpec: AnimationSpec<Float> =
        if (pulling) snap() else spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessLow)
    val pullShown by animateFloatAsState(pull, pullSpec, label = "pull")
    val trigger = with(LocalDensity.current) { 90.dp.toPx() }

    Box(Modifier.fillMaxSize().background(Color(0xFF08080B))) {
        NpAurora(tint)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 240.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            NpEnter(0) {
                val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
                val hello = if (hour < 12) "Good morning" else if (hour < 17) "Good afternoon" else "Good evening"
                Text(hello, color = NpSoft, fontSize = 15.sp)
                Text(
                    MelodyAccount.name.ifBlank { "Music lover" },
                    color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Black,
                    letterSpacing = (-1).sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }

            NpEnter(1) {
                NpFlipCard(
                    stats = stats,
                    onPhoto = { picker.launch("image/*") },
                    modifier = Modifier.graphicsLayer {
                        translationY = pullShown
                        val s = 1f - (pullShown / (trigger * 12f)).coerceIn(-0.05f, 0.1f)
                        scaleX = s
                        scaleY = s
                    }
                )
                Spacer(Modifier.height(10.dp))
                NpPullHandle(
                    pull = pullShown,
                    trigger = trigger,
                    onDrag = { dy ->
                        pulling = true
                        pull = (pull + dy * 0.6f).coerceIn(0f, trigger * 1.5f)
                    },
                    onRelease = {
                        pulling = false
                        if (pull >= trigger) showPass = true
                        pull = 0f
                    },
                    onTap = { showPass = true }
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    NpChip(Icons.Rounded.Edit, "Naam badlo") { renaming = true }
                    Spacer(Modifier.width(10.dp))
                    NpChip(Icons.Rounded.PhotoCamera, "Photo badlo") { picker.launch("image/*") }
                }
            }

            NpEnter(2) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(NpPanel.copy(alpha = 0.92f))
                        .clickable { openStats = !openStats }
                        .padding(20.dp)
                ) {
                    Text("Total listening time", color = NpSoft, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                    Row(verticalAlignment = Alignment.Bottom) {
                        NpCount((stats.minutes / 60).toInt(), 56)
                        Text("h  ", color = NpSoft, fontSize = 20.sp, modifier = Modifier.padding(bottom = 10.dp))
                        NpCount((stats.minutes % 60).toInt(), 56)
                        Text("m", color = NpSoft, fontSize = 20.sp, modifier = Modifier.padding(bottom = 10.dp))
                        Spacer(Modifier.weight(1f))
                        NpBars(holder.isPlaying, NpMint, Modifier.padding(bottom = 14.dp).size(34.dp, 30.dp))
                    }
                    Text(
                        if (openStats) "Band karo  ▴" else "Is hafte ke stats  ▾",
                        color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold
                    )
                    AnimatedVisibility(
                        openStats,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        NpWeekChart(stats.week)
                    }
                }
            }

            NpEnter(3) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NpTile(stats.plays, "Plays", NpViolet, Modifier.weight(1f))
                    NpTile(stats.liked, "Liked", NpPink, Modifier.weight(1f))
                    NpTile(stats.streak, "Din streak", NpMint, Modifier.weight(1f))
                }
            }

            NpEnter(4) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(Brush.linearGradient(listOf(NpViolet, NpPink)))
                        .clickable { showRecap = true }
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Tumhara Recap", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black)
                        Text(
                            "Gaano ke saath ${stats.monthName} ki kahani",
                            color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp
                        )
                    }
                    Box(
                        Modifier.size(52.dp).clip(CircleShape).background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.PlayArrow, "Recap", tint = Color.Black, modifier = Modifier.size(32.dp))
                    }
                }
            }

            if (stats.topSongs.isNotEmpty()) {
                NpEnter(5) {
                    Text("Sabse zyada sune", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    val list = stats.topSongs.map { it.song }
                    stats.topSongs.take(5).forEachIndexed { i, top ->
                        val active = holder.current?.id == top.song.id
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (active) Color.White.copy(alpha = 0.1f) else Color.Transparent)
                                .clickable { holder.playFrom(list, i) }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${i + 1}", color = NpSoft, fontSize = 18.sp,
                                fontWeight = FontWeight.Black, modifier = Modifier.width(28.dp)
                            )
                            ArtImage(top.song, 52.dp, 14.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    top.song.title, color = Color.White, fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    top.song.artist, color = NpSoft, fontSize = 12.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (active) {
                                NpBars(holder.isPlaying, NpMint, Modifier.size(22.dp, 20.dp))
                            } else {
                                Text("${top.plays}x", color = NpSoft, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            if (stats.topArtists.isNotEmpty()) {
                NpEnter(6) {
                    Text("Tumhare artists", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        stats.topArtists.forEach { a ->
                            Column(
                                Modifier
                                    .width(84.dp)
                                    .clickable {
                                        val s = a.song
                                        if (s != null) holder.playFrom(listOf(s), 0)
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    Modifier.size(80.dp).clip(CircleShape).background(NpPanel),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (a.song != null) {
                                        ArtImage(a.song, 80.dp, 40.dp)
                                    } else {
                                        Text(a.name.take(1), color = Color.White, fontSize = 28.sp)
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    a.name, color = Color.White, fontSize = 12.sp, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center
                                )
                                Text("${a.plays} plays", color = NpSoft, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (renaming) {
        var text by remember { mutableStateOf(MelodyAccount.name) }
        AlertDialog(
            onDismissRequest = { renaming = false },
            containerColor = NpPanel,
            title = { Text("Apna naam", color = Color.White) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(24) },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 18.sp)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (text.isNotBlank()) MelodyAccount.rename(text)
                    renaming = false
                }) { Text("Save", color = NpMint) }
            },
            dismissButton = {
                TextButton(onClick = { renaming = false }) { Text("Cancel", color = NpSoft) }
            }
        )
    }

    if (showPass) {
        NpScratchPass(
            holder = holder,
            pool = stats.pool,
            onClose = { showPass = false },
            onRecap = {
                showPass = false
                showRecap = true
            }
        )
    }
    if (showRecap) {
        NpRecap(holder, stats) { showRecap = false }
    }
}

// ---------------- PIECES ----------------

// Har block thoda ruk kar neeche se uchhal ke aata hai.
@Composable
internal fun NpEnter(index: Int, content: @Composable ColumnScope.() -> Unit) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index * 90L)
        a.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessLow))
    }
    Column(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = a.value.coerceIn(0f, 1f)
                translationY = (1f - a.value) * 70.dp.toPx()
            },
        content = content
    )
}

@Composable
private fun NpAurora(tint: Color) {
    val move = if (AppSettings.motion) {
        val t = rememberInfiniteTransition(label = "aurora")
        val v by t.animateFloat(
            0f, 1f,
            infiniteRepeatable(tween(9000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "auroraMove"
        )
        v
    } else {
        0.5f
    }
    Canvas(Modifier.fillMaxSize()) {
        fun blob(color: Color, center: Offset, radius: Float) {
            drawCircle(
                Brush.radialGradient(listOf(color, Color.Transparent), center, radius),
                radius, center
            )
        }
        blob(tint.copy(alpha = 0.5f), Offset(size.width * (0.1f + 0.6f * move), size.height * 0.08f), size.width)
        blob(
            NpPink.copy(alpha = 0.18f),
            Offset(size.width * (1f - 0.5f * move), size.height * (0.4f + 0.15f * move)),
            size.width * 0.8f
        )
    }
}

// Tap se palatta hai, side me kheencho to jhoolta hai.
@Composable
private fun NpFlipCard(stats: NpStats, onPhoto: () -> Unit, modifier: Modifier) {
    var flipped by remember { mutableStateOf(false) }
    var tilt by remember { mutableFloatStateOf(0f) }
    var holding by remember { mutableStateOf(false) }
    val turn by animateFloatAsState(
        if (flipped) 180f else 0f,
        spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessLow),
        label = "flip"
    )
    val tiltSpec: AnimationSpec<Float> =
        if (holding) snap() else spring(dampingRatio = 0.25f, stiffness = Spring.StiffnessLow)
    val swing by animateFloatAsState(tilt, tiltSpec, label = "swing")

    // Card par chamak. Value sirf draw ke waqt padhte hain (smooth rehta hai).
    val shineAnim = rememberInfiniteTransition(label = "shine")
    val shine = shineAnim.animateFloat(
        -1f, 2f,
        infiniteRepeatable(tween(3600, easing = LinearEasing)),
        label = "shineMove"
    )

    Box(
        modifier
            .fillMaxWidth()
            .graphicsLayer {
                rotationY = turn + swing
                rotationZ = swing * 0.08f
                cameraDistance = 14f * density
            }
            .pointerInput(Unit) { detectTapGestures { flipped = !flipped } }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { holding = true },
                    onDragEnd = {
                        holding = false
                        tilt = 0f
                    },
                    onDragCancel = {
                        holding = false
                        tilt = 0f
                    }
                ) { change, dx ->
                    change.consume()
                    tilt = (tilt + dx * 0.12f).coerceIn(-35f, 35f)
                }
            }
            .clip(RoundedCornerShape(22.dp))
            .drawWithContent {
                drawContent()
                if (AppSettings.motion) {
                    val x = size.width * shine.value
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.12f), Color.Transparent),
                            start = Offset(x, 0f),
                            end = Offset(x + size.width * 0.35f, size.height)
                        )
                    )
                }
            }
    ) {
        if (turn <= 90f) {
            AccountIdCard(
                name = MelodyAccount.name,
                usr = MelodyAccount.usr,
                joinedAt = MelodyAccount.joinedAt,
                avatar = MelodyAccount.avatar,
                silver = false,
                onAvatarClick = onPhoto
            )
        } else {
            Column(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.75f)
                    .graphicsLayer { rotationY = 180f }
                    .background(Brush.linearGradient(listOf(Color(0xFF3A2A7A), Color(0xFF1C1633))))
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("MELODY PASS", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                    Text("${stats.plays} PLAYS", color = NpMint, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                }
                Text(
                    "#1  ${stats.topArtists.firstOrNull()?.name ?: "Abhi koi nahi"}",
                    color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                NpBarcode(MelodyAccount.usr, Color.White, Modifier.fillMaxWidth().height(40.dp))
                Text(
                    "${MelodyAccount.usr}  •  since ${accountDate(MelodyAccount.joinedAt)}",
                    color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
private fun NpPullHandle(
    pull: Float,
    trigger: Float,
    onDrag: (Float) -> Unit,
    onRelease: () -> Unit,
    onTap: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val armed = pull >= trigger
    LaunchedEffect(armed) {
        if (armed) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    val t = rememberInfiniteTransition(label = "hint")
    val bob by t.animateFloat(
        0f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "bob"
    )
    val drag by rememberUpdatedState(onDrag)
    val release by rememberUpdatedState(onRelease)

    Column(
        Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = { release() },
                    onDragCancel = { release() }
                ) { change, dy ->
                    change.consume()
                    drag(dy)
                }
            }
            .clickable(onClick = onTap)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            if (armed) "chhod do!" else "neeche kheencho • scratch pass",
            color = if (armed) NpMint else NpSoft, fontSize = 13.sp, fontFamily = FontFamily.Monospace
        )
        Icon(
            Icons.Rounded.KeyboardArrowDown, null,
            tint = if (armed) NpMint else NpSoft,
            modifier = Modifier
                .size(28.dp)
                .graphicsLayer {
                    translationY = bob * 6.dp.toPx()
                    rotationZ = (pull / trigger).coerceIn(0f, 1f) * 180f
                }
        )
    }
}

@Composable
private fun NpChip(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.1f))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, color = Color.White, fontSize = 13.sp)
    }
}

// 0 se ginti hui upar jaati hai.
@Composable
internal fun NpCount(value: Int, size: Int, color: Color = Color.White) {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val shown by animateIntAsState(
        if (go) value else 0, tween(1500, easing = FastOutSlowInEasing), label = "count"
    )
    Text("$shown", color = color, fontSize = size.sp, fontWeight = FontWeight.Black, maxLines = 1)
}

@Composable
private fun NpTile(value: Int, label: String, color: Color, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(NpPanel.copy(alpha = 0.92f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NpCount(value, 28, color)
        Text(label, color = NpSoft, fontSize = 12.sp)
    }
}

@Composable
private fun NpWeekChart(week: List<Pair<String, Long>>) {
    val grow = remember { Animatable(0f) }
    LaunchedEffect(week) {
        grow.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessVeryLow))
    }
    val max = maxOf(week.maxOfOrNull { it.second } ?: 0L, 1L)
    Row(
        Modifier.fillMaxWidth().padding(top = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        week.forEach { (day, minutes) ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${minutes}m", color = NpSoft, fontSize = 10.sp, maxLines = 1)
                Spacer(Modifier.height(4.dp))
                val h = (6f + 90f * (minutes.toFloat() / max) * grow.value).coerceAtLeast(6f)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(h.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Brush.verticalGradient(listOf(NpMint, NpViolet)))
                )
                Spacer(Modifier.height(4.dp))
                Text(day, color = Color.White, fontSize = 11.sp)
            }
        }
    }
}

// Gaana bajte waqt uchhalne wali lines.
@Composable
internal fun NpBars(active: Boolean, color: Color, modifier: Modifier) {
    val t = rememberInfiniteTransition(label = "bars")
    val phase by t.animateFloat(
        0f, 6.2831855f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "barsPhase"
    )
    Canvas(modifier) {
        val n = 5
        val w = size.width / (n * 2 - 1)
        for (i in 0 until n) {
            val level = if (active) {
                0.25f + 0.75f * kotlin.math.abs(kotlin.math.sin(phase + i * 1.3f))
            } else {
                0.2f
            }
            val h = size.height * level
            drawRect(color, Offset(i * w * 2, size.height - h), Size(w, h))
        }
    }
}

@Composable
internal fun NpBarcode(seed: String, color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val random = kotlin.random.Random(seed.hashCode())
        val unit = size.width / 150f
        var x = 0f
        while (x < size.width) {
            val w = unit * random.nextInt(1, 4)
            drawRect(color, Offset(x, 0f), Size(minOf(w, size.width - x), size.height))
            x += w + unit * random.nextInt(1, 3)
        }
    }
}
