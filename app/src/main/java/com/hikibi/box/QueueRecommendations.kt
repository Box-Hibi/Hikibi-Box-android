package com.hikibi.box
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/** Shared queue recommendation policy for legacy and future native clients. */
object QueueRecommendations {
 private fun rows(a:JSONArray?)=(0 until (a?.length()?:0)).mapNotNull{a?.optJSONObject(it)}
 private fun identity(t:JSONObject)=(t.optString("title")+"|"+t.optString("artist")).lowercase(Locale.ROOT).replace(Regex("\\s+")," ").trim()
 @JvmStatic fun query(track:JSONObject,history:JSONArray,attempt:Int):String{
   if(attempt !in 0..14)return ""
   val artist=track.optString("artist").replace(Regex(" - Topic$",RegexOption.IGNORE_CASE),"").trim()
   val title=track.optString("title").trim()
   if(artist.isBlank()&&title.isBlank())return ""
   val other=rows(history).firstOrNull{it.optString("artist").isNotBlank()&&it.optString("artist")!=artist}?.optString("artist")?:artist
   return listOf("$artist canciones similares","$artist mejores canciones","$title $artist radio música","$other canciones","$artist artistas similares")[attempt%5].trim()
 }
 @JvmStatic fun select(queue:JSONArray,history:JSONArray,candidates:JSONArray):JSONArray{
   val urls=rows(queue).map{it.optString("url")}.toMutableSet()
   val names=rows(queue).map(::identity).toMutableSet()
   val recent=rows(history).take(25).map{it.optString("url")}.toHashSet()
   val out=JSONArray()
   for(t in rows(candidates)){
     val url=t.optString("url")
     if(!url.startsWith("https://")||t.optString("title").isBlank()||url in recent||url in urls||identity(t) in names)continue
     urls.add(url);names.add(identity(t))
     out.put(JSONObject(t.toString()).put("source",url).put("available",true).put("hbAuto",true))
     if(out.length()>=20)break
   }
   return out
 }
}
