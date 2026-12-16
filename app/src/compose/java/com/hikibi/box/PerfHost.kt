package com.hikibi.box

import android.webkit.WebView
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.shape.CircleShape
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
                if(large&&nova.optBoolean("dynamic")&&url==song?.optString("image")){
                    LaunchedEffect(art){
                        val mini=withContext(Dispatchers.Default){Bitmap.createScaledBitmap(art,1,1,true).getPixel(0,0)}
                        artTone=androidx.compose.ui.graphics.lerp(Color(mini),Color.White,.53f)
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
    private val clock = mutableIntStateOf(0)
    private val length = mutableIntStateOf(0)
    private var running by mutableStateOf(false)
    private var composeShown by mutableStateOf(false)
    private val nova get()=model.optJSONObject("nova")?:JSONObject()
    private var artTone by mutableStateOf(Color(0xFF9BF4D7))
    private fun option(key:String,v:Any){send("nova",JSONArray().put(key).put(v).toString())}
    open fun spectrum10(enabled:Boolean):FloatArray=FloatArray(0)
    @Composable private fun Bands10(){
        var levels by remember{mutableStateOf(FloatArray(0))}
        LaunchedEffect(running,composeShown,editorOpen){
            try{
                if(running&&composeShown&&!editorOpen)while(true){levels=spectrum10(true);kotlinx.coroutines.delay(55)}
            }finally{spectrum10(false);levels=FloatArray(0)}
        }
        Canvas(Modifier.fillMaxWidth().height(40.dp)){
            val dx=size.width/32f
            for(i in 0..31){
                val v=levels.getOrNull(i/2)?:0f
                val y=size.height*(.90f-.23f*(i/31f)*(i/31f))
                drawLine(Color.White.copy(.7f),Offset(dx*(i+.5f),y),Offset(dx*(i+.5f),y-3.dp.toPx()-size.height*.55f*v),3.dp.toPx(),cap=androidx.compose.ui.graphics.StrokeCap.Round)
            }
        }
    }
    open fun wave4():FloatArray=FloatArray(0)
    override fun onTrimMemory(level:Int){
        super.onTrimMemory(level)
        if(level>=20)artCache.evictAll() else if(level>=10)artCache.trimToSize(2*1024*1024)
    }
    // A single presentation. These are visual preferences, independent of the audio state.
    private val swatches = linkedMapOf(
        "Menta" to Color(0xFF94F3D5), "Glaciar" to Color(0xFF97D6FF),
        "Iris" to Color(0xFFC2ABFF), "Sakura" to Color(0xFFFFA9CF),
        "Ámbar" to Color(0xFFFFC183), "Plata" to Color(0xFFE7EDF9)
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
    private val dark get()=if(nova.optBoolean("amoled"))Color.Black else Color(0xFF090B10)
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
            androidx.compose.ui.graphics.lerp(base,Color.White,if(filled).38f*g else .11f*g),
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
        if(to in tabs){trail.clear();if(to!="Inicio")trail.add("Inicio")}
        else if(to in trail){while(trail.isNotEmpty()&&trail.removeAt(trail.lastIndex)!=to){}}
        else trail.add(page)
        page=to
    }
    private fun auxiliary(target:String){if(target=="Audio")lab7="Hibi Audio";go(target)}
    private fun openCollection(kind:String)=go("Coleccion:"+kind)
    private fun player()=go("Reproductor")
    fun backPerf():Boolean {
        if(!composeShown)return false
        when {
            editorOpen -> editorOpen=false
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
        player()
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
        rowCache.clear()
        model=next
        if(show) {
            val dest=next.optString("route","Inicio")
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
    @Composable private fun Song(item:JSONObject,kind:String){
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
                    Label(item.optString("artist"),13,dim,translate=false)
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
                val hue=androidx.compose.ui.graphics.lerp(dim,accent,mix)
                Column(Modifier.width(if(wide)80.dp else 68.dp).height(52.dp).clip(CircleShape)
                    .background(accent.copy(.13f*mix)).clickable{go(label)},horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
                    Glyph(id,hue,21)
                    Spacer(Modifier.height(2.dp));Label(label,10,hue)
                }
            }
        }
        if(wide)Column(Modifier.padding(start=8.dp).card(panel,16).padding(5.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)){
            if(androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp>=330)Glyph("brand",accent,36,"HiKibi")
            buttons()
        }else Row(Modifier.fillMaxWidth().pill().padding(5.dp),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically){buttons()}
    }
    @Composable private fun Mini(t:JSONObject){
        val tint=accent
        val tight=nova.optBoolean("mini12")
        Box(Modifier.fillMaxWidth().card(surface2,13).pointerInput(Unit){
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
                if(androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp>=380)KeyButton("prev","Anterior",false,40){send("prev")}
                KeyButton(if(running)"pause" else "play",if(running)"Pausar" else "Reproducir",true,42){send("play")}
                KeyButton("next","Siguiente",false,40){send("next")}
            }
            Canvas(Modifier.align(Alignment.BottomCenter).fillMaxWidth(.86f).height(2.dp)){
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
            val player=page=="Reproductor"
            val intensity=if(nova.optBoolean("amoled"))0f else if(player).23f else .10f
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
                                    page=="Reproductor"->Player()
                                    page=="Artistas"->Artists()
                                    page=="Audio"->AudioScreen()
                                    page=="Importar"->ImportScreen()
                                    page=="Temporizador"->TimerScreen()
                                    page=="AjustesLetras"->LyricsSettings()
                                    page=="Idioma"->LanguageScreen()
                                    page=="Cola"->Collection("upNext")
                                    page.startsWith("Coleccion:")->Collection(page.substringAfter(":"))
                                    page in sub9->Section9()
                                    else->Home()
                                }
                            }
                        }
                        if(!player&&this@BoxWithConstraints.maxHeight>=385.dp&&song!=null&&WindowInsets.ime.getBottom(LocalDensity.current)==0){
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
            if(title=="Biblioteca")KeyButton("add","Importar música"){auxiliary("Importar")}
            else KeyButton("bell","Notificaciones"){send("bell")}
            Box(Modifier.size(44.dp).pill().clickable{send("account")},contentAlignment=Alignment.Center){
                AsyncImage(model.optString("avatar").ifBlank{"file:///android_asset/chibi.png"},"Mi perfil",Modifier.fillMaxSize(),ContentScale.Crop)
            }
        }
    }
    // A vinyl surface drawn at the view's resolution, without a bitmap or a blur pass.
    @Composable private fun Record(t:JSONObject?,mod:Modifier){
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
            Box(Modifier.fillMaxWidth(.405f).aspectRatio(1f).clip(CircleShape).background(tint),contentAlignment=Alignment.Center){
                if(t!=null)AsyncImage(t.optString("image"),null,Modifier.fillMaxSize(),ContentScale.Crop)
                else Glyph("brand",contrast,46)
                Box(Modifier.size(9.dp).background(Color.Black,CircleShape).border(1.dp,ink.copy(.4f),CircleShape))
            }
        }
    }
    @Composable private fun Spotlight(){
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
                val tone=listOf(Color(0xFFFFAAC6),Color(0xFFC0B7FF),accent)[i]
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
            if(nova.optBoolean("hero6",true))item{Spotlight()}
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
    @Composable private fun Library(){
        var filter by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf("")}
        val results=list("lists").filter{it.optString("name").contains(filter,true)}
        LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(bottom=24.dp)){
            item{Masthead("Biblioteca")}
            item{FilterField(filter,"Buscar en tu biblioteca",{filter=it})}
            if(filter.isBlank()){
                item{Quick()}
                item{RowBar{
                    Chip("Artistas"){go("Artistas")};Chip("Locales"){openCollection("local")}
                    Chip("Cola"){openCollection("queue")};Chip("Más escuchadas"){openCollection("top")}
                    Chip("Recomendadas"){openCollection("suggested")}
                }}
                item{Setting("Importar música","Desde tu dispositivo o una playlist","folder"){auxiliary("Importar")}}
            }
            item{Heading("Playlists","+ Nueva"){newForSong=false;newOpen=true}}
            items(results){p->
                val fav=p.optString("id")=="fav"
                Row(Modifier.fillMaxWidth().card(panel,10).clickable{send("playlist",p.optString("id"))}.padding(9.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    if(fav)Box(Modifier.size(58.dp).clip(RoundedCornerShape(15.dp)).background(Brush.linearGradient(listOf(Color(0xFF6D4166),Color(0xFF271E3A)))),contentAlignment=Alignment.Center){Glyph("heartFilled",Color(0xFFFFB6D9),27)}
                    else Cover(p,Modifier.size(58.dp))
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                        Label(p.optString("name"),16,translate=fav);Label(p.optString("count")+" canciones",13,dim)
                    }
                    Box(Modifier.padding(end=9.dp).rotate(180f)){Glyph("back",dim,18)}
                }
            }
            if(filter.isNotBlank()){
                val found=listOf("favorites","downloads","local","history","top","queue").flatMap{k->list(k).map{k to it}}
                    .distinctBy{it.second.optString("id")}.filter{(_,t)->(t.optString("title")+" "+t.optString("artist")).contains(filter,true)}
                item{Heading(if(found.isEmpty())"Sin canciones coincidentes" else "Canciones")}
                items(found){(k,t)->Song(t,k)}
            }else{
                item{Heading("Historial","Ver todo"){openCollection("history")}}
                items(list("history").take(6)){Song(it,"history")}
            }
        }
    }
    @Composable private fun Artists(){
        val count=(androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp/155).coerceIn(2,6)
        AuxHead("Artistas","Siguiendo")
        LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(14.dp)){
            if(list("artists").isEmpty())item{Setting("Descubrir artistas","Busca una canción y abre el menú del artista","search"){go("Buscar")}}
            items(list("artists").chunked(count)){row->
                Row(Modifier.fillMaxWidth().padding(top=10.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    row.forEach{artist->
                        Column(Modifier.weight(1f).clip(shape).clickable{send("artistName",artist.optString("name"))}.padding(8.dp),
                            horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)){
                            Cover(artist,Modifier.size(105.dp),60.dp)
                            Label(artist.optString("name"),15,translate=false)
                        }
                    }
                    repeat(count-row.size){Spacer(Modifier.weight(1f))}
                }
            }
        }
    }
    @Composable private fun Collection(kind:String){
        val rows=list(kind)
        val jobs=if(kind=="downloads")list("jobs") else emptyList()
        var q by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf("")}
        AuxHead(collectionTitle(kind),rows.size.toString()+" canciones")
        LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(5.dp),contentPadding=PaddingValues(vertical=12.dp)){
            if(kind=="upNext")song?.let{t->item{Tag("SONANDO AHORA");Song(t,"queue");Heading("Después")}}
            if(rows.size>6)item{FilterField(q,"Filtrar canciones",{q=it})}
            if(kind=="local")item{Chip("Importar música",true){auxiliary("Importar")}}
            if(jobs.isNotEmpty()){item{Heading("En curso")};items(jobs){DownloadJob(it)};item{Heading("Guardadas")}}
            if(rows.isEmpty()&&jobs.isEmpty())item{
                Setting(if(kind=="suggested")"Buscando música para ti…" else "Aún no hay canciones",
                    if(kind=="downloads")"Usa los tres puntos para descargar música" else "Explorar canciones","search"){go("Buscar")}
            }
            items(rows.filter{q.isBlank()||(it.optString("title")+" "+it.optString("artist")).contains(q,true)}){Song(it,kind)}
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
                else if(y< -62.dp.toPx())send("lyricsHint")
                else if(y>62.dp.toPx())backPerf()
                scope.launch{tilt.animateTo(0f,spring(stiffness=360f))}
            }){change,d->change.consume();x+=d.x;y+=d.y
                if(motion){val v=x.coerceIn(-95.dp.toPx(),95.dp.toPx());scope.launch{tilt.snapTo(v)}}}
        }.combinedClickable(onLongClick={editorOpen=true},onLongClickLabel="Personalizar reproductor",onClick={send("lyricsHint")}),
            contentAlignment=Alignment.Center){
            val side=minOf(maxWidth*if(showDisc).79f else .96f,maxHeight*.94f,520.dp)
            val slide=if(showDisc)side*.12f else 0.dp
            Box(Modifier.size(side).graphicsLayer{translationX=tilt.value*.63f;rotationZ=tilt.value*.012f;scaleX=zoom;scaleY=zoom}){
                if(showDisc){
                    val spin=remember{Animatable(0f)}
                    LaunchedEffect(running,motion,composeShown){
                        if(running&&motion&&composeShown){
                            while(true){
                                spin.animateTo(360f,tween(((360f-spin.value)*66f).toInt().coerceAtLeast(1),easing=LinearEasing))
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
                    Label(t.optString("title"),nova.optInt("font8",25).coerceIn(17,32),ink,if(compact)1 else 2,translate=false)
                    Box(Modifier.clickable{send("artist")}.padding(vertical=3.dp)){Label(t.optString("artist"),16,dim,translate=false)}
                }
                IconButton(onClick={send("like")}){Glyph(if(liked)"heartFilled" else "heart",if(liked)accent else ink,26,"Favorito")}
            }
            if(nova.optBoolean("inline6",true)&&(line6.isNotBlank()||times6.isNotEmpty())){
                Row(Modifier.fillMaxWidth().card(panel,9).clickable{send("lyricsHint")}.padding(if(compact)10.dp else 13.dp),
                    horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
                    Glyph("lyrics",accent,18)
                    Box(Modifier.weight(1f)){Label(line6.ifBlank{"♪"},14,ink,1,translate=false)}
                }
            }
            if(nova.optBoolean("bands12"))Bands10()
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
                        if(action=="Audio"||action=="Cola")auxiliary(action) else send(action)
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
        BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal=20.dp,vertical=8.dp)){
            val landscape=maxWidth>=500.dp&&maxWidth>maxHeight
            val compact=maxHeight<735.dp||landscape
            val head:@Composable ()->Unit={
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
                    KeyButton("grab","Minimizar"){backPerf()}
                    Row(Modifier.pill().clickable{editorOpen=true}.padding(horizontal=15.dp,vertical=10.dp),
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
                val stageHeight=(maxHeight-(if(compact)390.dp else 448.dp)-
                    (if(nova.optBoolean("bands12"))50.dp else 0.dp)).coerceIn(175.dp,maxOf(180.dp,maxWidth*1.2f))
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
        Setting("Ir al artista",t.optString("artist"),"user"){selected=null;if(now)send("artist") else send("artistName",t.optString("artist"))}
        if(now){
            Setting("A continuación","Abrir cola de reproducción","queue"){selected=null;auxiliary("Cola")}
            Setting("Personalizar reproductor","Portada, movimiento y controles","brand"){selected=null;editorOpen=true}
            Setting("Hibi Audio","Ecualizador y efectos","audio"){selected=null;auxiliary("Audio")}
            Setting("Temporizador","Programar una pausa","timer"){selected=null;auxiliary("Temporizador")}
            Toggle("Letras flotantes","Sobre otras aplicaciones",floatOn){enable6(it)}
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
        selected?.let{choice->Sheet({selected=null}){TrackMenu(choice)}}
        if(editorOpen)Sheet({editorOpen=false}){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Box(Modifier.weight(1f)){Label("Personalizar",24)}
                Chip("Listo",true){editorOpen=false}
            }
            Customization(true)
        }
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
            Toggle("Disco de vinilo","Junto a la portada",nova.optBoolean("disc12",true)){option("disc12",it)}
            Toggle("Línea sincronizada","Mostrar la letra actual",nova.optBoolean("inline6",true)){option("inline6",it)}
            Toggle("Espectro","Visualización de frecuencias",nova.optBoolean("bands12")){option("bands12",it)}
            Toggle("Minirreproductor compacto","Reducir su altura",nova.optBoolean("mini12")){option("mini12",it)}
            AudioSlider("Bordes de portada",nova.optInt("corner8",24).toFloat(),0f..60f,{it.toInt().toString()}){option("corner8",it.roundToInt())}
            AudioSlider("Tamaño del título",nova.optInt("font8",25).toFloat(),17f..32f,{it.toInt().toString()}){option("font8",it.roundToInt())}
            Heading("Movimiento y tacto")
            Toggle("Animaciones","Transiciones y rotación del disco",nova.optBoolean("motion12",true)){option("motion12",it)}
            Toggle("Alta frecuencia","Solicitar hasta 120 Hz en pantallas compatibles",nova.optBoolean("hz12",true)){option("hz12",it)}
            Toggle("Animación de inicio","Toca la espiral para saltarla",nova.optBoolean("intro",true)){option("intro",it)}
            Toggle("Respuesta háptica","Vibrar al controlar la música",nova.optBoolean("haptic",true)){option("haptic",it)}
            Spacer(Modifier.height(10.dp))
        }
    }
    @Composable private fun Preferences(){
        val chosen=selectedIcon9?:remember{selected9()}
        LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(9.dp),contentPadding=PaddingValues(bottom=20.dp)){
            item{Masthead("Ajustes")}
            item{Row(Modifier.fillMaxWidth().card(surface2).clickable{go("Perfil y actividad")}.padding(17.dp),
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(15.dp)){
                Image(painterResource(chosen.art),null,Modifier.size(58.dp))
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                    Label(model.optString("name").ifBlank{"Mi perfil"},21,translate=false)
                    Label("Perfil y tiempo de escucha",13,dim)
                }
                Glyph("user",accent,23)
            }}
            item{Heading("Personalización")}
            item{Setting("Apariencia","Color, cristal, reproductor y movimiento","brand"){go("Apariencia")}}
            item{Setting("Iconos",chosen.title+" · Pantalla de inicio","home"){go("Iconos")}}
            item{Heading("Música")}
            item{Setting("Hibi Audio","Ecualizador, efectos, calidad y transiciones","audio"){auxiliary("Audio")}}
            item{Setting("Reproducción","Precarga, temporizador y onda de audio","play"){go("Escucha")}}
            item{Setting("Letras y video","Karaoke, traducción y letras flotantes","lyrics"){auxiliary("AjustesLetras")}}
            item{Setting("Biblioteca y datos","Descargas, caché y copias","folder"){go("Biblioteca y datos")}}
            item{Setting("Preferencias","Idioma, avisos y actualizaciones","settings"){go("Preferencias")}}
            item{Label("HiKibi Nova 12",12,dim)}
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
                    item{Toggle("Onda de audio","Se activa en la próxima canción",nova.optBoolean("wave")){option("wave",it)}}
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
            Column(Modifier.weight(1f)){Label(job.optString("title"),14,translate=false);Label(when(state){"paused"->"En pausa";"failed"->"Error";"queued"->"En cola";else->if(total>0)"Descargando · "+(job.optLong("bytes")*100/total).coerceIn(0,100).toString()+"%" else "Descargando"},12,dim);if(state=="running"&&job.optString("rate").isNotEmpty())Label(job.optString("rate"),11,accent,2)}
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
    fun tick6(background:Boolean,ms:Int,playing:Boolean,art:Bitmap?){
        if(background&&!floatOn)return
        val n=times6.binarySearchBy(ms){it.first}.let{if(it<0)-it-2 else it}
        val current=times6.getOrNull(n)?.second.orEmpty()
        if(!background){line6=current;return}
        if(!bubbleActive6()||(!playing&&floating?.visible!=true))return
        val bubble=floating?:FloatingLyrics(this){cmd->if(cmd=="play")webLayer.evaluateJavascript("window.hbp(\"play\",\"toggle\")",null) else send(cmd)}.also{floating=it}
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
    @Composable private fun Seek(){
        val end=length.intValue.coerceAtLeast(1)
        var pending by remember(song?.optString("id")){mutableFloatStateOf(-1f)}
        val value=if(pending>=0)pending else clock.intValue.toFloat()
        fun time(ms:Int)=(ms/60000).toString()+":"+((ms/1000)%60).toString().padStart(2,'0')
        Column(Modifier.fillMaxWidth()){
            if(nova.optBoolean("wave")){
                val samples=wave4();val tint=accent
                Canvas(Modifier.fillMaxWidth().height(24.dp)){
                    val step=size.width/samples.size.coerceAtLeast(1)
                    samples.forEachIndexed{i,v->val x=step*(i+.5f);val h=size.height*.48f*v.coerceIn(.06f,1f)
                        drawLine(tint,Offset(x,size.height/2-h),Offset(x,size.height/2+h),step*.6f)}
                }
            }
            Slider(value=value.coerceIn(0f,end.toFloat()),onValueChange={pending=it},valueRange=0f..end.toFloat(),
                modifier=Modifier.fillMaxWidth().height(36.dp),
                thumb={Box(Modifier.size(if(pending>=0)12.dp else 1.dp).background(if(pending>=0)Color.White else Color.Transparent,CircleShape))},
                track={Box(Modifier.fillMaxWidth().height(if(pending>=0)8.dp else 5.dp).clip(CircleShape).background(Color.White.copy(.28f))){
                    Box(Modifier.fillMaxHeight().fillMaxWidth((value/end).coerceIn(0f,1f)).background(accent,CircleShape))
                }},
                onValueChangeFinished={if(pending>=0)send("seek",pending.toInt().toString());pending=-1f})
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                Label(time(value.toInt()),12,ink,1,true);Label(time(end),12,ink,1,true)
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
