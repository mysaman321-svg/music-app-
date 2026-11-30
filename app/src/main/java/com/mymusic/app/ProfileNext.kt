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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

// New profile page. Call this from Ui.kt in place of the old profile.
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
    var showCredits by remember { mutableStateOf(false) }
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
                    NpChip(Icons.Rounded.Edit, "Edit name") { renaming = true }
                    Spacer(Modifier.width(10.dp))
                    NpChip(Icons.Rounded.PhotoCamera, "Change photo") { picker.launch("image/*") }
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
                        if (openStats) "Hide  ▴" else "This week's stats  ▾",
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
                    NpTile(stats.streak, "Day streak", NpMint, Modifier.weight(1f))
                }
            }

            NpEnter(4) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(Brush.linearGradient(listOf(NpViolet, NpPink)))
                        .clickable { showPass = true }
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Your Recap", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black)
                        Text(
                            "Scratch to open your ${stats.monthName} story",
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
                    Text("Most played", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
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
                    Text("Your artists", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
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

            NpEnter(7) {
                NpCreditsCard { showCredits = true }
            }
        }
    }

    if (renaming) {
        var text by remember { mutableStateOf(MelodyAccount.name) }
        AlertDialog(
            onDismissRequest = { renaming = false },
            containerColor = NpPanel,
            title = { Text("Your name", color = Color.White) },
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
    if (showCredits) {
        NpCredits(store) { showCredits = false }
    }
}
