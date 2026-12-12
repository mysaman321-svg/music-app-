package com.mymusic.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HomeHeader(title: String) {
    val brutal = AppSettings.theme == Looks.BRUTAL
    Row(
        Modifier.fillMaxWidth().padding(
            start = 20.dp, end = 20.dp, top = if (brutal) 30.dp else 28.dp, bottom = 12.dp
        ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (brutal) {
            Box(Modifier.size(12.dp).background(DS.Acid))
            Spacer(Modifier.width(10.dp))
            Text(
                title.uppercase(), color = DS.Paper, fontSize = 20.sp,
                fontWeight = FontWeight.Black, letterSpacing = (-0.3).sp
            )
            Spacer(Modifier.width(12.dp))
            Box(Modifier.weight(1f).height(2.dp).background(DS.Paper.copy(alpha = 0.22f)))
            Spacer(Modifier.width(8.dp))
        } else {
            Text(
                title, color = DS.Paper, fontSize = 22.sp,
                fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp
            )
            Spacer(Modifier.width(6.dp))
        }
        Icon(
            Icons.Rounded.KeyboardArrowRight, null,
            tint = Muted, modifier = Modifier.size(22.dp)
        )
    }
}

// Header with a round picture, a small line and the artist name.
@Composable
internal fun NhArtistHeader(overline: String, name: String, song: Song?) {
    Row(
        Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (song != null) {
            ArtImage(song, 42.dp, 21.dp)
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f, fill = false)) {
            Text(overline, color = Muted, fontSize = 13.sp)
            Text(
                name, color = DS.Paper, fontSize = 21.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(6.dp))
        Icon(Icons.Rounded.KeyboardArrowRight, null, tint = Muted, modifier = Modifier.size(22.dp))
    }
}

@Composable
internal fun NhCoverRow(songs: List<Song>, holder: PlayerHolder) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        itemsIndexed(songs) { i, s ->
            CoverCard(s, 144.dp, index = i) { holder.playFrom(songs, i) }
        }
    }
}

@Composable
fun CoverCard(song: Song, size: Dp, index: Int = 0, onClick: () -> Unit) {
    val look = AppSettings.theme
    val brutal = look == Looks.BRUTAL
    val colors = listOf(DS.Acid, DS.Violet, DS.Pink)
    val sh = colors[(song.id.hashCode() and 0x7fffffff) % 3]
    val tap = if (brutal) Modifier.tactile(4f, onClick) else Modifier.bounceClick(onClick)
    Column(Modifier.width(size).popIn(index).then(tap)) {
        when (look) {
            Looks.BRUTAL -> Box(Modifier.slab(radius = 18.dp, shadow = sh, offset = 5.dp)) {
                ArtImage(song, size - 5.dp, 0.dp)
            }
            Looks.GLASS -> Box(Modifier.glass(22.dp).padding(5.dp)) {
                ArtImage(song, size - 10.dp, 17.dp)
            }
            else -> ArtImage(song, size, 26.dp)
        }
        Spacer(Modifier.height(10.dp))
        if (brutal) {
            Text(
                song.title, color = DS.Paper, fontSize = 16.sp,
                fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            MonoLabel(song.artist, Muted, 10)
        } else {
            Text(
                song.title, color = DS.Paper, fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                song.artist, color = Muted, fontSize = 13.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// Columns of three songs. The next column peeks in from the right.
@Composable
internal fun NhSongColumns(songs: List<Song>, ranked: Boolean, holder: PlayerHolder, store: Store) {
    val width = LocalConfiguration.current.screenWidthDp.dp - 76.dp
    val columns = songs.chunked(3)
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        itemsIndexed(columns) { c, column ->
            Column(Modifier.width(width)) {
                column.forEachIndexed { i, s ->
                    val index = c * 3 + i
                    RankRow(
                        rank = if (ranked) index + 1 else 0,
                        song = s,
                        liked = s.id in store.liked,
                        onLike = { store.toggleLike(s.id) },
                        onClick = { holder.playFrom(songs, index) }
                    )
                }
            }
        }
    }
}

// rank 0 means: do not show a number.
@Composable
fun RankRow(rank: Int, song: Song, liked: Boolean, onLike: () -> Unit, onClick: () -> Unit) {
    val look = AppSettings.theme
    val brutal = look == Looks.BRUTAL
    var menu by remember { mutableStateOf(false) }
    val queueHolder = LocalHolder.current
    val shell = when (look) {
        Looks.BRUTAL -> Modifier.tactile(3f, onClick).padding(vertical = 6.dp)
        Looks.GLASS -> Modifier
            .padding(vertical = 4.dp)
            .bounceClick(onClick)
            .glass(18.dp)
            .padding(8.dp)
        else -> Modifier
            .bounceClick(onClick)
            .clip(RoundedCornerShape(16.dp))
            .padding(vertical = 6.dp)
    }
    Row(
        Modifier.fillMaxWidth().popIn(rank).then(shell),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (rank > 0) {
            if (brutal) {
                Text(
                    "%02d".format(rank), color = DS.Acid, fontSize = 20.sp, fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace, modifier = Modifier.width(38.dp)
                )
            } else {
                Text(
                    "$rank", color = DS.Paper, fontSize = 21.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(34.dp)
                )
            }
        }
        if (brutal) {
            Box(Modifier.slab(radius = 12.dp, shadow = Color.Black, offset = 3.dp)) {
                ArtImage(song, 57.dp, 0.dp)
            }
        } else {
            ArtImage(song, 54.dp, 14.dp)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            if (brutal) {
                Text(
                    song.title, color = DS.Paper, fontSize = 17.sp,
                    fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                MonoLabel(song.artist, Muted, 10)
            } else {
                Text(
                    song.title, color = DS.Paper, fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    song.artist, color = Muted, fontSize = 13.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (brutal) {
            HeartKey(liked, onLike)
        } else {
            Box {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(DS.Paper.copy(alpha = 0.12f))
                        .clickable { menu = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.MoreHoriz, "More",
                        tint = if (liked) DS.Pink else DS.Paper,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("Play") },
                        onClick = {
                            menu = false
                            onClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (liked) "Remove like" else "Like") },
                        onClick = {
                            menu = false
                            onLike()
                        }
                    )
                    if (queueHolder != null) {
                        DropdownMenuItem(
                            text = { Text("Play next") },
                            onClick = {
                                menu = false
                                queueHolder.playNext(song)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Add to queue") },
                            onClick = {
                                menu = false
                                queueHolder.addToQueue(song)
                            }
                        )
                    }
                }
            }
        }
    }
}

// Large wide card used for live songs.
@Composable
internal fun NhWideCard(song: Song, onClick: () -> Unit) {
    val width = LocalConfiguration.current.screenWidthDp.dp - 90.dp
    val bmp = rememberArt(song, 600)
    Box(
        Modifier
            .width(width)
            .height(200.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Color(0xFF1B1B22))
            .clickable(onClick = onClick)
    ) {
        if (bmp != null) {
            Image(
                bmp.asImageBitmap(), null,
                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.75f), Color.Transparent))
            )
        )
        Column(Modifier.padding(18.dp)) {
            Text(
                song.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                song.artist, color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// Tall card: one artist, three covers and a big round picture.
@Composable
internal fun NhMixCard(name: String, songs: List<Song>, onPlay: (Int) -> Unit) {
    val first = songs.firstOrNull() ?: return
    val bmp = rememberArt(first, 300)
    val tint = remember(bmp) { bmp?.let { dominantColor(it) } ?: Color(0xFF232338) }
    val width = LocalConfiguration.current.screenWidthDp.dp - 100.dp
    val small = (width - 64.dp) / 3
    Column(
        Modifier
            .width(width)
            .clip(RoundedCornerShape(30.dp))
            .background(Brush.verticalGradient(listOf(tint, Color(0xFF101016))))
            .clickable { onPlay(0) }
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ArtImage(first, 50.dp, 25.dp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Mix of", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                Text(
                    name, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            songs.drop(1).take(3).forEachIndexed { i, s ->
                Box(Modifier.clickable { onPlay(i + 1) }) { ArtImage(s, small, 16.dp) }
            }
        }
        Spacer(Modifier.height(18.dp))
        ArtImage(first, 150.dp, 75.dp)
    }
}
