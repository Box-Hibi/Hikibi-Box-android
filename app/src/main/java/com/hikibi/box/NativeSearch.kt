package com.hikibi.box

import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject

object NativeSearch {
 @JvmStatic fun show(activity:MainActivity,dark:Boolean){
   if(activity.isDestroyed||activity.isFinishing)return
   val host=ComposeView(activity)
   host.setViewCompositionStrategy(androidx.compose.ui.platform.ViewCompositionStrategy.DisposeOnDetachedFromWindow)
   fun close(){(host.parent as? ViewGroup)?.removeView(host)}
   host.setContent{
     var query by remember{mutableStateOf("")}
     var submitted by remember{mutableStateOf("")}
     var revision by remember{mutableIntStateOf(0)}
     var loading by remember{mutableStateOf(false)}
     var error by remember{mutableStateOf("")}
     var results by remember{mutableStateOf<List<JSONObject>>(emptyList())}
     val fg=if(dark)Color.White else Color(0xff171717)
     val bg=if(dark)Color(0xff202024) else Color(0xfff6f6f6)
     val soft=if(dark)Color(0xff34343a) else Color(0xffe4e4e7)
     fun submit(){if(query.trim().isNotEmpty()){submitted=query.trim().take(200);revision++}}
     LaunchedEffect(revision){
       if(revision==0)return@LaunchedEffect
       loading=true;error="";results=emptyList()
       try{
         val rows:JSONArray=withContext(Dispatchers.IO){activity.searchNativeCatalog(submitted)}
         results=(0 until rows.length()).mapNotNull{rows.optJSONObject(it)}
       }catch(e:CancellationException){throw e}
       catch(e:Exception){error="No se pudo consultar el catálogo. Intenta nuevamente."}
       finally{loading=false}
     }
     Dialog(onDismissRequest=::close){
       Column(Modifier.fillMaxWidth().heightIn(max=640.dp).background(bg,RoundedCornerShape(22.dp)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
         Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
           BasicText("Buscar música",modifier=Modifier.weight(1f),style=TextStyle(color=fg,fontSize=22.sp,fontWeight=FontWeight.Bold))
           BasicText("Cerrar",modifier=Modifier.clickable{close()}.padding(8.dp),style=TextStyle(color=fg))
         }
         Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
           BasicTextField(value=query,onValueChange={query=it.take(200)},singleLine=true,textStyle=TextStyle(color=fg,fontSize=16.sp),cursorBrush=SolidColor(fg),keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),keyboardActions=KeyboardActions(onSearch={submit()}),modifier=Modifier.weight(1f).background(soft,RoundedCornerShape(10.dp)).padding(12.dp),decorationBox={inner->Box{if(query.isEmpty())BasicText("Canción o artista",style=TextStyle(color=fg.copy(alpha=.55f)));inner()}})
           BasicText("Buscar",modifier=Modifier.clickable{submit()}.padding(10.dp),style=TextStyle(color=fg,fontWeight=FontWeight.Bold))
         }
         if(loading)BasicText("Buscando en el catálogo…",style=TextStyle(color=fg))
         else if(error.isNotEmpty())BasicText(error,style=TextStyle(color=fg))
         else if(revision>0&&results.isEmpty())BasicText("No se encontraron canciones",style=TextStyle(color=fg))
         LazyColumn(Modifier.weight(1f,false),verticalArrangement=Arrangement.spacedBy(6.dp)){
           itemsIndexed(results,key={i,t->t.optString("url")+":"+i}){i,t->
             val url=t.optString("image")
             val bitmap by produceState<android.graphics.Bitmap?>(null,url){
               value=withContext(Dispatchers.IO){Artwork.widget(activity.applicationContext,url)}
             }
             Row(Modifier.fillMaxWidth().background(soft,RoundedCornerShape(10.dp)).clickable{
               val tracks=JSONArray();results.forEach{tracks.put(it)}
               close();activity.emit("nativeSearchPick",JSONObject().put("index",i).put("tracks",tracks))
             }.padding(8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
               Box(Modifier.size(48.dp).background(bg,RoundedCornerShape(8.dp)),contentAlignment=Alignment.Center){
                 bitmap?.let{Image(it.asImageBitmap(),contentDescription=null,modifier=Modifier.fillMaxSize(),contentScale=androidx.compose.ui.layout.ContentScale.Fit)}?:BasicText("♪",style=TextStyle(color=fg,fontSize=22.sp))
               }
               Column(Modifier.weight(1f)){
                 BasicText(t.optString("title"),maxLines=1,overflow=TextOverflow.Ellipsis,style=TextStyle(color=fg,fontWeight=FontWeight.Bold))
                 BasicText(t.optString("artist"),maxLines=1,overflow=TextOverflow.Ellipsis,style=TextStyle(color=fg.copy(alpha=.7f),fontSize=12.sp))
               }
               BasicText("▶",style=TextStyle(color=fg))
             }
           }
         }
       }
     }
   }
   activity.addContentView(host,ViewGroup.LayoutParams(1,1))
 }
}
