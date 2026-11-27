package com.mymusic.app

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

const val JAMENDO_CLIENT_ID = "1226d234"

object Jamendo {
    suspend fun tracks(
        order: String = "popularity_week",
        tags: String? = null,
        search: String? = null,
        limit: Int = 20
    ): List<Song> = withContext(Dispatchers.IO) {
        try {
            val sb = StringBuilder("https://api.jamendo.com/v3.0/tracks/")
            sb.append("?client_id=").append(JAMENDO_CLIENT_ID)
            sb.append("&format=json&imagesize=400&audioformat=mp32")
            sb.append("&limit=").append(limit)
            sb.append("&order=").append(order)
            if (tags != null) sb.append("&tags=").append(URLEncoder.encode(tags, "UTF-8"))
            if (search != null) sb.append("&namesearch=").append(URLEncoder.encode(search, "UTF-8"))
            val conn = URL(sb.toString()).openConnection() as HttpURLConnection
            conn.connectTimeout = 10000
            conn.readTimeout = 10000
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            val arr = JSONObject(text).getJSONArray("results")
            val out = ArrayList<Song>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.optLong("id")
                val audio = o.optString("audio")
                if (id == 0L || audio.isEmpty()) continue
                val dl = if (o.optBoolean("audiodownload_allowed", false)) o.optString("audiodownload") else ""
                val img = o.optString("image").ifEmpty { o.optString("album_image") }
                out.add(
                    Song(
                        id = -id,
                        title = o.optString("name"),
                        artist = o.optString("artist_name"),
                        uri = Uri.parse(audio),
                        durationMs = o.optLong("duration") * 1000L,
                        albumId = 0L,
                        artUrl = img.ifEmpty { null },
                        streamUrl = audio,
                        downloadUrl = dl.ifEmpty { null }
                    )
                )
            }
            out
        } catch (e: Exception) {
            emptyList()
        }
    }
}
