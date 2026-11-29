package com.mymusic.app

import android.content.Context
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
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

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

// Slides up and fades in when the screen opens. delayMs staggers the cards.
private fun Modifier.riseIn(delayMs: Int): Modifier = composed {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(delayMs.toLong())
        go = true
    }
    val a by animateFloatAsState(if (go) 1f else 0f, tween(500), label = "riseA")
    val y by animateFloatAsState(
        if (go) 0f else 60f,
        tween(600, easing = FastOutSlowInEasing),
        label = "riseY"
    )
    this.graphicsLayer {
        alpha = a
        translationY = y
    }
}

@Composable
fun ProfileScreen(holder: PlayerHolder, store: Store, onStats: () -> Unit, onRecap: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("melody_profile", Context.MODE_PRIVATE) }
    var name by remember { mutableStateOf(prefs.getString("name", "") ?: "") }
    var editing by remember { mutableStateOf(false) }
    var showStats by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }

    val shownName = name.ifBlank { "Music Lover" }
    val first = shownName.trim().split(" ").first()
    val initial = shownName.trim().take(1).uppercase()
    val uid = (store.joinedAt % 100000000L).toString().padStart(8, '0')
    val joined = SimpleDateFormat("dd-MMM-yyyy", Locale.ENGLISH).format(Date(store.joinedAt))
    val h = store.seconds / 3600
    val m = (store.seconds % 3600) / 60

    BackHandler(enabled = showStats) { showStats = false }

    if (showStats) {
        StatsScreen(holder, store) { showStats = false }
    } else {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 210.dp)
        ) {
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
                        .background(Color(0xFF1B1B1F))
                        .statusBarsPadding()
                        .padding(horizontal = 22.dp, vertical = 18.dp)
                ) {
                    Icon(
                        Icons.Rounded.Album, null,
                        tint = Color.White, modifier = Modifier.size(44.dp)
                    )
                    Spacer(Modifier.height(26.dp))
                    Text(
                        "Hello again, $first",
                        color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold,
                        letterSpacing = (-1).sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.riseIn(0)
                    )
                    Spacer(Modifier.height(18.dp))
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .riseIn(120)
                            .clip(RoundedCornerShape(28.dp))
                            .background(Color(0xFF2A2A30))
                            .padding(20.dp)
                    ) {
                        Text(
                            "PROFILE USR#$uid",
                            color = Muted, fontSize = 14.sp, fontFamily = FontFamily.Monospace
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(104.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF4B2BB8)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    initial, color = Color.White,
                                    fontSize = 52.sp, fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.width(18.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "ID CARD OF",
                                    color = Muted, fontSize = 14.sp, fontFamily = FontFamily.Monospace
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        shownName, color = Color.White, fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold, maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Icon(
                                        Icons.Rounded.Edit, null, tint = Muted,
                                        modifier = Modifier.size(20.dp).clickable { editing = true }
                                    )
                                }
                                Text(
                                    "joined at $joined",
                                    color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "tap the pencil to change your name",
                        color = Muted, fontSize = 13.sp, fontFamily = FontFamily.Monospace,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
                Spacer(Modifier.height(18.dp))
                Column(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                        .riseIn(240)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color(0xFF111114))
                        .padding(22.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            if (h > 0) {
                                Text(
                                    "$h", color = Color.White, fontSize = 62.sp,
                                    fontWeight = FontWeight.Bold, letterSpacing = (-2).sp
                                )
                                Text(
                                    "h", color = Color.White, fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 3.dp, bottom = 12.dp)
                                )
                                Box(
                                    Modifier
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .width(1.dp)
                                        .height(46.dp)
                                        .background(Muted.copy(alpha = 0.5f))
                                )
                            }
                            Text(
                                "$m", color = Color.White, fontSize = 62.sp,
                                fontWeight = FontWeight.Bold, letterSpacing = (-2).sp
                            )
                            Text(
                                "m", color = Color.White, fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 3.dp, bottom = 12.dp)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Text(
                            "Total\nListening\ntime",
                            color = Muted, fontSize = 18.sp, fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.End, lineHeight = 26.sp
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Muted.copy(alpha = 0.4f))
                    )
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { showStats = true }
                            .padding(top = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "View Stats", color = Muted, fontSize = 22.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            Icons.Rounded.KeyboardArrowRight, null,
                            tint = Muted, modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Column(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                        .riseIn(360)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color(0xFF111114))
                        .padding(22.dp)
                ) {
                    Text(
                        "Version & about app", color = Muted, fontSize = 20.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "1.0", color = Color.White, fontSize = 64.sp,
                            fontWeight = FontWeight.Bold, letterSpacing = (-2).sp
                        )
                        Spacer(Modifier.weight(1f))
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(26.dp))
                                .background(Color(0xFF2E2E33))
                                .clickable { showAbout = true }
                                .padding(horizontal = 26.dp, vertical = 14.dp)
                        ) {
                            Text(
                                "About app", color = Color.White, fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }

    if (editing) {
        var draft by remember { mutableStateOf(name) }
        AlertDialog(
            onDismissRequest = { editing = false },
            containerColor = CardBg,
            title = { Text("Your name", color = Color.White) },
            text = { NameField(draft, "Type your name") { draft = it } },
            confirmButton = {
                TextButton(onClick = {
                    val v = draft.trim().take(24)
                    name = v
                    prefs.edit().putString("name", v).apply()
                    editing = false
                }) { Text("Save", color = Accent) }
            },
            dismissButton = {
                TextButton(onClick = { editing = false }) { Text("Cancel", color = Muted) }
            }
        )
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            containerColor = CardBg,
            title = { Text("Melody 1.0", color = Color.White) },
            text = { Text("Made by @$INSTAGRAM_HANDLE", color = Muted) },
            confirmButton = {
                TextButton(onClick = {
                    ctx.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://instagram.com/$INSTAGRAM_HANDLE"))
                    )
                    showAbout = false
                }) { Text("Instagram", color = Accent) }
            },
            dismissButton = {
                TextButton(onClick = { showAbout = false }) { Text("Close", color = Muted) }
            }
        )
    }
}
