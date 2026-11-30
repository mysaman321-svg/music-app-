package com.mymusic.app

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class AppIconDef(
    val alias: String,
    val key: String,
    val name: String,
    val c1: Color,
    val c2: Color
)

val APP_ICONS = listOf(
    AppIconDef("IconVinyl", "vinyl", "Vinyl", Color(0xFF3A2A6B), Color(0xFF120C24)),
    AppIconDef("IconBars", "bars", "Bars", Color(0xFFFF512F), Color(0xFFDD2476)),
    AppIconDef("IconNote", "note", "Note", Color(0xFF00C6FF), Color(0xFF0072FF)),
    AppIconDef("IconPhones", "phones", "Phones", Color(0xFF11998E), Color(0xFF38EF7D)),
    AppIconDef("IconPlay", "play", "Play", Color(0xFF8E2DE2), Color(0xFF4A00E0)),
    AppIconDef("IconCassette", "cassette", "Cassette", Color(0xFFF7971E), Color(0xFFFFD200)),
    AppIconDef("IconMic", "mic", "Mic", Color(0xFFFC466B), Color(0xFF3F5EFB)),
    AppIconDef("IconMono", "mono", "Mono", Color(0xFF2B2D31), Color(0xFF0D0E10)),
    AppIconDef("IconWave", "wave", "Wave", Color(0xFF00B4DB), Color(0xFF0F2B5B)),
    AppIconDef("IconPiano", "piano", "Piano", Color(0xFF3A1C71), Color(0xFFD76D77)),
    AppIconDef("IconHeart", "heart", "Heart", Color(0xFFFF5F6D), Color(0xFFFFC371)),
    AppIconDef("IconSpeaker", "speaker", "Speaker", Color(0xFF00F260), Color(0xFF0575E6))
)

// Switches the icon on the phone's home screen.
object LauncherIcon {
    private const val KEY = "launcher_icon"

    private fun prefs(ctx: Context) =
        ctx.getSharedPreferences("melody_icon", Context.MODE_PRIVATE)

    fun current(ctx: Context): String = prefs(ctx).getString(KEY, "IconVinyl") ?: "IconVinyl"

    fun apply(ctx: Context, alias: String) {
        if (APP_ICONS.none { it.alias == alias }) return
        val pkg = MainActivity::class.java.name.substringBeforeLast('.')
        try {
            val pm = ctx.packageManager
            // Turn the new icon on first, then turn all the others off.
            pm.setComponentEnabledSetting(
                ComponentName(ctx.packageName, "$pkg.$alias"),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            for (d in APP_ICONS) {
                if (d.alias == alias) continue
                pm.setComponentEnabledSetting(
                    ComponentName(ctx.packageName, "$pkg.${d.alias}"),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
            prefs(ctx).edit().putString(KEY, alias).apply()
        } catch (e: Exception) {
        }
    }
}
// Card for the settings panel: tap an icon to use it on the home screen.
@Composable
fun IconPickerCard(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var current by remember { mutableStateOf(LauncherIcon.current(ctx)) }
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Color(0xFF17171B))
            .padding(18.dp)
    ) {
        Text("App icon", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text("Phone ki home screen ka icon", color = Color(0xFF9A9AA8), fontSize = 13.sp)
        Spacer(Modifier.height(14.dp))
        for (rowItems in APP_ICONS.chunked(4)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (d in rowItems) {
                    IconTile(d, current == d.alias) {
                        LauncherIcon.apply(ctx, d.alias)
                        current = d.alias
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun IconTile(d: AppIconDef, selected: Boolean, onClick: () -> Unit) {
    val ctx = LocalContext.current
    val resId = remember(d.key) {
        ctx.resources.getIdentifier("ml_fg_" + d.key, "drawable", ctx.packageName)
    }
    Column(
        Modifier
            .width(56.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(listOf(d.c1, d.c2)))
                .then(
                    if (selected) Modifier.border(2.dp, Color.White, RoundedCornerShape(16.dp))
                    else Modifier
                )
        ) {
            if (resId != 0) {
                Image(
                    painterResource(resId), null,
                    Modifier.fillMaxSize().scale(1.5f)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            d.name,
            color = if (selected) Color.White else Color(0xFF9A9AA8),
            fontSize = 11.sp, maxLines = 1
        )
    }
}
