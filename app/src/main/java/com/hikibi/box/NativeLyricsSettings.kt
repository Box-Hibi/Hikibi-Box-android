package com.hikibi.box
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import org.json.JSONObject

object NativeLyricsSettings {
 @JvmStatic fun show(activity:MainActivity, initial:Int, wordInitial:Boolean, smoothInitial:Boolean, dark:Boolean){
    if(activity.isDestroyed||activity.isFinishing)return
    val host=ComposeView(activity)
    host.setViewCompositionStrategy(androidx.compose.ui.platform.ViewCompositionStrategy.DisposeOnDetachedFromWindow)
    fun close(){(host.parent as? ViewGroup)?.removeView(host)}
    host.setContent {
      var size by remember{mutableStateOf(initial.coerceIn(75,180))}
      var word by remember{mutableStateOf(wordInitial)}
      var smooth by remember{mutableStateOf(smoothInitial)}
      val bg=if(dark)Color(0xff202024) else Color(0xfff6f6f6)
      val fg=if(dark)Color.White else Color(0xff171717)
      val secondary=if(dark)Color(0xff34343a) else Color(0xffe4e4e7)
      fun apply(){activity.emit("nativeLyricsSettings",JSONObject().put("size",size).put("word",word).put("smooth",smooth))}
      Dialog(onDismissRequest=::close){
        Column(Modifier.fillMaxWidth().background(bg,RoundedCornerShape(24.dp)).padding(20.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(16.dp)){
          BasicText("Letras",style=TextStyle(color=fg,fontSize=24.sp,fontWeight=FontWeight.Bold))
          BasicText("Tamaño de las letras",style=TextStyle(color=fg,fontSize=15.sp))
          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
            BasicText("−",style=TextStyle(color=fg,fontSize=28.sp),modifier=Modifier.background(secondary,RoundedCornerShape(12.dp)).clickable(enabled=size>75){size=(size-5).coerceAtLeast(75);apply()}.padding(horizontal=20.dp,vertical=10.dp))
            BasicText("$size%",style=TextStyle(color=fg,fontSize=24.sp,fontWeight=FontWeight.Bold))
            BasicText("+",style=TextStyle(color=fg,fontSize=28.sp),modifier=Modifier.background(secondary,RoundedCornerShape(12.dp)).clickable(enabled=size<180){size=(size+5).coerceAtMost(180);apply()}.padding(horizontal=20.dp,vertical=10.dp))
          }
          BasicText("Karaoke por palabra   "+if(word)"✓" else "○",style=TextStyle(color=fg,fontSize=16.sp),modifier=Modifier.fillMaxWidth().clickable{word=!word;apply()}.padding(vertical=10.dp))
          BasicText("Transiciones fluidas   "+if(smooth)"✓" else "○",style=TextStyle(color=fg,fontSize=16.sp),modifier=Modifier.fillMaxWidth().clickable{smooth=!smooth;apply()}.padding(vertical=10.dp))
          Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
            BasicText("Restablecer",style=TextStyle(color=fg,fontSize=15.sp),modifier=Modifier.clickable{size=125;word=true;smooth=true;apply()}.padding(8.dp))
            BasicText("Listo",style=TextStyle(color=fg,fontSize=15.sp,fontWeight=FontWeight.Bold),modifier=Modifier.clickable{close()}.padding(8.dp))
          }
        }
      }
    }
    activity.addContentView(host,ViewGroup.LayoutParams(1,1))
 }
}
