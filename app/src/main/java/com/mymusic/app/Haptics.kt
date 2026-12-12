package com.mymusic.app

import android.content.Context
import android.content.SharedPreferences
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Haptics ka on/off yahan save hota hai (apni alag memory).
object Haptics {
    var enabled by mutableStateOf(true)
        private set
    private var prefs: SharedPreferences? = null

    fun load(context: Context) {
        val p = context.getSharedPreferences("haptics_ui", 0)
        prefs = p
        enabled = p.getBoolean("on", true)
    }

    fun set(on: Boolean) {
        enabled = on
        prefs?.edit()?.putBoolean("on", on)?.apply()
    }
}

class Haptic(private val view: View) {
    fun light() {
        if (Haptics.enabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun click() {
        if (Haptics.enabled) view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
    }

    fun long() {
        if (Haptics.enabled) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
}

@Composable
fun rememberHaptic(): Haptic {
    val v = LocalView.current
    return remember(v) { Haptic(v) }
}

@Composable
fun PillSwitch(on: Boolean, modifier: Modifier = Modifier) {
    val x by animateDpAsState(if (on) 22.dp else 2.dp, label = "pill")
    Box(
        modifier
            .width(52.dp)
            .height(30.dp)
            .clip(CircleShape)
            .background(if (on) Accent else Color.White.copy(alpha = 0.18f))
    ) {
        Box(
            Modifier
                .offset(x = x, y = 2.dp)
                .size(26.dp)
                .clip(CircleShape)
                .background(if (on) Color.Black else Color.White)
        )
    }
}

// Settings screen me bas ek line: HapticsSwitchRow()
@Composable
fun HapticsSwitchRow(modifier: Modifier = Modifier) {
    val haptic = rememberHaptic()
    Row(
        modifier
            .fillMaxWidth()
            .clickable {
                Haptics.set(!Haptics.enabled)
                haptic.click()
            }
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("Haptics", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text("Light vibration on like, play, tabs and long-press", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
        }
        PillSwitch(Haptics.enabled)
    }
}
