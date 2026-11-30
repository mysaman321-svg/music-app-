package com.mymusic.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal val NpPanel = Color(0xFF17171C)
internal val NpSoft = Color(0xFF9A9AA6)
internal val NpViolet = Color(0xFF7B5CFF)
internal val NpPink = Color(0xFFFF5C8A)
internal val NpMint = Color(0xFF4DF0B4)

// ---------------- DATA ----------------

internal data class NpTop(val song: Song, val plays: Int)

internal data class NpArtist(val name: String, val plays: Int, val song: Song?)

internal data class NpStats(
    val minutes: Long = 0L,
    val plays: Int = 0,
    val liked: Int = 0,
    val streak: Int = 0,
    val week: List<Pair<String, Long>> = emptyList(),
    val topSongs: List<NpTop> = emptyList(),
    val topArtists: List<NpArtist> = emptyList(),
    val favDay: String? = null,
    val favDayPlays: Int = 0,
    val monthName: String = "",
    val monthMinutes: Long = 0L,
    val monthPlays: Int = 0,
    val pool: List<Song> = emptyList()
)

private fun npArtistName(s: String): String =
    s.split(",", "&").first().trim().ifEmpty { "Unknown artist" }

internal fun npStats(store: Store, songs: List<Song>): NpStats {
    val byId = LinkedHashMap<Long, Song>()
    for (s in store.onlineSongs.values) byId[s.id] = s
    for (s in songs) byId[s.id] = s

    val events = store.playLog()
    val days = store.daySeconds
    val counts = store.counts

    val topSongs = counts.entries
        .sortedByDescending { it.value }
        .mapNotNull { e -> byId[e.key]?.let { NpTop(it, e.value) } }
        .take(8)

    val topArtists = events
        .groupBy { npArtistName(it.artist) }
        .entries
        .filter { it.key != "Unknown artist" }
        .sortedByDescending { it.value.size }
        .take(8)
        .map { group ->
            val best = group.value
                .groupingBy { it.songId }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .firstNotNullOfOrNull { byId[it.key] }
            NpArtist(group.key, group.value.size, best)
        }

    val dayName = SimpleDateFormat("EEEE", Locale.US)
    val fav = events.groupingBy { dayName.format(Date(it.ts)) }.eachCount()
        .entries.maxByOrNull { it.value }

    val dayKey = SimpleDateFormat("yyyyMMdd", Locale.US)
    val monthKey = SimpleDateFormat("yyyyMM", Locale.US)
    val shortName = SimpleDateFormat("EEE", Locale.US)
    val now = Date()
    val thisMonth = monthKey.format(now)

    val week = (6 downTo 0).map { back ->
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, -back)
        shortName.format(c.time) to ((days[dayKey.format(c.time)] ?: 0L) / 60)
    }

    var streak = 0
    val cursor = Calendar.getInstance()
    if ((days[dayKey.format(cursor.time)] ?: 0L) <= 0L) cursor.add(Calendar.DAY_OF_YEAR, -1)
    while ((days[dayKey.format(cursor.time)] ?: 0L) > 0L) {
        streak++
        cursor.add(Calendar.DAY_OF_YEAR, -1)
    }

    val pool = (topSongs.map { it.song } +
        store.liked.mapNotNull { byId[it] } +
        store.recent.mapNotNull { byId[it] } +
        byId.values).distinctBy { it.id }

    return NpStats(
        minutes = store.seconds / 60,
        plays = counts.values.sum(),
        liked = store.liked.size,
        streak = streak,
        week = week,
        topSongs = topSongs,
        topArtists = topArtists,
        favDay = fav?.key,
        favDayPlays = fav?.value ?: 0,
        monthName = SimpleDateFormat("MMMM", Locale.US).format(now),
        monthMinutes = days.filterKeys { it.startsWith(thisMonth) }.values.sum() / 60,
        monthPlays = events.count { monthKey.format(Date(it.ts)) == thisMonth },
        pool = pool
    )
}
