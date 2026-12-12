package com.mymusic.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

class LrcLine(val timeMs: Long, val text: String)
class LyricsData(val synced: List<LrcLine>, val plain: String)

object LyricsApi {
    private val cache = ConcurrentHashMap<Long, LyricsData>()
    private val LRC_TIME = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?\]""")

    // Turns text like "[00:12.50] some words" into timed lines.
    private fun parseLrc(text: String): List<LrcLine> {
        val out = ArrayList<LrcLine>()
        for (raw in text.split("\n")) {
            val found = LRC_TIME.findAll(raw).toList()
            if (found.isEmpty()) continue
            val lyric = raw.substring(found.last().range.last + 1).trim()
            for (m in found) {
                val min = m.groupValues[1].toLong()
                val sec = m.groupValues[2].toLong()
                val fracText = m.groupValues[3]
                val frac = if (fracText.isEmpty()) 0L else fracText.padEnd(3, '0').take(3).toLong()
                out.add(LrcLine(min * 60000L + sec * 1000L + frac, lyric))
            }
        }
        return out.sortedBy { it.timeMs }
    }

    private fun str(o: JSONObject, key: String): String =
        if (o.isNull(key)) "" else o.optString(key, "")

    private fun fromObject(o: JSONObject): LyricsData? {
        val synced = str(o, "syncedLyrics")
        val plain = str(o, "plainLyrics")
        val lines = if (synced.isNotBlank()) parseLrc(synced) else emptyList()
        if (lines.isEmpty() && plain.isBlank()) return null
        return LyricsData(lines, plain)
    }

    private val NETEASE_HEADERS = mapOf(
        "User-Agent" to "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36",
        "Referer" to "https://music.163.com/"
    )

    private fun getText(url: String, headers: Map<String, String> = emptyMap()): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 10000
            conn.readTimeout = 10000
            conn.setRequestProperty("User-Agent", "Melody/1.0")
            for ((k, v) in headers) conn.setRequestProperty(k, v)
            if (conn.responseCode != 200) null
            else conn.inputStream.bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    // Source 2: NetEase (no key). Gives timed lines. Only used when the length is close.
    private fun fromNetease(title: String, artist: String, durationMs: Long): LyricsData? {
        return try {
            val q = URLEncoder.encode("$title $artist", "UTF-8")
            val found = getText(
                "https://music.163.com/api/search/get/web?s=$q&type=1&limit=6&offset=0",
                NETEASE_HEADERS
            ) ?: return null
            val songs = JSONObject(found).optJSONObject("result")?.optJSONArray("songs") ?: return null
            var pick = -1L
            var best = Long.MAX_VALUE
            for (i in 0 until songs.length()) {
                val o = songs.getJSONObject(i)
                val gap = abs(o.optLong("duration", 0L) - durationMs)
                if (gap < best) {
                    best = gap
                    pick = o.optLong("id", -1L)
                }
            }
            if (pick <= 0L || (durationMs > 0L && best > 8000L)) return null
            val body = getText("https://music.163.com/api/song/lyric?id=$pick&lv=1", NETEASE_HEADERS)
                ?: return null
            val text = JSONObject(body).optJSONObject("lrc")?.optString("lyric", "").orEmpty()
            val lines = parseLrc(text)
            if (lines.isEmpty()) null else LyricsData(lines, "")
        } catch (e: Exception) {
            null
        }
    }

    // Source 3: lyrics.ovh (no key). Plain text only, no timing.
    private fun fromOvh(title: String, artist: String): LyricsData? {
        return try {
            val a = URLEncoder.encode(artist, "UTF-8").replace("+", "%20")
            val t = URLEncoder.encode(title, "UTF-8").replace("+", "%20")
            val body = getText("https://api.lyrics.ovh/v1/$a/$t") ?: return null
            val plain = JSONObject(body).optString("lyrics", "").trim()
            if (plain.isBlank()) null else LyricsData(emptyList(), plain)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun fetch(song: Song): LyricsData = withContext(Dispatchers.IO) {
        cache[song.id]?.let { return@withContext it }
        val cleanTitle = song.title
            .replace(Regex("""\(.*?\)|\[.*?\]"""), "")
            .trim()
            .ifEmpty { song.title }
        val artist = artistOf(song.artist)
        val title = URLEncoder.encode(cleanTitle, "UTF-8")
        val art = URLEncoder.encode(artist, "UTF-8")
        val secs = song.durationMs / 1000L

        var data: LyricsData? = null
        val exact = getText("https://lrclib.net/api/get?track_name=$title&artist_name=$art&duration=$secs")
        if (exact != null) {
            data = try { fromObject(JSONObject(exact)) } catch (e: Exception) { null }
        }
        if (data == null) {
            val q = URLEncoder.encode("$cleanTitle $artist", "UTF-8")
            val list = getText("https://lrclib.net/api/search?q=$q")
            if (list != null) {
                try {
                    val arr = JSONArray(list)
                    for (i in 0 until arr.length()) {
                        val d = fromObject(arr.getJSONObject(i))
                        if (d != null) {
                            data = d
                            break
                        }
                    }
                } catch (e: Exception) {
                }
            }
        }
        // Not found on lrclib: try the other sources, timed lyrics first.
        if (data == null) data = fromNetease(cleanTitle, artist, song.durationMs)
        if (data == null) data = fromOvh(cleanTitle, artist)
        val result = data ?: LyricsData(emptyList(), "")
        if (data != null) cache[song.id] = result
        result
    }
}

@Composable
fun LyricsPanel(song: Song?, positionMs: Long, modifier: Modifier = Modifier, onSeek: (Long) -> Unit) {
    var data by remember(song?.id) { mutableStateOf<LyricsData?>(null) }
    var loading by remember(song?.id) { mutableStateOf(true) }
    LaunchedEffect(song?.id) {
        data = null
        loading = true
        if (song != null) data = LyricsApi.fetch(song)
        loading = false
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        val d = data
        if (loading) {
            Text("Finding lyrics...", color = Color.White.copy(alpha = 0.7f), fontSize = 15.sp)
        } else if (d == null || (d.synced.isEmpty() && d.plain.isBlank())) {
            Text("No lyrics found for this song", color = Color.White.copy(alpha = 0.7f), fontSize = 15.sp)
        } else if (d.synced.isNotEmpty()) {
            SyncedLyrics(d.synced, positionMs, onSeek)
        } else {
            PlainLyrics(d.plain)
        }
    }
}

@Composable
private fun SyncedLyrics(lines: List<LrcLine>, positionMs: Long, onSeek: (Long) -> Unit) {
    val active = run {
        var a = -1
        for (i in lines.indices) {
            if (lines[i].timeMs <= positionMs + 250L) a = i else break
        }
        a
    }
    val state = rememberLazyListState()
    // Keeps the current line a little above the middle.
    LaunchedEffect(active) {
        if (active >= 0) {
            val offset = -state.layoutInfo.viewportSize.height / 3
            if (AppSettings.motion) state.animateScrollToItem(active, offset)
            else state.scrollToItem(active, offset)
        }
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        state = state,
        contentPadding = PaddingValues(vertical = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        itemsIndexed(lines) { i, l ->
            val words = if (l.text.isEmpty()) "\u266A" else l.text
            val on = i == active
            val line = Modifier
                .fillMaxWidth()
                .clickable { onSeek(l.timeMs) }
                .padding(horizontal = 24.dp, vertical = 9.dp)
            when (AppSettings.lyricsStyle) {
                1 -> {
                    val end = lines.getOrNull(i + 1)?.timeMs ?: (l.timeMs + 4000L)
                    val length = maxOf(end - l.timeMs, 1L)
                    val progress = ((positionMs + 250L - l.timeMs).toFloat() / length).coerceIn(0f, 1f)
                    FillLine(words, on, progress, line)
                }
                2 -> SlideLine(words, i - active, line)
                else -> GlowLine(words, i - active, line)
            }
        }
    }
}

private fun motionSpec(): AnimationSpec<Float> =
    if (AppSettings.motion) spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow) else snap()

// Style 1: current line grows and glows, far lines fade and blur.
@Composable
private fun GlowLine(words: String, distance: Int, modifier: Modifier) {
    val on = distance == 0
    val glow by animateFloatAsState(if (on) 1f else 0f, motionSpec(), label = "glow")
    val fade by animateFloatAsState(
        if (on) 1f else maxOf(0.18f, 0.5f - 0.1f * abs(distance)),
        motionSpec(), label = "fade"
    )
    val soft by animateDpAsState(
        if (on) 0.dp else minOf(abs(distance), 3).dp,
        label = "blur"
    )
    Text(
        words,
        color = Color.White.copy(alpha = fade.coerceIn(0f, 1f)),
        textAlign = TextAlign.Center,
        style = TextStyle(
            fontSize = 21.sp, lineHeight = 29.sp, fontWeight = FontWeight.ExtraBold,
            shadow = Shadow(
                Color.White.copy(alpha = (0.8f * glow).coerceIn(0f, 1f)),
                blurRadius = 28f * glow.coerceAtLeast(0f) + 0.1f
            )
        ),
        // Blur works on Android 12 and newer.
        modifier = modifier
            .graphicsLayer {
                val s = 0.92f + 0.18f * glow
                scaleX = s
                scaleY = s
            }
            .blur(soft, BlurredEdgeTreatment.Unbounded)
    )
}

// Style 2: the current line fills from left to right.
@Composable
private fun FillLine(words: String, on: Boolean, progress: Float, modifier: Modifier) {
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val filled by animateFloatAsState(
        if (on) progress else 0f,
        if (AppSettings.motion) tween(500, easing = LinearEasing) else snap(),
        label = "fill"
    )
    val grow by animateFloatAsState(if (on) 1.08f else 0.95f, motionSpec(), label = "grow")
    val style = TextStyle(
        fontSize = 21.sp, lineHeight = 30.sp,
        fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center
    )
    Box(
        modifier.graphicsLayer {
            scaleX = grow
            scaleY = grow
        }
    ) {
        Text(
            words, style = style, color = Color.White.copy(alpha = 0.32f),
            modifier = Modifier.fillMaxWidth()
        )
        if (on) {
            Text(
                words, style = style, color = Color.White,
                onTextLayout = { layout = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .drawWithContent {
                        val t = layout ?: return@drawWithContent
                        var total = 0f
                        for (n in 0 until t.lineCount) total += t.getLineRight(n) - t.getLineLeft(n)
                        var left = total * filled
                        for (n in 0 until t.lineCount) {
                            if (left <= 0f) break
                            val width = t.getLineRight(n) - t.getLineLeft(n)
                            clipRect(
                                left = t.getLineLeft(n),
                                top = t.getLineTop(n),
                                right = t.getLineLeft(n) + minOf(width, left),
                                bottom = t.getLineBottom(n)
                            ) { this@drawWithContent.drawContent() }
                            left -= width
                        }
                    }
            )
        }
    }
}

// Style 3: lines slide up with a bounce.
@Composable
private fun SlideLine(words: String, distance: Int, modifier: Modifier) {
    val on = distance == 0
    val drop by animateFloatAsState(
        if (on) 0f else if (distance > 0) 22f else -10f,
        motionSpec(), label = "drop"
    )
    val side by animateFloatAsState(if (on) 0f else -14f, motionSpec(), label = "side")
    val grow by animateFloatAsState(if (on) 1.12f else 0.9f, motionSpec(), label = "grow")
    val color by animateColorAsState(
        if (on) Color.White else Color.White.copy(alpha = if (distance < 0) 0.22f else 0.45f),
        label = "color"
    )
    Text(
        words, color = color, fontSize = 21.sp, lineHeight = 29.sp,
        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
        modifier = modifier.graphicsLayer {
            translationY = drop.dp.toPx()
            translationX = side.dp.toPx()
            scaleX = grow
            scaleY = grow
        }
    )
}

@Composable
private fun PlainLyrics(text: String) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Text(
                text, color = Color.White, fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                lineHeight = 28.sp
            )
        }
    }
}
