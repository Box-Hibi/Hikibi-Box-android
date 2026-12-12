package com.hikibi.box

import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import org.json.JSONArray

object Credits {
    @JvmStatic fun choose(activity:MainActivity, json:String){
        val artists=runCatching { JSONArray(json) }.getOrNull()?:return
        if(artists.length() !in 1..100 || activity.isDestroyed)return
        val host=ComposeView(activity)
        fun dismiss(){(host.parent as? ViewGroup)?.removeView(host)}
        host.setContent {
            Dialog(onDismissRequest=::dismiss){
                Column(Modifier.background(Color(0xff202024)).verticalScroll(rememberScrollState())){
                    for(i in 0 until artists.length()){
                        val artist=artists.optJSONObject(i)?:continue
                        BasicText(artist.optString("name"),style=TextStyle(color=Color.White),
                            modifier=Modifier.fillMaxWidth().clickable {
                                dismiss()
                                activity.emit("creditSelected",artist)
                            }.padding(18.dp))
                    }
                }
            }
        }
        activity.addContentView(host,ViewGroup.LayoutParams(1,1))
    }
}
