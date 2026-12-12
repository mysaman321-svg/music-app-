package com.mymusic.app

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Draws a 9:16 picture of the chosen lyrics. The card is always dark.
// Only the accent colour follows the selected palette.
object LyricsCard {
    private const val W = 1080
    private const val H = 1920

    fun render(song: Song, art: Bitmap?, lines: String, handle: String, badge: String?): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val tint = if (art != null) dominantColor(art).toArgb() else Color(0xFF3A2D5C).toArgb()
        val bg = Paint()
        bg.shader = LinearGradient(
            0f, 0f, 0f, H.toFloat(),
            intArrayOf(tint, 0xFF0B0B0F.toInt()), null, Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), bg)
        val accent = DS.Acid.toArgb()

        // Cover and names. They sit below the area Instagram covers at the top.
        val cover = 240f
        val cx = 110f
        val cy = 280f
        val box = RectF(cx, cy, cx + cover, cy + cover)
        if (art != null) {
            val clip = Path()
            clip.addRoundRect(box, 36f, 36f, Path.Direction.CW)
            c.save()
            c.clipPath(clip)
            c.drawBitmap(art, null, box, Paint(Paint.FILTER_BITMAP_FLAG))
            c.restore()
        } else {
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            p.color = accent
            p.alpha = 90
            c.drawRoundRect(box, 36f, 36f, p)
        }
        val nameX = cx + cover + 40f
        val nameW = W - nameX - 110f
        val title = TextPaint(Paint.ANTI_ALIAS_FLAG)
        title.color = 0xFFFFFFFF.toInt()
        title.textSize = 52f
        title.typeface = Typeface.DEFAULT_BOLD
        c.drawText(
            TextUtils.ellipsize(song.title, title, nameW, TextUtils.TruncateAt.END).toString(),
            nameX, cy + 110f, title
        )
        val artist = TextPaint(Paint.ANTI_ALIAS_FLAG)
        artist.color = 0xB3FFFFFF.toInt()
        artist.textSize = 38f
        c.drawText(
            TextUtils.ellipsize(song.artist, artist, nameW, TextUtils.TruncateAt.END).toString(),
            nameX, cy + 170f, artist
        )

        // Lyrics: the biggest size that fits.
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG)
        tp.color = 0xFFFFFFFF.toInt()
        tp.typeface = Typeface.DEFAULT_BOLD
        var size = 84f
        var layout: StaticLayout
        while (true) {
            tp.textSize = size
            layout = StaticLayout.Builder.obtain(lines, 0, lines.length, tp, W - 220)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, 1.15f)
                .build()
            if (layout.height <= 760 || size <= 40f) break
            size -= 4f
        }
        val top = 640f + (760f - layout.height) / 2f
        val bar = Paint()
        bar.color = accent
        c.drawRect(110f, top - 56f, 230f, top - 44f, bar)
        c.save()
        c.translate(110f, top)
        layout.draw(c)
        c.restore()

        // Bottom: founder tag, Melody and the user's id. Above the area Instagram covers.
        var y = H - 330f
        val tag = TextPaint(Paint.ANTI_ALIAS_FLAG)
        tag.typeface = Typeface.DEFAULT_BOLD
        if (handle.isNotEmpty()) {
            tag.color = 0xFFFFFFFF.toInt()
            tag.textSize = 46f
            c.drawText("@$handle", 110f, y, tag)
            y -= 70f
        }
        tag.color = accent
        tag.textSize = 36f
        tag.letterSpacing = 0.25f
        c.drawText("MELODY", 110f, y, tag)
        if (badge != null) {
            val pill = Paint(Paint.ANTI_ALIAS_FLAG)
            pill.color = accent
            tag.textSize = 30f
            val w = tag.measureText(badge) + 70f
            c.drawRoundRect(RectF(330f, y - 44f, 330f + w, y + 14f), 29f, 29f, pill)
            tag.color = 0xFF0B0B0F.toInt()
            c.drawText(badge, 365f, y - 2f, tag)
        }
        return bmp
    }

    // Saves into Pictures/Melody. Needs Android 10 or newer (no permission needed there).
    fun save(context: Context, bmp: Bitmap): Uri? {
        if (Build.VERSION.SDK_INT < 29) return null
        return try {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "melody_lyrics_${System.currentTimeMillis()}.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Melody")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), values
            ) ?: return null
            resolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        } catch (e: Exception) {
            null
        }
    }

    // Opens Instagram's story editor with the picture. False if it could not open.
    fun toStory(context: Context, uri: Uri): Boolean {
        return try {
            context.grantUriPermission("com.instagram.android", uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            val i = Intent("com.instagram.share.ADD_TO_STORY")
            i.setDataAndType(uri, "image/png")
            i.setPackage("com.instagram.android")
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(i)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun chooser(context: Context, uri: Uri) {
        val send = Intent(Intent.ACTION_SEND)
        send.type = "image/png"
        send.putExtra(Intent.EXTRA_STREAM, uri)
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(send, "Share lyrics"))
    }
}

// Pick up to 4 lines, then share them as a story picture.
@Composable
fun LyricsShareScreen(holder: PlayerHolder, onClose: () -> Unit) {
    val song = holder.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var lines by remember(song?.id) { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember(song?.id) { mutableStateOf(true) }
    var picked by remember(song?.id) { mutableStateOf<Set<Int>>(emptySet()) }
    var firstLine by remember(song?.id) { mutableStateOf(-1) }
    var busy by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(song?.id) {
        loading = true
        val d = if (song != null) LyricsApi.fetch(song) else null
        if (d != null && d.synced.isNotEmpty()) {
            val src = d.synced.filter { it.text.isNotBlank() }
            lines = src.map { it.text }
            val a = src.indexOfLast { it.timeMs <= holder.positionMs + 250L }
            if (a >= 0) {
                picked = setOf(a)
                firstLine = a
            }
        } else if (d != null) {
            lines = d.plain.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
        }
        loading = false
    }
    LaunchedEffect(lines, firstLine) {
        if (firstLine > 1) listState.scrollToItem(firstLine - 1)
    }

    fun share(story: Boolean) {
        if (song == null || picked.isEmpty() || busy) return
        busy = true
        val text = picked.sorted().joinToString("\n") { lines[it] }
        scope.launch {
            val art = ArtCache.load(context.applicationContext, song, 600)
            val bmp = withContext(Dispatchers.Default) {
                LyricsCard.render(song, art, text, AppSettings.insta, Founder.current?.badge)
            }
            val uri = withContext(Dispatchers.IO) { LyricsCard.save(context, bmp) }
            busy = false
            if (uri == null) {
                Toast.makeText(context, "Could not save the picture (needs Android 10+)", Toast.LENGTH_LONG).show()
                return@launch
            }
            if (story) {
                if (!LyricsCard.toStory(context, uri)) LyricsCard.chooser(context, uri)
            } else {
                LyricsCard.chooser(context, uri)
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xF2080809))
            .pointerInput(Unit) {}
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Share lyrics", color = Color.White, fontSize = 28.sp,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, "Close", tint = Color.White)
                }
            }
            Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text("Your Instagram id", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                NameField(AppSettings.insta, "your_instagram_id") {
                    AppSettings.insta = Founder.clean(it)
                    AppSettings.save()
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Tap up to 4 lines (${picked.size}/4)",
                    color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp
                )
            }
            Box(Modifier.weight(1f)) {
                when {
                    loading -> Text(
                        "Finding lyrics...", color = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.padding(20.dp)
                    )
                    lines.isEmpty() -> Text(
                        "No lyrics found for this song", color = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.padding(20.dp)
                    )
                    else -> LazyColumn(state = listState, contentPadding = PaddingValues(vertical = 8.dp)) {
                        itemsIndexed(lines) { i, text ->
                            val on = i in picked
                            Text(
                                text,
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 3.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (on) Accent.copy(alpha = 0.3f) else Color.Transparent)
                                    .clickable {
                                        picked = if (on) picked - i else if (picked.size < 4) picked + i else picked
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { share(true) },
                    enabled = picked.isNotEmpty() && !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color.Black),
                    modifier = Modifier.weight(1f)
                ) { Text(if (busy) "Making..." else "Instagram story") }
                Button(
                    onClick = { share(false) },
                    enabled = picked.isNotEmpty() && !busy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White.copy(alpha = 0.15f), contentColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                ) { Text("More...") }
            }
        }
    }
}
