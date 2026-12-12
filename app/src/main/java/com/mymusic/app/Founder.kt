package com.mymusic.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// A person who gets a special hello. Change names or add more here.
class Vip(val id: String, val name: String, val tag: String, val badge: String)

// Only a fun extra. Anyone can type any id, so this is not a real login.
object Founder {
    var seen by mutableStateOf(false)

    val vips = listOf(
        Vip(INSTAGRAM_HANDLE, USER_NAME, "FOUNDER OF MELODY", "FOUNDER"),
        Vip("jacky.satoru", "Jacky", "MELODY BRO", "BRO")
    )

    fun clean(s: String): String = s.trim().removePrefix("@").replace(" ", "").lowercase()

    val current: Vip?
        get() = if (AppSettings.insta.isEmpty()) null else vips.firstOrNull { clean(it.id) == AppSettings.insta }

    val isFounder: Boolean
        get() = AppSettings.insta.isNotEmpty() && AppSettings.insta == clean(INSTAGRAM_HANDLE)
}

// Settings card body: the user's Instagram id.
@Composable
fun InstagramField() {
    Text(
        "Shown on your lyric story cards",
        color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp
    )
    Spacer(Modifier.height(8.dp))
    NameField(AppSettings.insta, "your_instagram_id") {
        AppSettings.insta = Founder.clean(it)
        AppSettings.save()
    }
    val vip = Founder.current
    if (vip != null) {
        Spacer(Modifier.height(8.dp))
        Text("${vip.badge} mode on", color = Accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

// Full screen hello for the founder. Closes by itself or on tap.
@Composable
fun FounderWelcome() {
    val vip = Founder.current
    if (vip == null || Founder.seen) return
    LaunchedEffect(Unit) {
        delay(3200)
        Founder.seen = true
    }
    val pop = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) {
        pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessLow))
    }
    val t = rememberInfiniteTransition(label = "crown")
    val glow by t.animateFloat(
        0.35f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "glow"
    )
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xE6000000))
            .pointerInput(Unit) { detectTapGestures { Founder.seen = true } },
        contentAlignment = Alignment.Center
    ) {
        Column(Modifier.scale(pop.value), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(listOf(Accent.copy(alpha = 0.55f * glow), Color.Transparent))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Star, null, tint = Accent, modifier = Modifier.size(60.dp))
            }
            Spacer(Modifier.height(18.dp))
            Text(
                "Hello, ${vip.name}", color = Color.White, fontSize = 38.sp,
                fontWeight = FontWeight.Black
            )
            Spacer(Modifier.height(6.dp))
            Text(
                vip.tag, color = Accent, fontSize = 14.sp,
                fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, letterSpacing = 3.sp
            )
            Spacer(Modifier.height(14.dp))
            Text("@${AppSettings.insta}", color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp)
        }
    }
}
