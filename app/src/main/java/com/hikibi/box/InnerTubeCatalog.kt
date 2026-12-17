package com.hikibi.box

import com.metrolist.innertubex.InnerTube
import com.metrolist.innertubex.pages.SearchFilter
import com.metrolist.innertubex.pages.SongItem
import com.metrolist.innertubex.pages.searchPage
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

/** Independent catalog provider; no application code from other music players. */
object InnerTubeCatalog {
    private val http by lazy { HttpClient(OkHttp) }
    private val client by lazy { InnerTube(httpClient = http) }
    @JvmStatic fun search(query: String): JSONArray = runBlocking {
        withTimeout(6000L) {
            val songs = client.searchPage(query, SearchFilter.SONGS).items
                .filterIsInstance<SongItem>().distinctBy { it.id }.take(30)
            JSONArray().apply {
                for (song in songs) {
                    if (!song.id.matches(Regex("[A-Za-z0-9_-]{11}"))) continue
                    put(JSONObject().apply {
                        put("url", "https://www.youtube.com/watch?v=" + song.id)
                        put("title", song.title)
                        put("artist", song.artists.joinToString(", ") { it.name })
                        put("artists", JSONArray(song.artists.map { it.name }))
                        put("duration", song.durationSeconds ?: 0)
                        put("image", song.thumbnail.orEmpty())
                    })
                }
            }
        }
    }
}
