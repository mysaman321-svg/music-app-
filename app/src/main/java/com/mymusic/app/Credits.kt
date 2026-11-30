package com.mymusic.app

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin

// ---------- EDIT YOUR DETAILS HERE ----------

private class NpPerson(
    val name: String,
    val role: String,
    val bio: String,
    val image: String,          // file name in res/drawable, without .jpg
    val focus: Float,           // which part of the picture to show: -1 top, 0 middle, 1 bottom
    val instagram: String,
    val discord: String?,
    val colour: Color
)

private val CREW = listOf(
    NpPerson(
        name = "Aman",
        role = "Creator",
        bio = "I made Melody. My own app, my own music, my own way.",
        image = "credit_aman",
        focus = 0f,
        instagram = "_aman538",
        discord = "Boomer5125💥",
        colour = Color(0xFF8E7BFF)
    ),
    NpPerson(
        name = "Jacky",
        role = "Bro",
        bio = "Part of the Melody crew.",
        image = "credit_jacky",
        focus = -0.4f,
        instagram = "jacky.satoru",
        discord = null,
        colour = Color(0xFF5EC8FF)
    )
)

// --------------------------------------------

private fun loadCreditImage(context: Context, name: String): Bitmap? {
    val id = context.resources.getIdentifier(name, "drawable", context.packageName)
    if (id == 0) return null
    val options = BitmapFactory.Options().apply { inScaled = false }
    return BitmapFactory.decodeResource(context.resources, id, options)
}

// Card on the profile page that opens the credits.
@Composable
internal fun NpCreditsCard(onClick: () -> Unit) {
    val context = LocalContext.current
    val pictures = remember { CREW.map { loadCreditImage(context, it.image) } }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(NpPanel.copy(alpha = 0.92f))
            .clickable(onClick = onClick)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(76.dp).height(48.dp)) {
            CREW.forEachIndexed { i, person ->
                NpPicture(
                    pictures[i], person, 46.dp,
                    Modifier.offset(x = (i * 28).dp)
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text("Credits", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text("Meet the people behind Melody", color = NpSoft, fontSize = 13.sp)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun NpCredits(store: Store, onClose: () -> Unit) {
    val context = LocalContext.current
    val pictures = remember { CREW.map { loadCreditImage(context, it.image) } }
    val pager = rememberPagerState(pageCount = { CREW.size })
    val scope = rememberCoroutineScope()

    NpFullScreen(onClose) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(pager, Modifier.fillMaxSize()) { i ->
                val away = abs((pager.currentPage - i) + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
                Box(
                    Modifier.graphicsLayer {
                        alpha = 1f - away * 0.6f
                        val s = 1f - away * 0.08f
                        scaleX = s
                        scaleY = s
                    }
                ) {
                    NpPersonPage(CREW[i], pictures[i], store)
                }
            }
            // Top bar stays in place: back button and person switcher.
            Row(
                Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.KeyboardArrowLeft, "Back", tint = Color.White)
                }
                Spacer(Modifier.width(10.dp))
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CREW.forEachIndexed { i, person ->
                        val selected = pager.currentPage == i
                        Row(
                            Modifier
                                .animateContentSize(spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow))
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = if (selected) 0.22f else 0f))
                                .clickable { scope.launch { pager.animateScrollToPage(i) } }
                                .padding(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NpPicture(pictures[i], person, 30.dp, Modifier)
                            if (selected) {
                                Text(
                                    person.name, color = Color.White, fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 8.dp, end = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NpPersonPage(person: NpPerson, picture: Bitmap?, store: Store) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scroll = rememberScrollState()
    val blurry = remember(picture) {
        picture?.let { Bitmap.createScaledBitmap(it, 18, 18, true).asImageBitmap() }
    }

    Box(Modifier.fillMaxSize()) {
        // Soft picture behind the top. It moves up slowly while scrolling.
        Box(
            Modifier
                .fillMaxWidth()
                .height(300.dp)
                .graphicsLayer {
                    translationY = -scroll.value * 0.5f
                    alpha = (1f - scroll.value / 700f).coerceIn(0f, 1f)
                }
                .background(person.colour.copy(alpha = 0.35f))
        ) {
            if (blurry != null) {
                Image(
                    blurry, null,
                    contentScale = ContentScale.Crop, filterQuality = FilterQuality.High,
                    alpha = 0.75f, modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Black))
                )
            )
        }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 84.dp, bottom = 40.dp)
        ) {
            NpEnter(0) {
                NpLivePicture(
                    picture, person,
                    Modifier.graphicsLayer {
                        val p = (scroll.value / 500f).coerceIn(0f, 1f)
                        val s = 1f - p * 0.35f
                        scaleX = s
                        scaleY = s
                        alpha = 1f - p
                    }
                )
            }
            NpEnter(1) {
                Spacer(Modifier.height(12.dp))
                Text(
                    person.name, color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Black,
                    letterSpacing = (-1).sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(person.role, color = person.colour, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                NpLineBreak()
                Text(person.bio, color = Color.White.copy(alpha = 0.75f), fontSize = 16.sp, lineHeight = 22.sp)
                NpLineBreak()
            }
            NpEnter(2) {
                Text("Socials", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                NpSocial("Instagram", "@${person.instagram}") {
                    try {
                        context.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://www.instagram.com/${person.instagram}/")
                            )
                        )
                    } catch (e: Exception) {
                        Toast.makeText(context, "No app can open this link", Toast.LENGTH_SHORT).show()
                    }
                }
                val discord = person.discord
                if (discord != null) {
                    NpSocial("Discord", discord) {
                        clipboard.setText(AnnotatedString(discord))
                        Toast.makeText(context, "Discord name copied", Toast.LENGTH_SHORT).show()
                    }
                }
                NpLineBreak()
            }
            NpEnter(3) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(NpPanel)
                        .padding(20.dp)
                ) {
                    Text("Melody so far", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth()) {
                        NpNumber((store.seconds / 60).toInt(), "minutes", Modifier.weight(1f))
                        NpNumber(store.counts.values.sum(), "plays", Modifier.weight(1f))
                        NpNumber(store.liked.size, "liked", Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun NpLineBreak() {
    Box(
        Modifier
            .padding(vertical = 18.dp)
            .fillMaxWidth()
            .height(1.dp)
            .background(Color.White.copy(alpha = 0.12f))
    )
}

@Composable
private fun NpSocial(title: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier
            .padding(bottom = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(NpPanel)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.weight(1f))
        Text(value, color = NpSoft, fontSize = 14.sp, maxLines = 1)
    }
}

@Composable
private fun NpNumber(value: Int, label: String, modifier: Modifier) {
    Column(modifier) {
        NpCount(value, 30)
        Text(label, color = NpSoft, fontSize = 12.sp)
    }
}

// Plain round picture. Shows the first letter if the file is missing.
@Composable
private fun NpPicture(picture: Bitmap?, person: NpPerson, size: Dp, modifier: Modifier) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(person.colour),
        contentAlignment = Alignment.Center
    ) {
        if (picture != null) {
            Image(
                picture.asImageBitmap(), person.name,
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(0f, person.focus),
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(person.name.take(1), color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

// Animated profile picture: floats, breathes, has a spinning ring and twinkling stars.
@Composable
private fun NpLivePicture(picture: Bitmap?, person: NpPerson, modifier: Modifier) {
    val t = rememberInfiniteTransition(label = "pfp")
    val spin = t.animateFloat(
        0f, 360f, infiniteRepeatable(tween(4500, easing = LinearEasing)), label = "ring"
    )
    val float = t.animateFloat(
        -1f, 1f,
        infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "float"
    )
    val twinkle = t.animateFloat(
        0f, 6.2831855f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "twinkle"
    )
    val move = AppSettings.motion

    Box(modifier.size(150.dp), contentAlignment = Alignment.Center) {
        Canvas(
            Modifier
                .size(130.dp)
                .graphicsLayer { rotationZ = if (move) spin.value else 0f }
        ) {
            drawCircle(
                Brush.sweepGradient(
                    listOf(person.colour, Color.Transparent, Color.White, Color.Transparent, person.colour)
                ),
                style = Stroke(4.dp.toPx())
            )
        }
        Box(
            Modifier.graphicsLayer {
                if (move) {
                    translationY = float.value * 4.dp.toPx()
                    val s = 1f + float.value * 0.025f
                    scaleX = s
                    scaleY = s
                }
            }
        ) {
            NpPicture(picture, person, 116.dp, Modifier)
        }
        Canvas(Modifier.fillMaxSize()) {
            // x, y (0 to 1), size, start time
            val stars = listOf(
                floatArrayOf(0.88f, 0.18f, 11f, 0f),
                floatArrayOf(0.10f, 0.30f, 7f, 2.1f),
                floatArrayOf(0.82f, 0.84f, 8f, 4.2f),
                floatArrayOf(0.18f, 0.86f, 5f, 1.2f)
            )
            for (star in stars) {
                val glow = if (move) abs(sin(twinkle.value / 2f + star[3])) else 1f
                val c = Offset(size.width * star[0], size.height * star[1])
                val r = star[2].dp.toPx() * (0.4f + 0.6f * glow)
                val k = r * 0.22f
                val path = Path().apply {
                    moveTo(c.x, c.y - r)
                    lineTo(c.x + k, c.y - k)
                    lineTo(c.x + r, c.y)
                    lineTo(c.x + k, c.y + k)
                    lineTo(c.x, c.y + r)
                    lineTo(c.x - k, c.y + k)
                    lineTo(c.x - r, c.y)
                    lineTo(c.x - k, c.y - k)
                    close()
                }
                drawPath(path, Color.White.copy(alpha = glow.coerceIn(0.15f, 1f)))
            }
        }
    }
}
