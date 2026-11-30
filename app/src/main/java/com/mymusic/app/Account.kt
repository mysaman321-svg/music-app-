package com.mymusic.app

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// User ka naam, ID number, joined date aur photo. Apni alag memory ("profile_ui").
object MelodyAccount {
    var name by mutableStateOf("")
        private set
    var usr by mutableStateOf("")
        private set
    var joinedAt by mutableLongStateOf(0L)
        private set
    var onboarded by mutableStateOf(false)
        private set
    var avatar by mutableStateOf<Bitmap?>(null)
        private set

    private var prefs: SharedPreferences? = null
    private var dir: File? = null

    fun load(context: Context) {
        val p = context.getSharedPreferences("profile_ui", 0)
        prefs = p
        dir = context.filesDir
        name = p.getString("name", "") ?: ""
        usr = p.getString("usr", "") ?: ""
        joinedAt = p.getLong("joined", 0L)
        onboarded = p.getBoolean("done", false)
        val f = File(context.filesDir, "avatar.png")
        avatar = if (f.exists()) BitmapFactory.decodeFile(f.path) else null
    }

    fun create(newName: String, newUsr: String) {
        val now = System.currentTimeMillis()
        name = newName.trim()
        usr = newUsr
        joinedAt = now
        onboarded = true
        prefs?.edit()
            ?.putString("name", name)
            ?.putString("usr", usr)
            ?.putLong("joined", now)
            ?.putBoolean("done", true)
            ?.apply()
    }

    fun rename(newName: String) {
        name = newName.trim()
        prefs?.edit()?.putString("name", name)?.apply()
    }

    @JvmName("saveAvatar")
    fun setAvatar(bmp: Bitmap) {
        avatar = bmp
        try {
            File(dir, "avatar.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } catch (e: Exception) {
        }
    }
}

fun accountDate(ms: Long): String =
    SimpleDateFormat("dd-MMM-yyyy", Locale.US).format(Date(if (ms == 0L) System.currentTimeMillis() else ms))

fun loadAvatarFrom(context: Context, uri: Uri): Bitmap? = try {
    val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
    val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    if (raw == null) {
        null
    } else {
        val side = minOf(raw.width, raw.height)
        val sq = Bitmap.createBitmap(raw, (raw.width - side) / 2, (raw.height - side) / 2, side, side)
        Bitmap.createScaledBitmap(sq, 400, 400, true)
    }
} catch (e: Exception) {
    null
}

// ID card: dark (profile page) ya silver (welcome animation). Profile page me bhi yahi use hoga.
@Composable
fun AccountIdCard(
    name: String,
    usr: String,
    joinedAt: Long,
    avatar: Bitmap?,
    silver: Boolean,
    modifier: Modifier = Modifier,
    onAvatarClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(22.dp)
    val bg = if (silver) {
        Brush.linearGradient(
            listOf(Color(0xFFF4F4F7), Color(0xFFB4B4BE), Color(0xFFE8E8EE), Color(0xFF9C9CA6))
        )
    } else {
        Brush.linearGradient(listOf(Color(0xFF2E2E33), Color(0xFF26262A)))
    }
    val ink = if (silver) Color(0xFF1B1B1F) else Color.White
    val soft = ink.copy(alpha = 0.55f)
    val shown = name.ifBlank { "{username}" }
    Row(
        modifier
            .fillMaxWidth()
            .aspectRatio(1.75f)
            .clip(shape)
            .background(bg)
    ) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(start = 18.dp, top = 16.dp, bottom = 16.dp)
        ) {
            Text("PROFILE $usr", color = soft, fontSize = 11.sp, fontFamily = FontFamily.Monospace, maxLines = 1)
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF55555C))
                        .then(if (onAvatarClick != null) Modifier.clickable(onClick = onAvatarClick) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    if (avatar != null) {
                        Image(
                            bitmap = avatar.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (onAvatarClick != null) {
                        Text("+", color = Color.White.copy(alpha = 0.8f), fontSize = 34.sp)
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("ID CARD OF", color = soft, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    Text(shown, color = ink, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text("joined at ${accountDate(joinedAt)}", color = soft, fontSize = 10.sp)
                }
            }
            Spacer(Modifier.weight(1f))
        }
        Box(
            Modifier
                .width(34.dp)
                .fillMaxHeight()
                .background(ink.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "$shown's CARD  \u2022  $shown's CARD",
                color = ink.copy(alpha = 0.45f), fontSize = 13.sp, fontWeight = FontWeight.Bold,
                softWrap = false, maxLines = 1,
                modifier = Modifier.wrapContentSize(Alignment.Center, unbounded = true).rotate(90f)
            )
        }
    }
}
