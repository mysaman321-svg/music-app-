package com.mymusic.app

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

private val PanelColor = Color(0xFF19191C)

// MainActivity me MelodyApp ko isse lapet do: WelcomeGate { MelodyApp(...) }
@Composable
fun WelcomeGate(content: @Composable () -> Unit) {
    var done by remember { mutableStateOf(MelodyAccount.onboarded) }
    Crossfade(targetState = done, animationSpec = tween(500), label = "gate") { d ->
        if (d) content() else WelcomeFlow { done = true }
    }
}

@Composable
fun WelcomeFlow(onDone: () -> Unit) {
    var step by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf("") }
    val usrPreview = remember { "USR#" + Random.nextLong(10000000000L, 99999999999L) }

    Box(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding()) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                .background(PanelColor)
        ) {
            Crossfade(targetState = step, animationSpec = tween(450), label = "step") { s ->
                when (s) {
                    0 -> WelcomeStep { step = 1 }
                    1 -> ProfileStep(name, usrPreview, { name = it }) {
                        MelodyAccount.create(name, usrPreview)
                        step = 2
                    }
                    2 -> HelloStep { step = 3 }
                    else -> ReadyStep(onDone)
                }
            }
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
                    .width(44.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.35f))
            )
        }
    }
}

@Composable
private fun WelcomeStep(onNext: () -> Unit) {
    val t = rememberInfiniteTransition(label = "w")
    val bob by t.animateFloat(
        0f, 1f, infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob"
    )
    val words = listOf("WELCOME", "\u0938\u094D\u0935\u093E\u0917\u0924 \u0939\u0948", "BIENVENIDO", "\u6B22\u8FCE", "BEM-VINDO", "WELCOME")
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onNext() } }) {
        Column(Modifier.fillMaxSize().padding(top = 250.dp)) {
            words.forEachIndexed { i, w ->
                Text(
                    w,
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.13f),
                        fontSize = 60.sp,
                        fontWeight = FontWeight.Bold,
                        drawStyle = Stroke(width = 2f)
                    ),
                    softWrap = false, maxLines = 1,
                    modifier = Modifier
                        .offset(x = if (i % 2 == 0) (-30).dp else 40.dp)
                        .wrapContentWidth(Alignment.Start, unbounded = true)
                )
            }
        }
        Column(Modifier.padding(start = 28.dp, top = 56.dp)) {
            Text("Welcome to", color = Color.White.copy(alpha = 0.85f), fontSize = 22.sp)
            Text(
                "Melody", color = Color.White, fontSize = 48.sp,
                fontWeight = FontWeight.Bold, letterSpacing = (-1).sp
            )
        }
        MelodyLogo(
            210.dp,
            modifier = Modifier.align(Alignment.Center).offset(y = (-20 - 14 * bob).dp)
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 28.dp, bottom = 40.dp)
        ) {
            Text("Let's start listening!", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("Tap anywhere to continue", color = Muted, fontSize = 15.sp)
        }
    }
}

private fun pickBitmap(context: android.content.Context, uri: android.net.Uri): Bitmap? =
    loadAvatarFrom(context, uri)

@Composable
private fun ProfileStep(name: String, usrPreview: String, onName: (String) -> Unit, onNext: () -> Unit) {
    val context = LocalContext.current
    var avatar by remember { mutableStateOf<Bitmap?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val b = pickBitmap(context, uri)
            if (b != null) {
                avatar = b
                MelodyAccount.setAvatar(b)
            }
        }
    }
    val ready = name.isNotBlank()
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .navigationBarsPadding()
            .imePadding()
    ) {
        Spacer(Modifier.height(34.dp))
        MelodyLogo(40.dp)
        Spacer(Modifier.height(18.dp))
        Text(
            "Let's create your profile!", color = Color.White, fontSize = 34.sp,
            fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp, lineHeight = 38.sp
        )
        Spacer(Modifier.height(20.dp))
        Text("what's your username?", color = Color.White.copy(alpha = 0.9f), fontSize = 16.sp)
        Spacer(Modifier.height(8.dp))
        BasicTextField(
            value = name,
            onValueChange = { if (it.length <= 18) onName(it) },
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium),
            cursorBrush = SolidColor(Accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (ready) onNext() }),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF2A2A2E))
                .padding(horizontal = 18.dp, vertical = 16.dp),
            decorationBox = { inner ->
                Box {
                    if (name.isEmpty()) Text("username", color = Muted, fontSize = 18.sp)
                    inner()
                }
            }
        )
        Spacer(Modifier.height(22.dp))
        Text("Set a profile picture here!", color = Color.White.copy(alpha = 0.9f), fontSize = 16.sp)
        Spacer(Modifier.height(8.dp))
        AccountIdCard(
            name = name, usr = usrPreview, joinedAt = 0L, avatar = avatar, silver = false,
            onAvatarClick = { picker.launch("image/*") }
        )
        Spacer(Modifier.weight(1f))
        Text(
            "Melody keeps your data on your phone.", color = Muted, fontSize = 13.sp,
            modifier = Modifier.padding(bottom = 10.dp)
        )
        Box(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 18.dp)
                .clip(CircleShape)
                .background(if (ready) Color.White else Color(0xFF3A3A40))
                .then(if (ready) Modifier.clickable(onClick = onNext) else Modifier)
                .padding(vertical = 17.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "Next", fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
                color = if (ready) Color.Black else Color(0xFF8A8A92)
            )
        }
    }
}

@Composable
private fun HelloStep(onNext: () -> Unit) {
    val t = rememberInfiniteTransition(label = "h")
    val phase by t.animateFloat(
        0f, 1f, infiniteRepeatable(tween(3600, easing = LinearEasing)), label = "ph"
    )
    val tilt by t.animateFloat(
        -9f, -3f, infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "tilt"
    )
    val sway by t.animateFloat(
        -14f, 14f, infiniteRepeatable(tween(3000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "sway"
    )
    val dots = remember { List(40) { floatArrayOf(Random.nextFloat(), Random.nextFloat(), 0.4f + Random.nextFloat()) } }
    LaunchedEffect(Unit) {
        delay(3600)
        onNext()
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF0D0D0F))
            .pointerInput(Unit) { detectTapGestures { onNext() } }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.33f), Color.Transparent),
                    center = Offset(size.width / 2f, size.height * 0.34f),
                    radius = size.width * 0.8f
                )
            )
            for (d in dots) {
                val y = ((d[1] - phase * d[2]) % 1f + 1f) % 1f
                drawCircle(
                    Color.White.copy(alpha = 0.3f + 0.4f * d[0]),
                    radius = 2f + 3f * d[2],
                    center = Offset(d[0] * size.width, y * size.height)
                )
            }
        }
        AccountIdCard(
            MelodyAccount.name, MelodyAccount.usr, MelodyAccount.joinedAt, MelodyAccount.avatar, true,
            Modifier
                .align(Alignment.Center)
                .offset(y = (-90).dp)
                .padding(horizontal = 28.dp)
                .graphicsLayer {
                    rotationZ = tilt
                    rotationY = sway
                    cameraDistance = 14f * density
                }
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 28.dp, bottom = 60.dp)
        ) {
            Text("Hello!", color = Color.White, fontSize = 60.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp)
            Text("welcome to Melody!", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ReadyStep(onDone: () -> Unit) {
    val pop = remember { Animatable(0f) }
    val t = rememberInfiniteTransition(label = "r")
    val bob by t.animateFloat(
        0f, 1f, infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob"
    )
    LaunchedEffect(Unit) {
        pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 200f))
        delay(1800)
        onDone()
    }
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onDone() } }) {
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(58.dp)
                    .scale(pop.value)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text("You're good to go", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(36.dp))
            AccountIdCard(
                MelodyAccount.name, MelodyAccount.usr, MelodyAccount.joinedAt, MelodyAccount.avatar, true,
                Modifier
                    .padding(horizontal = 36.dp)
                    .graphicsLayer {
                        rotationZ = -6f + 3f * bob
                        translationY = -14f * bob * density
                    }
            )
        }
    }
}
