package com.hikibi.box
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object NativeStorage {
 @JvmStatic fun show(activity:MainActivity,dark:Boolean){
   if(activity.isDestroyed||activity.isFinishing)return
   val host=ComposeView(activity)
   host.setViewCompositionStrategy(androidx.compose.ui.platform.ViewCompositionStrategy.DisposeOnDetachedFromWindow)
   fun close(){(host.parent as? ViewGroup)?.removeView(host)}
   host.setContent{
     var stats by remember{mutableStateOf<List<Pair<String,Long>>>(emptyList())}
     LaunchedEffect(Unit){stats=withContext(Dispatchers.IO){
       fun bytes(f:File)=if(f.exists())f.walkTopDown().filter{it.isFile}.sumOf{it.length()}else 0L
       listOf("Música guardada" to bytes(File(activity.filesDir,"music")),"Caché" to bytes(activity.cacheDir),"Aplicación" to File(activity.applicationInfo.sourceDir).length(),"Espacio libre" to activity.filesDir.usableSpace)
     }}
     val fg=if(dark)Color.White else Color(0xff171717)
     val bg=if(dark)Color(0xff202024) else Color(0xfff6f6f6)
     Dialog(onDismissRequest=::close){
       Column(Modifier.fillMaxWidth().background(bg,RoundedCornerShape(24.dp)).padding(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
         BasicText("Almacenamiento",style=TextStyle(color=fg,fontSize=22.sp,fontWeight=FontWeight.Bold))
         if(stats.isEmpty())BasicText("Calculando…",style=TextStyle(color=fg))
         for((name,value) in stats){
           Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
             BasicText(name,style=TextStyle(color=fg,fontSize=14.sp))
             BasicText(String.format(java.util.Locale.getDefault(),"%.1f MB",value/1048576.0),style=TextStyle(color=fg,fontSize=14.sp))
           }
         }
         BasicText("Cerrar",modifier=Modifier.clickable{close()}.padding(12.dp),style=TextStyle(color=fg,fontWeight=FontWeight.Bold))
       }
     }
   }
   activity.addContentView(host,ViewGroup.LayoutParams(1,1))
 }
}
