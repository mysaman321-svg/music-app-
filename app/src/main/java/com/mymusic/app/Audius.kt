package com.mymusic.app

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

object Sources {
    suspend fun row(order: String, tags: String?, fuzzy: Boolean): List<Song> =
        Jamendo.tracks(order, tags, null, 30, 0, fuzzy)

    suspend fun search(q: String): List<Song> = coroutineScope {
        val j = async { Jamendo.search(q) }
        val g = async { GithubApi.search(q) }
        val x = j.await()
        val z = g.await()
        val out = ArrayList<Song>()
        for (i in 0 until maxOf(x.size, z.size)) {
            if (i < z.size) out.add(z[i])
            if (i < x.size) out.add(x[i])
        }
        out
    }
}
