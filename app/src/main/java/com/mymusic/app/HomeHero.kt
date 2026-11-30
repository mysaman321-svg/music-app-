package com.mymusic.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.abs

internal enum class NhKind { ART, WALL, ROLL }

internal class NhPage(
    val kind: NhKind,
    val overline: String,
    val title: String,
    val button: String,
    val song: Song?,
    val covers: List<Song> = emptyList(),
    val action: () -> Unit
)

// Big banner that slides by itself. Swipe to change it.
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun NhCarousel(pages: List<NhPage>, onProfile: () -> Unit) {
    val pager = rememberPagerState(pageCount = { pages.size })

    LaunchedEffect(pager.settledPage, pages.size) {
        delay(4500)
        if (pages.size > 1 && !pager.isScrollInProgress) {
            pager.animateScrollToPage(
                (pager.settledPage + 1) % pages.size,
                animationSpec = tween(800, easing = FastOutSlowInEasing)
            )
        }
    }

    Box(Modifier.fillMaxWidth().height(460.dp)) {
        HorizontalPager(pager, Modifier.fillMaxSize()) { i ->
            val page = pages.getOrNull(i)
            if (page != null) {
                // 0 when the page is centred, 1 or -1 when it is fully away.
                val offset = ((pager.currentPage - i) + pager.currentPageOffsetFraction).coerceIn(-1f, 1f)
                NhHeroPage(page, offset)
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.End
        ) {
            NhAvatar(onProfile)
        }
        Row(
            Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 38.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            repeat(pages.size) { i ->
                val width by animateDpAsState(
                    if (pager.currentPage == i) 18.dp else 6.dp, label = "dot"
                )
                Box(
                    Modifier
                        .height(6.dp)
                        .width(width)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (pager.currentPage == i) 0.9f else 0.35f))
                )
            }
        }
    }
}

@Composable
internal fun NhAvatar(onClick: () -> Unit) {
    Box(
        Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(Color(0xFF4B2BB8))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        val photo = MelodyAccount.avatar
        if (photo != null) {
            Image(
                photo.asImageBitmap(), "Profile",
                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                MelodyAccount.name.take(1).uppercase().ifEmpty { "M" },
                color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun NhHeroPage(page: NhPage, offset: Float) {
    val away = abs(offset)
    val bmp = rememberArt(page.song, 700)
    val tint = remember(bmp) { bmp?.let { dominantColor(it) } ?: Color(0xFF2A2150) }

    Box(Modifier.fillMaxSize().clipToBounds()) {
        // Background moves slower than the text and blurs while sliding.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = offset * size.width * 0.35f
                    val s = 1.05f + away * 0.15f
                    scaleX = s
                    scaleY = s
                }
                .blur((away * 28f).dp)
                .background(tint)
        ) {
            when (page.kind) {
                NhKind.ART -> {
                    if (bmp != null) {
                        Image(
                            bmp.asImageBitmap(), null,
                            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                NhKind.WALL -> NhTiltedWall(page.covers)
                NhKind.ROLL -> NhDice(page.covers)
            }
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.3f),
                    0.3f to Color.Transparent,
                    0.65f to Color.Black.copy(alpha = 0.45f),
                    1f to Color.Black
                )
            )
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = 24.dp, end = 80.dp, bottom = 26.dp)
                .graphicsLayer {
                    alpha = (1f - away * 1.8f).coerceIn(0f, 1f)
                    translationY = away * 60.dp.toPx()
                }
        ) {
            Text(
                page.overline, color = Color.White.copy(alpha = 0.75f), fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                page.title, color = Color.White, fontSize = 31.sp, fontWeight = FontWeight.Bold,
                lineHeight = 35.sp, letterSpacing = (-0.5).sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.82f))
                    .clickable(onClick = page.action)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val icon = when (page.kind) {
                    NhKind.ART -> Icons.Rounded.PlayArrow
                    NhKind.WALL -> Icons.Rounded.ArrowForward
                    NhKind.ROLL -> Icons.Rounded.Casino
                }
                Icon(icon, null, tint = Color.Black, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(6.dp))
                Text(page.button, color = Color.Black, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// Slanted wall of covers that drifts slowly.
@Composable
private fun NhTiltedWall(covers: List<Song>) {
    val t = rememberInfiniteTransition(label = "wallDrift")
    val drift = t.animateFloat(
        -1f, 1f,
        infiniteRepeatable(tween(6000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "drift"
    )
    Box(
        Modifier.fillMaxSize().background(Color(0xFF0B0B10)),
        contentAlignment = Alignment.Center
    ) {
        Row(
            Modifier
                .wrapContentSize(Alignment.Center, unbounded = true)
                .graphicsLayer { rotationZ = -14f },
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            covers.chunked(4).take(3).forEachIndexed { column, list ->
                Column(
                    Modifier.graphicsLayer {
                        val direction = if (column % 2 == 0) 1f else -1f
                        translationY = if (AppSettings.motion) drift.value * direction * 40.dp.toPx() else 0f
                    },
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    list.forEach { ArtImage(it, 140.dp, 18.dp) }
                }
            }
        }
    }
}

@Composable
private fun NhDice(covers: List<Song>) {
    val t = rememberInfiniteTransition(label = "dice")
    val rock = t.animateFloat(
        -18f, 18f,
        infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "rock"
    )
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(Color(0xFF5A3BD6), Color(0xFFC13F82))))
    ) {
        covers.forEachIndexed { i, s ->
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (if (i == 1) 10 else -22).dp, y = (30 + i * 128).dp)
                    .graphicsLayer {
                        rotationZ = if (AppSettings.motion) rock.value * (if (i % 2 == 0) 0.4f else -0.4f) else 0f
                    }
            ) {
                ArtImage(s, 112.dp, 20.dp)
            }
        }
        Icon(
            Icons.Rounded.Casino, null,
            tint = Color.White.copy(alpha = 0.9f),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 36.dp)
                .size(150.dp)
                .graphicsLayer { rotationZ = if (AppSettings.motion) rock.value else 0f }
        )
    }
}
