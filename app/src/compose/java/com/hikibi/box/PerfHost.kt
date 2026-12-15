package com.hikibi.box

import android.webkit.WebView
import android.view.View
import android.view.ViewGroup.LayoutParams
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.graphics.asImageBitmap
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.json.JSONArray

open class PerfHost: ComponentActivity() {
    private val coverHttp by lazy { okhttp3.OkHttpClient() }
    private val artPool = Dispatchers.IO.limitedParallelism(2)
    private val artCache = object:android.util.LruCache<String,Bitmap>(8*1024*1024){
        override fun sizeOf(key:String,value:Bitmap):Int = value.allocationByteCount
    }
    @Composable private fun AsyncImage(url:String,description:String?,mod:Modifier,contentScale:ContentScale) {
        val target=if(page=="Reproductor") 1000 else 384
        val cacheId=target.toString()+url
        if(url.isEmpty())return
        key(cacheId) {
            val bitmap by produceState<Bitmap?>(artCache.get(cacheId),cacheId){
                if(value==null)value=withContext(artPool){
                    artCache.get(cacheId) ?: runCatching{
                        val data=if(url.startsWith("file:///android_asset/")){
                            assets.open(url.substringAfterLast('/')).use{it.readBytes()}
                        }else{
                            require(url.startsWith("https://"))
                            val call=coverHttp.newCall(okhttp3.Request.Builder().url(url).build())
                            call.execute().use{res->
                                val src=requireNotNull(res.body).source()
                                require(res.isSuccessful && !src.request(6L*1024*1024))
                                src.readByteArray()
                            }
                        }
                        val opt=BitmapFactory.Options()
                        opt.inJustDecodeBounds=true
                        BitmapFactory.decodeByteArray(data,0,data.size,opt)
                        opt.inJustDecodeBounds=false;opt.inSampleSize=1
                        while(maxOf(opt.outWidth,opt.outHeight)/opt.inSampleSize>target*1.6)opt.inSampleSize*=2
                        BitmapFactory.decodeByteArray(data,0,data.size,opt)?.also{artCache.put(cacheId,it)}
                    }.getOrNull()
                }
            }
            bitmap?.let{Image(it.asImageBitmap(),description,mod,contentScale=contentScale)}
        }
    }
    private lateinit var webLayer: WebView
    private lateinit var layer: ComposeView
    private var model by mutableStateOf(JSONObject())
    private var page by mutableStateOf("Inicio")
    private var origin by mutableStateOf("Inicio")
    private var query by mutableStateOf("")
    private var section by mutableStateOf("favorites")
    private val clock = mutableIntStateOf(0)
    private val length = mutableIntStateOf(0)
    private var running by mutableStateOf(false)
    private var composeShown by mutableStateOf(false)
    private val accent = Color(0xFFFFB32B)
    private val panel = Color(0xFF28231F)
    private val ink = Color(0xFFF6EEDF)
    private val dark = Color(0xFF12100E)
    private val dim = Color(0xFFBEB1A1)
    private val shape = RoundedCornerShape(17.dp)
    private val song get()=model.optJSONObject("current")
    fun bindPerf(browser:WebView) {
        webLayer=browser
        layer=ComposeView(this)
        layer.visibility=View.GONE
        addContentView(layer,LayoutParams(-1,-1))
        layer.setContent { if (composeShown) PerfApp() }
    }
    fun clockPerf(position:Int,total:Int,playing:Boolean) {
        clock.intValue=position
        length.intValue=total
        running=playing
    }
    fun statePerf(raw:String,show:Boolean) {
        if (raw.isEmpty()) {
            composeShown=false
            layer.visibility=View.GONE
            webLayer.visibility=View.VISIBLE
            return
        }
        val next=runCatching{JSONObject(raw)}.getOrNull() ?: return
        model=next
        if(show) {
            page="Inicio"
            composeShown=true
            webLayer.visibility=View.GONE
            layer.visibility=View.VISIBLE
        }
    }
    private fun send(action:String,value:String=""){
        webLayer.evaluateJavascript("window.hbp("+JSONObject.quote(action)+","+JSONObject.quote(value)+")",null)
    }
    fun backPerf():Boolean {
        if(!composeShown)return false
        when(page){
            "Reproductor" -> page=origin
            "Inicio" -> moveTaskToBack(true)
            else -> page="Inicio"
        }
        return true
    }
    private fun player(){
        if(page!="Reproductor")origin=page
        page="Reproductor"
    }
    private fun list(key:String):List<JSONObject>{
        val rows=model.optJSONArray(key)?:return emptyList()
        return (0 until rows.length()).mapNotNull { rows.optJSONObject(it) }
    }
    @Composable private fun Label(s:String, size:Int=14, color:Color=ink, lines:Int=1, mono:Boolean=false){
        Text(s,color=color,fontSize=size.sp,fontWeight=if(size>=16)FontWeight.Bold else FontWeight.Medium,
            fontFamily=if(mono)FontFamily.Monospace else FontFamily.SansSerif,
            maxLines=lines,overflow=TextOverflow.Ellipsis)
    }
    @Composable private fun Chip(s:String,selected:Boolean=false,onClick:()->Unit){
        Box(Modifier.clip(shape).background(if(selected)accent else panel).clickable(onClick=onClick)
            .heightIn(min=44.dp).padding(horizontal=14.dp,vertical=9.dp),contentAlignment=Alignment.Center){
            Label(s,14,if(selected)dark else ink)
        }
    }
    @Composable private fun RowBar(content:@Composable RowScope.()->Unit){
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically,content=content)
    }
    @Composable private fun Cover(item:JSONObject,mod:Modifier){
        Box(mod.aspectRatio(1f).clip(RoundedCornerShape(12.dp)).background(panel),contentAlignment=Alignment.Center){
            Label("♫",28,accent)
            AsyncImage(item.optString("image"),null,Modifier.fillMaxSize(),contentScale=ContentScale.Fit)
        }
    }
    @Composable private fun Song(item:JSONObject,kind:String,mini:Boolean=false) {
        Row(Modifier.fillMaxWidth().clip(shape).background(if(mini)panel else dark)
            .clickable{
                if(!mini)send("select",JSONArray().put(kind).put(item.optString("id")).toString())
                player()
            }.padding(8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
            Cover(item,Modifier.size(50.dp))
            Column(Modifier.weight(1f)){
                Label(item.optString("title"),16)
                Label(item.optString("artist"),13,dim)
            }
            if(mini){
                Chip(if(running)"Ⅱ" else "▶",true){send("play")}
                Chip("▶|"){send("next")}
            } else Label(if(item.optBoolean("liked"))"♥" else "▶",17,accent)
        }
    }
    @Composable private fun PerfApp(){
        BackHandler{backPerf()}
        MaterialTheme(colorScheme=darkColorScheme(primary=accent,background=dark,surface=panel,onSurface=ink)){
            Column(Modifier.fillMaxSize().background(dark).windowInsetsPadding(WindowInsets.safeDrawing).imePadding().padding(horizontal=14.dp)){
                if(page=="Reproductor"){
                    val t=song
                    if(t==null){
                        Label(model.optString("status").ifBlank{"Elige una canción"},18,dim)
                        Chip("Volver"){backPerf()}
                    }else Player(t)
                } else {
                    Row(Modifier.fillMaxWidth().padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
                        Canvas(Modifier.size(30.dp)){
                            for(i in 0..3){
                                val r=size.width*(.43f-.095f*i)
                                drawArc(accent,if(i%2==0)180f else 0f,180f,false,Offset(size.width/2-r,size.height/2-r),Size(2*r,2*r),style=Stroke(2.dp.toPx()))
                            }
                        }
                        Spacer(Modifier.width(9.dp))
                        Label("HIKIBI",21)
                        Spacer(Modifier.weight(1f))
                        Chip("Interfaz completa"){send("web")}
                    }
                    Box(Modifier.weight(1f)){ key(page){Browse()} }
                    song?.let{Song(it,"",true)}
                    RowBar{
                        listOf("Inicio","Buscar","Biblioteca","Artistas","Social","Ajustes").forEach{tab->
                            Chip(tab,page==tab){
                                when(tab){
                                    "Artistas"->send("artists")
                                    "Social"->send("social")
                                    "Ajustes"->send("settings")
                                    else->page=tab
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
    @Composable private fun Browse(){
        val home=page=="Inicio"
        val search=page=="Buscar"
        val kind=if(home)"history" else if(search)"results" else section
        val rows=list(kind)
        LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(9.dp)){
            if(home){
                item{
                    Label("PERFORMANCE  /  C",11,accent,1,true)
                    Label(model.optString("name")+", ¿qué suena hoy?",26,ink,2)
                }
                item{Box(Modifier.fillMaxWidth().clip(shape).background(panel).clickable{page="Buscar"}.padding(17.dp)){Label("Buscar música, artistas o playlists",14,dim)}}
                item{
                    Box(Modifier.fillMaxWidth().clip(shape).background(Color(0xFF090A08)).border(1.dp,panel,shape)){
                        AsyncImage("file:///android_asset/chibi.png",null,Modifier.align(Alignment.CenterEnd).fillMaxWidth(.48f).height(172.dp),contentScale=ContentScale.Fit)
                        Column(Modifier.padding(16.dp)){
                            Label("▌ MODO AZAR",11,accent,1,true)
                            Label("Música\naleatoria",26,accent,2,true)
                            Spacer(Modifier.height(9.dp))
                            Chip("Mezclar",true){send("random");if(rows.isEmpty()&&list("suggested").isEmpty())page="Buscar" else player()}
                        }
                    }
                }
                item{Label("▌ HECHO PARA TI",12,accent,1,true)}
                item{RowBar{
                    (1..4).forEach{n->
                        Column(Modifier.width(154.dp).clip(shape).background(panel).clickable{send("mix",(n-1).toString());player()}.padding(7.dp)){
                            AsyncImage("file:///android_asset/mix"+n+".png","Mix "+n,Modifier.fillMaxWidth().aspectRatio(1f).clip(shape),contentScale=ContentScale.Fit)
                            Label("  ◉   ◉    Mix "+n,15,accent,1,true)
                        }
                    }
                }}
                if(rows.isNotEmpty())item{Label("Continuar escuchando",20)}
            } else if(search){
                item{Label("Buscar",28)}
                item{Row(verticalAlignment=Alignment.CenterVertically){
                    OutlinedTextField(query,{query=it},Modifier.weight(1f),placeholder={Label("Canción o artista",14,dim)},singleLine=true,
                      keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(imeAction=androidx.compose.ui.text.input.ImeAction.Search),
                      keyboardActions=androidx.compose.foundation.text.KeyboardActions(onSearch={if(query.isNotBlank())send("find",query.trim())}))
                    Spacer(Modifier.width(6.dp));Chip("Buscar",true){if(query.isNotBlank())send("find",query.trim())}
                }}
                item{Label(model.optString("search"),13,dim,2)}
                item{Chip("Explorar géneros y estados"){send("search")}}
            } else {
                item{Label("Tu biblioteca",26)}
                item{RowBar{
                    listOf("favorites" to "Favoritas","history" to "Historial","downloads" to "Descargas","local" to "Locales","queue" to "Cola").forEach{(k,t)->Chip(t,k==kind){section=k}}
                }}
                item{Chip("Administrar listas y descargas"){send("library")}}
                items(list("lists")){p->Chip("♫  "+p.optString("name")){send("playlist",p.optString("id"))}}
                if(rows.isEmpty())item{Label("Todavía no hay canciones aquí",14,dim)}
            }
            items(rows){Song(it,kind)}
            if(home&&list("suggested").isNotEmpty()){
                item{Label("Recomendaciones",20)}
                items(list("suggested")){Song(it,"suggested")}
            }
            if(rows.size>=90)item{Chip("Ver todo"){send(if(search)"search" else "library")}}
            item{Spacer(Modifier.height(16.dp))}
        }
    }
    @Composable private fun Player(t:JSONObject){
        BoxWithConstraints(Modifier.fillMaxSize()){
            val wide=maxWidth>maxHeight
            val landscapeSize=minOf(maxWidth*.34f,maxHeight*.74f)
            val coverSize=minOf(maxWidth*.78f,maxHeight*.36f,350.dp)
            if(wide)Row(Modifier.fillMaxSize(),verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(.43f),horizontalAlignment=Alignment.CenterHorizontally){Tape(t,landscapeSize)}
                Column(Modifier.weight(.57f).verticalScroll(rememberScrollState())){Controls(t)}
            } else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),horizontalAlignment=Alignment.CenterHorizontally){
                Spacer(Modifier.height(12.dp));Tape(t,coverSize);Controls(t)
            }
        }
    }
    @Composable private fun Tape(t:JSONObject,w:Dp){
        Column(Modifier.clip(shape).background(panel).padding(horizontal=19.dp,vertical=12.dp),horizontalAlignment=Alignment.CenterHorizontally){
            Cover(t,Modifier.size(w));Spacer(Modifier.height(9.dp))
            Box(Modifier.clip(shape).background(Color.Black).padding(10.dp)){Label("◉   HIKIBI · A   ◉",12,accent,1,true)}
        }
    }
    @Composable private fun Controls(t:JSONObject){
        Row(Modifier.fillMaxWidth().padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
            Chip("↓"){backPerf()}
            Column(Modifier.weight(1f).padding(horizontal=9.dp)){
                Label(t.optString("title"),18,accent,2,true)
                Label(t.optString("artist"),13,dim)
            }
            Chip(if(t.optBoolean("liked"))"♥" else "♡"){send("like")}
        }
        Seek()
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){
            Chip("↝",model.optBoolean("shuffle")){send("shuffle")}
            Chip("|◀"){send("prev")}
            Chip(if(running)"Ⅱ" else "▶",true){send("play")}
            Chip("▶|"){send("next")}
            Chip(if(model.optInt("repeat")==2)"↻1" else "↻",model.optInt("repeat")>0){send("repeat")}
        }
        Spacer(Modifier.height(14.dp))
        RowBar{
            listOf("Letras" to "lyricsHint","Video" to "fullAction","Cola" to "queueAction","Más" to "more","Temporizador" to "sleepAction","Descargar" to "downloadAction").forEach{(s,k)->Chip(s){send(k)}}
        }
        Label(model.optString("status"),12,dim,2)
        Spacer(Modifier.height(14.dp))
    }
    @Composable private fun Seek(){
        val end=length.intValue.coerceAtLeast(1)
        var pending by remember(song?.optString("id")){mutableFloatStateOf(-1f)}
        val value=if(pending>=0)pending else clock.intValue.toFloat()
        fun time(ms:Int)=(ms/60000).toString()+":"+((ms/1000)%60).toString().padStart(2,'0')
        Column(Modifier.fillMaxWidth()){
            Slider(value.coerceIn(0f,end.toFloat()),{pending=it},valueRange=0f..end.toFloat(),
                onValueChangeFinished={if(pending>=0)send("seek",pending.toInt().toString());pending=-1f})
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                Label(time(value.toInt()),12,accent,1,true);Label(time(end),12,accent,1,true)
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
