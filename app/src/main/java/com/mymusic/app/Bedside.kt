package com.mymusic.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// A big live clock with small album art.
@Composable
fun BedsideStage(song: Song?, playing: Boolean, boxSize: Dp) {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(1000)
        }
    }
    val time = SimpleDateFormat("hh:mm", Locale.getDefault()).format(now)
    val date = SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(now)
    val big = with(LocalDensity.current) { (boxSize * 0.28f).toSp() }

    Column(
        Modifier.size(boxSize),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(date, color = Color.White.copy(alpha = 0.7f), fontSize = 18.sp)
        Text(time, color = Color.White, fontSize = big, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(18.dp))
        ArtImage(song, boxSize * 0.38f, if (playing) 24.dp else 60.dp)
    }
}
