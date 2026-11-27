package com.mymusic.app

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

object Sources {
    // Asks both servers at the same time, merges, removes duplicates.
    private suspend fun both(q: String): List<Song> = coroutineScope {
        val a = async { CloudflareApi.search(q) }
        val b = async { GithubApi.search(q) }
        val seen = HashSet<Long>()
        (a.await() + b.await()).filter { seen.add(it.id) }
    }

    suspend fun row(order: String, tags: String?, fuzzy: Boolean): List<Song> =
        both(tags ?: order)

    suspend fun search(q: String): List<Song> = both(q)
}
