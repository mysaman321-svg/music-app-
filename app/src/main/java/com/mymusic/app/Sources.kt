
package com.mymusic.app

object Sources {

    suspend fun row(
        order: String,
        tags: String?,
        fuzzy: Boolean
    ): List<Song> {

        val query = when {
            !tags.isNullOrBlank() ->
                tags.replace("+", " ").replace(",", " ").trim()

            order == "popularity_week" ->
                "popular songs"

            order == "popularity_total" ->
                "top hit songs"

            order == "releasedate" ->
                "new songs"

            else ->
                "popular songs"
        }

        return GithubApi.search(query)
    }

    suspend fun search(q: String): List<Song> {
        return GithubApi.search(q)
    }
}
