package com.mymusic.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Wraps the whole app and adds a settings panel on the right side.
@Composable
fun SettingsDrawer(content: @Composable () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        content()
        BackHandler(enabled = open) { open = false }

        // Small handle on the right edge.
        if (!open) {
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .width(22.dp)
                    .height(64.dp)
                    .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
                    .background(Color.White.copy(alpha = 0.16f))
                    .clickable { open = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Settings, "Settings", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
        AnimatedVisibility(open, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .pointerInput(Unit) { detectTapGestures { open = false } }
            )
        }
        AnimatedVisibility(
            open,
            modifier = Modifier.align(Alignment.CenterEnd),
            enter = slideInHorizontally { it },
            exit = slideOutHorizontally { it }
        ) {
            MaterialTheme(colorScheme = darkColorScheme()) {
                SettingsPanel { open = false }
            }
        }
    }
}

@Composable
private fun SettingsPanel(onClose: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth(0.86f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(topStart = 30.dp, bottomStart = 30.dp))
            .background(Color(0xFF101014))
            .pointerInput(Unit) { detectTapGestures { } }
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Settings", color = Color.White, fontSize = 30.sp,
                fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, "Close", tint = Color.White)
            }
        }
        SettingCard("App icon") {
            IconPicker()
        }
        SettingCard("Look") {
            ThemePicker()
        }
        SettingCard("Colour palette") {
            PalettePicker()
        }
        SettingCard("Player style") {
            StylePicker(AppSettings.style) {
                AppSettings.style = it
                AppSettings.save()
            }
        }
        SettingCard("Cover rounding: ${AppSettings.rounding.toInt()}") {
            Text("Applies to the Flagship cover", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
            EditSlider("", AppSettings.rounding, 0f..80f, { AppSettings.rounding = it }) {
                AppSettings.save()
            }
        }
        SettingCard("Lyrics animation") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Glow", "Fill", "Slide").forEachIndexed { i, name ->
                    val selected = AppSettings.lyricsStyle == i
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) Color.White else Color.White.copy(alpha = 0.12f))
                            .clickable {
                                AppSettings.lyricsStyle = i
                                AppSettings.save()
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            name, color = if (selected) Color.Black else Color.White,
                            fontSize = 14.sp, fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
        SettingCard("Animation") {
            EditSwitch("Animations", AppSettings.motion) {
                AppSettings.motion = it
                AppSettings.save()
            }
            EditSlider("Record speed", AppSettings.recordSpeed, 0.3f..2f, { AppSettings.recordSpeed = it }) {
                AppSettings.save()
            }
        }
        SettingCard("Instagram") {
            InstagramField()
        }
        SettingCard("Feedback") {
            HapticsSwitchRow()
        }
        SettingCard("Background") {
            EditSwitch("Blur art", AppSettings.blur) {
                AppSettings.blur = it
                AppSettings.save()
            }
        }
        TextButton(onClick = { AppSettings.reset() }) {
            Text("Reset settings", color = Color(0xFFFF5C8A))
        }
    }
}

@Composable
private fun SettingCard(title: String, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF1C1C22))
            .padding(16.dp)
    ) {
        Text(title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        content()
    }
}
