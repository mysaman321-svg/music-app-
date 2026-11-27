package com.mymusic.app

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

@Composable
fun ProfileScreen(holder: PlayerHolder, store: Store, onStats: () -> Unit, onRecap: () -> Unit) {
    val ctx = LocalContext.current
    val h = store.seconds / 3600
    val m = (store.seconds % 3600) / 60
    val listening = if (h > 0) "${h}h ${m}m" else "${m}m"
    val totalPlays = store.counts.values.sum()

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 210.dp)
    ) {
        item {
            Text(
                "Hello again!", color = Color.White, fontSize = 30.sp,
                fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 18.dp)
            )
            Text("Melody", color = Muted, fontSize = 15.sp)
            Spacer(Modifier.height(18.dp))
            StatCard(Modifier.fillMaxWidth(), listening, "Total listening time")
            Text(
                "View Stats >", color = Accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 10.dp, start = 4.dp).clickable(onClick = onStats)
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(Modifier.weight(1f), "$totalPlays", "Songs played")
                StatCard(Modifier.weight(1f), "${holder.songs.size}", "Songs on phone")
            }
            Spacer(Modifier.height(20.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF3B2A8F), Color(0xFF6C4DE0))))
                    .clickable(onClick = onRecap)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Monthly recap", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("Scratch your card to see this month", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
                }
                Icon(Icons.Rounded.KeyboardArrowRight, null, tint = Color.White, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(26.dp))
            Text("Socials", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF833AB4), Color(0xFFFD1D1D), Color(0xFFFCB045))
                        )
                    )
                    .clickable {
                        ctx.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://instagram.com/$INSTAGRAM_HANDLE")
                            )
                        )
                    }
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Instagram", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("@$INSTAGRAM_HANDLE", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
                }
                Icon(
                    Icons.Rounded.KeyboardArrowRight, null,
                    tint = Color.White, modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(26.dp))
            Text("About", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(CardBg)
                    .padding(18.dp)
            ) {
                Text("Melody 1.0", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text("Made by @$INSTAGRAM_HANDLE", color = Muted, fontSize = 14.sp)
            }
        }
    }
}
