package com.mymusic.app

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Sleep timer: UI band ho ya screen badle, timer chalta rehta hai (app process zinda ho tab tak).
object SleepTimer {
    var endsAt by mutableLongStateOf(0L)
        private set
    var now by mutableLongStateOf(0L)
        private set
    var endOfSong by mutableStateOf(false)
        private set

    val active: Boolean get() = endsAt > 0L || endOfSong

    private var job: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    fun remainingMs(): Long = (endsAt - now).coerceAtLeast(0L)

    fun startMinutes(holder: PlayerHolder, minutes: Int) {
        cancel()
        now = SystemClock.elapsedRealtime()
        endsAt = now + minutes * 60_000L
        job = scope.launch {
            while (true) {
                now = SystemClock.elapsedRealtime()
                if (now >= endsAt) {
                    finish(holder)
                    break
                }
                delay(500)
            }
        }
    }

    fun startEndOfSong(holder: PlayerHolder) {
        cancel()
        endOfSong = true
        val id = holder.current?.id
        job = scope.launch {
            while (true) {
                val left = holder.durationMs - holder.positionMs
                if (holder.current?.id != id || (holder.durationMs > 0L && left <= 700L)) {
                    finish(holder)
                    break
                }
                delay(250)
            }
        }
    }

    private fun finish(holder: PlayerHolder) {
        if (holder.isPlaying) holder.toggle()
        cancel()
    }

    fun cancel() {
        job?.cancel()
        job = null
        endsAt = 0L
        endOfSong = false
    }
}

private fun clock(ms: Long): String {
    val total = (ms / 1000).toInt()
    val m = total / 60
    val s = total % 60
    return "$m:${if (s < 10) "0" else ""}$s"
}

// Player me chhota countdown chip
@Composable
fun SleepChip(modifier: Modifier = Modifier, onClick: () -> Unit) {
    if (!SleepTimer.active) return
    val text = if (SleepTimer.endOfSong) "END OF SONG" else clock(SleepTimer.remainingMs())
    Row(
        modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.4f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Timer, null, tint = Accent, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun SleepOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        label,
        color = if (selected) Color.Black else Color.White,
        fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) Accent else Color.White.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp)
    )
}

// EditSheet ke andar daalo: EditSheet(...) { SleepPickerBody(holder) { sheetOpen = false } }
@Composable
fun SleepPickerBody(holder: PlayerHolder, onPicked: () -> Unit) {
    val haptic = rememberHaptic()
    Text("Sleep timer", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(15, 30, 60).forEach { m ->
            SleepOption("$m min", SleepTimer.active && !SleepTimer.endOfSong && SleepTimer.remainingMs() in 1L..(m * 60_000L)) {
                haptic.click()
                SleepTimer.startMinutes(holder, m)
                onPicked()
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SleepOption("End of song", SleepTimer.endOfSong) {
            haptic.click()
            SleepTimer.startEndOfSong(holder)
            onPicked()
        }
        SleepOption("Off", !SleepTimer.active) {
            haptic.click()
            SleepTimer.cancel()
            onPicked()
        }
    }
}
