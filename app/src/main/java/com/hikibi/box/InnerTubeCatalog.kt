package com.hikibi.box

import com.metrolist.innertubex.InnerTube
import com.metrolist.innertubex.pages.artistPage
import com.metrolist.innertubex.pages.AlbumItem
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
                        put("credits", JSONArray().apply { song.artists.forEach { put(JSONObject().put("name",it.name).put("id",it.id)) } })
                        put("duration", song.durationSeconds ?: 0)
                        put("image", song.thumbnail.orEmpty())
                    })
                }
            }
        }
    }

    @JvmStatic fun artist(context:android.content.Context,id:String,name:String):JSONObject {
        require(Regex("UC[A-Za-z0-9_-]{22}").matches(id))
        val db=CatalogDb.open(context).profiles()
        val cached=db.get(id)
        val now=System.currentTimeMillis()
        if(cached!=null && now-cached.updated in 0..86400000L)return JSONObject(cached.json)
        val profile=try {
            runBlocking { withTimeout(6500) {
                val p=requireNotNull(client.artistPage(id))
                require(p.artist.id==id && p.artist.title.equals(name,true))
                val albums=JSONArray()
                p.sections.flatMap{it.items}.filterIsInstance<AlbumItem>().distinctBy{it.id}.forEach{
                    albums.put(JSONObject().put("title",it.title).put("image",it.thumbnail).put("year",it.year))
                }
                JSONObject().put("bio",p.description).put("banner",p.artist.thumbnail)
                    .put("albums",albums).put("source","YouTube Music")
            }}
        }catch(e:Exception){return cached?.let{JSONObject(it.json)}?:throw e}
        db.store(CachedProfile(id,profile.toString(),now))
        db.prune(now-30L*86400000)
        return profile
    }
}
