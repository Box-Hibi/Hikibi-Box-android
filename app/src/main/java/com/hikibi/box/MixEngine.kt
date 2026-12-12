package com.hikibi.box
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.log2

/** UI-independent recommendation policy; no network requests. */
object MixEngine {
 private fun rows(a:JSONArray?):List<JSONObject> =
   (0 until (a?.length()?:0)).mapNotNull{a?.optJSONObject(it)}
 private fun artist(t:JSONObject)=t.optString("artist").replace(Regex(" - Topic$",RegexOption.IGNORE_CASE),"").trim()
 private fun url(t:JSONObject)=t.optString("url")
 private fun unique(a:List<JSONObject>):List<JSONObject>{
   val result=LinkedHashMap<String,JSONObject>()
   for(t in a)if(url(t).isNotBlank()&&t.optString("title").isNotBlank())result[url(t)]=t
   return result.values.toList()
 }
 @JvmStatic fun build(raw:String):JSONArray{
   val data=JSONObject(raw)
   val history=rows(data.optJSONArray("history"))
   val favorites=rows(data.optJSONArray("favorites"))
   val counts=data.optJSONObject("counts")?:JSONObject()
   val rec=data.optJSONObject("rec")?:JSONObject()
   val score=linkedMapOf<String,Double>()
   for((i,t) in history.withIndex()){
     val a=artist(t)
     if(a.isNotEmpty())score[a]=(score[a]?:0.0)+log2(2.0+counts.optDouble(url(t),0.0).coerceAtLeast(0.0))*3+maxOf(0.0,1-i/40.0)
   }
   for(t in favorites){val a=artist(t);if(a.isNotEmpty())score[a]=(score[a]?:0.0)+2}
   val artists=score.keys.sortedByDescending{score[it]}
   val seeds=listOf("Salsa para ti","Pop latino","Electrónica","Música en vivo")
   val pools=rec.keys().asSequence().flatMap{rows(rec.optJSONObject(it)?.optJSONArray("tracks")).asSequence()}.toList()
   val favoriteIds=favorites.map(::url).toHashSet()
   fun from(key:String)=rows(rec.optJSONObject(key)?.optJSONArray("tracks"))
   val out=JSONArray()
   for(i in 0..3){
     val a=artists.getOrNull(i)
     val label=a?:seeds[i]
     val key=if(a!=null)"Porque escuchas a $a" else seeds[i]
     val own=unique(from(key)+(if(a!=null)from("Lo mejor de $a") else emptyList())+history.filter{a!=null&&artist(it)==a}+from(seeds[i]))
     val other=unique(pools.drop(i*7)+pools.take(i*7)+history+favorites)
     fun rank(t:JSONObject):Double=(if(artist(t)==a)8.0 else 0.0)+(score[artist(t)]?:0.0)*.25+log2(1.0+counts.optDouble(url(t),0.0).coerceAtLeast(0.0))*2+(if(url(t) in favoriteIds)3.0 else 0.0)
     val candidates=unique(own+other).distinctBy{(it.optString("title")+"|"+artist(it)).lowercase(Locale.ROOT).replace(Regex("\\s+")," ").trim()}
       .sortedByDescending(::rank).take(30)
     out.put(JSONObject().put("id",i+1).put("name","Mix "+(i+1)).put("label",label).put("image","mix"+(i+1)+".png").put("tracks",JSONArray(candidates)))
   }
   return out
 }
}
