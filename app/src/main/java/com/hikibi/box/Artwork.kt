package com.hikibi.box

import android.content.Context
import android.webkit.WebResourceResponse
import okhttp3.*
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object Artwork {
    @Volatile private var cached:OkHttpClient?=null
    private fun client(context:Context)=cached?:synchronized(this){
        cached?:OkHttpClient.Builder().cache(Cache(context.cacheDir.resolve("art-hd"),48L*1024*1024))
            .callTimeout(6,TimeUnit.SECONDS).build().also{cached=it}
    }
    @JvmStatic fun image(context:Context,url:String):WebResourceResponse? {
        if(!url.startsWith("https://"))return null
        return runCatching{
            val link=url.toHttpUrl()
            if(!listOf(".googleusercontent.com",".ggpht.com",".ytimg.com",".mzstatic.com",".dzcdn.net").any{link.host.endsWith(it)})return null
            val response=client(context).newCall(Request.Builder().url(link).build()).execute()
            val body=response.body
            val type=body?.contentType()
            if(!response.isSuccessful||type?.type!="image"||body==null){
                response.close()
                return null
            }
            WebResourceResponse("image/"+type.subtype,null,body.byteStream())
        }.getOrNull()
    }
    @JvmStatic fun widget(context:Context,url:String):android.graphics.Bitmap? = runCatching {
        image(context,url)?.data?.use { input ->
            val options=android.graphics.BitmapFactory.Options().apply{inSampleSize=4}
            android.graphics.BitmapFactory.decodeStream(input,null,options)?.let{
                if(it.width<=256&&it.height<=256)it else {
                    val ratio=256f/maxOf(it.width,it.height)
                    android.graphics.Bitmap.createScaledBitmap(it,maxOf(1,(it.width*ratio).toInt()),maxOf(1,(it.height*ratio).toInt()),true)
                }
            }
        }
    }.getOrNull()

    private data class Candidate(val url:String,val pixels:Int)
    private val resolved=object:LinkedHashMap<String,String>(64,.75f,true){
        override fun removeEldestEntry(eldest:MutableMap.MutableEntry<String,String>?)=size>64
    }
    private fun inspect(context:Context,url:String):Candidate?=runCatching{
        image(context,url)?.data?.use{ input->
            val options=android.graphics.BitmapFactory.Options().apply{inJustDecodeBounds=true}
            android.graphics.BitmapFactory.decodeStream(input,null,options)
            val w=options.outWidth;val h=options.outHeight
            if(w>=300&&h>=300&&kotlin.math.abs(w-h)<=2)Candidate(url,minOf(w,h)) else null
        }
    }.getOrNull()
    @JvmStatic fun original(context:Context,source:String,title:String,artist:String,duration:Int,key:String):String{
        synchronized(resolved){resolved[key]?.let{return it}}
        val candidates=mutableListOf<Candidate>()
        val link=source.toHttpUrlOrNull()
        if(link!=null&&(link.host.endsWith(".googleusercontent.com")||link.host.endsWith(".ggpht.com"))){
            val path=link.encodedPath.replace(Regex("=[^/]+$"),"")
            for(size in listOf(1200,800)){
                val url=link.newBuilder().encodedPath(path+"=w"+size+"-h"+size+"-l90-rj").build().toString()
                inspect(context,url)?.let{candidates.add(it)}
                if(candidates.any{it.pixels>=1000})break
            }
        }
        val itunes=runCatching{alternative(context,title,artist,duration)}.getOrDefault("")
        if(itunes.isNotEmpty())inspect(context,itunes)?.let{candidates.add(it)}
        if(candidates.none{it.pixels>=1000}){
            val deezer=runCatching{deezer(context,title,artist,duration)}.getOrDefault("")
            if(deezer.isNotEmpty())inspect(context,deezer)?.let{candidates.add(it)}
        }
        val best=candidates.maxByOrNull{it.pixels}?.url.orEmpty()
        if(best.isNotEmpty())synchronized(resolved){resolved[key]=best}
        return best
    }
    private fun deezer(context:Context,title:String,artist:String,duration:Int):String{
        if(title.isBlank()||artist.isBlank()||duration<=0)return ""
        val url="https://api.deezer.com/search".toHttpUrl().newBuilder().addQueryParameter("q","$title $artist").addQueryParameter("limit","10").build()
        client(context).newCall(Request.Builder().url(url).build()).execute().use{r->
            if(!r.isSuccessful)return ""
            val items=JSONObject(r.body?.string()?:return "").optJSONArray("data")?:return ""
            for(i in 0 until items.length()){
                val row=items.optJSONObject(i)?:continue
                if(!row.optString("title").equals(title,true)||row.optJSONObject("artist")?.optString("name")?.equals(artist,true)!=true||kotlin.math.abs(row.optInt("duration")-duration)>4)continue
                val album=row.optJSONObject("album")?:continue
                return album.optString("cover_xl")
            }
        }
        return ""
    }
    @JvmStatic fun alternative(context:Context,title:String,artist:String,duration:Int):String{
        if(title.isBlank()||artist.isBlank())return ""
        val url="https://itunes.apple.com/search".toHttpUrl().newBuilder()
            .addQueryParameter("entity","song").addQueryParameter("limit","8")
            .addQueryParameter("term","$title $artist").build()
        client(context).newCall(Request.Builder().url(url).build()).execute().use{ response->
            val items=JSONObject(response.body?.string()?:return "").getJSONArray("results")
            for(i in 0 until items.length()){
                val row=items.getJSONObject(i)
                if(!row.optString("trackName").equals(title,true)||!row.optString("artistName").equals(artist,true))continue
                if(duration>0&&kotlin.math.abs(row.optInt("trackTimeMillis")/1000-duration)>4)continue
                val src=row.optString("artworkUrl100")
                if(src.startsWith("https://")&&src.toHttpUrl().host.endsWith(".mzstatic.com"))
                    return src.replace("100x100bb","1200x1200bb")
            }
        }
        return ""
    }
}
