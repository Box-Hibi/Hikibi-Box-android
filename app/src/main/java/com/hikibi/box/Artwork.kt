package com.hikibi.box

import android.content.Context
import android.webkit.WebResourceResponse
import okhttp3.*
import okhttp3.HttpUrl.Companion.toHttpUrl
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
            if(!listOf(".googleusercontent.com",".ggpht.com",".ytimg.com",".mzstatic.com").any{link.host.endsWith(it)})return null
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
