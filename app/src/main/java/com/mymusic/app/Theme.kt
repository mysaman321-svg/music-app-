package com.mymusic.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Look presets: the shape of cards. The number is saved in AppSettings.theme.
object Looks {
    const val PLAIN = 0
    const val GLASS = 1
    const val BRUTAL = 2
    val names = listOf("Plain", "Glass", "Brutal")
}

// A palette is a full set of colours. DS reads from the one that is selected.
class Pal(
    val name: String,
    val ink: Color,        // screen background
    val panel: Color,      // cards
    val paper: Color,      // text and borders
    val accent: Color,
    val accentEdge: Color,
    val violet: Color,
    val pink: Color,
    val muted: Color
)

object Palettes {
    val all = listOf(
        Pal(
            "Classic",
            Color(0xFF0C0C0F), Color(0xFF17171C), Color(0xFFF3F0E8),
            Color(0xFFD7FF3A), Color(0xFF7D9400), Color(0xFF9B84FF), Color(0xFFFF5C8A),
            Color(0xFF9D9CA6)
        ),
        Pal(
            "Moonlit",
            Color(0xFF1E1A22), Color(0xFF2A242E), Color(0xFFF2DFC0),
            Color(0xFFE8C99A), Color(0xFF8A6A55), Color(0xFF9C8AA8), Color(0xFFD9A28A),
            Color(0xFFA89A92)
        ),
        Pal(
            "Midnight",
            Color(0xFF0E1230), Color(0xFF181D45), Color(0xFFE6F1FF),
            Color(0xFFBFE9FF), Color(0xFF4F7F9C), Color(0xFF8E7CF0), Color(0xFFC27BC8),
            Color(0xFF8D96B8)
        ),
        Pal(
            "Tulip",
            Color(0xFFF3E9DF), Color(0xFFFBF5EE), Color(0xFF4A2E35),
            Color(0xFFD96A7E), Color(0xFF9E4A5A), Color(0xFFA9B09A), Color(0xFFEBA8B2),
            Color(0xFF8E7C80)
        ),
        Pal(
            "Rose garden",
            Color(0xFF0D1411), Color(0xFF16201B), Color(0xFFF3E6CF),
            Color(0xFFF0A58C), Color(0xFFA8624D), Color(0xFF7FA08A), Color(0xFFE58A8A),
            Color(0xFF8FA096)
        )
    )
    val cur: Pal get() = all[AppSettings.palette.coerceIn(0, all.lastIndex)]
}

// Chips for the Look presets. Put inside a settings card.
@Composable
fun ThemePicker() {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Looks.names.forEachIndexed { i, name ->
            val on = AppSettings.theme == i
            Text(
                name,
                color = if (on) Color.Black else Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (on) Color.White else Color.White.copy(alpha = 0.12f))
                    .clickable {
                        AppSettings.theme = i
                        AppSettings.save()
                    }
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            )
        }
    }
}

// Chips for the colour palettes, each with a small colour dot.
@Composable
fun PalettePicker() {
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Palettes.all.forEachIndexed { i, p ->
            val on = AppSettings.palette == i
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(if (on) Color.White else Color.White.copy(alpha = 0.12f))
                    .clickable {
                        AppSettings.palette = i
                        AppSettings.save()
                    }
                    .padding(start = 10.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(p.accent)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    p.name,
                    color = if (on) Color.Black else Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
