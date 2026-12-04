package com.mymusic.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

class PLine(val timeMs: Long, val text: String)

// Synced lyrics LRCLIB se (free, bina key ke).
object PLyrics {
    private val cache = ConcurrentHashMap<Long, List<PLine>>()
    private val missed = ConcurrentHashMap.newKeySet<Long>()
    private val TS = Regex("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?]")

    suspend fun get(song: Song): List<PLine> {
        cache[song.id]?.let { return it }
        if (missed.contains(song.id)) return emptyList()
        val lines = withContext(Dispatchers.IO) { fetch(song) }
        if (lines.isEmpty()) missed.add(song.id) else cache[song.id] = lines
        return lines
    }

    private fun clean(s: String): String =
        s.substringBefore(" - ")
            .replace(Regex("\\(.*?\\)|\\[.*?\\]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun httpGet(url: String): String? {
        var c: HttpURLConnection? = null
        return try {
            c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 8000
            c.readTimeout = 8000
            c.setRequestProperty("User-Agent", "Melody (private app)")
            if (c.responseCode != 200) null else c.inputStream.bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            null
        } finally {
            c?.disconnect()
        }
    }

    private fun synced(o: JSONObject): String =
        if (o.isNull("syncedLyrics")) "" else o.optString("syncedLyrics")

    private fun fetch(song: Song): List<PLine> {
        val title = clean(song.title)
        val artist = song.artist.split(",", "&").first().trim()
        val secs = song.durationMs / 1000
        val q = "track_name=" + URLEncoder.encode(title, "UTF-8") +
            "&artist_name=" + URLEncoder.encode(artist, "UTF-8")
        try {
            val body = httpGet("https://lrclib.net/api/get?$q&duration=$secs")
            val direct = if (body != null) synced(JSONObject(body)) else ""
            if (direct.isNotEmpty()) return parse(direct)
            val sb = httpGet("https://lrclib.net/api/search?$q")
            if (sb != null) {
                val arr = JSONArray(sb)
                for (i in 0 until arr.length()) {
                    val s = synced(arr.getJSONObject(i))
                    if (s.isNotEmpty()) return parse(s)
                }
            }
        } catch (e: Exception) {
        }
        return emptyList()
    }

    fun parse(text: String): List<PLine> {
        val out = ArrayList<PLine>()
        for (raw in text.lines()) {
            val stamps = TS.findAll(raw).toList()
            if (stamps.isEmpty()) continue
            val body = raw.substring(stamps.last().range.last + 1).trim()
            if (body.isEmpty()) continue
            for (m in stamps) {
                val min = m.groupValues[1].toLong()
                val sec = m.groupValues[2].toLong()
                val frac = m.groupValues[3]
                val ms = when (frac.length) {
                    0 -> 0L
                    1 -> frac.toLong() * 100L
                    2 -> frac.toLong() * 10L
                    else -> frac.take(3).toLong()
                }
                out.add(PLine(min * 60000L + sec * 1000L + ms, body))
            }
        }
        return out.sortedBy { it.timeMs }
    }
}

// null = abhi load ho raha hai, empty = lyrics nahi mile
@Composable
fun rememberPLyrics(song: Song?): List<PLine>? {
    val state = produceState<List<PLine>?>(initialValue = null, song?.id) {
        value = null
        value = if (song == null) emptyList() else PLyrics.get(song)
    }
    return state.value
}
