package com.mymusic.app

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

object Audius {
    private const val APP = "Melody"
    private const val TTL_MS = 10 * 60 * 1000L
    private val HOSTS = listOf(
        "https://api.audius.co/v1",
        "https://discoveryprovider.audius.co/v1"
    )
    private val cache = ConcurrentHashMap<String, Pair<Long, List<Song>>>()

    suspend fun trending(genre: String? = null, time: String = "week", limit: Int = 30): List<Song> {
        var path = "/tracks/trending?time=$time&limit=$limit"
        if (!genre.isNullOrBlank()) path += "&genre=" + URLEncoder.encode(genre, "UTF-8")
        return get(path)
    }

    suspend fun search(query: String, limit: Int = 30): List<Song> =
        get("/tracks/search?query=" + URLEncoder.encode(query.trim(), "UTF-8") + "&limit=$limit")

    private fun songId(s: String): Long {
        var h = 1125899906842597L
        for (c in s) h = 31 * h + c.code
        return -((h ushr 2) or (1L shl 61))
    }

    private suspend fun get(path: String): List<Song> = withContext(Dispatchers.IO) {
        for (host in HOSTS) {
            val url = "$host$path&app_name=$APP"
            val hit = cache[url]
            if (hit != null && System.currentTimeMillis() - hit.first < TTL_MS) {
                return@withContext hit.second
            }
            var conn: HttpURLConnection? = null
            try {
                conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 10000
                conn.readTimeout = 10000
                if (conn.responseCode != 200) continue
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                val arr = JSONObject(text).optJSONArray("data") ?: continue
                val seen = HashSet<String>()
                val out = ArrayList<Song>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = o.optString("id")
                    if (id.isEmpty() || !seen.add(id)) continue
                    if (!o.optBoolean("is_streamable", true)) continue
                    val acc = o.optJSONObject("access")
                    if (acc != null && !acc.optBoolean("stream", true)) continue
                    val art = o.optJSONObject("artwork")
                    val img = art?.optString("480x480").orEmpty()
                        .ifEmpty { art?.optString("1000x1000").orEmpty() }
                        .ifEmpty { art?.optString("150x150").orEmpty() }
                    val stream = "$host/tracks/$id/stream?app_name=$APP"
                    out.add(
                        Song(
                            id = songId(id),
                            title = o.optString("title"),
                            artist = o.optJSONObject("user")?.optString("name").orEmpty(),
                            uri = Uri.parse(stream),
                            durationMs = o.optLong("duration") * 1000L,
                            albumId = 0L,
                            artUrl = img.ifEmpty { null },
                            streamUrl = stream,
                            downloadUrl = null
                        )
                    )
                }
                if (out.isNotEmpty()) {
                    cache[url] = System.currentTimeMillis() to out
                    return@withContext out
                }
            } catch (e: Exception) {
            } finally {
                conn?.disconnect()
            }
        }
        emptyList()
    }
}

object Sources {
    // tags "audius:Genre" = Audius trending, "audius-search:hindi" = Audius search, baaki Jamendo
    suspend fun row(order: String, tags: String?, fuzzy: Boolean): List<Song> {
        if (tags != null && tags.startsWith("audius-search:")) {
            return Audius.search(tags.removePrefix("audius-search:"))
        }
        if (tags != null && tags.startsWith("audius:")) {
            val genre = tags.removePrefix("audius:").ifBlank { null }
            val time = when (order) {
                "popularity_week" -> "week"
                "popularity_total" -> "allTime"
                else -> "month"
            }
            return Audius.trending(genre, time)
        }
        return Jamendo.tracks(order, tags, null, 30, 0, fuzzy)
    }

    suspend fun search(q: String): List<Song> = coroutineScope {
        val j = async { Jamendo.search(q) }
        val a = async { Audius.search(q) }
        val g = async { GithubApi.search(q) }
        val x = j.await()
        val y = a.await()
        val z = g.await()
        val out = ArrayList<Song>()
        for (i in 0 until maxOf(x.size, y.size, z.size)) {
            if (i < z.size) out.add(z[i])
            if (i < x.size) out.add(x[i])
            if (i < y.size) out.add(y[i])
        }
        out
    }
}
