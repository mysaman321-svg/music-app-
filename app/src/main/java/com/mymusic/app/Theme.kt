package com.mymusic.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Look presets. The number is saved in AppSettings.theme. 0 is the default.
object Looks {
    const val PLAIN = 0
    const val GLASS = 1
    const val BRUTAL = 2
    val names = listOf("Plain", "Glass", "Brutal")
}

// Row of chips. Put this inside the settings drawer.
@Composable
fun ThemePicker() {
    Column {
        Text("Look", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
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
                        .background(if (on) Color.White else Color.White.copy(alpha = 0.1f))
                        .clickable {
                            AppSettings.theme = i
                            AppSettings.save()
                        }
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }
    }
}
