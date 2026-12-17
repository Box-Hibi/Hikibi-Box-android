package com.hikibi.box

import android.webkit.WebView
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import kotlin.math.*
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.json.JSONArray

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
open class PerfHost: ComponentActivity() {
    companion object {
        @Volatile private var sharedHttp:okhttp3.OkHttpClient?=null
    }
    private val coverHttp by lazy {
        sharedHttp?:synchronized(PerfHost::class.java){sharedHttp?:run{
        okhttp3.OkHttpClient.Builder()
            .cache(okhttp3.Cache(java.io.File(cacheDir,"nova-art"),48L*1024*1024))
            .callTimeout(15,java.util.concurrent.TimeUnit.SECONDS).build().also{sharedHttp=it}}}
    }
    private val artPool = Dispatchers.IO.limitedParallelism(2)
    private val artCache = object:android.util.LruCache<String,Bitmap>(8*1024*1024){
        override fun sizeOf(key:String,value:Bitmap):Int = value.allocationByteCount
    }
    @Composable private fun AsyncImage(url:String,description:String?,mod:Modifier,contentScale:ContentScale,large:Boolean=false) {
        val target=if(large&&page=="Reproductor")resources.displayMetrics.widthPixels.coerceIn(640,1280) else if(large)640 else 320
        val cacheId=target.toString()+url
        if(url.isEmpty())return
        key(cacheId) {
            var inlineData by remember(url){mutableStateOf("")}
            LaunchedEffect(url){if(url.startsWith("hbcover:")&&artCache.get(cacheId)==null){webLayer.evaluateJavascript("window.hbCover86("+JSONObject.quote(url)+")"){raw->inlineData=runCatching{JSONArray("["+raw+"]").optString(0)}.getOrDefault("")}}}
            val bitmap by produceState<Bitmap?>(artCache.get(cacheId),cacheId,inlineData){
                if(url.startsWith("hbcover:")&&inlineData.isEmpty()&&value==null)return@produceState
                if(value==null)value=withContext(artPool){
                    artCache.get(cacheId) ?: runCatching{
                        val data=if(url.startsWith("hbcover:")){require(inlineData.length<=5500000&&inlineData.startsWith("data:image/"));android.util.Base64.decode(inlineData.substringAfter(','),android.util.Base64.DEFAULT)}else if(url.startsWith("file:///android_asset/")){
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
            bitmap?.let{art->
                // The first frame is opaque. Palette extraction must never delay the image.
                Image(art.asImageBitmap(),description,mod,contentScale=contentScale)
                if((large||page=="Reproductor")&&nova.optBoolean("dynamic")&&url==song?.optString("image")){
                    LaunchedEffect(art){
                        artTone=withContext(Dispatchers.Default){
                            val mini=Bitmap.createScaledBitmap(art,16,16,true)
                            val hsv=FloatArray(3)
                            val votes=FloatArray(24)
                            for(y in 0..15)for(x in 0..15){
                                android.graphics.Color.colorToHSV(mini.getPixel(x,y),hsv)
                                if(hsv[2]>.14f)votes[(hsv[0]/15f).toInt().coerceIn(0,23)]+=hsv[1]*hsv[1]*hsv[2]
                            }
                            val bin=votes.indices.maxByOrNull{votes[it]}?:0
                            if(votes[bin]<.4f)Color(0xFF00F5BC) else {
                                val hue=bin*15f+7.5f
                                Color.hsv(hue,if(hue in 215f..295f).58f else .88f,1f)
                            }
                        }
                    }
                }
            }
        }
    }
    private lateinit var webLayer: WebView
    private lateinit var layer: ComposeView
    private var model by mutableStateOf(JSONObject())
    private var page by mutableStateOf("Inicio")
    private var query by mutableStateOf("")
    private var newOpen by mutableStateOf(false)
    private var addOpen by mutableStateOf(false)
    private var newForSong by mutableStateOf(false)
    private var removeId by mutableStateOf<String?>(null)
    private var heardTrace12 = FloatArray(72)
    private val clock = mutableIntStateOf(0)
    private val length = mutableIntStateOf(0)
    private var running by mutableStateOf(false)
    private var composeShown by mutableStateOf(false)
    private val savedNova get()=model.optJSONObject("nova")?:JSONObject()
    private var draft12 by mutableStateOf<JSONObject?>(null)
    private val nova get()=if(editorOpen)draft12?:savedNova else savedNova
    private var tuning12 by mutableStateOf(false)
    private var artTone by mutableStateOf(Color(0xFF00F5BC))
    private fun option(key:String,v:Any){send("nova",JSONArray().put(key).put(v).toString())}
    open fun spectrum10(enabled:Boolean):FloatArray=FloatArray(0)
    open fun wave4():FloatArray=FloatArray(0)
    override fun onTrimMemory(level:Int){
        super.onTrimMemory(level)
        if(level>=20)artCache.evictAll() else if(level>=10)artCache.trimToSize(2*1024*1024)
    }
    // A single presentation. These are visual preferences, independent of the audio state.
    private val swatches = linkedMapOf(
        "Menta" to Color(0xFF00F5BC), "Glaciar" to Color(0xFF16CAFF),
        "Iris" to Color(0xFFA175FF), "Sakura" to Color(0xFFFF419A),
        "Ámbar" to Color(0xFFFF8032), "Plata" to Color(0xFFB3CAFF)
    )
    private val motion get()=nova.optBoolean("motion12",true)&&android.animation.ValueAnimator.areAnimatorsEnabled()
    private val accent get()=if(nova.optBoolean("dynamic",false)&&song?.optString("image").orEmpty().isNotEmpty())artTone
        else swatches[nova.optString("accent12")]?:swatches.values.first()
    private val panel=Color(0xFF191C23)
    private val surface2 get()=androidx.compose.ui.graphics.lerp(panel,accent,.13f)
    private val ink=Color(0xFFF7F9FF)
    private val dim=Color(0xFFB0B6C3)
    private val line=Color(0xFF383D47)
    private val contrast=Color(0xFF0D1517)
    private val dark get()=if(nova.optBoolean("amoled"))Color.Black else black12
    private val corner get()=nova.optInt("round6",24).coerceIn(8,36)
    private val shape get()=RoundedCornerShape(corner.dp)
    private val glass get()=nova.optInt("glass12",72).coerceIn(0,100)*.01f
    private fun Modifier.card(bg:Color,round:Int=12):Modifier {
        val r=RoundedCornerShape((corner*round/12f).coerceIn(6f,34f).dp)
        val g=glass
        if(g==0f)return clip(r).background(bg)
        return clip(r).background(Brush.linearGradient(listOf(
            androidx.compose.ui.graphics.lerp(bg,Color.White,.075f*g),
            bg.copy(1f-.11f*g),androidx.compose.ui.graphics.lerp(bg,dark,.30f*g))))
            .border(1.dp,Brush.linearGradient(listOf(ink.copy(.27f*g),ink.copy(.046f*g),ink.copy(.105f*g))),r)
    }
    private fun Modifier.pill(filled:Boolean=false):Modifier {
        val base=if(filled)accent else panel
        val g=glass
        return clip(CircleShape).background(Brush.verticalGradient(listOf(
            androidx.compose.ui.graphics.lerp(base,Color.White,if(filled).11f*g else .11f*g),
            base.copy(if(filled)1f else 1f-.14f*g))))
            .border(1.dp,Color.White.copy(.15f*g),CircleShape)
    }
    private val tabs=linkedMapOf("Inicio" to "home","Buscar" to "search","Biblioteca" to "library","Ajustes" to "settings")
    private val trail=mutableListOf<String>()
    val menuVisible12 get()=selected!=null
    var editorOpen by mutableStateOf(false)
        private set
    private data class Selection(val source:String,val track:JSONObject)
    private var selected by mutableStateOf<Selection?>(null)
    private var playlistTarget by mutableStateOf<Selection?>(null)
    private fun go(to:String){
        if(to==page)return
        reveal12=""
        if(to in tabs){trail.clear();if(to!="Inicio")trail.add("Inicio")}
        else if(to in trail){while(trail.isNotEmpty()&&trail.removeAt(trail.lastIndex)!=to){}}
        else trail.add(page)
        page=to
    }
    private fun auxiliary(target:String){if(target=="Audio")lab7="Hibi Audio";go(target)}
    private fun openCollection(kind:String)=go("Coleccion:"+kind)
    private fun player(){
        val fromMini=page in tabs&&song!=null&&nova.optInt("style12")==7
        go("Reproductor")
        if(fromMini)send("fullAction")
    }
    fun backPerf():Boolean {
        if(!composeShown)return false
        when {
            artistChoices.isNotEmpty()->artistChoices=emptyList()
            reveal12.isNotEmpty()->reveal12=""
            editorOpen -> if(tuning12)tuning12=false else closeStudio()
            newOpen -> newOpen=false
            addOpen -> addOpen=false
            selected!=null -> selected=null
            removeId!=null -> removeId=null
            info6 -> info6=false
            page=="Audio"&&lab7!="Hibi Audio" -> lab7="Hibi Audio"
            trail.isNotEmpty()->page=trail.removeAt(trail.lastIndex)
            page!="Inicio" ->page="Inicio"
            else ->moveTaskToBack(true)
        }
        return true
    }
    private fun select(kind:String,t:JSONObject){
        if(!model.optBoolean("online",true)&&!t.optBoolean("saved")&&!t.optString("id").startsWith("local:")){
            showNotice11("Esta canción no está disponible sin conexión");return
        }
        send("select",JSONArray().put(kind).put(t.optString("id")).toString())
        go("Reproductor")
    }
    private fun more(t:JSONObject,kind:String=""){selected=Selection(kind,t)}

    private var notice11 by mutableStateOf("")
    private var retry11 by mutableStateOf(false)
    private var serial11 by mutableIntStateOf(0)
    private var last11=0L
    private fun clean11(raw:String):String{
        val s=raw.lowercase()
        return when{
            "403" in s||"iniciar sesión" in s->"El proveedor restringió esta canción."
            "429" in s->"Hay muchas solicitudes. Prueba en un momento."
            "timeout" in s||"unknownhost" in s||"timed out" in s->"La conexión está tardando demasiado."
            "html" in s||"json" in s||"reproducir" in s||"error de audio" in s->"Esta canción no pudo cargarse."
            "http" in s||"exception" in s||"java." in s||"error:" in s->"No se pudo completar la operación."
            else->raw.trim().take(120)
        }
    }
    fun showNotice11(raw:String){
        val now=android.os.SystemClock.elapsedRealtime()
        val message=clean11(raw)
        if(message.isBlank()||message==notice11&&now-last11<2200)return
        if(retry11&&notice11.isNotBlank()&&raw.startsWith("Reintentando"))return
        last11=now;notice11=message
        retry11=raw.contains("reproducir",true)||raw.contains("error de audio",true)
        serial11++
    }
    @Composable private fun Notice11(){
        val message=notice11
        LaunchedEffect(serial11){
            if(message.isNotBlank()){kotlinx.coroutines.delay(if(retry11)5800L else 3000L);notice11=""}
        }
        androidx.compose.animation.AnimatedVisibility(visible=message.isNotBlank(),
            enter=fadeIn()+slideInVertically(tween(300)){-it},exit=fadeOut()+slideOutVertically(tween(220)){-it}){
            var text by remember{mutableStateOf(message)};SideEffect{if(message.isNotBlank())text=message}
            Box(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal=12.dp,vertical=9.dp),contentAlignment=Alignment.TopCenter){
                Row(Modifier.widthIn(max=460.dp).shadow(14.dp,CircleShape).clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(surface2,panel)))
                    .border(1.dp,Color.White.copy(.16f),CircleShape).clickable{notice11=""}.padding(horizontal=13.dp,vertical=9.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
                    Glyph(if(retry11)"audio" else "brand",accent,23)
                    Box(Modifier.weight(1f,false)){Label(text,13,Color.White,2,translate=false)}
                    if(retry11)Box(Modifier.clip(CircleShape).background(accent).clickable{notice11="";send("play","resume")}.padding(11.dp)){
                        Label("Reintentar",12,Color.Black)
                    }
                }
            }
        }
    }
    private val song get()=model.optJSONObject("current")
    fun bindPerf(browser:WebView) {
        webLayer=browser
        layer=ComposeView(this)
        layer.visibility=View.GONE
        addContentView(layer,LayoutParams(-1,-1))
        layer.setContent { if (composeShown) PerfApp() }
        val notices=ComposeView(this)
        addContentView(notices,LayoutParams(-1,-2))
        notices.setContent{Notice11()}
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
        val failed=next.optBoolean("playFailure")
        if(failed&&(!model.optBoolean("playFailure")||song?.optString("id")!=next.optJSONObject("current")?.optString("id"))){
            showNotice11("No se pudo reproducir "+next.optString("status"))
        }else if(!failed&&retry11){notice11="";retry11=false}
        if(song?.optString("id")!=next.optJSONObject("current")?.optString("id"))heardTrace12=FloatArray(72)
        rowCache.clear()
        model=next
        if(show) {
            val dest=next.optString("route","Inicio")
            if(dest=="Buscar"&&next.has("searchText12"))query=next.optString("searchText12")
            if(page!=dest)go(dest)
            composeShown=true
            webLayer.visibility=View.GONE
            layer.visibility=View.VISIBLE
        }
    }
    private fun send(action:String,value:String=""){
        if(action in setOf("play","next","prev","like","shuffle","repeat","downloadAction")&&nova.optBoolean("haptic",true))layer.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
        webLayer.evaluateJavascript("window.hbp("+JSONObject.quote(action)+","+JSONObject.quote(if(action=="play"&&value.isBlank())(if(running)"pause" else "resume") else value)+","+JSONObject.quote(page)+")",null)
    }
    private val rowCache=mutableMapOf<String,List<JSONObject>>()
    private fun list(key:String):List<JSONObject>{
        rowCache[key]?.let{return it}
        val rows=model.optJSONArray(key)?:return emptyList()
        return (0 until rows.length()).mapNotNull { rows.optJSONObject(it) }.also{rowCache[key]=it}
    }
    private fun translated86(s:String):String {
        model.optJSONObject("words")?.optString(s,s)?.let{if(it!=s)return it}
        val language=model.optString("language","es");if(language=="es")return s
        if(s.endsWith(" canciones")&&s.substringBefore(" ").toIntOrNull()!=null)return s.substringBefore(" ")+when(language){"en"->" songs";"pt"->" músicas";"ja"->" 曲";else->" canciones"}
        if(s.startsWith("Hola, "))return when(language){"en"->"Hello, "+s.removePrefix("Hola, ");"pt"->"Olá, "+s.removePrefix("Hola, ");"ja"->s.removePrefix("Hola, ").trimEnd('.')+"さん、こんにちは";else->s}
        return s
    }
    @Composable private fun Label(s:String,size:Int=14,color:Color=ink,lines:Int=1,mono:Boolean=false,translate:Boolean=true){
        Text(if(translate)translated86(s) else s,color=color,lineHeight=(size*1.21f).sp,fontSize=size.sp,fontWeight=if(size>=23)FontWeight.ExtraBold else if(size>=15)FontWeight.SemiBold else FontWeight.Medium,
            fontFamily=if(mono)FontFamily.Monospace else FontFamily.SansSerif,letterSpacing=if(size>=28)(-1).sp else 0.sp,maxLines=lines,overflow=TextOverflow.Ellipsis)
    }
    @Composable private fun Tag(s:String,color:Color=accent){Text(translated86(s),fontSize=10.sp,fontWeight=FontWeight.Bold,color=color,letterSpacing=1.4.sp)}
    @Composable private fun Glyph(id:String,tint:Color,dp:Int=24,desc:String?=null) {
        if(id in novaStrokes){Outline12(id,tint,dp,desc);return}
        val res=when(id){
            "video"->R.drawable.ah_video
            "download"->R.drawable.ah_download
            "timer"->R.drawable.ah_timer
            "queue"->R.drawable.ah_queue
            "audio"->R.drawable.ah_audio
            "social"->R.drawable.ah_social
            "history"->R.drawable.ah_history
            "add"->R.drawable.ah_add
            "folder"->R.drawable.ah_folder
            "back"->R.drawable.ah_back
            "link"->R.drawable.ah_link
            "trash"->R.drawable.ah_trash
            "home" -> R.drawable.c2_classic_home
            "search" -> R.drawable.c2_classic_search
            "library" -> R.drawable.c2_classic_library
            "user" -> R.drawable.c2_classic_user
            "lyrics" -> R.drawable.c2_classic_lyrics
            "settings" -> R.drawable.c2_classic_settings
            "heart" -> R.drawable.c2_classic_heart
            "heartFilled" -> R.drawable.ah_heart_filled87
            "prev" -> R.drawable.c2_classic_prev
            "play" -> R.drawable.c2_classic_play
            "pause" -> R.drawable.c2_classic_pause
            "next" -> R.drawable.c2_classic_next
            "more" -> R.drawable.c2_classic_more
            "shuffle" -> R.drawable.c2_classic_shuffle
            "repeat" -> R.drawable.c2_classic_repeat
            "grab" -> R.drawable.c2_classic_grab
            "bell" -> R.drawable.c2_classic_bell
            else->R.drawable.c2_brand
        }
        Icon(painterResource(res),desc,Modifier.size(dp.dp),tint=tint)
    }
    @Composable private fun RowBar(content:@Composable RowScope.()->Unit){
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically,content=content)
    }
    @Composable private fun ImportProgress86(){
        val state=model.optJSONObject("importState")?:return
        val active=state.optBoolean("active")
        val notice=state.optString("notice")
        if(!active&&notice.isBlank())return
        val done=state.optInt("processed")
        val total=state.optInt("total")
        Column(Modifier.fillMaxWidth().padding(vertical=6.dp).card(panel,8).padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            Label(if(active){if(done==0)"Analizando enlace…" else "Importando playlist"}else if(notice=="done")"Playlist importada" else "No se pudo importar la playlist",14,if(notice=="error")ink else accent,2)
            if(active){if(total>0)LinearProgressIndicator(progress={(done.toFloat()/total).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth(),color=accent,trackColor=surface2)else LinearProgressIndicator(modifier=Modifier.fillMaxWidth(),color=accent,trackColor=surface2)}
            if(done>0)Label(if(total>0&&active) "$done / $total" else "$done canciones",12,dim)
        }
    }
    @Composable private fun Heading(s:String,action:String="",fn:()->Unit={}){
        Row(Modifier.fillMaxWidth().padding(top=13.dp,bottom=2.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.weight(1f)){Label(s,20)}
            if(action.isNotEmpty())TextButton(onClick=fn){Label(action,12,accent)}
        }
    }
    @Composable private fun KeyButton(id:String,label:String,selected:Boolean=false,sz:Int=46,fn:()->Unit){
        val source=remember{androidx.compose.foundation.interaction.MutableInteractionSource()}
        val pressed by source.collectIsPressedAsState()
        val scale by animateFloatAsState(if(pressed && motion).89f else 1f,spring(stiffness=640f),label="Pulsación")
        Box(Modifier.size(sz.dp).graphicsLayer{scaleX=scale;scaleY=scale}
            .then(if(selected)Modifier.pill(true) else Modifier.clip(CircleShape))
            .clickable(interactionSource=source,indication=LocalIndication.current,onClick=fn),contentAlignment=Alignment.Center){
            Glyph(id,if(selected)contrast else ink,if(sz>54)31 else if(sz>=48)25 else 22,label)
        }
    }
    @Composable private fun Chip(s:String,selected:Boolean=false,onClick:()->Unit){
        Box(Modifier.pill(selected).clickable(onClick=onClick).heightIn(min=43.dp)
            .padding(horizontal=16.dp,vertical=9.dp),contentAlignment=Alignment.Center){
            Label(s,13,if(selected)contrast else ink)
        }
    }
    @Composable private fun Setting(name:String,detail:String,icon:String="settings",fn:()->Unit){
        Row(Modifier.fillMaxWidth().card(panel,10).clickable(onClick=fn).heightIn(min=62.dp).padding(12.dp),
            horizontalArrangement=Arrangement.spacedBy(13.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.size(39.dp).background(accent.copy(.09f),CircleShape),contentAlignment=Alignment.Center){Glyph(icon,accent,21)}
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
                Label(name,15);if(detail.isNotBlank())Label(detail,12,dim,3)
            }
            Box(Modifier.rotate(180f)){Glyph("back",dim,17)}
        }
    }
    @Composable private fun Toggle(name:String,detail:String,checked:Boolean,fn:(Boolean)->Unit){
        Row(Modifier.fillMaxWidth().card(panel,10).clickable{fn(!checked)}.padding(horizontal=15.dp,vertical=9.dp),
            horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
                Label(name,15,ink,2);if(detail.isNotBlank())Label(detail,12,dim,4)
            }
            Switch(checked=checked,onCheckedChange=fn,colors=SwitchDefaults.colors(checkedThumbColor=contrast,checkedTrackColor=accent,uncheckedTrackColor=surface2,uncheckedBorderColor=line))
        }
    }
    @Composable private fun Cover(item:JSONObject,mod:Modifier,round:Dp=(corner*.58f).dp){
        Box(mod.aspectRatio(1f).clip(RoundedCornerShape(round)).background(surface2),contentAlignment=Alignment.Center){
            Glyph("brand",accent,24)
            AsyncImage(item.optString("image"),null,Modifier.fillMaxSize(),ContentScale.Crop)
        }
    }
    @Composable private fun SongCore12(item:JSONObject,kind:String){
        val active=item.optString("id")==song?.optString("id")
        val dense=nova.optBoolean("compact12")
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).combinedClickable(
            onLongClick={more(item,kind)},onClick={select(kind,item)}).padding(vertical=if(dense)4.dp else 8.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
            Cover(item,Modifier.size(if(dense)44.dp else 54.dp))
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
                Label(item.optString("title"),15,if(active)accent else ink,translate=false)
                Row(verticalAlignment=Alignment.CenterVertically){
                    if(item.optBoolean("saved")){Glyph("download",accent,13,"Descargada");Spacer(Modifier.width(5.dp))}
                    Box(Modifier.clickable{openArtist12(item)}){Label(item.optString("artist"),13,dim,translate=false)}
                }
            }
            if(item.optBoolean("liked"))Glyph("heartFilled",accent,16,"Favorita")
            KeyButton("more","Opciones de "+item.optString("title")){more(item,kind)}
        }
    }
    @Composable private fun Navigation(wide:Boolean){
        val buttons:@Composable ()->Unit={
            tabs.forEach{(label,id)->
                val on=page==label
                val mix by animateFloatAsState(if(on)1f else 0f,tween(if(motion)180 else 0),label="Pestaña")
                val hue=androidx.compose.ui.graphics.lerp(grey12,blue12,mix)
                Column(Modifier.width(if(wide)80.dp else 68.dp).height(52.dp).clip(CircleShape)
                    .clickable{go(label)},horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
                    Glyph(id,hue,21)
                    Spacer(Modifier.height(2.dp));Label(label,10,hue)
                }
            }
        }
        if(wide)Column(Modifier.padding(start=8.dp).card(panel,16).padding(5.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)){
            if(androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp>=330)Glyph("brand",accent,36,"HiKibi")
            buttons()
        }else Column(Modifier.fillMaxWidth()){
            HorizontalDivider(color=line.copy(.48f))
            Row(Modifier.fillMaxWidth().padding(top=5.dp),horizontalArrangement=Arrangement.SpaceAround){buttons()}
        }
    }
    @Composable private fun Mini(t:JSONObject){
        val tint=blue12
        val tight=nova.optBoolean("mini12")
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xff1b1b20)).pointerInput(Unit){
            var dx=0f;var dy=0f
            detectDragGestures(onDragStart={dx=0f;dy=0f},onDragEnd={
                if(abs(dx)>abs(dy)&&abs(dx)>48.dp.toPx())send(if(dx<0)"next" else "prev")
                else if(dy< -36.dp.toPx())player()
            }){_,d->dx+=d.x;dy+=d.y}
        }.combinedClickable(onClick={player()},onLongClick={more(t)})){
            Row(Modifier.fillMaxWidth().padding(horizontal=9.dp,vertical=if(tight)4.dp else 9.dp),verticalAlignment=Alignment.CenterVertically){
                Cover(t,Modifier.size(if(tight)36.dp else 45.dp))
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)){
                    Label(t.optString("title"),14,translate=false)
                    Label(t.optString("artist"),12,dim,translate=false)
                }
                if(androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp>=460)KeyButton("prev","Anterior",false,40){send("prev")}
                KeyButton(if(running)"pause" else "play",if(running)"Pausar" else "Reproducir",false,40){send("play")}
                KeyButton("next","Siguiente",false,40){send("next")}
                KeyButton("queue","A continuación",false,40){auxiliary("Cola")}
            }
            Canvas(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start=64.dp,end=8.dp,bottom=4.dp).height(2.dp)){
                val fraction=(clock.intValue.toFloat()/length.intValue.coerceAtLeast(1)).coerceIn(0f,1f)
                drawRect(Color.White.copy(.13f));drawRect(tint,size=Size(size.width*fraction,size.height))
            }
        }
    }
    @Composable private fun PerfApp(){
        BackHandler{backPerf()}
        val saved=androidx.compose.runtime.saveable.rememberSaveableStateHolder()
        LaunchedEffect(page){send("route",page)}
        val hz=nova.optBoolean("hz12",true)&&motion
        DisposableEffect(hz){
            val attrs=window.attributes
            val original=attrs.preferredRefreshRate
            val display=window.decorView.display
            val mode=display?.mode
            if(hz&&mode!=null){
                val rate=display.supportedModes.filter{it.physicalWidth==mode.physicalWidth&&it.physicalHeight==mode.physicalHeight&&it.refreshRate<=121f}.maxOfOrNull{it.refreshRate}
                if(rate!=null&&rate>60f){attrs.preferredRefreshRate=rate;window.attributes=attrs}
            }
            onDispose{val old=window.attributes;old.preferredRefreshRate=original;window.attributes=old}
        }
        MaterialTheme(colorScheme=darkColorScheme(primary=accent,onPrimary=contrast,background=dark,surface=panel,onSurface=ink,surfaceVariant=surface2,onSurfaceVariant=dim,outline=line)){
            val tint=accent
            val bg=dark
            val player=page=="Reproductor"||page=="Cola"||page=="Versos"
            val intensity=if(nova.optBoolean("amoled")||page in listOf("Biblioteca","Artistas","Ajustes")||page.startsWith("Coleccion:"))0f else if(player).23f else .10f
            BoxWithConstraints(Modifier.fillMaxSize().background(bg).drawBehind{
                if(intensity>0f)drawRect(Brush.radialGradient(listOf(tint.copy(intensity),Color.Transparent),
                    Offset(size.width*.78f,0f),size.width.coerceAtLeast(size.height*.61f)))
            }.windowInsetsPadding(WindowInsets.safeDrawing).imePadding()){
                val wide=maxWidth>=600.dp&&maxHeight>=288.dp
                val margin=if(wide)28.dp else if(maxWidth<355.dp)12.dp else 18.dp
                val main=page in tabs
                Row(Modifier.fillMaxSize(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center){
                    if(wide&&main)Navigation(true)
                    Column(Modifier.weight(1f,fill=false).widthIn(max=1120.dp).fillMaxWidth().fillMaxHeight().padding(horizontal=if(player)0.dp else margin),
                        horizontalAlignment=Alignment.CenterHorizontally){
                        ImportProgress86()
                        if(!model.optBoolean("online",true)&&!player)Label("Sin conexión · Música guardada",12,accent)
                        val enter=remember(page){Animatable(if(motion).38f else 1f)}
                        LaunchedEffect(enter){if(motion)enter.animateTo(1f,tween(if(player)320 else 215,easing=LinearOutSlowInEasing))}
                        Column(Modifier.weight(1f).fillMaxWidth().graphicsLayer{
                            alpha=enter.value;translationY=(1f-enter.value)*(if(player)72.dp else 14.dp).toPx()
                        }){
                            saved.SaveableStateProvider(page){
                                when {
                                    page=="Inicio"->Home()
                                    page=="Buscar"->Search()
                                    page=="Biblioteca"->Library()
                                    page=="Ajustes"->Preferences()
                                    page=="Reproductor"->if(!editorOpen)Player()
                                    page=="Artistas"->Artists()
                                    page=="Audio"->AudioScreen()
                                    page=="Importar"->ImportScreen()
                                    page=="Temporizador"->TimerScreen()
                                    page=="AjustesLetras"->LyricsSettings()
                                    page=="Idioma"->LanguageScreen()
                                    page=="Cola"||page=="Versos"->Listening12(page=="Versos")
                                    page.startsWith("Coleccion:")->Collection(page.substringAfter(":"))
                                    page in sub9->Section9()
                                    else->Home()
                                }
                            }
                        }
                        if(!player&&nova.optBoolean("showMini12",true)&&this@BoxWithConstraints.maxHeight>=385.dp&&song!=null&&WindowInsets.ime.getBottom(LocalDensity.current)==0){
                            Box(Modifier.widthIn(max=670.dp).padding(vertical=6.dp)){song?.let{Mini(it)}}
                        }
                        if(main&&!wide&&WindowInsets.ime.getBottom(LocalDensity.current)==0){
                            Box(Modifier.widthIn(max=540.dp).padding(bottom=7.dp,top=2.dp)){Navigation(false)}
                        }
                    }
                }
                Details6()
                Overlays()
            }
        }
    }

    @Composable private fun Masthead(title:String){
        Row(Modifier.fillMaxWidth().padding(top=10.dp,bottom=9.dp),verticalAlignment=Alignment.CenterVertically){
            if(title=="Inicio"){
                Glyph("brand",accent,39,"HiKibi Box")
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)){
                    Label("HiKibi",24)
                    val name=model.optString("name").trim()
                    if(name.isNotEmpty())Label("Hola, "+name,12,dim)
                }
            }else Box(Modifier.weight(1f)){Label(title,31)}
            if(song!=null&&!nova.optBoolean("showMini12",true))KeyButton("audio","Abrir reproductor",true,40){player()}
            if(title=="Biblioteca")KeyButton("add","Importar música"){auxiliary("Importar")}
            else KeyButton("bell","Notificaciones"){send("bell")}
            Box(Modifier.size(44.dp).pill().clickable{send("account")},contentAlignment=Alignment.Center){
                AsyncImage(model.optString("avatar").ifBlank{"file:///android_asset/chibi.png"},"Mi perfil",Modifier.fillMaxSize(),ContentScale.Crop)
            }
        }
    }
    // A vinyl surface drawn at the view's resolution, without a bitmap or a blur pass.
    @Composable private fun Record(t:JSONObject?,mod:Modifier,labelSize:Float=.405f){
        val tint=accent
        Box(mod.aspectRatio(1f).clip(CircleShape).background(Color(0xFF080A10)),contentAlignment=Alignment.Center){
            Canvas(Modifier.fillMaxSize()){
                val r=size.minDimension*.495f
                val gleam=listOf(Color(0xff101116),Color(0xff464850),Color(0xff181920),Color(0xff060609),
                    Color(0xff272934),Color(0xff646874),Color(0xff15161b),Color(0xff101116))
                drawCircle(Brush.sweepGradient(gleam),r)
                for(i in 0..39)drawCircle(Color.Black.copy(if(i%6==0).5f else .25f),r*(.98f-i*.014f),style=Stroke(.66.dp.toPx()))
                drawCircle(tint.copy(.35f),r,style=Stroke(1.dp.toPx()))
            }
            if(labelSize>.5f&&t!=null){
                val title=t.optString("title").take(40).uppercase()
                val artist=t.optString("artist").take(34).uppercase()
                Box(Modifier.fillMaxSize().drawWithCache{
                    val ring=android.graphics.Path().apply{addCircle(size.width/2f,size.height/2f,size.minDimension*.321f,android.graphics.Path.Direction.CW)}
                    val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{
                        color=0xBCCBD1DD.toInt();letterSpacing=.19f
                        textSize=size.minDimension*.021f
                        typeface=android.graphics.Typeface.create("sans-serif-medium",0)
                    }
                    val inscription=(title+"   •   "+artist+"   •   ").repeat(9)
                    onDrawBehind{drawIntoCanvas{it.nativeCanvas.drawTextOnPath(inscription,ring,0f,0f,paint)}}
                })
            }
            Box(Modifier.fillMaxWidth(labelSize).aspectRatio(1f).clip(CircleShape).background(tint),contentAlignment=Alignment.Center){
                if(t!=null)AsyncImage(t.optString("image"),null,Modifier.fillMaxSize(),ContentScale.Crop,labelSize>.5f)
                else Glyph("brand",contrast,46)
                Box(Modifier.size(9.dp).background(Color.Black,CircleShape).border(1.dp,ink.copy(.4f),CircleShape))
            }
        }
    }
    @Composable private fun EmptySpotlight(){
        val track=song?:list("history").firstOrNull()?:list("suggested").firstOrNull()
        val tint=accent
        val online=model.optBoolean("online",true)
        val empty=track==null
        val start:()->Unit={
            when{
                song!=null -> send("play")
                track!=null -> select(if(list("history").isNotEmpty())"history" else "suggested",track)
                online -> go("Buscar")
                else -> auxiliary("Importar")
            }
        }
        val windowSize=androidx.compose.ui.platform.LocalConfiguration.current
        val small=windowSize.screenHeightDp<700&&windowSize.fontScale<=1.1f
        BoxWithConstraints(Modifier.fillMaxWidth().height(when{
            small->194.dp
            windowSize.screenWidthDp>=600->268.dp
            else->235.dp
        })
            .clip(shape).background(Brush.linearGradient(listOf(surface2,panel,Color(0xFF292838))))
            .border(1.dp,ink.copy(.19f),shape).clickable{if(song!=null)player() else start()}){
            val height=maxHeight
            Box(Modifier.align(Alignment.CenterEnd).offset(x=height*.29f).size(height*1.16f)){
                Record(track,Modifier.fillMaxSize())
            }
            val url=track?.optString("image").orEmpty().ifBlank{"file:///android_asset/wave.png"}
            Box(Modifier.align(Alignment.CenterEnd).offset(x=(-19).dp,y=(-5).dp).size(minOf(height*.82f,maxWidth*.51f))
                .rotate(8f).shadow(9.dp,shape).clip(shape).background(surface2),contentAlignment=Alignment.Center){
                Glyph("brand",accent,65)
                AsyncImage(url,null,Modifier.fillMaxSize(),ContentScale.Crop,true)
                Box(Modifier.fillMaxSize().border(1.dp,ink.copy(.22f),shape))
            }
            Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
                0f to Color(0xFF11141A),.36f to Color(0xF011141A),.77f to Color(0x1011141A),1f to Color.Transparent))
                .background(Brush.verticalGradient(listOf(Color.Transparent,Color.Black.copy(.45f)))))
            Column(Modifier.fillMaxSize().padding(if(small)14.dp else 20.dp),verticalArrangement=Arrangement.SpaceBetween){
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
                    Glyph("audio",tint,18)
                    Tag(if(song==null)"PARA TI" else if(running)"SONANDO" else "EN PAUSA",tint)
                }
                Column(Modifier.fillMaxWidth(.66f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                    Label(track?.optString("title")?:if(online)"Descubre música" else "Tu música local",if(small)23 else if(this@BoxWithConstraints.maxWidth<360.dp)26 else 31,ink,2,translate=false)
                    if(track!=null)Label(track.optString("artist"),14,Color(0xffd1d5df),translate=false)
                }
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    KeyButton(if(empty)if(online)"search" else "folder" else if(running)"pause" else "play",
                        if(empty)if(online)"Buscar" else "Importar" else if(running)"Pausar" else "Reproducir",true,48,start)
                    Row(Modifier.pill().clickable{send("mix8")}.height(46.dp).padding(horizontal=14.dp),
                        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        Glyph("shuffle",ink,18);Label("Mi mix",14)
                    }
                }
            }
        }
    }
    @Composable private fun Quick(){
        Row(Modifier.fillMaxWidth().padding(vertical=5.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            listOf(Triple("heartFilled","Favoritas","favorites"),Triple("history","Recientes","history"),Triple("download","Descargas","downloads")).forEachIndexed{i,(icon,title,key)->
                val tone=listOf(Color(0xFFFF419A),Color(0xFFB88AFF),accent)[i]
                Column(Modifier.weight(1f).card(androidx.compose.ui.graphics.lerp(panel,tone,.075f),9)
                    .clickable{openCollection(key)}.padding(horizontal=10.dp,vertical=11.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                        Glyph(icon,tone,20);Label(list(key).size.toString(),12,tone)
                    }
                    Label(title,12)
                }
            }
        }
    }
    @Composable private fun Shelf(title:String,kind:String){
        val rows=list(kind)
        if(rows.isEmpty())return
        Heading(title,"Ver todo"){openCollection(kind)}
        LazyRow(horizontalArrangement=Arrangement.spacedBy(13.dp)){
            items(rows.take(12)){t->
                Column(Modifier.width(if(nova.optBoolean("compact12"))112.dp else 137.dp)
                    .combinedClickable(onClick={select(kind,t)},onLongClick={more(t,kind)}),verticalArrangement=Arrangement.spacedBy(3.dp)){
                    Cover(t,Modifier.fillMaxWidth(),(corner*.8f).dp)
                    Spacer(Modifier.height(3.dp))
                    Label(t.optString("title"),15,translate=false)
                    Label(t.optString("artist"),12,dim,translate=false)
                }
            }
        }
    }
    @Composable private fun Mixes(){
        Heading("Tus mixes")
        LazyRow(horizontalArrangement=Arrangement.spacedBy(12.dp)){
            items(4){i->
                val name=list("mixes").getOrNull(i)?.optString("name").orEmpty()
                Box(Modifier.size(151.dp).clip(shape).background(panel).clickable{send("mix",i.toString())}){
                    AsyncImage("file:///android_asset/mix"+(i+1)+".png",null,Modifier.fillMaxSize(),ContentScale.Crop)
                    Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color.Black.copy(.8f)))))
                    Column(Modifier.align(Alignment.BottomStart).padding(13.dp)){
                        Label("Mix 0"+(i+1),20)
                        if(name.isNotBlank())Label(name,12,ink,translate=false)
                    }
                }
            }
        }
    }
    @Composable private fun Home(){
        LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(bottom=24.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            item{Masthead("Inicio")}
            if(nova.optBoolean("hero6",true))item{Discovery12()}
            else item{RowBar{Chip("Mi mix",true){send("mix8")};Chip("Importar música"){auxiliary("Importar")}}}
            if(nova.optBoolean("quick6",true))item{Quick()}
            item{Shelf("Vuelve a escuchar","history")}
            if(list("history").isEmpty())item{Setting("Importar música","Archivos, carpetas y enlaces de playlists","folder"){auxiliary("Importar")}}
            item{Shelf("Elegidas para ti","suggested")}
            if(nova.optBoolean("radio6",true))item{Mixes()}
            item{Shelf("Más escuchadas","top")}
            items(model.keys().asSequence().filter{it.startsWith("radio10:")}.toList()){key->Shelf(key.substringAfter(":"),key)}
        }
    }
    @Composable private fun FilterField(value:String,hint:String,onText:(String)->Unit,submit:(()->Unit)?=null){
        val focus=androidx.compose.ui.platform.LocalFocusManager.current
        val find={focus.clearFocus();submit?.invoke();Unit}
        TextField(value,onText,Modifier.fillMaxWidth(),shape=CircleShape,singleLine=true,
            colors=TextFieldDefaults.colors(focusedContainerColor=surface2,unfocusedContainerColor=panel,
                focusedIndicatorColor=Color.Transparent,unfocusedIndicatorColor=Color.Transparent),
            placeholder={Label(hint,14,dim)},
            leadingIcon={KeyButton("search","Buscar",fn=find)},
            trailingIcon={if(value.isNotEmpty())TextButton(onClick={onText("");focus.clearFocus()}){Label("×",25)}},
            keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(imeAction=androidx.compose.ui.text.input.ImeAction.Search),
            keyboardActions=androidx.compose.foundation.text.KeyboardActions(onSearch={find()}))
    }
    @Composable private fun DiscoverGrid(){
        val groups=listOf("Para entrenar","Concentración","En vivo","Anime","Románticas","Fiesta","Viaje","Para dormir","Relajación","Salsa")
        val genres=listOf("Rock","Electrónica","Bachata","Latina","Blues","Dance","Clásica","Country","Bollywood","Africana","Brasileña","Árabe")
        val shades=listOf(0xFFFF9079,0xFF95B8FF,0xFF93F0CA,0xFFE8A0FF,0xFFFF9AC5,0xFFFFCA74)
        val count=(androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp/176).coerceIn(2,5)
        for((title,values) in listOf("Para cada momento" to groups,"Géneros" to genres)){
            Heading(title)
            values.chunked(count).forEachIndexed{n,row->
                Row(Modifier.fillMaxWidth().padding(vertical=5.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    row.forEachIndexed{i,label->
                        val k=n*count+i
                        val tint=Color(shades[k%shades.size])
                        Box(Modifier.weight(1f).height(105.dp).clip(shape)
                            .background(Brush.linearGradient(listOf(androidx.compose.ui.graphics.lerp(panel,tint,.37f),panel)))
                            .clickable{query=label;send("find",label)}){
                            Canvas(Modifier.matchParentSize()){
                                for(b in 0..13){
                                    val center=Offset(size.width*.91f-b*size.width*.014f,size.height*.16f+b*size.height*.016f)
                                    if(k%2==0)drawCircle(tint.copy(.58f),size.height*(.13f+.046f*b),center,style=Stroke(1.2.dp.toPx()))
                                    else {
                                        val d=size.height*(.17f+.085f*b)
                                        drawRoundRect(tint.copy(.47f),Offset(center.x-d*.39f,center.y-d/2),Size(d*.77f,d),
                                            androidx.compose.ui.geometry.CornerRadius(d*.19f),style=Stroke(1.2.dp.toPx()))
                                    }
                                }
                            }
                            Box(Modifier.align(Alignment.BottomStart).padding(13.dp)){Label(label,15,ink,2)}
                        }
                    }
                    repeat(count-row.size){Spacer(Modifier.weight(1f))}
                }
            }
        }
    }
    @Composable private fun Search(){
        Masthead("Buscar")
        FilterField(query,"Canción, artista o álbum",{query=it;if(it.isBlank())send("clearSearch")}){if(query.isNotBlank())send("find",query.trim())}
        val rows=list("results")
        LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(vertical=10.dp)){
            if(query.isBlank())item{DiscoverGrid()}
            else {
                val message=clean11(model.optString("search"))
                if(message.isNotBlank())item{Label(message,13,dim,2)}
                if(rows.isNotEmpty())item{Heading("Canciones")}
                items(rows){Song(it,"results")}
            }
        }
    }
    private fun openArtist12(t:JSONObject){
        val people=names12(t)
        if(people.size>1)artistChoices=people
        else if(people.isNotEmpty())send("artistName",people.first())
        else showNotice11("Sin información de artista")
    }
    private fun names12(t:JSONObject):List<String>{
        val a=t.optJSONArray("people")
        return if(a!=null&&a.length()>0)(0 until a.length()).map{a.optString(it)}.filter{it.isNotBlank()}
            else listOf(t.optString("artist")).filter{it.isNotBlank()}
    }
    private var artistChoices by mutableStateOf(emptyList<String>())
    @Composable private fun PlaylistTile12(p:JSONObject,large:Boolean,mod:Modifier,options:()->Unit){
        val title=p.optString("name")
        val count=p.optInt("count")
        val target=mod.clip(RoundedCornerShape(13.dp)).combinedClickable(onLongClick=options,onClick={send("playlist",p.optString("id"))})
        val text:@Composable ()->Unit={
            Label(title,16,translate=false);Label(count.toString()+if(count==1)" canción" else " canciones",13,grey12)
        }
        if(large){
            Column(target,verticalArrangement=Arrangement.spacedBy(5.dp)){
                Cover(p,Modifier.fillMaxWidth(),15.dp)
                text()
            }
        }else{
            Row(target.padding(vertical=6.dp),horizontalArrangement=Arrangement.spacedBy(13.dp),verticalAlignment=Alignment.CenterVertically){
                Cover(p,Modifier.size(54.dp),10.dp)
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){text()}
                KeyButton("more","Opciones de "+title,false,42,options)
            }
        }
    }
    @Composable private fun Library(){
        var section by androidx.compose.runtime.saveable.rememberSaveable{mutableIntStateOf(0)}
        var find by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf(false)}
        var term by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf("")}
        var dialog by remember{mutableStateOf("")}
        var picked by remember{mutableStateOf<JSONObject?>(null)}
        val sort=nova.optInt("sort12").coerceIn(0,2)
        val sortNames=listOf("Más recientes","Nombre","Más canciones")
        val lists=list("lists").filter{(it.optString("id")!="fav"||it.optBoolean("pinned"))&&it.optString("name").contains(term,true)}
        val pinned=lists.filter{it.optBoolean("pinned")}
        val normal=lists.filterNot{it.optBoolean("pinned")}
        val ordered=when(sort){1->normal.sortedBy{fold12(it.optString("name"))};2->normal.sortedByDescending{it.optInt("count")};else->normal.asReversed()}
        val fav=list("lists").firstOrNull{it.optString("id")=="fav"}
        PageHead12("Biblioteca",find,{find=!find;term=""},{dialog="Añadir"})
        if(find){
            BackHandler{find=false;term=""}
            FilterField(term,"Buscar en tu biblioteca",{term=it})
        }
        val compact=androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp<370
        Row(Modifier.fillMaxWidth().padding(top=5.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
            listOf("Playlists","Canciones","Artistas","Locales").forEachIndexed{i,name->
                val active=section==i
                Column(Modifier.clip(RoundedCornerShape(6.dp)).clickable{section=i}.padding(top=8.dp),horizontalAlignment=Alignment.CenterHorizontally){
                    Label(name,if(compact)13 else 16,if(active)ink else grey12)
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.width(if(compact)41.dp else 56.dp).height(2.dp).background(if(active)blue12 else Color.Transparent,CircleShape))
                }
            }
        }
        HorizontalDivider(color=line.copy(.58f))
        when(section){
            0->LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(bottom=16.dp)){
                if(pinned.isNotEmpty()){
                    item{Row(Modifier.padding(top=17.dp,bottom=12.dp),verticalAlignment=Alignment.CenterVertically){Label("Fijadas",21);Spacer(Modifier.width(7.dp));Glyph("pin",grey12,16)}}
                    item{
                        BoxWithConstraints(Modifier.fillMaxWidth()){
                            val tile=minOf((maxWidth-14.dp)/2,218.dp)
                            LazyRow(horizontalArrangement=Arrangement.spacedBy(14.dp)){
                                items(pinned,key={it.optString("id")}){p->PlaylistTile12(p,true,Modifier.width(tile)){picked=p;dialog="Playlist"}}
                            }
                        }
                    }
                }
                item{Row(Modifier.fillMaxWidth().padding(top=13.dp,bottom=4.dp),verticalAlignment=Alignment.CenterVertically){
                    Box(Modifier.weight(1f)){Label("Mis playlists",if(compact)17 else 21)}
                    Row(Modifier.height(42.dp).clickable{dialog="Ordenar por"},verticalAlignment=Alignment.CenterVertically){Label(sortNames[sort],if(compact)12 else 14,grey12);Glyph("down",grey12,16)}
                    KeyButton("filter","Filtros de biblioteca",false,40){dialog="Explorar biblioteca"}
                }}
                items(ordered,key={it.optString("id")}){p->PlaylistTile12(p,false,Modifier.fillMaxWidth()){picked=p;dialog="Playlist"}}
                if(lists.isEmpty()&&term.isBlank())item{
                    if(fav!=null&&fav.optInt("count")>0)PlaylistTile12(fav,false,Modifier.fillMaxWidth()){picked=fav;dialog="Playlist"}
                    Box(Modifier.padding(top=12.dp)){Setting("Crear playlist","Agrupa tu música en una lista","add"){newForSong=false;newOpen=true}}
                }
                if(term.isNotBlank()){
                    val matches=(list("all12")+list("history")).distinctBy{it.optString("id")}.filter{(it.optString("title")+" "+it.optString("artist")).contains(term,true)}
                    val ids=list("all12").map{it.optString("id")}.toSet()
                    item{Heading(if(matches.isEmpty()&&lists.isEmpty())"Sin coincidencias" else if(matches.isEmpty())"" else "Canciones")}
                    items(matches){t->Song(t,if(t.optString("id") in ids)"all12" else "history")}
                }
            }
            1->{
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                    Box(Modifier.weight(1f).clickable{openCollection("all12")}){Label("Todas las canciones",18)}
                    KeyButton("list","Índice alfabético"){openCollection("all12")}
                    KeyButton("filter","Filtrar canciones"){dialog="Explorar biblioteca"}
                }
                SongList12("all12",term)
            }
            2->Artists(true,term)
            else->{
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                    Box(Modifier.weight(1f)){Label("Archivos locales",19)}
                    KeyButton("folder","Importar música"){auxiliary("Importar")}
                    KeyButton("download","Descargas"){openCollection("downloads")}
                }
                SongList12("local",term)
            }
        }
        if(dialog.isNotEmpty())Sheet({dialog=""}){
            Label(if(dialog=="Playlist")picked?.optString("name").orEmpty() else dialog,22,lines=2,translate=false)
            when(dialog){
                "Añadir"->{
                    Setting("Nueva playlist","","add"){dialog="";newForSong=false;newOpen=true}
                    Setting("Importar música","Canciones, carpetas y playlists","folder"){dialog="";auxiliary("Importar")}
                }
                "Playlist"->picked?.let{p->
                    Setting(if(p.optBoolean("pinned"))"Desfijar" else "Fijar arriba","","pin"){dialog="";send("pin122",p.optString("id"))}
                    Setting("Abrir playlist","Reproducir, editar o descargar","play"){dialog="";send("playlist",p.optString("id"))}
                }
                "Ordenar por"->sortNames.forEachIndexed{i,label->Setting(label,if(i==sort)"Seleccionado" else "","list"){option("sort12",i);dialog=""}}
                else->{
                    for((label,id,icon) in listOf(Triple("Favoritas","favorites","heart"),Triple("Recientes","history","history"),Triple("Descargas","downloads","download"),Triple("Más escuchadas","top","audio"),Triple("Recomendadas","suggested","lyrics"),Triple("Todas las canciones","all12","list"))){
                        Setting(label,list(id).size.toString()+" canciones",icon){dialog="";openCollection(id)}
                    }
                    Setting("A continuación","Cola de reproducción","queue"){dialog="";auxiliary("Cola")}
                }
            }
        }
    }
    @Composable private fun SongList12(kind:String,term:String){
        val matches=list(kind).filter{!it.optBoolean("hidden12")&&(it.optString("title")+" "+it.optString("artist")).contains(term,true)}
        LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(bottom=20.dp)){
            if(matches.isEmpty())item{Setting(if(term.isEmpty())"Importar música" else "Sin coincidencias","Archivos y playlists","folder"){auxiliary("Importar")}}
            items(matches){Song(it,kind)}
        }
    }
    @Composable private fun Artists(embedded:Boolean=false,term:String=""){
        if(!embedded)AuxHead("Artistas")
        val count=(androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp/126).coerceIn(2,6)
        val (followed,discovered)=remember(model,term){
            val tracked=list("artists").filter{it.optString("name").contains(term,true)}
            val seen=tracked.map{it.optString("name").lowercase()}.toMutableSet()
            val other=mutableListOf<JSONObject>()
            for(t in list("all12")+list("history")+list("local")+list("favorites")+list("suggested")){
                for(n in names12(t))if(n.contains(term,true)&&seen.add(n.lowercase()))other.add(JSONObject().put("name",n).put("image",t.optString("image")))
            }
            tracked to other.sortedBy{fold12(it.optString("name"))}
        }
        LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
            if(followed.isEmpty()&&discovered.isEmpty())item{Setting("Descubrir artistas","Busca música para añadir artistas","search"){go("Buscar")}}
            for((caption,people) in listOf("Siguiendo" to followed,"De tu música" to discovered)){
                if(people.isNotEmpty())item{Label(caption,21)}
                items(people.chunked(count)){row->
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(14.dp)){
                        row.forEach{artist->
                            Column(Modifier.weight(1f).clip(shape).clickable{send("artistName",artist.optString("name"))}.padding(7.dp),
                                horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(9.dp)){
                                Box(Modifier.widthIn(max=142.dp).fillMaxWidth().aspectRatio(1f).clip(CircleShape).background(panel),contentAlignment=Alignment.Center){
                                    Glyph("user",grey12,32)
                                    AsyncImage(artist.optString("image"),null,Modifier.fillMaxSize(),ContentScale.Crop)
                                }
                                Label(artist.optString("name"),15,lines=2,translate=false)
                            }
                        }
                        repeat(count-row.size){Spacer(Modifier.weight(1f))}
                    }
                }
            }
        }
    }
    private var reveal12 by mutableStateOf("")
    @Composable private fun Song(item:JSONObject,kind:String){
        val open=reveal12
        fun onReveal(key:String){reveal12=key}
        val id=item.optString("id")
        val offline=item.optBoolean("saved")||id.startsWith("local:")
        val pending=list("jobs").any{it.optString("id")==id}
        val density=LocalDensity.current
        val reveal=with(density){135.dp.toPx()}
        var drag by remember(id){mutableFloatStateOf(0f)}
        var moving by remember(id){mutableStateOf(false)}
        val target=when(open){"L"+id->reveal;"R"+id->-reveal;else->0f}
        val settle by animateFloatAsState(if(moving)drag else target,
            if(moving||!motion)snap() else spring(dampingRatio=.86f,stiffness=530f),label="Acción de canción")
        val offset=if(moving)drag else settle
        val left=offset>0f
        val label=if(left)"A la cola" else if(offline)"Disponible" else if(pending)"Descargas" else "Descargar"
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .pointerInput(id,target){
                detectHorizontalDragGestures(onDragStart={drag=target;moving=true},
                    onDragCancel={moving=false},onDragEnd={
                        onReveal(if(drag>reveal*.38f)"L"+id else if(drag< -reveal*.38f)"R"+id else "")
                        moving=false
                    }){change,dx->change.consume();drag=(drag+dx).coerceIn(-reveal,reveal)}
            },contentAlignment=Alignment.CenterStart){
            if(abs(offset)>1f){
                Row(Modifier.align(if(left)Alignment.CenterStart else Alignment.CenterEnd).width(127.dp).height(55.dp)
                    .graphicsLayer{alpha=(abs(offset)/reveal).coerceIn(0f,1f);scaleX=.76f+.24f*alpha;scaleY=scaleX}
                    .clip(CircleShape).background(if(left)Color(0xFFAD88FF) else Color(0xFF31ABFF))
                    .clickable{
                        onReveal("")
                        when{
                            left->send("enqueue122",JSONArray().put(kind).put(id).toString())
                            offline->showNotice11("Ya está en tu dispositivo")
                            pending->openCollection("downloads")
                            else->send("downloadTrack12",JSONArray().put(kind).put(id).toString())
                        }
                    },horizontalArrangement=Arrangement.spacedBy(7.dp,Alignment.CenterHorizontally),verticalAlignment=Alignment.CenterVertically){
                    Glyph(if(left)"queue" else "download",contrast,18);Label(label,13,contrast)
                }
            }
            Box(Modifier.fillMaxWidth().graphicsLayer{translationX=offset}
                .clip(RoundedCornerShape(22.dp)).background(if(abs(offset)>1f)surface2 else Color.Transparent)){
                SongCore12(item,kind)
                if(abs(offset)>1f)Box(Modifier.matchParentSize().clickable{onReveal("")})
            }
        }
    }
    @Composable private fun AllSongs12(){
        var query12 by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf("")}
        var hidden by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf(false)}
        val tracks=list("all12")
        val rows=remember(tracks,query12,hidden){tracks.filter{it.optBoolean("hidden12")==hidden&&
            (it.optString("title")+" "+it.optString("artist")).contains(query12.trim(),true)}}
        val groups=remember(rows){rows.groupBy{
            it.optString("title").trim().firstOrNull()?.uppercaseChar()?.takeIf{c->c.isLetter()}?.toString()?:"#"
        }}
        val state=rememberLazyListState()
        val scope=rememberCoroutineScope()
        LaunchedEffect(state.isScrollInProgress){if(state.isScrollInProgress)reveal12=""}
        AuxHead(if(hidden)"Ocultas" else "Todas las canciones",rows.size.toString()+" canciones")
        Row(Modifier.fillMaxSize()){
            LazyColumn(Modifier.weight(1f),state=state,verticalArrangement=Arrangement.spacedBy(4.dp),contentPadding=PaddingValues(vertical=12.dp)){
                item{
                    RowBar{
                        if(rows.isNotEmpty()&&!hidden){
                            Chip("Reproducir",true){select("all12",rows.first())}
                            KeyButton("shuffle","Al azar"){select("all12",rows.random())}
                        }
                        if(hidden||tracks.any{it.optBoolean("hidden12")})Chip(if(hidden)"Ver todas" else "Ocultas"){
                            hidden=!hidden;reveal12="";query12=""
                        }
                    }
                }
                item{FilterField(query12,"Buscar por título o artista",{query12=it;reveal12=""})}
                item{Label(if(hidden)"Restaura desde el menú de tres puntos." else "Desliza a la derecha para añadir a la cola y a la izquierda para descargar.",12,dim,2)}
                if(rows.isEmpty())item{Setting("Sin canciones","Buscar música","search"){go("Buscar")}}
                groups.forEach{(key,items12)->
                    item{Box(Modifier.padding(top=10.dp,start=5.dp)){Tag(key)}}
                    items(items12,key={it.optString("id")}){t->Song(t,"all12")}
                }
            }
            if(groups.size>1){
                Column(Modifier.width(25.dp).fillMaxHeight().verticalScroll(rememberScrollState()),
                    verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){
                    var index=3
                    groups.forEach{(key,items12)->
                        val dest=index
                        Box(Modifier.size(25.dp).clip(CircleShape).clickable{scope.launch{state.scrollToItem(dest)}},contentAlignment=Alignment.Center){
                            Label(key,11,accent)
                        }
                        index+=items12.size+1
                    }
                }
            }
        }
    }
    @Composable private fun Collection(kind:String){
        if(kind=="all12"){AllSongs12();return}
        if(kind in listOf("suggested","history","top","favorites")||kind.startsWith("radio10:")){
            Catalog122(kind);return
        }
        val rows=list(kind)
        val jobs=if(kind=="downloads")list("jobs") else emptyList()
        var q by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf("")}
        AuxHead(collectionTitle(kind),rows.size.toString()+" canciones")
        LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(5.dp),contentPadding=PaddingValues(vertical=12.dp)){
            if((kind.startsWith("radio10:")||kind=="suggested")&&rows.isNotEmpty())item{
                RowBar{
                    Chip("Reproducir",true){select(kind,rows.first())}
                    Chip("Al azar"){select(kind,rows.random())}
                }
            }
            if(kind=="upNext")song?.let{t->item{Tag("SONANDO AHORA");Song(t,"queue");Heading("Después")}}
            if(rows.size>6||kind.startsWith("radio10:")||kind=="suggested")item{FilterField(q,"Filtrar canciones",{q=it})}
            if(kind=="local")item{Chip("Importar música",true){auxiliary("Importar")}}
            if(jobs.isNotEmpty()){item{Heading("En curso")};items(jobs){DownloadJob(it)};item{Heading("Guardadas")}}
            if(rows.isEmpty()&&jobs.isEmpty())item{
                Setting(if(kind=="suggested")"Buscando música para ti…" else "Aún no hay canciones",
                    if(kind=="downloads")"Usa los tres puntos para descargar música" else "Explorar canciones","search"){go("Buscar")}
            }
            items(rows.filter{q.isBlank()||(it.optString("title")+" "+it.optString("artist")).contains(q,true)}){Song(it,kind)}
        }
    }

    @Composable private fun Catalog122(kind:String){
        val rows=list(kind)
        var q by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf("")}
        var grid by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf(true)}
        var search by remember{mutableStateOf(false)}
        val matches=remember(q,rows){rows.filter{(it.optString("title")+" "+it.optString("artist")).contains(q,true)}}
        val cols=(androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp/158).coerceIn(2,6)
        Row(Modifier.fillMaxWidth().padding(vertical=5.dp),verticalAlignment=Alignment.CenterVertically){
            KeyButton("back","Volver"){backPerf()}
            Box(Modifier.weight(1f)){Label(matches.size.toString()+" canciones",13,grey12)}
            KeyButton("search","Filtrar"){search=!search;q=""}
            KeyButton(if(grid)"list" else "grid","Cambiar vista"){grid=!grid}
        }
        if(search)FilterField(q,"Título o artista",{q=it})
        LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(vertical=10.dp)){
            item{Label(when(kind){"history"->"Vuelve a escuchar";"suggested"->"Elegidas para ti";else->collectionTitle(kind)},29,lines=2)}
            if(matches.isNotEmpty())item{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(11.dp)){
                for(random in listOf(false,true)){
                    Row(Modifier.weight(1f).height(45.dp).clip(CircleShape).background(if(random)panel else ink)
                        .clickable{select(kind,if(random)matches.random() else matches.first())},horizontalArrangement=Arrangement.spacedBy(7.dp,Alignment.CenterHorizontally),verticalAlignment=Alignment.CenterVertically){
                        Glyph(if(random)"shuffle" else "play",if(random)ink else black12,17)
                        Label(if(random)"Al azar" else "Reproducir",14,if(random)ink else black12)
                    }
                }
            }}
            if(matches.isEmpty())item{Setting("Sin canciones","Buscar música","search"){go("Buscar")}}
            if(!grid)items(matches){Song(it,kind)}
            else items(matches.chunked(cols)){group->
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(13.dp)){
                    group.forEach{t->
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).combinedClickable(onClick={select(kind,t)},onLongClick={more(t,kind)})){
                            Cover(t,Modifier.fillMaxWidth(),13.dp)
                            Row(Modifier.padding(top=6.dp),verticalAlignment=Alignment.CenterVertically){
                                Column(Modifier.weight(1f)){
                                    Label(t.optString("title"),15,translate=false)
                                    Box(Modifier.clickable{openArtist12(t)}){Label(t.optString("artist"),13,grey12,translate=false)}
                                }
                                KeyButton("more","Opciones",false,33){more(t,kind)}
                            }
                        }
                    }
                    repeat(cols-group.size){Spacer(Modifier.weight(1f))}
                }
            }
        }
    }

    @Composable private fun ArtStage(t:JSONObject,mod:Modifier){
        val tilt=remember{Animatable(0f)}
        val scope=rememberCoroutineScope()
        val showDisc=nova.optBoolean("disc12",true)
        val r=RoundedCornerShape(nova.optInt("corner8",24).coerceIn(0,60).dp)
        val zoom by animateFloatAsState(if(running||!motion)1f else .91f,spring(dampingRatio=.78f,stiffness=260f),label="Portada")
        BoxWithConstraints(mod.pointerInput(t.optString("id")){
            var x=0f;var y=0f
            detectDragGestures(onDragStart={x=0f;y=0f},onDragCancel={scope.launch{tilt.animateTo(0f)}},onDragEnd={
                if(abs(x)>abs(y)&&abs(x)>57.dp.toPx())send(if(x<0)"next" else "prev")
                else if(y< -62.dp.toPx())openVerses()
                else if(y>62.dp.toPx())backPerf()
                scope.launch{tilt.animateTo(0f,spring(stiffness=360f))}
            }){change,d->change.consume();x+=d.x;y+=d.y
                if(motion){val v=x.coerceIn(-95.dp.toPx(),95.dp.toPx());scope.launch{tilt.snapTo(v)}}}
        }.combinedClickable(onLongClick={openStudio()},onLongClickLabel="Personalizar reproductor",onDoubleClick={love12(t,true)},onClick={openVerses()}),
            contentAlignment=Alignment.Center){
            val side=minOf(maxWidth*if(showDisc).79f else .96f,maxHeight*.94f,520.dp)
            val slide=if(showDisc)side*.12f else 0.dp
            Box(Modifier.size(side).graphicsLayer{translationX=tilt.value*.63f;rotationZ=tilt.value*.012f;scaleX=zoom;scaleY=zoom}){
                if(showDisc){
                    val spin=remember{Animatable(0f)}
                    val period=spinMillis
                    LaunchedEffect(running,motion,composeShown,period,editorOpen){
                        if((running||editorOpen)&&motion&&composeShown){
                            while(true){
                                spin.animateTo(360f,tween(((360f-spin.value)*period/360f).toInt().coerceAtLeast(1),easing=LinearEasing))
                                spin.snapTo(0f)
                            }
                        }
                    }
                    Record(t,Modifier.align(Alignment.Center).offset(x=slide*1.57f).fillMaxSize(.93f)
                        .graphicsLayer{rotationZ=spin.value})
                }
                Box(Modifier.offset(x= -slide).fillMaxSize().shadow(if(glass>0f)16.dp else 0.dp,r).clip(r)
                    .background(surface2),contentAlignment=Alignment.Center){
                    Glyph("brand",accent,80)
                    AsyncImage(t.optString("image"),t.optString("title"),Modifier.fillMaxSize(),ContentScale.Crop,true)
                    Box(Modifier.matchParentSize().border(1.dp,Brush.linearGradient(
                        listOf(Color.White.copy(.48f),Color.Transparent,Color.White.copy(.18f))),r))
                }
            }
        }
    }
    @Composable private fun Controls(t:JSONObject,compact:Boolean){
        val liked=t.optBoolean("liked")
        Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(if(compact)5.dp else 12.dp)){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                    Type12(t.optString("title"),titleSize,ink,if(compact)1 else 2)
                    Box(Modifier.clickable{openArtist12(t)}.padding(vertical=3.dp)){Type12(t.optString("artist"),16,dim,light=true)}
                }
                IconButton(onClick={love12(t)}){Glyph(if(liked)"heartFilled" else "heart",if(liked)accent else ink,26,"Favorito")}
            }
            if(nova.optBoolean("inline6",true)&&(line6.isNotBlank()||times6.isNotEmpty())){
                Row(Modifier.fillMaxWidth().card(panel,9).clickable{openVerses()}.padding(if(compact)10.dp else 13.dp),
                    horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
                    Glyph("lyrics",accent,18)
                    Box(Modifier.weight(1f)){Type12(line6.ifBlank{"♪"},14,ink)}
                }
            }
            Seek()
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
                val loop=model.optInt("repeat")
                KeyButton("shuffle","Aleatorio",model.optBoolean("shuffle"),42){send("shuffle")}
                KeyButton("prev","Anterior",false,51){send("prev")}
                KeyButton(if(running)"pause" else "play",if(running)"Pausar" else "Reproducir",true,if(compact)60 else 69){send("play")}
                KeyButton("next","Siguiente",false,51){send("next")}
                Box{
                    KeyButton("repeat",if(loop==2)"Repetir una" else "Repetir",loop!=0,42){send("repeat")}
                    if(loop==2)Box(Modifier.align(Alignment.TopEnd).background(panel,CircleShape).padding(horizontal=4.dp)){Label("1",12,accent)}
                }
            }
            Row(Modifier.fillMaxWidth().padding(top=6.dp).card(panel,15).padding(horizontal=5.dp,vertical=4.dp),
                horizontalArrangement=Arrangement.SpaceEvenly){
                listOf(Triple("lyrics","Letras","lyricsHint"),Triple("video","Video","fullAction"),
                    Triple("audio","Audio","Audio"),Triple("queue","Cola","Cola")).forEach{(id,title,action)->
                    Column(Modifier.weight(1f).clip(shape).clickable{
                        if(action=="Audio"||action=="Cola")auxiliary(action) else if(action=="lyricsHint")openVerses() else send(action)
                    }.padding(vertical=7.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)){
                        Glyph(id,ink,21);Label(title,11,dim)
                    }
                }
            }
        }
    }
    @Composable private fun Player(){
        val t=song
        if(t==null){
            AuxHead("Reproductor")
            Setting(clean11(model.optString("status")).ifBlank{"Elige una canción"},"Buscar música","search"){go("Buscar")}
            return
        }
        PlayerFrame(t,nova.optInt("style12").coerceIn(0,styles12.lastIndex))
    }
    @Composable private fun Original12(t:JSONObject){
        BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal=20.dp,vertical=8.dp)){
            val landscape=maxWidth>=500.dp&&maxWidth>maxHeight
            val compact=maxHeight<735.dp||landscape
            val head:@Composable ()->Unit={
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
                    KeyButton("grab","Minimizar"){backPerf()}
                    Row(Modifier.pill().clickable{openStudio()}.padding(horizontal=15.dp,vertical=10.dp),
                        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
                        Glyph("brand",accent,18);Tag("HIKIBI",ink)
                    }
                    Box(Modifier.pill()){KeyButton("more","Opciones de canción"){more(t)}}
                }
            }
            if(landscape){
                Row(Modifier.fillMaxSize(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(20.dp)){
                    // Keep transport and secondary actions visible on short landscape windows.
                    Column(Modifier.fillMaxHeight().weight(1f)){
                        head()
                        ArtStage(t,Modifier.fillMaxWidth().weight(1f))
                    }
                    Column(Modifier.weight(1.07f).widthIn(max=560.dp).verticalScroll(rememberScrollState())){
                        Controls(t,true)
                    }
                }
            }else{
                val stageHeight=(maxHeight-(if(compact)390.dp else 448.dp)).coerceIn(175.dp,maxOf(180.dp,maxWidth*1.2f))
                Column(Modifier.align(Alignment.Center).widthIn(max=584.dp).fillMaxWidth().heightIn(min=maxHeight).verticalScroll(rememberScrollState()),
                    verticalArrangement=Arrangement.spacedBy(if(compact)5.dp else 10.dp,Alignment.CenterVertically)){
                    head()
                    ArtStage(t,Modifier.fillMaxWidth().height(stageHeight))
                    Controls(t,compact)
                    Spacer(Modifier.height(3.dp))
                }
            }
        }
    }
    @Composable private fun TrackMenu(choice:Selection){
        val t=choice.track
        val id=t.optString("id")
        val kind=choice.source
        val now=id==song?.optString("id")
        val liked=if(now)song?.optBoolean("liked")==true else t.optBoolean("liked")
        val saved=t.optBoolean("saved")
        val job=list("jobs").firstOrNull{it.optString("id")==id}
        val args=JSONArray().put(kind).put(id).toString()
        Row(Modifier.fillMaxWidth().padding(vertical=5.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(13.dp)){
            Cover(t,Modifier.size(65.dp))
            Column(Modifier.weight(1f)){Label(t.optString("title"),18,ink,2,translate=false);Label(t.optString("artist"),14,dim,translate=false)}
            KeyButton(if(now&&running)"pause" else "play","Reproducir o pausar",true,49){
                selected=null;if(now)send("play") else select(kind,t)
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            val actions=listOf("heart" to if(liked)"Quitar" else "Favorita","add" to "Añadir",
                "download" to if(saved)"Guardada" else if(job!=null)"Descargas" else "Descargar")
            actions.forEach{(icon,title)->
                val on=icon=="heart"&&liked||icon=="download"&&saved
                Column(Modifier.weight(1f).card(if(on)surface2 else panel,9).clickable{
                    selected=null
                    when(icon){
                        "heart"->if(now)send("like") else send("favoriteTrack",args)
                        "add"->{playlistTarget=choice;addOpen=true}
                        else->when{
                            id.startsWith("local:")&&kind!="downloads"->showNotice11("Ya está en tu dispositivo")
                            saved->removeId=id
                            job!=null->openCollection("downloads")
                            now->send("downloadAction")
                            else->send("downloadTrack12",args)
                        }
                    }
                }.padding(vertical=14.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(6.dp)){
                    Glyph(if(icon=="heart"&&liked)"heartFilled" else icon,if(on)accent else ink,23);Label(title,12)
                }
            }
        }
        if(kind=="all12"){
            val hide=!t.optBoolean("hidden12")
            Setting(if(hide)"Quitar de la biblioteca" else "Restaurar en la biblioteca","Conserva las playlists, favoritas y archivos","library"){
                selected=null;send("hideTrack12",JSONArray().put(id).put(hide).toString())
            }
        }
        if(!now)Setting("Añadir a la cola","Al final de A continuación","queue"){selected=null;send("enqueue122",args)}
        Setting("Ir al artista",t.optString("artist"),"user"){selected=null;openArtist12(t)}
        if(now){
            Setting("A continuación","Abrir cola de reproducción","queue"){selected=null;auxiliary("Cola")}
            Setting("Personalizar reproductor","Portada, movimiento y controles","brand"){selected=null;openStudio()}
            Setting("Hibi Audio","Ecualizador y efectos","audio"){selected=null;auxiliary("Audio")}
            Setting("Temporizador","Programar una pausa","timer"){selected=null;auxiliary("Temporizador")}
            FloatingOptions12()
            Setting("Información de transmisión","Origen y formato","link"){selected=null;info6=true}
        }
    }
    @Composable private fun Sheet(close:()->Unit,content:@Composable ColumnScope.()->Unit){
        ModalBottomSheet(onDismissRequest=close,containerColor=dark,scrimColor=Color.Black.copy(.62f),
            shape=RoundedCornerShape(topStart=32.dp,topEnd=32.dp),sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)){
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start=18.dp,end=18.dp,bottom=24.dp),
                verticalArrangement=Arrangement.spacedBy(10.dp),content=content)
        }
    }
    @Composable private fun Overlays(){
        if(artistChoices.isNotEmpty())Sheet({artistChoices=emptyList()}){
            Label("Elegir artista",22)
            artistChoices.forEach{n->Setting(n,"Ver artista","user"){artistChoices=emptyList();send("artistName",n)}}
        }
        selected?.let{choice->Sheet({selected=null}){TrackMenu(choice)}}
        if(editorOpen)Studio12()
        if(addOpen)Sheet({addOpen=false}){
            Label("Añadir a playlist",23)
            Setting("Nueva playlist","Crear una lista","add"){addOpen=false;newForSong=true;newOpen=true}
            list("lists").forEach{p->Setting(p.optString("name"),p.optInt("count").toString()+" canciones","library"){
                val target=playlistTarget?:return@Setting
                send("saveTrack12",JSONArray().put(target.source).put(target.track.optString("id")).put(p.optString("id")).put("").toString())
                addOpen=false
            }}
        }
        if(newOpen){
            var name by remember{mutableStateOf("")}
            AlertDialog(onDismissRequest={newOpen=false},containerColor=panel,title={Label("Nueva playlist",22)},text={
                OutlinedTextField(name,{name=it.take(140)},singleLine=true,shape=shape,placeholder={Label("Nombre",14,dim)})
            },confirmButton={TextButton(enabled=name.isNotBlank(),onClick={
                val target=playlistTarget
                if(newForSong&&target!=null)send("saveTrack12",JSONArray().put(target.source).put(target.track.optString("id")).put("").put(name.trim()).toString())
                else send("newPlaylist",JSONArray().put(name.trim()).put(false).toString())
                newOpen=false;newForSong=false
            }){Label("Crear",14,accent)}},dismissButton={TextButton(onClick={newOpen=false}){Label("Cancelar",14,dim)}})
        }
        removeId?.let{id->AlertDialog(onDismissRequest={removeId=null},containerColor=panel,title={Label("Eliminar descarga",22)},text={
            Label("La canción seguirá en tus playlists. Se eliminará la copia sin conexión.",14,dim,4)
        },confirmButton={TextButton(onClick={send("removeDownload",id);removeId=null}){Label("Eliminar",14,Color(0xffff9aab))}},
            dismissButton={TextButton(onClick={removeId=null}){Label("Cancelar",14,dim)}})}
    }

    @Composable private fun FloatingOptions12(){
        Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Toggle("Reproductor flotante","Barra de reproducción dentro de HiKibi",nova.optBoolean("showMini12",true)){option("showMini12",it)}
            Toggle("Burbuja sobre otras apps","Controles y letras al salir de HiKibi",floatOn){enable6(it)}
        }
    }
    @Composable private fun Customization(playerOnly:Boolean=false){
        Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(10.dp)){
            val chosen=nova.optString("accent12","Menta")
            val dynamic=nova.optBoolean("dynamic",false)
            Column(Modifier.fillMaxWidth().card(surface2).padding(17.dp),verticalArrangement=Arrangement.spacedBy(15.dp)){
                Row(verticalAlignment=Alignment.CenterVertically){
                    Glyph("brand",accent,38,"HiKibi");Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)){
                        Label(if(dynamic)"Color de portada" else chosen,19)
                        Label("Color de acento",12,dim)
                    }
                    Box(Modifier.size(44.dp).pill(true),contentAlignment=Alignment.Center){Glyph("play",contrast,24)}
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                    swatches.forEach{(key,tint)->
                        Box(Modifier.size(40.dp).clip(CircleShape).background(tint).clickable(onClickLabel=key){
                            option("accent12",key)
                        },contentAlignment=Alignment.Center){
                            if(chosen==key&&!dynamic)Label("✓",19,contrast)
                        }
                    }
                }
            }
            Toggle("Color de portada","Adaptar el acento a la música",dynamic){option("dynamic",it)}
            if(!playerOnly){
                Toggle("Negro OLED","Fondo negro sin iluminación",nova.optBoolean("amoled")){option("amoled",it)}
                AudioSlider("Reflejos del cristal",nova.optInt("glass12",72).toFloat(),0f..100f,{it.toInt().toString()+"%"}){option("glass12",it.roundToInt())}
                AudioSlider("Redondez",corner.toFloat(),8f..36f,{it.toInt().toString()}){option("round6",it.roundToInt())}
                Toggle("Listas compactas","Más canciones por pantalla",nova.optBoolean("compact12")){option("compact12",it)}
                Heading("Inicio")
                Toggle("Portada destacada","Mostrar el disco principal",nova.optBoolean("hero6",true)){option("hero6",it)}
                Toggle("Accesos rápidos","Favoritas, historial y descargas",nova.optBoolean("quick6",true)){option("quick6",it)}
                Toggle("Tus mixes","Mostrar tus mezclas",nova.optBoolean("radio6",true)){option("radio6",it)}
            }
            Heading("Reproductor")
            if(!playerOnly)Setting("Estilos",styles12[nova.optInt("style12").coerceIn(0,styles12.lastIndex)]+" · Tipografía y animaciones","brand"){openStudio()}
            Toggle("Disco de vinilo","Junto a la portada",nova.optBoolean("disc12",true)){option("disc12",it)}
            Toggle("Verso sincronizado","Mostrar la letra actual",nova.optBoolean("inline6",true)){option("inline6",it)}
            OrbitSettings122()
            FloatingOptions12()
            if(nova.optBoolean("showMini12",true))Toggle("Minirreproductor compacto","Reducir su altura",nova.optBoolean("mini12")){option("mini12",it)}
            AudioSlider("Bordes de portada",nova.optInt("corner8",24).toFloat(),0f..60f,{it.toInt().toString()}){option("corner8",it.roundToInt())}
            AudioSlider("Tamaño del título",nova.optInt("font8",25).toFloat(),17f..36f,{it.toInt().toString()}){option("font8",it.roundToInt())}
            Heading("Movimiento y tacto")
            Toggle("Animaciones","Transiciones y rotación del disco",nova.optBoolean("motion12",true)){option("motion12",it)}
            Toggle("Alta frecuencia","Solicitar hasta 120 Hz en pantallas compatibles",nova.optBoolean("hz12",true)){option("hz12",it)}
            Toggle("Animación de inicio","Toca la espiral para saltarla",nova.optBoolean("intro",true)){option("intro",it)}
            Toggle("Respuesta háptica","Vibrar al controlar la música",nova.optBoolean("haptic",true)){option("haptic",it)}
            Spacer(Modifier.height(10.dp))
        }
    }
    private val blue12=Color(0xFF889EFF)
    private val black12=Color(0xFF09090C)
    private val grey12=Color(0xFFACACB7)
    private fun fold12(raw:String)=java.text.Normalizer.normalize(raw,java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"),"").trim().lowercase()
    @Composable private fun PageHead12(title:String,searching:Boolean,onSearch:()->Unit,plus:(()->Unit)?=null){
        Row(Modifier.fillMaxWidth().padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
            Box(Modifier.weight(1f)){Label(title,if(androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp<360)28 else 34)}
            if(song!=null&&!nova.optBoolean("showMini12",true))KeyButton("audio","Abrir reproductor",false,39){player()}
            Box(Modifier.background(if(searching)blue12.copy(.23f) else Color.White.copy(.08f),CircleShape)){
                KeyButton("search",if(searching)"Cerrar búsqueda" else "Buscar en "+title,false,41,onSearch)
            }
            if(plus!=null)Box(Modifier.background(Color.White.copy(.08f),CircleShape)){
                KeyButton("add","Crear o importar",false,41,plus)
            }
        }
    }
    private data class Pref12(val group:String,val label:String,val symbol:String,val target:String,val keys:String="",val value:String="")
    @Composable private fun Preferences(){
        var search by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf(false)}
        var term by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf("")}
        val entries=listOf(
            Pref12("Personalización","Apariencia","display","Apariencia","tema color fondo cristal esquinas animaciones gestos vibración OLED hz frecuencia portada","Oscuro"),
            Pref12("Personalización","Estilo del reproductor","video","studio","fuente letra estilos tipografía movimiento portada tocadiscos órbita progreso espectro obsidiana",styles12[nova.optInt("style12").coerceIn(0,styles12.lastIndex)]),
            Pref12("Reproducción","Audio y ecualizador","audio","Audio","calidad bajos hibi velocidad ganancia efectos transición normalización canales sonido fundido"),
            Pref12("Reproducción","Reproductor flotante","window","mini","barra mini minirreproductor"),
            Pref12("Reproducción","Burbuja sobre otras apps","window","bubble","flotante letras permiso superposición"),
            Pref12("Reproducción","Letras y video","lyrics","AjustesLetras","karaoke traducción sincronización tamaño calidad resolución"),
            Pref12("Reproducción","Temporizador","timer","Temporizador","sueño dormir apagar pausa",if(model.optLong("sleepUntil")>0||model.optString("sleepMode")=="end")"Activo" else "Desactivado"),
            Pref12("Reproducción","Opciones de reproducción","play","Escucha","precarga transiciones fundido restablecer sonido"),
            Pref12("Biblioteca","Descargas","download","downloads","offline sin conexión guardadas"),
            Pref12("Biblioteca","Importar música","folder","Importar","archivos carpetas enlaces playlist local"),
            Pref12("Biblioteca","Biblioteca y datos","library","Biblioteca y datos","almacenamiento caché memoria espacio copia seguridad exportar"),
            Pref12("Sistema","Icono de la app","grid","Iconos","logo mascota lanzador"),
            Pref12("Sistema","Idioma","settings","Idioma","lenguaje",languageName(model.optString("language","es"))),
            Pref12("Sistema","Notificaciones","bell","bell","novedades avisos"),
            Pref12("Sistema","Preferencias","filter","Preferencias","actualizaciones versión"),
            Pref12("Cuenta","Perfil y actividad","user","Perfil y actividad","usuario nombre foto escucha historial")
        )
        val q=fold12(term)
        val found=entries.filter{e->if(q.isEmpty())e.group!="Cuenta" else {
            val terms=fold12(e.label+" "+translated86(e.label)+" "+e.keys+" "+e.group)
            q.split(' ').all{terms.contains(it)}
        }}
        PageHead12("Ajustes",search,{search=!search;term=""})
        if(search){
            BackHandler{search=false;term=""}
            FilterField(term,"Buscar en ajustes",{term=it})
        }
        val state=rememberLazyListState()
        LaunchedEffect(term){state.scrollToItem(0)}
        LazyColumn(Modifier.fillMaxSize(),state=state,contentPadding=PaddingValues(bottom=20.dp)){
            if(!search)item{
                Row(Modifier.fillMaxWidth().clickable{go("Perfil y actividad")}.padding(top=5.dp,bottom=10.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
                    AsyncImage(model.optString("avatar").ifBlank{"file:///android_asset/chibi.png"},"Mi perfil",Modifier.size(60.dp).clip(CircleShape).background(panel),ContentScale.Crop)
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                        Label(model.optString("name").ifBlank{"Mi perfil"},20,translate=false);Label("Perfil y actividad",15,grey12)
                    }
                    Box(Modifier.rotate(180f)){Glyph("back",grey12,18)}
                }
            }
            if(found.isEmpty())item{Box(Modifier.padding(vertical=24.dp)){Label("Sin ajustes para esa búsqueda",16,grey12)}}
            found.groupBy{it.group}.forEach{(title,items12)->
                item{
                    HorizontalDivider(Modifier.padding(top=9.dp),color=Color.White.copy(.14f))
                    Text(title.uppercase(),Modifier.padding(top=14.dp,bottom=5.dp),fontSize=11.sp,color=grey12,letterSpacing=1.7.sp,fontWeight=FontWeight.SemiBold)
                }
                items(items12){e->
                    val checked=when(e.target){"mini"->nova.optBoolean("showMini12",true);"bubble"->floatOn;else->null}
                    fun act(){when(e.target){
                        "mini"->option("showMini12",checked!=true)
                        "bubble"->enable6(!floatOn)
                        "downloads"->openCollection("downloads")
                        "studio"->openStudio()
                        "bell"->send("bell")
                        else->auxiliary(e.target)
                    }}
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable{act()}.heightIn(min=48.dp),
                        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                        Glyph(e.symbol,ink,22)
                        Box(Modifier.weight(1f)){Text(translated86(e.label),fontWeight=FontWeight.Medium,fontSize=16.sp,color=ink,maxLines=2,overflow=TextOverflow.Ellipsis)}
                        if(checked!=null){
                            Switch(checked,onCheckedChange={act()},colors=SwitchDefaults.colors(checkedThumbColor=Color.White,checkedTrackColor=blue12,uncheckedTrackColor=panel,uncheckedBorderColor=line))
                        }else{
                            if(e.value.isNotEmpty())Label(e.value,13,grey12)
                            Box(Modifier.rotate(180f)){Glyph("back",grey12,16)}
                        }
                    }
                }
            }
        }
    }
    @Composable private fun ImportScreen(){
        AuxHead("Importar música")
        LazyColumn(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(vertical=12.dp)){
            item{Row(Modifier.fillMaxWidth().card(surface2).clickable{send("playlistImport")}.padding(18.dp),
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
                Box(Modifier.size(52.dp).pill(true),contentAlignment=Alignment.Center){Glyph("link",contrast,26)}
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)){
                    Label("Importar playlist",20);Label("Pega un enlace público de Spotify, Deezer o YouTube Music.",13,dim,3)
                }
            }}
            item{Heading("En este dispositivo")}
            item{Setting("Seleccionar archivos","Elegir una o varias canciones","add"){send("importFiles")}}
            item{Setting("Seleccionar carpeta","Importar el audio de una carpeta","folder"){send("importFolder")}}
            item{Setting("Música local",list("local").size.toString()+" canciones","library"){openCollection("local")}}
            item{Heading("Copia de seguridad")}
            item{Setting("Importar copia","Combinar favoritas y playlists de HiKibi","history"){send("import4")}}
        }
    }

    private data class Icon9(val alias:String,val title:String,val art:Int)
    private val icons9=listOf(
        Icon9("DarkLauncher","Mandarina",R.drawable.icon84_classic_light),
        Icon9("LightLauncher","Grafito",R.drawable.icon84_classic_dark),
        Icon9("ComicDarkLauncher","Cómic neón",R.drawable.icon84_comic_dark),
        Icon9("ComicLightLauncher","Cómic pop",R.drawable.icon84_comic_light),
        Icon9("AhorroDarkLauncher","Lima",R.drawable.icon84_ahorro_dark),
        Icon9("AhorroLightLauncher","Oliva",R.drawable.icon84_ahorro_light),
        Icon9("DeckDarkLauncher","Oro",R.drawable.icon86_retro_dark),
        Icon9("DeckLightLauncher","Arena",R.drawable.icon86_retro_light)
    )
    private fun component9(icon:Icon9)=android.content.ComponentName(this,"com.hikibi.box."+icon.alias)
    private fun selected9()=icons9.firstOrNull{packageManager.getComponentEnabledSetting(component9(it))==1}?:icons9.first()
    private var selectedIcon9 by mutableStateOf<Icon9?>(null)
    private fun choose9(icon:Icon9){
        if(icon==selected9())return
        val pm=packageManager
        val keep=android.content.pm.PackageManager.DONT_KILL_APP
        val yes=android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        val no=android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        runCatching{
            if(android.os.Build.VERSION.SDK_INT>=33){
                pm.setComponentEnabledSettings(icons9.map{android.content.pm.PackageManager.ComponentEnabledSetting(component9(it),if(icon==it)yes else no,keep)})
            }else{
                pm.setComponentEnabledSetting(component9(icon),yes,keep)
                icons9.filter{it!=icon}.forEach{pm.setComponentEnabledSetting(component9(it),no,keep)}
            }
            selectedIcon9=icon
        }.onFailure{showNotice11("Android no pudo cambiar el icono")}
    }
    @Composable private fun IconGrid9(){
        val selected=selectedIcon9?:remember{selected9()}
        Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
            for(pair in icons9.chunked(2))Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                for(icon in pair){
                    val active=selected==icon
                    Column(Modifier.weight(1f).clip(shape).background(if(active)surface2 else panel)
                        .border(1.dp,if(active)accent else Color.Transparent,shape).clickable{choose9(icon)}.padding(14.dp),
                        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){
                        Image(painterResource(icon.art),icon.title,Modifier.size(64.dp))
                        Label(icon.title,14,if(active)accent else ink)
                        Label(if(active)"Seleccionado" else "Elegir",11,if(active)accent else dim)
                    }
                }
            }
        }
    }
    private val sub9=listOf("Apariencia","Iconos","Escucha","Biblioteca y datos","Perfil y actividad","Preferencias")
    @Composable private fun Section9(){
        AuxHead(if(page=="Escucha")"Reproducción" else page)
        LazyColumn(Modifier.fillMaxSize().padding(top=10.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
            when(page){
                "Iconos"->{
                    item{Label("Elige el icono que verás en tu pantalla de inicio.",14,dim,3)}
                    item{IconGrid9()}
                }
                "Apariencia"-> item{Customization()}
                "Escucha"->{
                    item{Toggle("Precarga inteligente","Preparar próximas canciones",model.optBoolean("preload",true)){send("preload",it.toString())}}
                    item{OrbitSettings122()}
                    item{Setting("Temporizador","Programar la pausa","timer"){auxiliary("Temporizador")}}
                    item{Setting("Transiciones","Fundido y reproducción continua","audio"){auxiliary("Audio");lab7="Transición"}}
                    item{Setting("Restablecer sonido","Desactivar efectos y recuperar el volumen original","audio"){audioChange("reset",true);showNotice11("Sonido restablecido")}}
                }
                "Perfil y actividad"->{
                    item{Setting("Perfil local",model.optString("name"),"user"){send("account")}}
                    item{Column(Modifier.fillMaxWidth().card(panel,10).padding(18.dp)){
                        Tag("TIEMPO DE ESCUCHA",accent);Label(model.optString("listenTotal").ifBlank{"0 min"},36)
                        Label("Hoy · "+model.optString("listenToday").ifBlank{"0 min"}+"     Últimos 7 días · "+model.optString("listenWeek").ifBlank{"0 min"},13,dim,2)
                    }}
                    for((name,key) in listOf("Favoritas" to "favorites","Descargas" to "downloads","Historial" to "history"))item{Setting(name,list(key).size.toString()+" canciones","history"){openCollection(key)}}
                }
                "Biblioteca y datos"->{
                    item{Setting("Importar música","Archivos, carpetas o playlists","folder"){auxiliary("Importar")}}
                    item{Setting("Música local","Archivos importados","library"){openCollection("local")}}
                    item{Setting("Descargas","Música disponible sin conexión","download"){openCollection("downloads")}}
                    item{Setting("Tamaño de caché",model.optInt("cacheMB",512).toString()+" MB · Calidad de audio"){send("settingsItem","Calidad de audio")}}
                    item{Setting("Almacenamiento","Gestionar archivos y espacio libre","folder"){send("settingsItem","Almacenamiento")}}
                    item{Heading("Copia de seguridad")}
                    item{Setting("Guardar copia","Listas, favoritos en línea y preferencias","download"){send("export4")}}
                    item{Setting("Importar copia","Combinar listas y aplicar preferencias","folder"){send("import4")}}
                    item{Label("Los archivos locales y las descargas se guardan aparte.",12,dim,2)}
                }
                else->{
                    item{Setting("Idioma",languageName(model.optString("language","es"))){auxiliary("Idioma")}}
                    item{Setting("Notificaciones","Novedades de HiKibi","bell"){send("bell")}}
                    item{Setting("Actualizaciones","Consultar las novedades","download"){send("updates")}}
                }
            }
        }
    }
    private fun collectionTitle(kind:String)=when(kind){
        "local"->"Archivos locales";"queue"->"Cola";"upNext"->"A continuación";"suggested"->"Recomendaciones";"history"->"Escuchadas recientemente";"top"->"Más escuchadas";"favorites"->"Favoritas";"downloads"->"Descargas";else->if(kind.startsWith("radio10:"))kind.substringAfter(":") else "Canciones"
    }
    @Composable private fun AuxHead(title:String,sub:String=""){
        Row(Modifier.fillMaxWidth().padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
            KeyButton("back","Volver"){backPerf()};Spacer(Modifier.width(6.dp));Column(Modifier.weight(1f)){Label(title,26);if(sub.isNotBlank())Label(sub,12,dim,2)}
        }
        HorizontalDivider(color=line)
    }
    @Composable private fun TimerScreen(){
        AuxHead("Temporizador","La música se detiene cuando tú decidas.")
        var now by remember{mutableLongStateOf(System.currentTimeMillis())}
        LaunchedEffect(Unit){while(true){now=System.currentTimeMillis();kotlinx.coroutines.delay(1000)}}
        val remaining=((model.optLong("sleepUntil")-now)/1000).coerceAtLeast(0L)
        val mode=model.optString("sleepMode")
        var hours by remember{mutableStateOf("0")};var mins by remember{mutableStateOf("30")};var secs by remember{mutableStateOf("0")}
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(top=18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            Column(Modifier.fillMaxWidth().card(panel,12).padding(20.dp)){
                Tag("ESTADO")
                Label(if(mode=="time")"%02d:%02d:%02d".format(remaining/3600,remaining/60%60,remaining%60) else if(mode=="end")"Fin de canción" else "Desactivado",32,accent,2)
            }
            Heading("Pausa automática")
            RowBar{listOf(15,30,60).forEach{n->Chip(if(n==60)"1 hora" else "$n min"){send("sleepSet",(n*60).toString())}}}
            Heading("Personalizado")
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                OutlinedTextField(hours,{hours=it.filter(Char::isDigit).take(3)},Modifier.weight(1f),label={Label("Horas",11,dim)},singleLine=true,keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(keyboardType=androidx.compose.ui.text.input.KeyboardType.Number))
                OutlinedTextField(mins,{mins=it.filter(Char::isDigit).take(2)},Modifier.weight(1f),label={Label("Min",11,dim)},singleLine=true,keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(keyboardType=androidx.compose.ui.text.input.KeyboardType.Number))
                OutlinedTextField(secs,{secs=it.filter(Char::isDigit).take(2)},Modifier.weight(1f),label={Label("Seg",11,dim)},singleLine=true,keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(keyboardType=androidx.compose.ui.text.input.KeyboardType.Number))
            }
            val valid=(hours.toIntOrNull()?:0) in 0..168&&(mins.toIntOrNull()?:0) in 0..59&&(secs.toIntOrNull()?:0) in 0..59
            val total=(hours.toIntOrNull()?:0)*3600+(mins.toIntOrNull()?:0)*60+(secs.toIntOrNull()?:0)
            Button(onClick={send("sleepSet",total.toString())},enabled=valid&&total>0,modifier=Modifier.fillMaxWidth(),shape=shape){Label("Iniciar temporizador",15,contrast)}
            if(song!=null)Setting("Al terminar esta canción","Sin cortar la reproducción","timer"){send("sleepEnd")}
            Setting("Desactivar","Cancelar el temporizador","timer"){send("sleepSet","0")}
        }
    }
    private fun audioChange(key:String,value:Any){send("audioChange",JSONArray().put(key).put(value).toString())}
    @Composable private fun AudioSlider(title:String,initial:Float,limits:ClosedFloatingPointRange<Float>,format:(Float)->String,commit:(Float)->Unit){
        var value by remember(initial){mutableFloatStateOf(initial.coerceIn(limits.start,limits.endInclusive))}
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Label(title,13);Spacer(Modifier.weight(1f));Label(format(value),13,accent)}
        Slider(value,{value=it},valueRange=limits,onValueChangeFinished={commit(value)})
    }
    var lab7 by mutableStateOf("Hibi Audio")
    private var eqTab7 by mutableStateOf("Gráfico")
    @Composable private fun Diagram7(kind:String,on:Boolean,level:Float=.6f,mod:Modifier=Modifier.fillMaxWidth().height(116.dp)){
        val phase=if(on&&motion&&lab7!="Hibi Audio"){
            val loop=rememberInfiniteTransition(label="Efecto")
            loop.animateFloat(0f,6.2831855f,infiniteRepeatable(tween(if(kind=="8D")((1f-level)*12000+2300).toInt() else 4100,easing=LinearEasing)),label="Movimiento")
        }else remember{mutableFloatStateOf(.65f)}
        Canvas(mod.clip(RoundedCornerShape(15.dp)).background(Color(0xFF0D0D10))){
            val t=phase.value
            val c=center;val w=size.width;val h=size.height
            val pale=Color.White.copy(if(on).86f else .4f)
            val pink=Color(0xFFF194BA);val blue=Color(0xFF7DBBFF)
            val thin=1.4.dp.toPx()
            fun bar(x:Float,y:Float,v:Float,b:Float,color:Color){
                drawRoundRect(color,Offset(x-b/2,y-v/2),Size(b,v),androidx.compose.ui.geometry.CornerRadius(b/2))
            }
            when(kind){
                "3D"->{
                    fun point(i:Int):Offset{
                        val x=if(i and 1==0)-1f else 1f
                        val z=if(i and 2==0)-1f else 1f
                        val y=if(i and 4==0)-1f else 1f
                        return c+Offset((x*cos(t)-z*sin(t))*h*.36f,(x*sin(t)+z*cos(t))*h*.1f+y*h*.26f)
                    }
                    for(i in 0..7)for(k in listOf(1,2,4))if(i and k==0)drawLine(pale.copy(.26f),point(i),point(i+k),thin)
                    for(i in 0..6)drawCircle(Color.hsv(45f*i,.48f,1f),h*.038f,c+Offset(cos(t+i)*h*.28f,sin(t*2+i*3)*h*.17f))
                }
                "Mezcla"->for(i in 0..1){
                    val x=w*(.36f+.28f*i)
                    bar(x,c.y,h*.73f,h*.21f,Color.White.copy(.09f))
                    val v=h*(.43f+.16f*sin(t*2+i*3)+.13f*(if(i==0)1-level else level))
                    bar(x,h*.865f-v/2,v,h*.21f,if(i==0)pink else pale)
                }
                "Sala"->{
                    drawCircle(pale,6.dp.toPx(),Offset(w*.12f,c.y))
                    for(i in 0..6){
                        val a=(i+t/6.2831855f)/7f
                        val r=h*(.25f+a*1.4f)
                        drawArc(pale.copy((1-a)*.88f),-27f,54f,false,Offset(w*(.16f+a*.56f)-r*.75f,c.y-r),Size(r*2,r*2),style=Stroke(thin))
                    }
                }
                "8D","Espacial","Mono"->{
                    val r=h*.18f
                    drawCircle(pale,r,c,style=Stroke(thin))
                    drawArc(pale,190f,160f,false,c-Offset(r*1.35f,r*1.35f),Size(r*2.7f,r*2.7f),style=Stroke(thin*2))
                    val d=if(kind=="Mono")0f else h*(.25f+level*.22f)
                    val pos=Offset(cos(t)*d,sin(t)*d*.56f)
                    drawCircle(blue,h*.07f,c+pos);drawCircle(pink,h*.06f,c-pos)
                }
                "Transición"->for(i in 0..62){
                    val x=i/62f
                    val a=(.5f+.5f*cos((x*3.14159f))).coerceIn(0f,1f)
                    bar(w*(.06f+.88f*x),c.y,h*(.1f+.6f*a),w*.009f,pale.copy(.7f))
                    bar(w*(.06f+.88f*x),c.y,h*(.1f+.6f*(1-a)),w*.009f,pink.copy(.64f))
                    if(abs(x-t/6.2831855f)<.01f)drawLine(Color.White,Offset(w*(.06f+.88f*x),h*.08f),Offset(w*(.06f+.88f*x),h*.92f),thin)
                }
                "Velocidad"->{
                    val path=Path()
                    for(i in 0..160){
                        val x=i/160f;val y=c.y+h*.31f*sin(x*(12+level*25)-t)*sin(x*3.14159f)
                        if(i==0)path.moveTo(0f,y) else path.lineTo(w*x,y)
                    }
                    drawPath(path,pale,style=Stroke(thin*1.8f))
                }
                else->for(i in 0..34){
                    val x=i/34f
                    val v=h*(.18f+.45f*abs(cos(x*5+t))+.11f*sin(t*3+i))
                    bar(w*(.07f+.86f*x),c.y,v,w*.013f,if(kind=="EQ")Color.hsv(i*9f,.46f,.95f) else pale)
                }
            }
        }
    }
    @Composable private fun Fx7(cfg:JSONObject,title:String,kind:String,key:String,detail:String,level:Float=.6f,body:@Composable ()->Unit={}){
        val on=cfg.optBoolean(key)
        Column(Modifier.fillMaxWidth().card(panel,15).padding(12.dp)){
            Diagram7(kind,on,level)
            Toggle(title,detail,on){audioChange(key,it)}
            AnimatedVisibility(on){Column(Modifier.padding(8.dp)){body()}}
        }
    }
    @Composable private fun Param7(cfg:JSONObject,key:String,name:String,initial:Int,lo:Int=0,hi:Int=100,suffix:String="%"){
        AudioSlider(name,cfg.optInt(key,initial).toFloat(),lo.toFloat()..hi.toFloat(),{it.roundToInt().toString()+suffix}){audioChange(key,it.roundToInt())}
    }
    @Composable private fun AudioScreen(){
        val cfg=model.optJSONObject("audio")?:JSONObject()
        val bands=cfg.optJSONArray("bands")?:JSONArray()
        Column(Modifier.fillMaxSize()){
            Row(Modifier.fillMaxWidth().padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
                KeyButton("back","Volver"){backPerf()};Label(if(lab7=="Hibi Audio")"Hibi Audio" else lab7,19)
            }
            key(lab7){
                LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(12.dp)){
                    when(lab7){
                        "Hibi Audio"->{
                            item{Tag("CONTROLES DE SONIDO",accent)}
                            for((name,kind) in listOf("Ecualizador" to "EQ","Efectos de audio" to "3D","Calidad de audio" to "Velocidad","Transición" to "Transición")){
                                item{Box(Modifier.fillMaxWidth().card(panel,16).clickable{if(name=="Calidad de audio")send("settingsItem",name) else lab7=name}.padding(12.dp)){
                                    Box(Modifier.align(Alignment.CenterEnd)){Diagram7(kind,true,.6f,Modifier.fillMaxWidth(.36f).height(84.dp))}
                                    Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(.62f)){
                                        Label(name,18,ink,2)
                                    }
                                }}
                            }
                            item{Setting("Restablecer audio","Recuperar los valores originales","audio"){audioChange("reset",true)}}
                        }
                        "Ecualizador"->{
                            item{Toggle("Ecualizador","Efecto del sistema Android",cfg.optBoolean("enabled")){audioChange("enabled",it)}}
                            item{RowBar{for(mode in listOf("Gráfico","Bandas","Perfiles"))Chip(mode,eqTab7==mode){eqTab7=mode}}}
                            item{Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                                Tag("PREAJUSTES",dim);Spacer(Modifier.weight(1f))
                                TextButton(onClick={audioChange("bands",JSONArray(listOf(0,0,0,0,0)))}){Label("Restablecer",12)}
                                TextButton(onClick={option("preset7",if(cfg.optBoolean("useTen"))cfg.optJSONArray("ten")?:JSONArray() else bands)}){Label("Guardar",12)}
                            }}
                            item{RowBar{
                                nova.optJSONArray("preset7")?.let{saved->Chip("Personalizado"){audioChange(if(saved.length()==10)"ten" else "bands",saved)}}
                                for((name,values) in listOf("Plano" to listOf(0,0,0,0,0),"Acústico" to listOf(2,1,-1,2,3),"Graves" to listOf(5,3,0,-1,0),"Voces" to listOf(-2,0,4,2,0),"Rock" to listOf(4,2,-1,2,4)))Chip(name){audioChange("bands",JSONArray(values))}
                            }}
                            if(eqTab7=="Perfiles")item{
                                Label("Perfiles de escucha",19)
                                for((n,v) in listOf("Auriculares · suave" to listOf(1,1,0,0,-2),"Altavoz · claridad" to listOf(-2,0,3,2,1),"Nocturno" to listOf(-3,-1,1,0,-2)))Setting(n,"Cinco bandas","audio"){audioChange("bands",JSONArray(v))}
                            }else item{Curve6(cfg,bands)}
                            item{Toggle("Diez bandas","Según las capacidades de Android",cfg.optBoolean("useTen")){audioChange("useTen",it)}}
                            item{Param7(cfg,"pre7","Preamplificador",0,-12,6," dB")}
                            item{Toggle("Limitador suave","Atenuar los picos",cfg.optBoolean("limiter")){audioChange("limiter",it)}}
                        }
                        "Efectos de audio"->{
                            item{Label("Audio FX",38);Label("Los efectos PCM se activan al iniciar una canción compatible. Las ilustraciones muestran cómo funciona cada efecto.",12,dim,4)}
                            item{Fx7(cfg,"Simulación 3D","3D","spatialEnabled","Amplía la escena en auriculares"){Param7(cfg,"spatial","Intensidad",500,0,1000,"")}}
                            item{Fx7(cfg,"Mezclador","Mezcla","mix7","Balance entre izquierda y derecha",cfg.optInt("pan7",50)/100f){
                                Param7(cfg,"pan7","Balance · centro 50",50);Param7(cfg,"width7","Anchura · normal 50",50)
                            }}
                            item{Fx7(cfg,"Reverberación","Sala","room7","Reflexiones de una sala",cfg.optInt("wet7",35)/100f){
                                RowBar{for((n,v) in listOf("Sala" to 28,"Catedral" to 80,"Estadio" to 95))Chip(n){audioChange("size7",v);audioChange("wet7",v/2+15)}}
                                Param7(cfg,"wet7","Mezcla",35);Param7(cfg,"size7","Tamaño de sala",55);Param7(cfg,"damp7","Amortiguación",30)
                            }}
                            item{Fx7(cfg,"Audio 8D","8D","orbit7","Movimiento entre canales",1f-cfg.optInt("period7",8)/30f){
                                Param7(cfg,"depth7","Profundidad",65);Param7(cfg,"period7","Duración del giro",8,2,30," s")
                            }}
                            item{Fx7(cfg,"Sonoridad","Barras","loudEnabled","Ganancia de volumen"){Param7(cfg,"loudGain","Realce",200,0,600," mB")}}
                            item{Toggle("Normalización de audio","Equilibrar canciones",cfg.optBoolean("normalize")){audioChange("normalize",it)}}
                            item{Fx7(cfg,"Refuerzo de graves","Barras","bassEnabled","Acentúa frecuencias bajas"){Param7(cfg,"bass","Fuerza",400,0,1000,"")}}
                            item{Fx7(cfg,"Audio mono","Mono","mono7","Combina izquierda y derecha")}
                            item{Column(Modifier.card(panel,12).padding(14.dp)){
                                Diagram7("Velocidad",true,cfg.optDouble("speed",1.0).toFloat()/2)
                                Heading("Velocidad de reproducción")
                                RowBar{for((name,v) in listOf("Normal" to 1.0,"Lento" to .84,"Rápido" to 1.25))Chip(name){audioChange("speed",v)}}
                                AudioSlider("Velocidad",cfg.optDouble("speed",1.0).toFloat(),.1f..8f,{"%.2f×".format(it)}){audioChange("speed",it)}
                                Toggle("Preservar tono","Independiente de la velocidad",cfg.optBoolean("preservePitch",true)){audioChange("preservePitch",it)}
                                if(cfg.optBoolean("preservePitch",true))Param7(cfg,"pitch7","Tono",0,-12,12," semitonos")
                            }}
                        }
                        else->{
                            item{Diagram7("Transición",cfg.optBoolean("crossfadeEnabled",true))}
                            item{Toggle("Fundido entre canciones","Superpone el final con el inicio",cfg.optBoolean("crossfadeEnabled",true)){audioChange("crossfadeEnabled",it)}}
                            item{Param7(cfg,"crossfadeSeconds","Duración",5,1,12," s")}
                            item{Toggle("Reproducción sin pausas","Desactiva el fundido",cfg.optBoolean("gapless")){audioChange("gapless",it)}}
                        }
                    }
                    item{Spacer(Modifier.height(20.dp))}
                }
            }
        }
    }
    @Composable private fun LyricsSettings(){
        AuxHead("Letras","Personaliza la lectura y sincronización.")
        fun change(key:String,value:Any){send("lyricsChange",JSONArray().put(key).put(value).toString())}
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(top=12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
            Toggle("Letras flotantes","Un toque muestra los controles. Dos toques muestran la letra. Arrastra para mover.",floatOn){enable6(it)}
            Heading("Visualización")
            AudioSlider("Tamaño",model.optInt("lyricsSize",125).toFloat(),75f..180f,{"${it.toInt()}%"}){change("size",(it/5).roundToInt()*5)}
            Toggle("Karaoke por palabra","Usar letras sincronizadas cuando existan",model.optBoolean("lyricsWord",true)){change("word",it)}
            Toggle("Transiciones fluidas","Animación de las líneas",model.optBoolean("lyricsSmooth",true)){change("smooth",it)}
            Heading("Tipografía")
            RowBar{listOf("sans-serif" to "Moderna","serif" to "Clásica","monospace" to "Mono").forEach{(id,label)->Chip(label,nova.optString("font")==id){option("font",id)}}}
            Heading("Video")
            AudioSlider("Opacidad de letras",nova.optInt("opacity",100).toFloat(),25f..100f,{it.toInt().toString()+"%"}){option("opacity",it.roundToInt())}
            Label("Resolución máxima para el próximo video",12,dim,2)
            RowBar{listOf(360,480,720,1080).forEach{q->Chip(q.toString()+"p",nova.optInt("quality",1080)==q){option("quality",q)}}}
            Heading("Traducción de letras")
            Toggle("Traducir automáticamente","Solo en la pantalla de letras",model.optBoolean("lyricsAuto",false)){change("auto",it)}
            var targetMenu by remember{mutableStateOf(false)}
            val targets=mapOf("es" to "Español","en" to "English","pt" to "Português","ja" to "日本語","fr" to "Français","de" to "Deutsch","it" to "Italiano","ko" to "한국어","zh" to "中文")
            Box{
                Setting("Idioma de traducción",targets[model.optString("lyricsTarget","es")]?:"Español","lyrics"){targetMenu=true}
                DropdownMenu(expanded=targetMenu,onDismissRequest={targetMenu=false}){targets.forEach{(code,name)->DropdownMenuItem(text={Label(name,15)},onClick={change("target",code);targetMenu=false})}}
            }
            Label("También puedes pulsar Traducir mientras lees una canción.",12,dim,3)
            Heading("Sincronización de esta canción")
            AudioSlider("Ajuste",model.optInt("lyricsAdjust",0).toFloat(),-5000f..5000f,{"${it.toInt()} ms"}){change("adjustment",(it/100).roundToInt()*100)}
            Label("Positivo: adelanta las letras. Negativo: retrasa.",12,dim,2)
            Setting("Restablecer","Valores originales","lyrics"){change("reset",true)}
        }
    }
    private fun languageName(code:String)=when(code){"en"->"English";"pt"->"Português";"ja"->"日本語";else->"Español"}
    @Composable private fun LanguageScreen(){
        AuxHead("Idioma","Elige el idioma de la aplicación.")
        Column(Modifier.fillMaxWidth().padding(top=12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            listOf("es","en","pt","ja").forEach{code->
                Row(Modifier.fillMaxWidth().card(panel).clickable{send("language",code)}.padding(18.dp),verticalAlignment=Alignment.CenterVertically){
                    Label(languageName(code),17);Spacer(Modifier.weight(1f));if(code==model.optString("language","es"))Label("✓",20,accent)
                }
            }
        }
    }
    @Composable private fun ProgressRing(job:JSONObject){
        val total=job.optLong("total",-1);val bytes=job.optLong("bytes",0)
        if(total>0)CircularProgressIndicator(progress={(bytes.toFloat()/total).coerceIn(0f,1f)},modifier=Modifier.size(24.dp),color=accent,trackColor=surface2,strokeWidth=3.dp)
        else if(job.optString("state")=="paused")Glyph("pause",accent,24)
        else CircularProgressIndicator(modifier=Modifier.size(24.dp),color=accent,strokeWidth=3.dp)
    }
    @Composable private fun DownloadJob(job:JSONObject){
        val state=job.optString("state");val total=job.optLong("total",-1)
        Row(Modifier.fillMaxWidth().card(panel).padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
            if(state=="failed")Glyph("download",dim,24) else ProgressRing(job)
            Column(Modifier.weight(1f)){Label(job.optString("title"),14,translate=false);Label(when(state){"paused"->"En pausa";"failed"->"Error";"queued"->"En cola";else->if(total<0&&job.optString("rate").startsWith("Preparando"))"Preparando" else if(total>0)"Descargando · "+(job.optLong("bytes")*100/total).coerceIn(0,100).toString()+"%" else "Descargando"},12,dim);if(state in listOf("running","failed")&&job.optString("rate").isNotEmpty()&&!job.optString("rate").startsWith("Preparando"))Label(job.optString("rate"),11,accent,2)}
            if(state=="failed")KeyButton("download","Reintentar"){send("retryDownload",job.optString("id"))}
            if(state in listOf("queued","running","paused"))KeyButton(if(state=="paused")"play" else "pause",if(state=="paused")"Reanudar" else "Pausar"){send(if(state=="paused")"resumeDownload" else "pauseDownload",job.optString("id"))}
        }
    }
    open fun stream6():String="Audio"
    private val floatingPrefs by lazy {getSharedPreferences("flow-overlay",0)}
    private var floatOn by mutableStateOf(false)
    private var awaitingOverlay=false
    private var floating:FloatingLyrics?=null
    var line6 by mutableStateOf("")
        private set
    private var title6=""
    private var artist6=""
    private var times6 by mutableStateOf(listOf<Pair<Int,String>>())
    private var info6 by mutableStateOf(false)

    private fun allowed6()=android.provider.Settings.canDrawOverlays(this)
    fun overlayEnabled6()=floatOn
    fun bubbleActive6()=floatOn&&floating?.dismissed!=true
    fun hide6(){floating?.hide()}
    fun resume6(){
        hide6();floating?.dismissed=false
        floatOn=allowed6()&&(awaitingOverlay||floatingPrefs.getBoolean("enabled",false))
        if(awaitingOverlay&&floatOn)send("requestLines6")
        awaitingOverlay=false
        floatingPrefs.edit().putBoolean("enabled",floatOn).apply()
    }
    private fun enable6(enable:Boolean){
        if(enable&&!allowed6()){
            awaitingOverlay=true
            runCatching{startActivity(android.content.Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,android.net.Uri.parse("package:"+packageName)))}
                .onFailure{awaitingOverlay=false;showNotice11("Activa Mostrar sobre otras apps en Android")}
            return
        }
        awaitingOverlay=false
        floatOn=enable;floatingPrefs.edit().putBoolean("enabled",enable).apply()
        if(!enable)hide6() else send("requestLines6")
    }
    fun acceptLines6(json:String){
        val data=runCatching{JSONObject(json)}.getOrNull()?:return
        title6=data.optString("title");artist6=data.optString("artist");line6=""
        val raw=data.optString("raw")
        val shift=Regex("""\[offset:([+-]?\d+)]""",RegexOption.IGNORE_CASE).find(raw)?.groupValues?.get(1)?.toIntOrNull()?:0
        val stamp=Regex("""\[(\d{1,3}):(\d{1,2}(?:[.,]\d+)?)]""")
        val tags=Regex("""\[[^]]*]|<\d+:[^>]+>""")
        times6=raw.lineSequence().take(1800).flatMap{row->
            val words=tags.replace(row,"").trim()
            stamp.findAll(row).take(12).map{m->
                val ms=m.groupValues[1].toInt()*60000+(m.groupValues[2].replace(',','.').toDouble()*1000).toInt()
                (ms+shift-data.optInt("offset")) to words
            }
        }.filter{it.second.isNotBlank()}.sortedBy{it.first}.toList()
    }
    open fun overlayPlay12(){send("play","toggle")}
    fun tick6(background:Boolean,ms:Int,playing:Boolean,art:Bitmap?){
        if(background&&!floatOn)return
        val n=times6.binarySearchBy(ms){it.first}.let{if(it<0)-it-2 else it}
        val current=times6.getOrNull(n)?.second.orEmpty()
        if(!background){line6=current;return}
        if(!bubbleActive6()||(!playing&&floating?.visible!=true))return
        val bubble=floating?:FloatingLyrics(this){cmd->if(cmd=="disableOverlay")enable6(false) else if(cmd=="play")overlayPlay12() else send(cmd)}.also{floating=it}
        bubble.show(current.ifEmpty{title6},times6.getOrNull(n+1)?.second?:artist6,playing,art)
    }
    @Composable private fun Details6(){
        if(info6)AlertDialog(onDismissRequest={info6=false},containerColor=panel,title={Label("Información de transmisión",21)},text={
            Column(verticalArrangement=Arrangement.spacedBy(14.dp)){
                Label(song?.optString("title").orEmpty(),17,ink,2,translate=false)
                Tag("ORIGEN")
                val id=song?.optString("id").orEmpty()
                Label(when{song?.optBoolean("saved")==true->"Biblioteca sin conexión";id.startsWith("local:")->"Archivo local";id.contains("youtu")->"YouTube";else->"Streaming"})
                Tag("FORMATO DE AUDIO");Label(stream6(),16,ink,3)
            }
        },confirmButton={TextButton(onClick={info6=false}){Label("Cerrar")}})
    }
    @Composable private fun Curve6(cfg:JSONObject,bands:JSONArray){
        val ten=cfg.optBoolean("useTen")
        val data=if(ten)cfg.optJSONArray("ten")?:JSONArray() else bands
        val count=if(ten)10 else 5
        val values=List(count){data.optInt(it).coerceIn(-10,10)}
        var preview by remember(values){mutableStateOf(values)}
        val tint=dim
        Column(Modifier.fillMaxWidth().card(panel,12).padding(14.dp)){
            Label("Arrastra las bandas para ajustar",12,dim)
            Canvas(Modifier.fillMaxWidth().height(156.dp).padding(9.dp).pointerInput(ten,values){
                fun change(point:Offset){
                    val i=(point.x/size.width*(count-1)).roundToInt().coerceIn(0,count-1)
                    preview=preview.toMutableList().also{it[i]=(10-20*point.y/size.height).roundToInt().coerceIn(-10,10)}
                }
                detectDragGestures(onDragStart={change(it)},onDragEnd={
                    audioChange(if(ten)"ten" else "bands",JSONArray(preview));
                },onDragCancel={preview=values}){c,_->c.consume();change(c.position)}
            }){
                for(i in 0..4)drawLine(tint.copy(.21f),Offset(0f,size.height*i/4),Offset(size.width,size.height*i/4),1.dp.toPx())
                var prev:Offset?=null
                preview.forEachIndexed{i,v->
                    val color=Color.hsv(340f-i*260f/(count-1),.58f,1f)
                    val p=Offset(size.width*i/(count-1),size.height*(10-v)/20)
                    if(eqTab7=="Bandas"){
                        drawLine(tint.copy(.25f),Offset(p.x,0f),Offset(p.x,size.height),2.dp.toPx())
                        drawLine(color,Offset(p.x,center.y),p,3.dp.toPx())
                        drawLine(ink,p-Offset(7.dp.toPx(),0f),p+Offset(7.dp.toPx(),0f),6.dp.toPx(),androidx.compose.ui.graphics.StrokeCap.Round)
                    }else{
                        prev?.let{drawLine(color,it,p,2.dp.toPx())}
                        drawCircle(color,6.dp.toPx(),p)
                    }
                    prev=p
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Label("Graves",11,dim);Label("Medios",11,dim);Label("Agudos",11,dim)}
        }
    }
    @OptIn(ExperimentalMaterial3Api::class)
    private val styles12=listOf("HiKibi","Tocadiscos","Portada","Órbita","Inmersivo","Reloj","Tiempo","Video","Obsidiana")
    private val titleSize get()=nova.optInt("font8",25).coerceIn(17,36)
    private val speed12 get()=nova.optInt("speed12",1).coerceIn(0,2)
    private val spinMillis get()=when(speed12){0->24000;2->6600;else->13000}
    private val duration12 get()=if(!motion)0 else when(speed12){0->650;2->210;else->390}
    private val face12 get()=when(nova.optInt("face12")){
        1->FontFamily.Serif
        2->FontFamily.Monospace
        3->FontFamily.Cursive
        4->FontFamily(android.graphics.Typeface.create("sans-serif-condensed",0))
        else->FontFamily.SansSerif
    }
    private val weight12 get()=when(nova.optInt("weight12",2)){0->FontWeight.Normal;1->FontWeight.SemiBold;3->FontWeight.Black;else->FontWeight.Bold}
    private val slant12 get()=if(nova.optBoolean("italic12"))FontStyle.Italic else FontStyle.Normal
    @Composable private fun Type12(value:String,sp:Int,tone:Color=ink,lines:Int=1,light:Boolean=false,mod:Modifier=Modifier,centered:Boolean=false){
        Text(value,mod,color=tone,fontFamily=face12,fontWeight=if(light)FontWeight.Medium else weight12,fontStyle=slant12,
            fontSize=sp.sp,lineHeight=(sp*1.14f).sp,letterSpacing=if(sp>=22)(-.48f).sp else 0.sp,
            textAlign=if(centered)TextAlign.Center else TextAlign.Start,maxLines=lines,overflow=TextOverflow.Ellipsis)
    }
    private fun openStudio(){
        if(editorOpen)return
        draft12=JSONObject(savedNova.toString())
        tuning12=false
        editorOpen=true
    }
    private fun change12(key:String,value:Any){
        val next=JSONObject(nova.toString()).put(key,value)
        if(key=="accent12")next.put("dynamic",false)
        draft12=next
    }
    private fun closeStudio(){
        editorOpen=false
        tuning12=false
        draft12=null
    }
    @Composable private fun Dots12(state:PagerState){
        val scope=rememberCoroutineScope()
        Row(Modifier.padding(vertical=3.dp),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically){
            repeat(state.pageCount){i->
                Box(Modifier.size(18.dp,20.dp).clickable(onClickLabel="Página "+(i+1)){scope.launch{
                    if(motion)state.animateScrollToPage(i) else state.scrollToPage(i)
                }},contentAlignment=Alignment.Center){
                    Box(Modifier.size(if(i==state.currentPage)13.dp else 6.dp,6.dp)
                        .background(if(i==state.currentPage)accent else ink.copy(.27f),CircleShape))
                }
            }
        }
    }
    @Composable private fun Studio12(){
        val state=rememberPagerState(initialPage=nova.optInt("style12").coerceIn(0,styles12.lastIndex)){styles12.size}
        val t=song?:list("history").firstOrNull()?:remember{JSONObject().put("image","file:///android_asset/mix1.png").put("title","HiKibi Box").put("artist","Nova")}
        val focus=state.currentPage
        var tab by remember{mutableIntStateOf(0)}
        BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF06070A)).clickable(
            interactionSource=remember{androidx.compose.foundation.interaction.MutableInteractionSource()},indication=null){}){
            val wide=maxWidth>maxHeight
            val ratio=(maxWidth/maxHeight).coerceIn(.42f,2.45f)
            val baseWidth=maxWidth
            val preview:@Composable (Modifier)->Unit={mod->
                BoxWithConstraints(mod,contentAlignment=Alignment.Center){
                    val cardWidth=minOf(maxWidth*.78f,maxHeight*ratio)
                    val inset=((maxWidth-cardWidth)/2).coerceAtLeast(0.dp)
                    HorizontalPager(state=state,modifier=Modifier.fillMaxSize(),contentPadding=PaddingValues(horizontal=inset),
                        pageSpacing=14.dp,userScrollEnabled=!tuning12,verticalAlignment=Alignment.CenterVertically){i->
                        val density=LocalDensity.current
                        val local=Density((density.density*cardWidth/baseWidth).coerceAtLeast(.15f),density.fontScale)
                        val frame=RoundedCornerShape(if(tuning12)17.dp else 29.dp)
                        Box(Modifier.fillMaxWidth().aspectRatio(ratio).graphicsLayer{
                            val offset=abs(state.currentPage-i+state.currentPageOffsetFraction).coerceIn(0f,1f)
                            alpha=1f-offset*.58f
                            scaleY=1f-offset*.09f
                        }.clip(frame).background(dark).border(1.dp,ink.copy(.24f),frame).clearAndSetSemantics{}){
                            CompositionLocalProvider(LocalDensity provides local){
                                PlayerFrame(t,i,i==focus)
                            }
                            // Hit testing ends here. Swiping a preview cannot seek, like or skip a track.
                            Box(Modifier.matchParentSize().clickable(interactionSource=remember{
                                androidx.compose.foundation.interaction.MutableInteractionSource()},indication=null){})
                        }
                    }
                }
            }
            val actions:@Composable ()->Unit={
                Row(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=6.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    Box(Modifier.weight(1f).height(50.dp).pill().clickable{tuning12=!tuning12},contentAlignment=Alignment.Center){
                        Label(if(tuning12)"Vista previa" else "Editar",15)
                    }
                    Box(Modifier.weight(1f).height(50.dp).pill(true).clickable(enabled=!state.isScrollInProgress){
                        change12("style12",state.currentPage)
                        send("studio12",nova.toString())
                        closeStudio()
                        if(state.currentPage==7&&page=="Reproductor"&&song!=null)send("fullAction")
                    },contentAlignment=Alignment.Center){Label("Establecer",15,contrast)}
                }
            }
            Column(Modifier.fillMaxSize(),horizontalAlignment=Alignment.CenterHorizontally){
                Box(Modifier.fillMaxWidth().height(if(wide)48.dp else 66.dp).padding(horizontal=12.dp)){
                    Box(Modifier.align(Alignment.CenterStart).pill()){KeyButton("back","Volver"){backPerf()}}
                    Column(Modifier.align(Alignment.Center),horizontalAlignment=Alignment.CenterHorizontally){
                        Label(if(tuning12)"Editar estilo" else "Estilos",18)
                        Label(styles12[focus],12,accent)
                    }
                    if(tuning12)TextButton(onClick={draft12=JSONObject(savedNova.toString())},modifier=Modifier.align(Alignment.CenterEnd)){Label("Deshacer",12,accent)}
                }
                if(wide&&tuning12){
                    Row(Modifier.weight(1f).fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                        preview(Modifier.weight(.88f).fillMaxHeight())
                        Column(Modifier.weight(1f).fillMaxHeight()){
                            Options12(tab,{tab=it},Modifier.weight(1f),focus)
                            actions()
                        }
                    }
                }else{
                    preview(Modifier.weight(if(tuning12).88f else 1f).fillMaxWidth())
                    if(tuning12)Options12(tab,{tab=it},Modifier.weight(1f),focus)
                    else Dots12(state)
                    if(wide){
                        Box(Modifier.fillMaxWidth(.64f)){actions()}
                    }else actions()
                }
            }
        }
    }
    @Composable private fun Options12(tab:Int,onTab:(Int)->Unit,mod:Modifier,style:Int){
        Column(mod.fillMaxWidth().padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
            RowBar{
                listOf("Letra","Color","Animación","Controles").forEachIndexed{i,label->Chip(label,tab==i){onTab(i)}}
            }
            key(tab){
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(9.dp)){
                    when(tab){
                        0->{
                            Choices12("face12",listOf("Moderna","Serif","Mono","Manuscrita","Estrecha"))
                            Choices12("weight12",listOf("Normal","Seminegrita","Negrita","Extra"),2)
                            Toggle("Cursiva","",nova.optBoolean("italic12")){change12("italic12",it)}
                            Range12("Título","font8",25,17..36)
                            Range12("Letras sincronizadas","lyricScale12",28,19..42)
                            Choices12("align12",listOf("Versos a la izquierda","Centrados"))
                        }
                        1->{
                            RowBar{
                                swatches.forEach{(key,tint)->
                                    Box(Modifier.size(43.dp).clip(CircleShape).background(tint).clickable(onClickLabel=key){change12("accent12",key)},
                                        contentAlignment=Alignment.Center){
                                        if(!nova.optBoolean("dynamic")&&nova.optString("accent12","Menta")==key)Label("✓",20,contrast)
                                    }
                                }
                            }
                            Toggle("Color de portada","Usar el tono más vivo de cada canción",nova.optBoolean("dynamic")){change12("dynamic",it)}
                            Choices12("back12",listOf("Aura","Negro","Degradado","Portada"))
                            Range12("Intensidad del fondo","depth12",65,0..100)
                            Range12("Reflejos del cristal","glass12",72,0..100)
                        }
                        2->{
                            Toggle("Movimiento","",nova.optBoolean("motion12",true)){change12("motion12",it)}
                            if(motion){
                                Label("Al cambiar de canción",13,dim)
                                Choices12("transition12",listOf("Fundido","Deslizar","Zoom","Giro"),1)
                                Choices12("speed12",listOf("Suave","Normal","Rápida"),1)
                                Toggle("Corazón animado","Doble toque para marcar favorita",nova.optBoolean("heart12",true)){change12("heart12",it)}
                                Toggle("Hasta 120 Hz","Según la pantalla",nova.optBoolean("hz12",true)){change12("hz12",it)}
                            }
                        }
                        else->{
                            if(style==0){
                                Toggle("Vinilo","Disco tras la portada",nova.optBoolean("disc12",true)){change12("disc12",it)}
                                Range12("Esquinas","corner8",24,0..60)
                            }
                            if(style in 1..4||style==7)Toggle("Mandos verticales","Controles a la derecha",nova.optBoolean("rail"+style+"x12",style==1||style==3)){change12("rail"+style+"x12",it)}
                            Toggle("Reproductor flotante","Barra dentro de HiKibi",nova.optBoolean("showMini12",true)){change12("showMini12",it)}
                            Toggle("Verso sincronizado","",nova.optBoolean("inline6",true)){change12("inline6",it)}
                            if(style==3)OrbitSettings122(true)
                            Toggle("Vibración","",nova.optBoolean("haptic",true)){change12("haptic",it)}
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }
    @Composable private fun Choices12(key:String,values:List<String>,initial:Int=0){
        RowBar{values.forEachIndexed{i,s->Chip(s,nova.optInt(key,initial)==i){change12(key,i)}}}
    }
    @Composable private fun Range12(name:String,key:String,initial:Int,limits:IntRange){
        AudioSlider(name,nova.optInt(key,initial).toFloat(),limits.first.toFloat()..limits.last.toFloat(),{it.roundToInt().toString()}){change12(key,it.roundToInt())}
    }

    private var pulse12 by mutableIntStateOf(0)
    private fun love12(t:JSONObject,double:Boolean=false){
        if(!t.optBoolean("liked")||!double)send("like")
        if((!t.optBoolean("liked")||double)&&motion&&nova.optBoolean("heart12",true))pulse12++
    }
    private fun openVerses(){
        if(times6.isEmpty()||model.optBoolean("lyricsAuto"))send("lyricsHint") else auxiliary("Versos")
    }
    private fun Modifier.hold12()=pointerInput(Unit){
        awaitEachGesture{
            val down=awaitFirstDown(requireUnconsumed=false,pass=PointerEventPass.Initial)
            val ended=withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis){
                while(true){
                    val event=awaitPointerEvent(PointerEventPass.Initial)
                    val p=event.changes.firstOrNull{it.id==down.id}
                    if(p==null||!p.pressed||event.changes.size>1||(p.position-down.position).getDistance()>viewConfiguration.touchSlop)break
                }
                true
            }
            if(ended==null){
                currentEvent.changes.forEach{it.consume()}
                openStudio()
            }
        }
    }
    @Composable private fun Pulse12(){
        val burst=remember{Animatable(0f)}
        var seen by remember{mutableIntStateOf(pulse12)}
        LaunchedEffect(pulse12){
            if(seen!=pulse12){
                seen=pulse12
                burst.snapTo(0f);burst.animateTo(1f,tween(duration12*2,easing=LinearEasing))
            }
        }
        Box(Modifier.graphicsLayer{
            val v=burst.value
            alpha=minOf((v*9).coerceAtMost(1f),((1-v)*3).coerceAtMost(1f))
            scaleX=.55f+.47f*minOf(1f,v*5f)+.22f*sin(v*PI.toFloat()*3)
            scaleY=scaleX;rotationZ=-14f*(1-v);translationY=-v*66.dp.toPx()
        }){Glyph("heartFilled",Color.White,116)}
    }
    @Composable private fun Backdrop12(t:JSONObject){
        val a=accent
        val power=nova.optInt("depth12",65).coerceIn(0,100)/100f
        val mode=nova.optInt("back12")
        Box(Modifier.fillMaxSize().background(dark)){
            if(mode==3)AsyncImage(t.optString("image"),null,Modifier.fillMaxSize().graphicsLayer{alpha=power*.65f},ContentScale.Crop,true)
            if(mode!=1&&!nova.optBoolean("amoled")){
                Box(Modifier.matchParentSize().drawBehind{
                    if(mode==2)drawRect(Brush.linearGradient(listOf(a.copy(power*.7f),Color(0xFF6D32FF).copy(power*.52f),Color.Transparent)))
                    else drawRect(Brush.radialGradient(listOf(a.copy(power*.65f),Color.Transparent),
                        Offset(size.width*.65f,size.height*.26f),size.maxDimension*.83f))
                })
            }
        }
    }
    @Composable private fun PlayerFrame(t:JSONObject,style:Int,active:Boolean=true){
        val duration=duration12
        val effect=nova.optInt("transition12",1)
        val preview=editorOpen
        var replay by remember{mutableIntStateOf(0)}
        LaunchedEffect(effect,duration,tuning12){
            if(tuning12&&preview&&active&&motion)replay++
        }
        Box(Modifier.fillMaxSize().then(if(preview)Modifier else Modifier.hold12()),contentAlignment=Alignment.Center){
            if(style==8)Box(Modifier.fillMaxSize().background(Color.Black)) else Backdrop12(t)
            AnimatedContent(targetState=t to replay,contentKey={it.first.optString("id") to it.second},
                transitionSpec={
                    val entry=when(effect){
                        1->slideInHorizontally(tween(duration)){it/3}
                        2->scaleIn(tween(duration),initialScale=.78f)
                        3->slideInVertically(tween(duration)){it/5}+scaleIn(tween(duration),initialScale=1.2f)
                        else->EnterTransition.None
                    }
                    val exit=if(effect==1)slideOutHorizontally(tween(duration)){-it/4} else ExitTransition.None
                    (entry+fadeIn(tween(duration))) togetherWith (exit+fadeOut(tween(duration/2)))
                },label="Nueva canción"){(track,iteration)->
                val rotation=remember{Animatable(if(effect==3&&motion&&(iteration>0||!preview)) -8f else 0f)}
                LaunchedEffect(rotation){rotation.animateTo(0f,tween(duration))}
                Box(Modifier.fillMaxSize().graphicsLayer{rotationZ=rotation.value}){
                    when(style){0->Original12(track);8->Obsidian122(track);else->Immersive12(track,style,active)}
                }
            }
            if(!preview)Pulse12()
        }
    }
    @Composable private fun Platter12(t:JSONObject,mod:Modifier,active:Boolean){
        val spinning=active&&motion&&composeShown&&(running||editorOpen)
        val turn=remember{Animatable(0f)}
        val ms=spinMillis
        LaunchedEffect(spinning,ms){
            if(spinning)while(true){
                turn.animateTo(360f,tween(((360f-turn.value)*ms/360f).toInt().coerceAtLeast(1),easing=LinearEasing))
                turn.snapTo(0f)
            }
        }
        val arm by animateFloatAsState(if(running||editorOpen)0f else -19f,tween(duration12),label="Aguja")
        BoxWithConstraints(mod.clipToBounds()){
            val diameter=minOf(maxWidth*1.13f,maxHeight*1.04f)
            Record(t,Modifier.align(Alignment.CenterStart).offset(x= -diameter*.23f)
                .requiredSize(diameter).graphicsLayer{rotationZ=turn.value},.54f)
            Canvas(Modifier.fillMaxSize()){
                val unit=diameter.toPx()
                val pivot=Offset(minOf(size.width*.892f,unit*.91f),center.y-unit*.335f)
                val r=unit*.054f
                drawCircle(Color.Black.copy(.55f),r*1.21f,pivot+Offset(2f,7f))
                val metal=Brush.linearGradient(listOf(Color(0xff383840),Color.White,Color(0xff858995),Color(0xff292b31)),pivot-Offset(r,r),pivot+Offset(r,r))
                drawCircle(metal,r,pivot)
                drawCircle(Color(0xff1c1d24),r*.8f,pivot)
                val shaft=Path().apply{
                    moveTo(pivot.x,pivot.y-r)
                    lineTo(pivot.x-r*.83f,pivot.y+unit*.31f)
                    quadraticTo(pivot.x-r,pivot.y+unit*.34f,pivot.x-unit*.17f,pivot.y+unit*.422f)
                }
                drawContext.canvas.save()
                drawContext.canvas.translate(pivot.x,pivot.y)
                drawContext.canvas.rotate(arm)
                drawContext.canvas.translate(-pivot.x,-pivot.y)
                drawPath(shaft,Color.Black.copy(.68f),style=Stroke(unit*.029f))
                drawPath(shaft,Color(0xff9a9ba4),style=Stroke(unit*.019f))
                drawPath(shaft,Color.White.copy(.95f),style=Stroke(unit*.006f))
                val end=pivot+Offset(-unit*.172f,unit*.425f)
                val tip=end+Offset(-unit*.069f,unit*.046f)
                drawLine(Color(0xFF14151B),end,tip,unit*.054f)
                drawLine(Color(0xff60616d),end,tip,unit*.026f)
                drawCircle(Color.White,unit*.005f,tip)
                drawContext.canvas.restore()
                drawCircle(metal,r*.55f,pivot)
                drawCircle(Color(0xff252632),r*.23f,pivot)
            }
        }
    }
    @Composable private fun Dial12(timer:Boolean,mod:Modifier){
        var now by remember{mutableStateOf(java.time.LocalDateTime.now())}
        LaunchedEffect(timer,composeShown){
            if(!timer&&composeShown)while(true){
                now=java.time.LocalDateTime.now()
                kotlinx.coroutines.delay((60-now.second)*1000L)
            }
        }
        val pos=if(timer)clock.intValue.coerceAtLeast(0)/1000 else 0
        val first=if(timer)pos/60 else now.hour
        val second=if(timer)pos%60 else now.minute
        val caption=if(timer)"de "+length.intValue/60000+":"+((length.intValue/1000)%60).toString().padStart(2,'0')
            else now.format(java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMMM",java.util.Locale.forLanguageTag("es")))
        BoxWithConstraints(mod,contentAlignment=Alignment.Center){
            val px=(minOf(maxWidth*.46f,(maxHeight-30.dp)*.397f).value/LocalDensity.current.fontScale).toInt().coerceIn(24,196)
            Column(horizontalAlignment=Alignment.CenterHorizontally){
                Type12(first.toString().padStart(2,'0'),px)
                Type12(second.toString().padStart(2,'0'),px,accent)
                Type12(caption,15,ink,light=true)
            }
        }
    }
    @Composable private fun Transport12(){
        val keys:@Composable ()->Unit={
            KeyButton("prev","Anterior",false,48){send("prev")}
            KeyButton(if(running)"pause" else "play",if(running)"Pausar" else "Reproducir",true,67){send("play")}
            KeyButton("next","Siguiente",false,48){send("next")}
        }
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceEvenly){
            KeyButton("shuffle","Aleatorio",model.optBoolean("shuffle"),40){send("shuffle")}
            keys()
            KeyButton("repeat","Repetir",model.optInt("repeat")!=0,40){send("repeat")}
        }
    }
    @Composable private fun Heart12(t:JSONObject){
        val liked=t.optBoolean("liked")
        IconButton(onClick={love12(t)}){Glyph(if(liked)"heartFilled" else "heart",if(liked)accent else ink,26,"Favorito")}
    }
    @Composable private fun Snippet12(){
        val next=model.optJSONObject("upcoming")?:list("upNext").firstOrNull()
        val sync=nova.optBoolean("inline6",true)&&line6.isNotBlank()
        Row(Modifier.fillMaxWidth().clip(CircleShape).background(ink.copy(.09f)).clickable{
            if(sync||next==null)openVerses() else auxiliary("Cola")
        }.padding(horizontal=13.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
            Glyph(if(sync||next==null)"lyrics" else "queue",accent,18)
            Type12(if(sync)line6 else if(next!=null)"Después · "+next.optString("title") else "Ver letras",14,ink,light=true)
        }
    }
    @Composable private fun OrbitSettings122(studio:Boolean=false){
        Label("Visualización de Órbita",14,dim)
        val modes=listOf("Sin efecto","Anillo","Progreso")
        if(studio)Choices12("orbitMode12",modes,1)
        else RowBar{modes.forEachIndexed{i,value->Chip(value,nova.optInt("orbitMode12",1)==i){option("orbitMode12",i)}}}
    }

    // One active spectrum consumer. Only invalidate the drawing node on animation frames.
    @Composable private fun Orbit122(t:JSONObject,mod:Modifier,active:Boolean,top:Boolean){
        val ring=nova.optInt("orbitMode12",1)==1
        val animate=ring&&active&&composeShown&&!editorOpen&&motion&&running&&t.optString("id")==song?.optString("id")
        val smooth=remember{FloatArray(16)}
        val frame=remember{mutableIntStateOf(0)}
        LaunchedEffect(animate){
            if(!animate){smooth.fill(0f);frame.intValue++;return@LaunchedEffect}
            var last=0L
            var next=0L
            var target=FloatArray(0)
            try{
                while(true)withFrameNanos{now->
                    if(now>=next){target=spectrum10(true);next=now+48_000_000L}
                    val dt=if(last==0L)16f else ((now-last)/1000000f).coerceAtMost(50f)
                    last=now
                    for(i in smooth.indices){
                        val delta=(target.getOrNull(i)?:0f)-smooth[i]
                        smooth[i]+=delta*(1f-exp(-dt/(if(delta>0)94f else 285f)))
                    }
                    frame.intValue++
                }
            }finally{spectrum10(false)}
        }
        val color=accent
        BoxWithConstraints(mod.padding(top=if(top)54.dp else 0.dp),contentAlignment=Alignment.Center){
            val d=minOf(maxWidth*.96f,maxHeight).coerceAtLeast(0.dp)
            val scale=if(ring).735f else .90f
            if(ring)Canvas(Modifier.size(d)){
                frame.intValue
                val outer=size.minDimension*.5f
                val r=outer*scale+4.dp.toPx()
                val reach=(outer-r-3.dp.toPx()).coerceAtLeast(0f)
                val count=112
                for(i in 0 until count){
                    val angle=(i*2*PI/count-PI/2).toFloat()
                    val direction=Offset(cos(angle),sin(angle))
                    val x=abs(i-count/2)*30f/count
                    val k=x.toInt().coerceIn(0,14)
                    val level=(smooth[k]+(smooth[k+1]-smooth[k])*(x-k)).coerceIn(0f,1f)
                    val height=reach*level
                    drawLine(color.copy(alpha=.36f+.64f*level),center+direction*r,center+direction*(r+.5f+height),
                        (outer*.019f).coerceAtLeast(1f),cap=androidx.compose.ui.graphics.StrokeCap.Round)
                }
            }
            Box(Modifier.size(d*scale).clip(CircleShape).background(Color(0xff131317))
                .border(1.dp,Color.White.copy(.14f),CircleShape),contentAlignment=Alignment.Center){
                Glyph("brand",color,70)
                AsyncImage(t.optString("image"),null,Modifier.fillMaxSize(),ContentScale.Crop,true)
            }
        }
    }

    // Store only audio heard in each interval. Seeking forward leaves unheard intervals dotted.
    @Composable private fun ProgressTrace122(fraction:Float){
        val values=heardTrace12
        val frame=remember{mutableIntStateOf(0)}
        val active=running&&motion&&composeShown&&!editorOpen
        LaunchedEffect(values,active){
            if(active)while(true){
                val idx=(clock.intValue.toFloat()/length.intValue.coerceAtLeast(1)*values.size).toInt().coerceIn(values.indices)
                val samples=wave4()
                var avg=0f
                for(i in (samples.size-5).coerceAtLeast(0) until samples.size)avg+=samples[i].coerceIn(0f,1f)/5f
                if(avg>values[idx]){values[idx]+=(avg-values[idx])*.32f;frame.intValue++}
                kotlinx.coroutines.delay(65)
            }
        }
        val tint=accent
        Canvas(Modifier.fillMaxWidth().height(32.dp)){
            frame.intValue
            val step=size.width/values.size
            val y=size.height-step*.55f
            val current=(fraction*values.size).toInt().coerceIn(values.indices)
            values.forEachIndexed{i,v->
                val played=i<=current
                val x=(i+.5f)*step
                val h=if(played)v*(size.height-step) else 0f
                drawLine(if(played)tint else Color.White.copy(.29f),Offset(x,y),Offset(x,y-h-.25f),
                    step*.63f,cap=androidx.compose.ui.graphics.StrokeCap.Round)
            }
        }
    }

    @Composable private fun Obsidian122(t:JSONObject){
        val white=Color.White
        val small=androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp<710
        val cover:@Composable (Modifier)->Unit={mod->
            Box(mod,contentAlignment=Alignment.Center){
                Box(Modifier.aspectRatio(1f).clip(RoundedCornerShape(9.dp)).background(Color(0xFF101012))
                    .pointerInput(t.optString("id")){
                        var dx=0f;var dy=0f
                        detectDragGestures(onDragStart={dx=0f;dy=0f},onDragEnd={
                            if(abs(dx)>abs(dy)&&abs(dx)>60.dp.toPx())send(if(dx<0)"next" else "prev")
                            else if(dy< -60.dp.toPx())openVerses() else if(dy>60.dp.toPx())backPerf()
                        }){change,d->change.consume();dx+=d.x;dy+=d.y}
                    }.combinedClickable(onClick={openVerses()},onDoubleClick={love12(t,true)},onLongClick={openStudio()}),
                    contentAlignment=Alignment.Center){
                    Glyph("brand",white.copy(.50f),78)
                    AsyncImage(t.optString("image"),null,Modifier.fillMaxSize(),ContentScale.Crop,true)
                }
            }
        }
        val controls:@Composable (Modifier)->Unit={mod->
            Column(mod,verticalArrangement=Arrangement.spacedBy(if(small)5.dp else 10.dp)){
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                        Type12(t.optString("title"),if(small)minOf(titleSize,21) else titleSize,white,2)
                        Type12(t.optString("artist"),16,white.copy(.68f),1,true,
                            Modifier.clickable{openArtist12(t)}.padding(vertical=3.dp))
                    }
                    Heart12(t)
                    IconButton(onClick={playlistTarget=Selection("",t);addOpen=true}){
                        Box(Modifier.size(24.dp).border(1.7.dp,white,CircleShape),contentAlignment=Alignment.Center){
                            Glyph("add",white,19,"Añadir a playlist")
                        }
                    }
                }
                Seek(plain=true)
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
                    KeyButton("shuffle","Aleatorio",model.optBoolean("shuffle"),40){send("shuffle")}
                    KeyButton("prev","Anterior",false,48){send("prev")}
                    Box(Modifier.size(68.dp).clip(CircleShape).background(white).clickable{send("play")},contentAlignment=Alignment.Center){
                        Glyph(if(running)"pause" else "play",Color.Black,34,if(running)"Pausar" else "Reproducir")
                    }
                    KeyButton("next","Siguiente",false,48){send("next")}
                    KeyButton("repeat","Repetir",model.optInt("repeat")!=0,40){send("repeat")}
                }
                Row(Modifier.fillMaxWidth().padding(top=10.dp),horizontalArrangement=Arrangement.SpaceBetween){
                    KeyButton("audio","Audio",false,42){auxiliary("Audio")}
                    KeyButton("lyrics","Letras",false,42){openVerses()}
                    val saved=t.optBoolean("saved")||t.optString("id").startsWith("local:")
                    KeyButton(if(saved)"saved" else "download",if(saved)"Disponible sin conexión" else "Descargar",false,42){
                        if(saved)showNotice11("Disponible sin conexión") else send("downloadAction")
                    }
                    KeyButton("timer","Temporizador",false,42){auxiliary("Temporizador")}
                    KeyButton("queue","Cola",false,42){auxiliary("Cola")}
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black),contentAlignment=Alignment.Center){
            val wide=maxWidth>=500.dp&&maxWidth>maxHeight
            Column(Modifier.widthIn(max=if(wide)1080.dp else 580.dp).fillMaxSize().padding(horizontal=if(maxWidth<365.dp)15.dp else 23.dp)){
                Row(Modifier.fillMaxWidth().height(if(small)49.dp else 56.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
                    KeyButton("down","Minimizar"){backPerf()}
                    Column(Modifier.clickable{openStudio()}.padding(horizontal=12.dp,vertical=6.dp),horizontalAlignment=Alignment.CenterHorizontally){
                        Tag("REPRODUCIENDO",white.copy(.68f))
                        Type12("Obsidiana",13,white)
                    }
                    KeyButton("more","Opciones de canción"){more(t)}
                }
                if(wide){
                    Row(Modifier.fillMaxWidth().weight(1f).padding(bottom=12.dp),verticalAlignment=Alignment.CenterVertically,
                        horizontalArrangement=Arrangement.spacedBy(28.dp)){
                        cover(Modifier.weight(1f).fillMaxHeight())
                        controls(Modifier.weight(1f).verticalScroll(rememberScrollState()))
                    }
                }else{
                    cover(Modifier.weight(1f).fillMaxWidth().padding(vertical=10.dp))
                    controls(Modifier.fillMaxWidth().heightIn(max=this@BoxWithConstraints.maxHeight*.62f).verticalScroll(rememberScrollState()).padding(vertical=if(small)6.dp else 14.dp))
                }
            }
        }
    }

    @Composable private fun Immersive12(t:JSONObject,style:Int,active:Boolean){
        val portraitRail=nova.optBoolean("rail"+style+"x12",style==1||style==3)
        var hidden by remember{mutableStateOf(false)}
        val hold=Modifier.pointerInput(t.optString("id")){
            var dx=0f;var dy=0f
            detectDragGestures(onDragStart={dx=0f;dy=0f},onDragEnd={
                if(abs(dx)>abs(dy)&&abs(dx)>60.dp.toPx())send(if(dx<0)"next" else "prev")
                else if(dy< -60.dp.toPx())openVerses() else if(dy>60.dp.toPx())backPerf()
            }){change,d->change.consume();dx+=d.x;dy+=d.y}
        }.combinedClickable(onClick={hidden=!hidden},onDoubleClick={love12(t,true)},onLongClick={openStudio()})
        BoxWithConstraints(Modifier.fillMaxSize()){
            val wide=maxWidth>=500.dp&&maxWidth>maxHeight
            val height=maxHeight
            val dial=style==5||style==6
            val rail=portraitRail&&!wide&&height>=500.dp&&!dial
            val artHeight=when{
                wide||hidden||style==4||style==7->height
                style==1->height*.62f
                style==3->height*.50f
                else->height*.68f
            }
            val visual:@Composable (Modifier)->Unit={mod->
                when(style){
                    1->Platter12(t,mod,active)
                    3->Orbit122(t,mod,active,!hidden&&!wide)
                    5,6->Dial12(style==6,mod)
                    else->Box(mod,contentAlignment=Alignment.Center){
                        Box(Modifier.fillMaxSize()){
                            Glyph("brand",accent,80)
                            AsyncImage(t.optString("image"),null,Modifier.fillMaxSize(),ContentScale.Crop,true)
                        }
                        if(style==7&&!hidden){
                            Box(Modifier.matchParentSize().background(Color.Black.copy(.36f)))
                            Row(Modifier.align(Alignment.TopCenter).padding(top=if(wide)height*.42f else height*.28f).pill(true).clickable{send("fullAction")}.padding(horizontal=18.dp,vertical=12.dp),
                                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                                Glyph("video",contrast,22);Label("Ver video",15,contrast)
                            }
                        }
                        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                            0f to Color.Black.copy(.44f),.29f to Color.Transparent,.56f to Color.Transparent,
                            1f to if(style==4||style==7)dark.copy(.82f) else dark)))
                    }
                }
            }
            val controls:@Composable (Modifier)->Unit={mod->
                Column(mod.verticalScroll(rememberScrollState()).padding(horizontal=16.dp,vertical=8.dp),
                    verticalArrangement=Arrangement.spacedBy(if(wide)3.dp else 9.dp)){
                    if(style==3&&line6.isNotBlank()&&nova.optBoolean("inline6",true)){
                        LiveVerse12()
                    }
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
                            Type12(t.optString("title"),if(style==3)titleSize.coerceAtMost(21) else titleSize,ink,if(wide)1 else 2)
                            Box(Modifier.clickable{openArtist12(t)}){Type12(t.optString("artist"),16,ink.copy(.83f),light=true)}
                        }
                        if(!rail)Heart12(t)
                    }
                    Seek(orbit=style==3)
                    if(!rail)Transport12()
                    if((!wide||height>370.dp)&&!(style==3&&line6.isNotBlank()&&nova.optBoolean("inline6",true)))Snippet12()
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){
                        KeyButton("lyrics","Letras",false,41){openVerses()}
                        KeyButton("video","Video",false,41){send("fullAction")}
                        KeyButton("audio","Audio",false,41){auxiliary("Audio")}
                        KeyButton("queue","Cola",false,41){auxiliary("Cola")}
                    }
                }
            }
            if(dial&&!hidden){
                if(wide){
                    Row(Modifier.fillMaxSize(),verticalAlignment=Alignment.CenterVertically){
                        Box(Modifier.weight(1f).fillMaxHeight()){
                            AsyncImage(t.optString("image"),null,Modifier.fillMaxSize(),ContentScale.Crop,true)
                            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Black.copy(.46f),dark.copy(.96f)))))
                            controls(Modifier.align(Alignment.BottomCenter).fillMaxWidth().heightIn(max=(height-60.dp).coerceAtLeast(105.dp)))
                        }
                        visual(Modifier.weight(1f).height(height).then(hold))
                    }
                }else{
                    Column(Modifier.fillMaxSize().padding(top=60.dp)){
                        visual(Modifier.fillMaxWidth().weight(1f).then(hold))
                        controls(Modifier.fillMaxWidth().heightIn(max=height*.56f))
                    }
                }
            }else if(wide){
                Row(Modifier.fillMaxSize(),verticalAlignment=Alignment.CenterVertically){
                    visual(Modifier.weight(1f).height(height).then(hold))
                    if(!hidden)controls(Modifier.weight(1f).heightIn(max=height))
                }
            }else{
                if(style==2&&!hidden)Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(dark,accent.copy(.17f)))))
                visual(Modifier.fillMaxWidth().height(artHeight).then(hold))
                if(!hidden){
                    if(style==2||style==4||style==7)Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                        0f to Color.Transparent,.40f to Color.Transparent,.72f to dark.copy(.91f),1f to dark)))
                    if(rail){
                        Column(Modifier.align(Alignment.BottomEnd).padding(end=14.dp,bottom=height*.107f),
                            verticalArrangement=Arrangement.spacedBy(7.dp),horizontalAlignment=Alignment.CenterHorizontally){
                            val liked=t.optBoolean("liked")
                            listOf(if(liked)"heartFilled" else "heart","prev",if(running)"pause" else "play","next").forEachIndexed{index,icon->
                                Box(Modifier.size(57.dp,43.dp).clip(CircleShape).background(ink.copy(.135f))
                                    .border(1.dp,ink.copy(.13f),CircleShape).clickable{
                                        when(index){0->love12(t);1->send("prev");2->send("play");else->send("next")}
                                    },contentAlignment=Alignment.Center){
                                    Glyph(icon,if(index==0&&liked)accent else ink,23,listOf("Favorita","Anterior","Reproducir o pausar","Siguiente")[index])
                                }
                            }
                        }
                    }
                    controls(Modifier.align(Alignment.BottomCenter).fillMaxWidth().heightIn(max=height*.66f)
                        .padding(start=4.dp,end=if(rail)75.dp else 4.dp,bottom=6.dp))
                }
            }
            if(!hidden){
                Row(Modifier.align(Alignment.TopStart).fillMaxWidth(if(wide).5f else 1f).padding(horizontal=13.dp,vertical=9.dp),
                    horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                    Box(Modifier.background(Color.Black.copy(.48f),CircleShape)){KeyButton("grab","Minimizar"){backPerf()}}
                    Box(Modifier.clip(CircleShape).background(Color.Black.copy(.52f)).clickable{openStudio()}.padding(horizontal=15.dp,vertical=10.dp)){Tag(styles12[style].uppercase(),ink)}
                    Box(Modifier.background(Color.Black.copy(.48f),CircleShape)){KeyButton("more","Opciones de canción"){more(t)}}
                }
            }
        }
    }

    @Composable private fun LiveVerse12(){
        val lines=times6
        val current by remember(lines){derivedStateOf{
            lines.binarySearchBy(clock.intValue){it.first}.let{if(it<0)-it-2 else it}
        }}
        val entry=lines.getOrNull(current)?:return
        val end=lines.getOrNull(current+1)?.first?:entry.first+4000
        val text=entry.second
        val words=remember(text){Regex("""\S+""").findAll(text).map{it.range}.toList()}
        val size=nova.optInt("lyricScale12",28).coerceIn(19,42)
        val progress=((clock.intValue-entry.first).toFloat()/(end-entry.first).coerceAtLeast(1)).coerceIn(0f,1f)
        val active=words.getOrNull((progress*words.size).toInt().coerceAtMost(words.lastIndex))
        val label=androidx.compose.ui.text.buildAnnotatedString{
            append(text)
            if(active!=null&&model.optBoolean("lyricsWord",true)&&motion){
                addStyle(androidx.compose.ui.text.SpanStyle(color=ink),0,active.first)
                addStyle(androidx.compose.ui.text.SpanStyle(fontWeight=FontWeight.Black,color=accent,fontSize=size.sp),active.first,active.last+1)
            }else addStyle(androidx.compose.ui.text.SpanStyle(color=ink),0,text.length)
        }
        Text(label,Modifier.fillMaxWidth().clickable{openVerses()}.padding(vertical=7.dp),fontFamily=face12,fontWeight=weight12,
            fontSize=(size*.79f).sp,lineHeight=(size*1.15f).sp,fontStyle=slant12,color=ink.copy(.4f),maxLines=4,overflow=TextOverflow.Ellipsis)
    }
    @Composable private fun Listening12(verses:Boolean){
        val t=song
        if(t==null){Collection("upNext");return}
        var expanded by remember{mutableStateOf(true)}
        BoxWithConstraints(Modifier.fillMaxSize().hold12()){
            Backdrop12(t)
            Box(Modifier.fillMaxSize().background(Color.Black.copy(.24f)))
            val short=maxHeight<490.dp
            Column(Modifier.align(Alignment.Center).widthIn(max=700.dp).fillMaxSize().padding(horizontal=10.dp,vertical=5.dp)){
                Row(Modifier.fillMaxWidth().padding(vertical=5.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    KeyButton("back","Volver",false,41){backPerf()}
                    Cover(t,Modifier.size(46.dp).clickable{player()},10.dp)
                    Column(Modifier.weight(1f).clickable{expanded=!expanded}){
                        Type12(t.optString("title"),18)
                        Type12(t.optString("artist"),13,dim,light=true)
                    }
                    Heart12(t)
                    KeyButton("more","Opciones",false,41){more(t)}
                }
                Row(Modifier.fillMaxWidth().padding(start=8.dp),verticalAlignment=Alignment.CenterVertically){
                    Box(Modifier.weight(1f)){Label(if(verses)"Letras" else "A continuación",21,accent)}
                    if(verses)KeyButton("settings","Traducción y ajustes",false,42){send("lyricsHint")}
                    else KeyButton("shuffle","Aleatorio",model.optBoolean("shuffle"),42){send("shuffle")}
                    Box(Modifier.rotate(if(expanded)0f else 180f)){
                        KeyButton("grab",if(expanded)"Ocultar controles" else "Mostrar controles",false,42){expanded=!expanded}
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth()){
                    if(verses)Karaoke12() else Queue12(t)
                }
                androidx.compose.animation.AnimatedVisibility(visible=expanded,
                    enter=expandVertically(tween(duration12))+fadeIn(tween(duration12)),
                    exit=shrinkVertically(tween(duration12))+fadeOut(tween(duration12))){
                    Column(Modifier.fillMaxWidth().padding(horizontal=9.dp)){
                        if(!short)Seek()
                        Transport12()
                    }
                }
            }
            Box(Modifier.align(Alignment.Center)){Pulse12()}
        }
    }
    @Composable private fun Karaoke12(){
        val lyrics=times6
        if(lyrics.isEmpty()){
            Setting("Abrir letras","Buscar letra o importar un archivo","lyrics"){send("lyricsHint")}
            return
        }
        val current by remember(lyrics){derivedStateOf{
            lyrics.binarySearchBy(clock.intValue){it.first}.let{if(it<0)-it-2 else it}
        }}
        val state=rememberLazyListState()
        val scale=nova.optInt("lyricScale12",28).coerceIn(19,42)
        val align=nova.optInt("align12")==1
        BoxWithConstraints(Modifier.fillMaxSize()){
            val top=maxHeight*.30f
            LaunchedEffect(current,lyrics){
                if(current>=0){
                    if(motion&&model.optBoolean("lyricsSmooth",true))state.animateScrollToItem(current) else state.scrollToItem(current)
                }
            }
            LazyColumn(Modifier.fillMaxSize(),state=state,contentPadding=PaddingValues(start=13.dp,end=13.dp,top=top,bottom=maxHeight*.65f)){
                itemsIndexed(lyrics){i,pair->
                    val active=current==i
                    val start=pair.first
                    val end=lyrics.getOrNull(i+1)?.first?:length.intValue.takeIf{it>start}?: (start+4000)
                    val base=if(active).52f else if(abs(current-i)<=1).43f else .27f
                    val alpha by animateFloatAsState(base,tween(duration12),label="Verso")
                    Box(Modifier.fillMaxWidth().clickable{send("seek",start.coerceAtLeast(0).toString())}
                        .padding(vertical=9.dp)){
                        val label=pair.second
                        Type12(label,scale,ink.copy(alpha),14,mod=Modifier.fillMaxWidth(),centered=align)
                        if(active){
                            val fraction=if(motion&&model.optBoolean("lyricsWord",true))
                                ((clock.intValue-start)/(end-start).coerceAtLeast(1).toFloat()).coerceIn(0f,1f) else 1f
                            val value=animateFloatAsState(fraction,tween(if(running&&motion)155 else 0,easing=LinearEasing),label="Karaoke")
                            var layout by remember(label){mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null)}
                            Text(label,Modifier.fillMaxWidth().drawWithContent{
                                val lines=layout
                                if(lines==null||value.value>=.998f)drawContent()
                                else {
                                    val count=label.length*value.value
                                    for(j in 0 until lines.lineCount){
                                        val left=lines.getLineLeft(j)
                                        val right=lines.getLineRight(j)
                                        val a=lines.getLineStart(j)
                                        val b=lines.getLineEnd(j)
                                        val fill=((count-a)/(b-a).coerceAtLeast(1)).coerceIn(0f,1f)
                                        if(fill>0f)clipRect(top=lines.getLineTop(j),bottom=lines.getLineBottom(j),
                                            right=left+(right-left)*fill+if(fill>=1f)6.dp.toPx() else 0f){
                                            this@drawWithContent.drawContent()
                                        }
                                    }
                                }
                            },color=ink,fontFamily=face12,fontWeight=weight12,fontStyle=slant12,
                                fontSize=scale.sp,lineHeight=(scale*1.14f).sp,letterSpacing=if(scale>=22)(-.48f).sp else 0.sp,
                                textAlign=if(align)TextAlign.Center else TextAlign.Start,maxLines=14,overflow=TextOverflow.Ellipsis,onTextLayout={layout=it})
                        }
                    }
                }
            }
        }
    }
    @Composable private fun Queue12(t:JSONObject){
        val songs=list("upNext")
        val ids=remember(songs){songs.map{it.optString("id")}}
        val playing=t.optString("id")
        if(ids.isEmpty()){
            Setting("Fin de la cola","Explorar canciones","search"){go("Buscar")}
            return
        }
        val step=with(LocalDensity.current){72.dp.toPx()}
        var source by remember(ids,playing){mutableIntStateOf(-1)}
        var offset by remember(ids,playing){mutableFloatStateOf(0f)}
        val target=(source+(offset/step).roundToInt()).coerceIn(0,ids.lastIndex)
        fun move(a:Int,b:Int){
            if(a in ids.indices&&b in ids.indices&&a!=b)
                send("queueMove12",JSONArray().put(playing).put(a).put(b).put(ids[a]).put(ids[b]).toString())
        }
        LazyColumn(Modifier.fillMaxSize()){
            itemsIndexed(songs){i,item->
                val delta=when{
                    source<0->0f
                    source<i&&i<=target-> -step
                    source>i&&i>=target->step
                    else->0f
                }
                val shift=animateFloatAsState(delta,tween(if(motion)135 else 0),label="Posición")
                val active=source==i
                Row(Modifier.fillMaxWidth().height(72.dp).zIndex(if(active)1f else 0f)
                    .graphicsLayer{translationY=if(active)offset else shift.value}
                    .clip(RoundedCornerShape(16.dp)).background(if(active)surface2 else Color.Transparent)
                    .padding(horizontal=7.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    Row(Modifier.weight(1f).combinedClickable(onClick={select("queue",item)},onLongClick={more(item,"queue")}),
                        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                        Cover(item,Modifier.size(52.dp),12.dp)
                        Column(Modifier.weight(1f)){
                            Type12(item.optString("title"),16)
                            Type12(item.optString("artist"),13,dim,light=true)
                        }
                    }
                    Box(Modifier.size(48.dp).pointerInput(ids,i,playing,step){
                        detectDragGestures(onDragStart={source=i;offset=0f},onDragCancel={source=-1;offset=0f},onDragEnd={
                            move(i,(i+(offset/step).roundToInt()).coerceIn(0,ids.lastIndex))
                            source=-1;offset=0f
                        }){change,d->change.consume();offset=(offset+d.y).coerceIn(-i*step,(ids.lastIndex-i)*step)}
                    }.clearAndSetSemantics{
                        contentDescription="Reordenar "+item.optString("title")
                        customActions=listOf(
                            androidx.compose.ui.semantics.CustomAccessibilityAction("Subir"){move(i,i-1);i>0},
                            androidx.compose.ui.semantics.CustomAccessibilityAction("Bajar"){move(i,i+1);i<ids.lastIndex})
                    },contentAlignment=Alignment.Center){
                        Canvas(Modifier.size(19.dp,12.dp)){
                            for(y in listOf(.1f,.5f,.9f))drawLine(ink.copy(.74f),Offset(0f,size.height*y),Offset(size.width,size.height*y),1.6.dp.toPx())
                        }
                    }
                }
            }
        }
    }

    @Composable private fun Discovery12(){
        val pool=remember(model){
            listOf("history","top","favorites","suggested","downloads","local")
                .flatMap{kind->list(kind).take(30).map{kind to it}}
                .distinctBy{it.second.optString("id")}
                .filter{model.optBoolean("online",true)||it.second.optBoolean("saved")||it.second.optString("id").startsWith("local:")}
        }
        if(pool.isEmpty()){EmptySpotlight();return}
        val track=song?:pool.first().second
        var dial by remember{mutableStateOf(false)}
        val radio=model.keys().asSequence().firstOrNull{it.startsWith("radio10:")&&list(it).isNotEmpty()}
            ?:if(list("suggested").isNotEmpty())"suggested" else pool.first().first
        val picks=list(radio)
        val pager=rememberPagerState{4}
        val scope=rememberCoroutineScope()
        var spinning by remember{mutableStateOf(false)}
        var slot by remember{mutableIntStateOf(0)}
        val speed=duration12
        val roll:()->Unit={
            if(!spinning){
                val chosen=pool.indices.filter{pool[it].second.optString("id")!=song?.optString("id")}.randomOrNull()?:0
                val item=pool[chosen]
                spinning=true
                scope.launch{
                    try{
                        if(speed!=0)repeat(9){n->
                            slot=(slot+1)%pool.size
                            kotlinx.coroutines.delay((speed*(.1f+.006f*n*n)).toLong())
                        }
                        slot=chosen
                        if(speed!=0)kotlinx.coroutines.delay(380)
                        if(page=="Inicio")select(item.first,item.second)
                    }finally{spinning=false}
                }
            }
        }
        val config=androidx.compose.ui.platform.LocalConfiguration.current
        val large=config.screenWidthDp>=600
        val hero=if(large)300.dp else if(config.screenHeightDp<700)202.dp else 266.dp
        if(dial)Sheet({dial=false}){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
                Label("Marcador rápido",22)
                Dice12{dial=false;roll()}
            }
            pool.take(9).chunked(3).forEach{batch->
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    batch.forEach{(kind,item)->
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(13.dp))
                            .combinedClickable(onClick={dial=false;select(kind,item)},onLongClick={dial=false;more(item,kind)}),
                            horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(5.dp)){
                            Cover(item,Modifier.fillMaxWidth(),15.dp)
                            Label(item.optString("title"),12,ink,1,translate=false)
                        }
                    }
                    repeat(3-batch.size){Spacer(Modifier.weight(1f))}
                }
            }
        }
        Column(horizontalAlignment=Alignment.CenterHorizontally){
            HorizontalPager(state=pager,modifier=Modifier.fillMaxWidth(),pageSpacing=12.dp,
                verticalAlignment=Alignment.Top,userScrollEnabled=!spinning){i->
                val pick=picks.firstOrNull()?:track
                val offset=Modifier.graphicsLayer{
                    val progress=abs(pager.currentPage-i+pager.currentPageOffsetFraction).coerceIn(0f,1f)
                    if(motion){scaleY=1f-.07f*progress;alpha=1f-.74f*progress}
                }
                Box(offset.fillMaxWidth().height(hero)
                    .clip(shape).background(surface2).border(1.dp,ink.copy(.15f),shape)){
                    val source=if(i==1)pick else if(i==2)pool[slot%pool.size].second else track
                    if(i!=3){
                        AsyncImage(source.optString("image"),null,Modifier.fillMaxSize().graphicsLayer{
                            alpha=if(i==0)1f else .4f
                        },ContentScale.Crop,true)
                        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                            0f to Color.Black.copy(.25f),.32f to Color.Transparent,1f to Color(0xFF070912).copy(.95f)))
                            .background(Brush.horizontalGradient(listOf(Color(0xCC080A12),Color.Transparent))))
                    }
                    when(i){
                        0->{
                            Column(Modifier.fillMaxSize().clickable{if(song!=null)player() else select(pool.first().first,pool.first().second)}
                                .padding(19.dp),verticalArrangement=Arrangement.SpaceBetween){
                                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
                                    Row(Modifier.background(Color.Black.copy(.56f),CircleShape).padding(horizontal=10.dp,vertical=6.dp),
                                        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                                        Glyph("audio",accent,17);Tag(if(running)"SONANDO" else "CONTINUAR")
                                    }
                                    Row(Modifier.clip(CircleShape).background(Color.Black.copy(.52f)).clickable{send("mix8")}
                                        .padding(horizontal=12.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
                                        Glyph("shuffle",ink,15);Label("Mi mix",12)
                                    }
                                }
                                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                                    Column(Modifier.weight(1f)){
                                        Label(track.optString("title"),if(large)34 else 26,ink,2,translate=false)
                                        Label(track.optString("artist"),15,ink.copy(.78f),translate=false)
                                    }
                                    KeyButton(if(running)"pause" else "play","Reproducir o pausar",true,58){
                                        if(song!=null)send("play") else select(pool.first().first,pool.first().second)
                                    }
                                }
                            }
                        }
                        1->{
                            Row(Modifier.fillMaxSize().clickable{openCollection(radio)}.padding(17.dp),
                                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(9.dp)){
                                    Tag("PARA TI")
                                    Label(if(radio.startsWith("radio10:"))"Porque escuchas a "+radio.substringAfter(":") else if(radio=="history")"Vuelve a escuchar" else "Tu selección",22,ink,3,translate=false)
                                    Chip("Ver",true){openCollection(radio)}
                                }
                                Box(Modifier.fillMaxWidth(.45f).aspectRatio(1f).rotate(6f).clip(RoundedCornerShape(19.dp))){
                                    if(picks.size<4)Cover(pick,Modifier.fillMaxSize())
                                    else Column{
                                        repeat(2){r->Row(Modifier.weight(1f)){
                                            repeat(2){c->Cover(picks[r*2+c],Modifier.weight(1f),0.dp)}
                                        }}
                                    }
                                }
                            }
                        }
                        2->{
                            Row(Modifier.fillMaxSize().padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically,
                                horizontalArrangement=Arrangement.spacedBy(12.dp)){
                                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
                                    Label("Reproducción aleatoria",23,ink,3)
                                    Dice12(roll)
                                }
                                Column(Modifier.fillMaxWidth(.44f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(7.dp)){
                                    AnimatedContent(slot,transitionSpec={
                                        (slideInVertically(tween(if(motion)115 else 0)){it}+fadeIn()) togetherWith
                                            (slideOutVertically(tween(if(motion)115 else 0)){-it}+fadeOut())
                                    },label="Ruleta"){index->
                                        Cover(pool[index%pool.size].second,Modifier.sizeIn(maxWidth=156.dp,maxHeight=156.dp).fillMaxWidth(),18.dp)
                                    }
                                    Label(source.optString("title"),14,ink,2,translate=false)
                                }
                            }
                        }
                        else->{
                            Box(Modifier.fillMaxSize().clickable{dial=true}){
                                Column(Modifier.fillMaxSize().graphicsLayer{scaleX=1.25f;scaleY=1.25f;rotationZ=-13f},
                                    verticalArrangement=Arrangement.spacedBy(7.dp)){
                                    repeat(3){r->Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                                        repeat(3){c->
                                            val item=pool[(3*r+c)%pool.size].second
                                            AsyncImage(item.optString("image"),null,Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(14.dp)),ContentScale.Crop)
                                        }
                                    }}
                                }
                                Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Black.copy(.16f),Color.Black.copy(.88f)))))
                                Column(Modifier.align(Alignment.BottomStart).padding(19.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                                    Label("Marcador rápido",25)
                                    Chip("Abrir",true){dial=true}
                                }
                            }
                        }
                    }
                }
            }
            Dots12(pager)
        }
    }
    @Composable private fun Dice12(action:()->Unit){
        Box(Modifier.size(48.dp).pill(true).clickable(onClickLabel="Elegir al azar",onClick=action),contentAlignment=Alignment.Center){
            Canvas(Modifier.size(24.dp).rotate(-12f)){
                drawRoundRect(contrast,cornerRadius=androidx.compose.ui.geometry.CornerRadius(6.dp.toPx()))
                val r=size.width*.096f
                for(i in -1..1)for(j in -1..1)if(abs(i)==abs(j))
                    drawCircle(ink,r,center+Offset(i*size.width*.25f,j*size.height*.25f))
            }
        }
    }

    @Composable private fun Seek(orbit:Boolean=false,plain:Boolean=false){
        val end=length.intValue.coerceAtLeast(1)
        var pending by remember(song?.optString("id")){mutableFloatStateOf(-1f)}
        val value=if(pending>=0)pending else clock.intValue.toFloat()
        fun time(ms:Int)=(ms/60000).toString()+":"+((ms/1000)%60).toString().padStart(2,'0')
        Column(Modifier.fillMaxWidth()){
            val trace=orbit&&nova.optInt("orbitMode12",1)==2
            val fraction=(value/end).coerceIn(0f,1f)
            Slider(value=value.coerceIn(0f,end.toFloat()),onValueChange={pending=it},valueRange=0f..end.toFloat(),
                modifier=Modifier.fillMaxWidth().height(36.dp),
                thumb={Box(Modifier.size(if(pending>=0)12.dp else if(plain)8.dp else 1.dp).background(if(pending>=0||plain)Color.White else Color.Transparent,CircleShape))},
                track={if(trace)ProgressTrace122(fraction) else Box(Modifier.fillMaxWidth().height(if(pending>=0)8.dp else if(plain)3.dp else 5.dp).clip(CircleShape).background(Color.White.copy(.28f))){
                    Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(if(plain)Color.White else accent,CircleShape))
                }},
                onValueChangeFinished={if(pending>=0)send("seek",pending.toInt().toString());pending=-1f})
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                Label(time(value.toInt()),12,ink,1,true);Label(time(end),12,ink,1,true)
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
