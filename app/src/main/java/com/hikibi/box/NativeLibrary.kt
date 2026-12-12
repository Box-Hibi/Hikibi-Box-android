package com.hikibi.box
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import org.json.JSONArray
import org.json.JSONObject

object NativeLibrary {
 private data class Song(val url:String,val title:String,val artist:String)
 private data class Collection(val id:String,val name:String,val songs:List<Song>)
 private fun songs(a:JSONArray?):List<Song> = (0 until (a?.length()?:0)).mapNotNull{i->
   val o=a?.optJSONObject(i)?:return@mapNotNull null
   val url=o.optString("url");val title=o.optString("title")
   if(url.isBlank()||title.isBlank())null else Song(url,title,o.optString("artist"))
 }
 @JvmStatic fun show(activity:MainActivity,raw:String,dark:Boolean){
   if(activity.isDestroyed||activity.isFinishing||raw.length>16000000)return
   val data=runCatching{JSONObject(raw)}.getOrNull()?:return
   val lists=buildList{
      add(Collection("fav","Mis favoritas",songs(data.optJSONArray("favorites"))))
      add(Collection("hist","Historial",songs(data.optJSONArray("history"))))
      add(Collection("downloads","Descargas",songs(data.optJSONArray("downloads"))))
      val arr=data.optJSONArray("playlists")
      for(i in 0 until (arr?.length()?:0)){val p=arr?.optJSONObject(i)?:continue;val id=p.optString("id");if(id.isNotBlank())add(Collection(id,p.optString("name"),songs(p.optJSONArray("tracks"))))}
   }
   val host=ComposeView(activity)
   host.setViewCompositionStrategy(androidx.compose.ui.platform.ViewCompositionStrategy.DisposeOnDetachedFromWindow)
   fun close(){(host.parent as? ViewGroup)?.removeView(host)}
   fun action(kind:String,id:String,url:String=""){close();activity.emit("nativeLibraryAction",JSONObject().put("kind",kind).put("id",id).put("url",url))}
   host.setContent{
     var selected by remember{mutableStateOf<Collection?>(null)}
     var query by remember{mutableStateOf("")}
     val fg=if(dark)Color.White else Color(0xff171717)
     val bg=if(dark)Color(0xff202024) else Color(0xfff6f6f6)
     val soft=if(dark)Color(0xff34343a) else Color(0xffe4e4e7)
     Dialog(onDismissRequest=::close){
       Column(Modifier.fillMaxWidth().heightIn(max=620.dp).background(bg,RoundedCornerShape(22.dp)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
         Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
           BasicText(selected?.name?:"Tu biblioteca",modifier=Modifier.weight(1f),maxLines=1,overflow=TextOverflow.Ellipsis,style=TextStyle(color=fg,fontSize=22.sp,fontWeight=FontWeight.Bold))
           BasicText(if(selected==null)"Cerrar" else "Volver",modifier=Modifier.clickable{if(selected==null)close() else{selected=null;query=""}}.padding(8.dp),style=TextStyle(color=fg))
         }
         BasicTextField(value=query,onValueChange={query=it},singleLine=true,textStyle=TextStyle(color=fg,fontSize=16.sp),cursorBrush=SolidColor(fg),modifier=Modifier.fillMaxWidth().background(soft,RoundedCornerShape(10.dp)).padding(12.dp),decorationBox={inner->Box{if(query.isEmpty())BasicText("Buscar",style=TextStyle(color=fg.copy(alpha=.55f)));inner()}})
         val chosen=selected
         if(chosen==null){
           LazyColumn(Modifier.weight(1f,false),verticalArrangement=Arrangement.spacedBy(6.dp)){
             items(lists.filter{it.name.contains(query,true)}){c->
               Row(Modifier.fillMaxWidth().background(soft,RoundedCornerShape(10.dp)).clickable{selected=c;query=""}.padding(14.dp),verticalAlignment=Alignment.CenterVertically){
                 Column(Modifier.weight(1f)){BasicText(c.name,maxLines=1,overflow=TextOverflow.Ellipsis,style=TextStyle(color=fg,fontWeight=FontWeight.Bold));BasicText("${c.songs.size} canciones",style=TextStyle(color=fg.copy(alpha=.65f),fontSize=12.sp))}
                 BasicText("›",style=TextStyle(color=fg,fontSize=22.sp))
               }
             }
           }
           BasicText("Nueva playlist",modifier=Modifier.clickable{action("create","")}.padding(10.dp),style=TextStyle(color=fg,fontWeight=FontWeight.Bold))
         }else{
           Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
             BasicText("Reproducir",modifier=Modifier.clickable(enabled=chosen.songs.isNotEmpty()){action("play",chosen.id,chosen.songs.first().url)}.padding(8.dp),style=TextStyle(color=fg))
             BasicText("Aleatorio",modifier=Modifier.clickable(enabled=chosen.songs.isNotEmpty()){action("shuffle",chosen.id)}.padding(8.dp),style=TextStyle(color=fg))
             BasicText("Gestionar",modifier=Modifier.clickable{action("manage",chosen.id)}.padding(8.dp),style=TextStyle(color=fg))
           }
           LazyColumn(Modifier.weight(1f,false),verticalArrangement=Arrangement.spacedBy(5.dp)){
             items(chosen.songs.filter{it.title.contains(query,true)||it.artist.contains(query,true)}){s->
               Column(Modifier.fillMaxWidth().clickable{action("play",chosen.id,s.url)}.padding(vertical=10.dp,horizontal=8.dp)){
                 BasicText(s.title,maxLines=1,overflow=TextOverflow.Ellipsis,style=TextStyle(color=fg,fontWeight=FontWeight.Bold))
                 BasicText(s.artist,maxLines=1,overflow=TextOverflow.Ellipsis,style=TextStyle(color=fg.copy(alpha=.65f),fontSize=12.sp))
               }
             }
           }
           if(chosen.songs.isEmpty())BasicText("No hay canciones",style=TextStyle(color=fg))
         }
       }
     }
   }
   activity.addContentView(host,ViewGroup.LayoutParams(1,1))
 }
}
