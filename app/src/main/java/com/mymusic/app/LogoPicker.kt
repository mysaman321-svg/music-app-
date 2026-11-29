package com.mymusic.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Ek logo ka poora look.
class LogoStyle(
    val id: String,
    val group: String,
    val name: String,
    val bg: Color,
    val disc: Color,
    val ring: Color,
    val label: Color,
    val hole: Color,
    val outline: Boolean
)

private val DARK = Color(0xFF1B1530)
private val PURPLE = Color(0xFF9B84FF)

val LOGO_STYLES: List<LogoStyle> = listOf(
    LogoStyle("default", "Melody", "Default", DARK, Color(0xFF0B0B0F), Color(0xFF2C2547), PURPLE, DARK, false),
    LogoStyle("white", "Melody", "White", Color(0xFFEDEDF2), DARK, Color(0xFF3A3358), PURPLE, Color(0xFFEDEDF2), false),
    LogoStyle("black", "Melody", "Black", Color.Black, Color(0xFF17171B), Color(0xFF2A2A30), Color.White, Color.Black, false),
    LogoStyle("accent", "Melody", "Purple", PURPLE, DARK, Color(0xFF3A3358), Color.White, PURPLE, false),
    LogoStyle("clear", "Melody", "Transparent", Color.Transparent, Color.White, Color(0xFFCFCFD8), PURPLE, Color(0xFF14141A), false),
    LogoStyle("o_default", "Melody outline", "Outline", DARK, Color.White, Color.White, PURPLE, DARK, true),
    LogoStyle("o_white", "Melody outline", "White", Color(0xFFEDEDF2), DARK, DARK, PURPLE, Color(0xFFEDEDF2), true),
    LogoStyle("o_black", "Melody outline", "Black", Color.Black, Color.White, Color.White, Color.White, Color.Black, true),
    LogoStyle("o_accent", "Melody outline", "Purple", PURPLE, Color.White, Color.White, Color.White, PURPLE, true)
)

fun resolveLogo(id: String, hue: Float): LogoStyle {
    if (id == "custom") {
        val bg = Color.hsv(hue, 0.55f, 0.78f)
        return LogoStyle("custom", "Custom", "Custom", bg, Color(0xFF0B0B0F), Color.hsv(hue, 0.4f, 0.35f), Color.White, bg, false)
    }
    return LOGO_STYLES.firstOrNull { it.id == id } ?: LOGO_STYLES[0]
}

// Logo ki choice yahan save hoti hai (AppSettings ko chhua nahi).
object LogoSettings {
    var styleId by mutableStateOf("default")
    var hue by mutableFloatStateOf(170f)

    private var prefs: SharedPreferences? = null

    fun load(context: Context) {
        val p = context.getSharedPreferences("logo_ui", 0)
        prefs = p
        styleId = p.getString("style", "default") ?: "default"
        hue = p.getFloat("hue", 170f)
    }

    fun select(id: String) {
        styleId = id
        prefs?.edit()?.putString("style", id)?.apply()
    }

    fun changeHue(h: Float) {
        hue = h
        prefs?.edit()?.putFloat("hue", h)?.apply()
    }

    fun current(): LogoStyle = resolveLogo(styleId, hue)
}

// App ke andar kahin bhi: MelodyLogo(40.dp)
@Composable
fun MelodyLogo(
    logoSize: Dp,
    style: LogoStyle = resolveLogo(LogoSettings.styleId, LogoSettings.hue),
    modifier: Modifier = Modifier
) {
    Canvas(modifier.size(logoSize)) {
        val s = this.size.minDimension
        val c = Offset(s / 2f, s / 2f)
        if (style.bg.alpha > 0f) {
            drawRoundRect(style.bg, cornerRadius = CornerRadius(s * 0.24f, s * 0.24f))
        }
        if (!style.outline) {
            drawCircle(style.disc, radius = s * 0.32f, center = c)
            drawCircle(style.ring, radius = s * 0.25f, center = c, style = Stroke(width = s * 0.012f))
            drawCircle(style.ring, radius = s * 0.19f, center = c, style = Stroke(width = s * 0.012f))
            drawCircle(style.label, radius = s * 0.10f, center = c)
            drawCircle(style.hole, radius = s * 0.022f, center = c)
        } else {
            drawCircle(style.disc, radius = s * 0.30f, center = c, style = Stroke(width = s * 0.05f))
            drawCircle(style.ring.copy(alpha = 0.45f), radius = s * 0.19f, center = c, style = Stroke(width = s * 0.02f))
            drawCircle(style.label, radius = s * 0.07f, center = c)
        }
    }
}

// Settings me daalne wala card: current logo, aur kholne par saare samples.
@Composable
fun LogoPickerCard(modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    val cur = resolveLogo(LogoSettings.styleId, LogoSettings.hue)
    val angle by animateFloatAsState(if (open) 180f else 0f, label = "chev")

    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Color(0xFF17171B))
            .animateContentSize()
            .padding(18.dp)
    ) {
        Text("Icons", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth().clickable { open = !open },
            verticalAlignment = Alignment.CenterVertically
        ) {
            MelodyLogo(58.dp, cur)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(cur.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Text("Melody", color = Color(0xFF9A9AA8), fontSize = 14.sp)
            }
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.KeyboardArrowDown, null,
                    tint = Color.White, modifier = Modifier.size(24.dp).rotate(angle)
                )
            }
        }
        if (open) {
            for (g in listOf("Melody", "Melody outline")) {
                Spacer(Modifier.height(18.dp))
                Text(g, color = Color(0xFF9A9AA8), fontSize = 14.sp)
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (st in LOGO_STYLES.filter { it.group == g }) {
                        LogoTile(st, LogoSettings.styleId == st.id) { LogoSettings.select(st.id) }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("Custom", color = Color(0xFF9A9AA8), fontSize = 14.sp)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                LogoTile(
                    resolveLogo("custom", LogoSettings.hue),
                    LogoSettings.styleId == "custom"
                ) { LogoSettings.select("custom") }
                Spacer(Modifier.width(14.dp))
                Slider(
                    value = LogoSettings.hue,
                    onValueChange = {
                        LogoSettings.changeHue(it)
                        LogoSettings.select("custom")
                    },
                    valueRange = 0f..360f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "Ye app ke andar ka logo badalta hai.",
                color = Color(0xFF9A9AA8), fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun LogoTile(style: LogoStyle, selected: Boolean, onClick: () -> Unit) {
    Column(
        Modifier
            .width(78.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .padding(2.dp)
                .then(
                    if (selected) Modifier.border(2.dp, Color(0xFF9B84FF), RoundedCornerShape(20.dp))
                    else Modifier
                )
                .padding(4.dp)
        ) {
            MelodyLogo(60.dp, style)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            style.name,
            color = if (selected) Color.White else Color(0xFF9A9AA8),
            fontSize = 12.sp, maxLines = 1,
            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center
        )
    }
}
