package com.mymusic.app

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// alias = name in AndroidManifest.xml, image = file name in res/mipmap
private class IconOption(val alias: String, val label: String, val image: String, val group: String)

private val ICON_OPTIONS = listOf(
    IconOption("IconOriginal", "Original", "ic_launcher", "Classic"),
    IconOption("IconViolet", "Violet", "ml_icon_violet", "Classic"),
    IconOption("IconMidnight", "Midnight", "ml_icon_midnight", "Classic"),
    IconOption("IconSnow", "Snow", "ml_icon_snow", "Classic"),
    IconOption("IconBeat", "Beat", "ml_icon_beat", "Creative"),
    IconOption("IconVinyl", "Vinyl", "ml_icon_vinyl", "Creative"),
    IconOption("IconPfp", "My pfp", "ml_icon_pfp", "Anime")
)

private fun iconComponent(context: Context, alias: String) =
    ComponentName(context.packageName, "com.mymusic.app.$alias")

private fun currentIcon(context: Context): String = ICON_OPTIONS.firstOrNull {
    try {
        context.packageManager.getComponentEnabledSetting(iconComponent(context, it.alias)) ==
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    } catch (e: Exception) {
        false
    }
}?.alias ?: "IconOriginal"

// Turns on the new icon first, then turns off the rest, so the app never has zero icons.
private fun applyIcon(context: Context, alias: String): Boolean = try {
    val manager = context.packageManager
    manager.setComponentEnabledSetting(
        iconComponent(context, alias),
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
        PackageManager.DONT_KILL_APP
    )
    for (other in ICON_OPTIONS) {
        if (other.alias != alias) {
            manager.setComponentEnabledSetting(
                iconComponent(context, other.alias),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        }
    }
    true
} catch (e: Exception) {
    false
}

// Draws the real launcher icon (with the phone's own shape) into a picture.
private fun iconPicture(context: Context, name: String): Bitmap? {
    val id = context.resources.getIdentifier(name, "mipmap", context.packageName)
    if (id == 0) return null
    return try {
        val drawable = context.getDrawable(id) ?: return null
        val bitmap = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, 192, 192)
        drawable.draw(Canvas(bitmap))
        bitmap
    } catch (e: Exception) {
        null
    }
}

@Composable
fun IconPicker() {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(currentIcon(context)) }
    var open by remember { mutableStateOf(false) }
    var asking by remember { mutableStateOf<IconOption?>(null) }
    val pictures = remember { ICON_OPTIONS.associate { it.alias to iconPicture(context, it.image) } }
    val now = ICON_OPTIONS.firstOrNull { it.alias == selected } ?: ICON_OPTIONS.first()
    val arrow by animateFloatAsState(if (open) 180f else 0f, label = "arrow")

    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { open = !open }
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconArt(pictures[now.alias], 56.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(now.label, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("Melody", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
            }
            Icon(
                Icons.Rounded.KeyboardArrowDown, "Show icons",
                tint = Color.White,
                modifier = Modifier.graphicsLayer { rotationZ = arrow }
            )
        }
        AnimatedVisibility(open) {
            Column {
                ICON_OPTIONS.groupBy { it.group }.forEach { (group, options) ->
                    Text(
                        group, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp,
                        modifier = Modifier.padding(top = 12.dp, bottom = 8.dp)
                    )
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        options.forEach { option ->
                            val chosen = option.alias == selected
                            val scale by animateFloatAsState(
                                if (chosen) 1.06f else 1f,
                                spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMediumLow),
                                label = "icon"
                            )
                            Column(
                                Modifier
                                    .width(68.dp)
                                    .clickable { if (!chosen) asking = option },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    Modifier
                                        .graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
                                        }
                                        .border(
                                            2.dp,
                                            if (chosen) Color.White else Color.Transparent,
                                            RoundedCornerShape(20.dp)
                                        )
                                        .padding(5.dp)
                                ) {
                                    IconArt(pictures[option.alias], 54.dp)
                                }
                                Text(
                                    option.label, color = Color.White, fontSize = 11.sp,
                                    maxLines = 1, textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val next = asking
    if (next != null) {
        AlertDialog(
            onDismissRequest = { asking = null },
            containerColor = Color(0xFF17171C),
            title = { Text("Use the ${next.label} icon?", color = Color.White) },
            text = {
                Text(
                    "The app may close once while the icon changes. That is normal.",
                    color = Color.White.copy(alpha = 0.75f)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    asking = null
                    if (applyIcon(context, next.alias)) {
                        selected = next.alias
                    } else {
                        Toast.makeText(context, "Couldn't change the icon", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Change", color = Color(0xFF4DF0B4)) }
            },
            dismissButton = {
                TextButton(onClick = { asking = null }) { Text("Cancel", color = Color.White) }
            }
        )
    }
}

@Composable
private fun IconArt(picture: Bitmap?, size: Dp) {
    if (picture != null) {
        Image(picture.asImageBitmap(), null, Modifier.size(size))
    } else {
        Box(Modifier.size(size))
    }
}
