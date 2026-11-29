package com.mymusic.app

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

    private fun getText(url: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 10000
            conn.readTimeout = 10000
            conn.setRequestProperty("User-Agent", "Melody/1.0")
            if (conn.responseCode != 200) null
            else conn.inputStream.bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            null
        } finally {
            conn?.disconnect()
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
            Text("Lyrics dhundh raha hoon...", color = Color.White.copy(alpha = 0.7f), fontSize = 15.sp)
        } else if (d == null || (d.synced.isEmpty() && d.plain.isBlank())) {
            Text("Is gaane ke lyrics nahi mile", color = Color.White.copy(alpha = 0.7f), fontSize = 15.sp)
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
    LaunchedEffect(active) {
        if (active >= 0) state.animateScrollToItem(maxOf(active - 2, 0))
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        state = state,
        contentPadding = PaddingValues(vertical = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        itemsIndexed(lines) { i, l ->
            val on = i == active
            Text(
                if (l.text.isEmpty()) "♪" else l.text,
                color = if (on) Color.White else Color.White.copy(alpha = 0.4f),
                fontSize = if (on) 22.sp else 18.sp,
                fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSeek(l.timeMs) }
                    .padding(vertical = 8.dp)
            )
        }
    }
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
