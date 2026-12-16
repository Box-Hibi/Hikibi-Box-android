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
    @Composable private fun AsyncImage(url:String,description:String?,mod:Modifier,contentScale:ContentScale) {
        val target=if(skin=="ahorro"&&page!="Reproductor")160 else if(page=="Reproductor"||page=="Inicio"&&(classic7||skin=="flow")&&url==song?.optString("image")) resources.displayMetrics.widthPixels.coerceIn(720,1440) else 384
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
                if(skin!="ahorro"&&(page=="Reproductor"||page=="Inicio")&&url==song?.optString("image")){
                    val reveal=remember(art){Animatable(0f)}
                    LaunchedEffect(art){
                        val mini=withContext(Dispatchers.Default){Bitmap.createScaledBitmap(art,1,1,true).getPixel(0,0)}
                        artTone=androidx.compose.ui.graphics.lerp(Color(mini),Color.White,.54f)
                        reveal.animateTo(1f,tween(220))
                    }
                    Image(art.asImageBitmap(),description,mod.graphicsLayer{this.alpha=reveal.value},contentScale=contentScale)
                }else Image(art.asImageBitmap(),description,mod,contentScale=contentScale)
            }
        }
    }
    private lateinit var webLayer: WebView
    private lateinit var layer: ComposeView
    private var model by mutableStateOf(JSONObject())
    private var page by mutableStateOf("Inicio")
    private var origin by mutableStateOf("Inicio")
    private var collectionOrigin by mutableStateOf("Inicio")
    private var query by mutableStateOf("")
    private var section by mutableStateOf("favorites")
    private var auxOrigin by mutableStateOf("Inicio")
    private var menuOpen by mutableStateOf(false)
    private var addOpen by mutableStateOf(false)
    private var newOpen by mutableStateOf(false)
    private var newForSong by mutableStateOf(false)
    private var removeId by mutableStateOf<String?>(null)
    private val clock = mutableIntStateOf(0)
    private val length = mutableIntStateOf(0)
    private var running by mutableStateOf(false)
    private var composeShown by mutableStateOf(false)
    private val deck get()=false
    private val nova get()=model.optJSONObject("nova")?:JSONObject()
    private var artTone by mutableStateOf(Color(0xFFC8B2FF))
    private val black get()=!light&&(style5 in listOf("classic","pure","flow","wheel")||nova.optBoolean("amoled"))
    private fun option(key:String,v:Any){send("nova",JSONArray().put(key).put(v).toString())}
    open fun spectrum10(enabled:Boolean):FloatArray=FloatArray(0)
    @Composable private fun Bands10(){
        var levels by remember{mutableStateOf(FloatArray(0))}
        LaunchedEffect(running,composeShown,gallery8){
            try{
                if(running&&composeShown&&!gallery8)while(true){levels=spectrum10(true);kotlinx.coroutines.delay(55)}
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
    private val names5=mapOf("sleeve" to "Arco","clock" to "Tiempo","classic" to "Clásica","comic" to "Cómic","ahorro" to "Ahorro","flow" to "Flow","wheel" to "Rueda","vinyl" to "Vinilo")
    private val classic7 get()=skin=="classic"
    private val skin get()=model.optString("style","ahorro")
    private val style5 get()=if(page=="Reproductor")nova.optString("playerSkin").ifBlank{skin}.let{if(it=="flow")"classic" else it} else skin
    private val title5 get()=names5[skin]?:"Nova"
    private fun color5(key:String)=when(key){
        "sakura"->Color(0xFFFFA3CA)
        "studio"->Color(0xFF7CF7B6)
        "vinyl"->Color(0xFFF6B476)
        "classic","pure","flow","wheel"->Color.White
        "aurora"->Color(0xFF76E0F6)
        else->Color(0xFFC8B2FF)
    }
    private val light get()=false
    private val accent get()=if(light)Color(0xFF5931B3) else if(style5 in listOf("classic","flow","wheel","studio","vinyl","sakura","pure"))color5(style5) else if(nova.optBoolean("dynamic",true))artTone else Color(0xFFC8B2FF)
    private val panel get()=if(light)Color(0xFFFFFFFF) else if(style5 in listOf("classic","pure","flow","wheel"))Color(0xFF111111) else if(style5=="ahorro")Color(0xFF1C1B28) else androidx.compose.ui.graphics.lerp(Color.Black,color5(style5),.14f)
    private val surface2 get()=if(light)Color(0xFFEBE5FA) else androidx.compose.ui.graphics.lerp(panel,accent,.13f)
    private val ink get()=if(light)Color(0xFF201B33) else Color(0xFFFAF7FF)
    private val dark get()=if(light)Color(0xFFF6F3FC) else if(black&&!classic7)Color.Black else if(classic7)Color(0xff0c0c10) else if(style5=="ahorro")Color(0xFF0E0D15) else androidx.compose.ui.graphics.lerp(Color.Black,color5(style5),.06f)
    private val dim get()=if(light)Color(0xFF645D75) else Color(0xFFC0BCC5)
    private val line get()=if(light)Color(0xFFDDD7ED) else Color(0xFF383348)
    private val contrast get()=if(light)Color.White else Color(0xFF21133C)
    private val shape get()=RoundedCornerShape(when(skin){"comic"->18.dp;"ahorro"->15.dp;"flow"->32.dp;else->23.dp})
    private fun Modifier.card(bg:Color,round:Int=8):Modifier {
        val r=RoundedCornerShape((round+7).dp)
        return when(skin){
            "classic"->clip(shape).background(Brush.linearGradient(listOf(Color(0xff292930),bg,Color(0xff16161a)))).border(1.dp,Color.White.copy(.12f),shape)
            "comic"->clip(shape).background(Color(0xff291a35)).border(2.dp,Color(0xffffba45),shape)
            "flow"->clip(shape).background(Brush.horizontalGradient(listOf(Color(0xff28213d),Color(0xff13121d))))
            else->clip(r).background(bg)
        }
    }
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
                    .background(Brush.horizontalGradient(listOf(Color(0xff352a27),Color(0xff1b1b21))))
                    .border(1.dp,Color.White.copy(.16f),CircleShape).clickable{notice11=""}.padding(horizontal=13.dp,vertical=9.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
                    Glyph(if(retry11)"audio" else "brand",orange9,23)
                    Box(Modifier.weight(1f,false)){Label(text,13,Color.White,2,translate=false)}
                    if(retry11)Box(Modifier.clip(CircleShape).background(orange9).clickable{notice11="";send("play","resume")}.padding(11.dp)){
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
            artCache.evictAll()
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
            if(next.optBoolean("shared")&&next.optString("route")=="Audio"&&page!="Audio")auxOrigin="Inicio"
            page=next.optString("route","Inicio")
            if(page=="Reproductor"&&origin=="Reproductor")origin="Inicio"
            if(next.optBoolean("showStyles9")&&page=="Reproductor")openGallery8()
            composeShown=true
            webLayer.visibility=View.GONE
            layer.visibility=View.VISIBLE
        }
    }
    private fun send(action:String,value:String=""){
        if(action in setOf("play","next","prev","like","shuffle","repeat","downloadAction")&&nova.optBoolean("haptic",true))layer.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
        webLayer.evaluateJavascript("window.hbp("+JSONObject.quote(action)+","+JSONObject.quote(if(action=="play"&&value.isBlank())(if(running)"pause" else "resume") else value)+","+JSONObject.quote(page)+")",null)
    }
    fun backPerf():Boolean {
        if(!composeShown)return false
        if(gallery8){closeGallery8();return true}
        if(page=="Audio"&&lab7!="Hibi Audio"){lab7="Hibi Audio";return true}
        if(menuOpen){menuOpen=false;return true};if(addOpen){addOpen=false;return true};if(newOpen){newOpen=false;return true};if(removeId!=null){removeId=null;return true}
        if(page=="Reproductor"&&model.optBoolean("comicPlayer9")){send("returnLegacy");return true}
        if(page in sub9){page="Ajustes";return true}
        if(page.startsWith("Coleccion:")){page=collectionOrigin;return true}
        if(model.optBoolean("shared")&&page=="Audio"&&auxOrigin=="Inicio"){send("returnLegacy");return true}
        if(model.optBoolean("shared")&&page=="Ajustes"){send("returnLegacy");return true}
        when(page){
            "Reproductor" -> page=origin
            "Inicio" -> moveTaskToBack(true)
            "Interfaz" -> page="Ajustes"
            "Audio","Temporizador","Importar","Cola","AjustesLetras","Idioma" -> page=auxOrigin
            else -> page="Inicio"
        }
        return true
    }
    private fun openCollection(kind:String){collectionOrigin=page;page="Coleccion:"+kind}
    private fun auxiliary(target:String){if(target=="Audio")lab7="Hibi Audio";auxOrigin=page;page=target}
    private fun player(){
        if(page!="Reproductor")origin=page
        page="Reproductor"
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
        Text(if(translate)translated86(s) else s,color=color,fontSize=size.sp,fontWeight=if(size>=23)FontWeight.ExtraBold else if(size>=15)FontWeight.SemiBold else FontWeight.Medium,
            fontFamily=FontFamily.SansSerif,letterSpacing=if(size>=28)(-1).sp else 0.sp,maxLines=lines,overflow=TextOverflow.Ellipsis)
    }
    @Composable private fun Tag(s:String,color:Color=accent){Text(translated86(s),fontSize=10.sp,fontWeight=FontWeight.Bold,color=color,letterSpacing=1.4.sp)}
    @Composable private fun Chip(s:String,selected:Boolean=false,onClick:()->Unit){
        Box(Modifier.card(if(selected)surface2 else panel,18).clickable(onClick=onClick)
            .heightIn(min=44.dp).padding(horizontal=11.dp,vertical=8.dp),contentAlignment=Alignment.Center){
            Label(s,12,if(selected)accent else dim)
        }
    }
    @Composable private fun RowBar(content:@Composable RowScope.()->Unit){
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically,content=content)
    }
    @Composable private fun Cover(item:JSONObject,mod:Modifier){
        Box(mod.aspectRatio(1f).clip(shape).background(Color(0xff222229)),contentAlignment=Alignment.Center){
            Spacer(Modifier.size(2.dp))
            AsyncImage(item.optString("image"),null,Modifier.fillMaxSize(),ContentScale.Crop)
        }
    }
    @Composable private fun Song(item:JSONObject,kind:String,mini:Boolean=false){
        Row(Modifier.fillMaxWidth().then(if(mini)Modifier.padding(vertical=5.dp) else Modifier.padding(vertical=8.dp)),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
            Row(Modifier.weight(1f).clickable{
                if(!mini)send("select",JSONArray().put(kind).put(item.optString("id")).toString())
                player()
            },verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                Cover(item,Modifier.size(if(mini)46.dp else 54.dp).clip(RoundedCornerShape(15.dp)))
                Column(Modifier.weight(1f)){
                    Label(item.optString("title"),14,if(item.optString("id")==song?.optString("id"))accent else ink,translate=false)
                    Label(item.optString("artist"),12,dim,translate=false)
                }
            }
            if(mini){
                if(androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp>=390)KeyButton("prev","Anterior",false,38){send("prev")}
                KeyButton(if(running)"pause" else "play","Reproducir o pausar",true,40){send("play")}
                KeyButton("next","Siguiente",false,36){send("next")}
            }else if(kind=="downloads"){KeyButton("trash","Eliminar descarga",false,38){removeId=item.optString("id")}}else Box(Modifier.size(34.dp).clickable{send("favoriteTrack",JSONArray().put(kind).put(item.optString("id")).toString())},contentAlignment=Alignment.Center){Glyph(if(item.optBoolean("liked"))"heartFilled" else "heart",if(item.optBoolean("liked"))accent else dim,20,if(item.optBoolean("liked"))"Quitar de favoritos" else "Favorito")}
        }
        if(!mini&&!classic7)HorizontalDivider(color=line)
    }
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
            "home" -> if(deck) R.drawable.c2_deck_home else R.drawable.c2_classic_home
"search" -> if(deck) R.drawable.c2_deck_search else R.drawable.c2_classic_search
"library" -> if(deck) R.drawable.c2_deck_library else R.drawable.c2_classic_library
"user" -> if(deck) R.drawable.c2_deck_user else R.drawable.c2_classic_user
"lyrics" -> if(deck) R.drawable.c2_deck_lyrics else R.drawable.c2_classic_lyrics
"settings" -> if(deck) R.drawable.c2_deck_settings else R.drawable.c2_classic_settings
"heart" -> if(deck) R.drawable.c2_deck_heart else R.drawable.c2_classic_heart
"heartFilled" -> R.drawable.ah_heart_filled87
"prev" -> if(deck) R.drawable.c2_deck_prev else R.drawable.c2_classic_prev
"play" -> if(deck) R.drawable.c2_deck_play else R.drawable.c2_classic_play
"pause" -> if(deck) R.drawable.c2_deck_pause else R.drawable.c2_classic_pause
"next" -> if(deck) R.drawable.c2_deck_next else R.drawable.c2_classic_next
"more" -> if(deck) R.drawable.c2_deck_more else R.drawable.c2_classic_more
"shuffle" -> if(deck) R.drawable.c2_deck_shuffle else R.drawable.c2_classic_shuffle
"repeat" -> if(deck) R.drawable.c2_deck_repeat else R.drawable.c2_classic_repeat
"grab" -> if(deck) R.drawable.c2_deck_grab else R.drawable.c2_classic_grab
"bell" -> if(deck) R.drawable.c2_deck_bell else R.drawable.c2_classic_bell
            else->R.drawable.c2_brand
        }
        Icon(painterResource(res),desc,Modifier.size(dp.dp),tint=tint)
    }
    @Composable private fun KeyButton(id:String,label:String,selected:Boolean=false,sz:Int=40,fn:()->Unit){
        Box(Modifier.size(sz.dp).clip(if(selected)CircleShape else shape)
            .background(if(selected)accent else Color.Transparent).clickable(onClick=fn),contentAlignment=Alignment.Center){
            Glyph(id,if(selected)contrast else ink,if(sz>50)30 else 22,label)
        }
    }
    @Composable private fun Navigation(){
        if(!classic7)HorizontalDivider(color=line)
        Row(Modifier.fillMaxWidth().padding(vertical=5.dp).then(if(classic7||skin=="flow")Modifier.card(panel,24).padding(4.dp) else Modifier),verticalAlignment=Alignment.CenterVertically){
            listOf("Inicio" to "home","Buscar" to "search","Biblioteca" to "library","Ajustes" to "settings").forEach{(tab,id)->
                val sel=page==tab||classic7&&page=="Audio"&&tab=="Ajustes"
                val target by animateColorAsState(if(sel&&classic7)orange9 else if(sel)surface2 else Color.Transparent,tween(260),label="Destino")
                Column(Modifier.weight(1f).height(if(classic7)48.dp else 54.dp).clip(if(classic7)CircleShape else shape).background(target).clickable{
                    page=tab
                },verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){
                    Glyph(id,if(sel&&classic7)Color.Black else if(sel)accent else dim,21,tab)
                    if(!classic7||sel){Spacer(Modifier.height(2.dp));Label(tab,10,if(classic7)Color.Black else if(sel)accent else dim)}
                }
            }
        }
    }
    @Composable private fun PerfApp(){
        BackHandler{backPerf()}
        LaunchedEffect(page){if(page!="Reproductor")gallery8=false;send("route",page)}
        MaterialTheme(colorScheme=if(light)lightColorScheme(primary=accent,background=dark,surface=panel,onSurface=ink) else darkColorScheme(primary=accent,background=dark,surface=panel,onSurface=ink)){
            Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(if(classic7&&page!="Reproductor")Color(0xff221b1b) else if(black)Color.Black else if(page=="Reproductor"&&!light)androidx.compose.ui.graphics.lerp(dark,accent,.23f) else panel,dark,dark))).windowInsetsPadding(WindowInsets.safeDrawing).imePadding().padding(horizontal=if(classic7&&(page=="Inicio"||page=="Reproductor"))0.dp else 16.dp)){
                ImportProgress86()
                if(page in sub9){Section9()}else if(page in listOf("Interfaz","Temporizador","Importar","Cola","AjustesLetras","Idioma")||page.startsWith("Coleccion:")){
                    when(page){
                        "Interfaz"->StyleScreen()
                        "Audio"->AudioScreen()
                        "Temporizador"->TimerScreen()
                        "Importar"->ImportScreen()
                        "AjustesLetras"->LyricsSettings()
                        "Idioma"->LanguageScreen()
                        "Cola"->CollectionScreen("upNext","A continuación")
                        else->CollectionScreen(page.substringAfter(":"),collectionTitle(page.substringAfter(":")))
                    }
                }else if(page=="Reproductor"){
                    val t=song
                    if(t==null){Label(clean11(model.optString("status")).ifBlank{"Elige una canción"},18,dim);Chip("Volver"){backPerf()}}
                    else {
                        val expansion=remember{Animatable(0f)}
                        LaunchedEffect(Unit){expansion.animateTo(1f,tween(235))}
                        Box(Modifier.fillMaxSize().graphicsLayer{alpha=expansion.value;translationY=(1f-expansion.value)*size.height*.12f}){Stage8(t)}
                    }
                }else{
                    if(page=="Audio"||skin=="flow"&&page=="Inicio"&&nova.optBoolean("hero6",true)){}else if(classic7||page=="Ajustes"){
                        if(page!="Inicio")Row(Modifier.fillMaxWidth().padding(vertical=10.dp),verticalAlignment=Alignment.CenterVertically){
                            if(page=="Ajustes"&&model.optBoolean("shared"))KeyButton("back","Volver"){backPerf()}
                            Label(page,30);Spacer(Modifier.weight(1f))
                            KeyButton("user","Perfil"){send("account")}
                        }
                    }else Row(Modifier.fillMaxWidth().padding(vertical=14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
                        if(model.optBoolean("shared"))KeyButton("back","Volver"){send("returnLegacy")} else Glyph("brand",accent,34,"HiKibi")
                        Label(title5,23)
                        Spacer(Modifier.weight(1f))
                        
                        KeyButton("bell","Notificaciones",false,44){send("bell")}
                        KeyButton("social","Social",false,44){page="Social"}
                        KeyButton("settings","Ajustes",page=="Ajustes",44){page="Ajustes"}
                    }
                    if(!model.optBoolean("online",true))Label("Sin conexión · Solo música guardada",12,dim)
                    val saved=androidx.compose.runtime.saveable.rememberSaveableStateHolder()
                    val fade8=remember(page,skin){Animatable(if(skin=="ahorro")1f else .05f)}
                    LaunchedEffect(page,skin){if(skin!="ahorro")fade8.animateTo(1f,tween(410))}
                    Box(Modifier.weight(1f).graphicsLayer{alpha=fade8.value;translationY=(1f-fade8.value)*36.dp.toPx();scaleX=.975f+.025f*fade8.value;scaleY=scaleX}){saved.SaveableStateProvider(page){
                        when(page){"Audio"->AudioScreen();"Ajustes"->Preferences();"Artistas"->Artists();"Social"->Social();else->Browse()}
                    }}
                    song?.let{
                        Column(Modifier.fillMaxWidth().padding(horizontal=if(classic7&&page=="Inicio")14.dp else 0.dp).clip(shape).background(Brush.horizontalGradient(listOf(androidx.compose.ui.graphics.lerp(panel,artTone,.19f),panel))).border(1.dp,Color.White.copy(.12f),shape)){
                        LinearProgressIndicator(progress={if(length.intValue>0)(clock.intValue.toFloat()/length.intValue).coerceIn(0f,1f) else 0f},modifier=Modifier.fillMaxWidth().height(3.dp),color=if(classic7)orange9 else accent,trackColor=panel)
                        Box(Modifier.padding(horizontal=9.dp).pointerInput(Unit){
                          var dx=0f;var dy=0f
                          detectDragGestures(onDragStart={dx=0f;dy=0f},onDragEnd={
                            if(abs(dx)>abs(dy)&&abs(dx)>52.dp.toPx())send(if(dx<0)"next" else "prev")
                            else if(dy< -40.dp.toPx())player()
                          }){_,d->dx+=d.x;dy+=d.y}
                        }){Song(it,"",true)}
                        }
                    }
                    if(!model.optBoolean("shared"))Box(Modifier.padding(horizontal=if(classic7&&page=="Inicio")14.dp else 0.dp)){Navigation()}
                }
                Details6();if(menuOpen)PlayerMenu()
                if(addOpen)AddDialog()
                if(newOpen)NewDialog()
                removeId?.let{id->AlertDialog(onDismissRequest={removeId=null},title={Label("Eliminar descarga",22)},text={Label("Se eliminará la copia sin conexión, no la canción de tus playlists.",14,dim,3)},confirmButton={TextButton(onClick={send("removeDownload",id);removeId=null}){Label("Eliminar",14,accent)}},dismissButton={TextButton(onClick={removeId=null}){Label("Cancelar",14,dim)}})}
            }
        }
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
    @Composable private fun Title(title:String,sub:String){
        Label(title,37,ink,2);Label(sub,13,dim,2)
    }
    @Composable private fun Heading(s:String,action:String="",fn:()->Unit={}){
        Row(Modifier.fillMaxWidth().padding(top=13.dp,bottom=2.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.weight(1f)){Label(s,20)}
            if(action.isNotEmpty())TextButton(onClick=fn){Label(action,12,accent)}
        }
    }
    @Composable private fun Setting(name:String,detail:String,icon:String="settings",fn:()->Unit){
        Row(Modifier.fillMaxWidth().then(if(classic7||skin=="flow")Modifier.card(panel,12) else Modifier).clickable(onClick=fn).heightIn(min=56.dp).padding(horizontal=9.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
            Glyph(icon,accent,21)
            Column(Modifier.weight(1f)){Label(name,14);Label(detail,12,dim,2)}
            Label("›",22,dim)
        };if(!classic7)HorizontalDivider(color=line)
    }
    @Composable private fun Toggle(name:String,detail:String,checked:Boolean,fn:(Boolean)->Unit){
        Row(Modifier.fillMaxWidth().then(if(classic7||skin=="flow")Modifier.card(panel,12) else Modifier).heightIn(min=56.dp).padding(horizontal=9.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
            Glyph("settings",accent,21)
            Column(Modifier.weight(1f)){Label(name,14);Label(detail,12,dim,2)}
            Switch(checked=checked,onCheckedChange=fn,colors=SwitchDefaults.colors(checkedThumbColor=contrast,checkedTrackColor=accent,uncheckedTrackColor=surface2,uncheckedBorderColor=line))
        };if(!classic7)HorizontalDivider(color=line)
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
    private val orange9=Color(0xFFFFA26C)
    @Composable private fun IconGrid9(){
        val selected=selectedIcon9?:remember{selected9()}
        Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
            for(pair in icons9.chunked(2))Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                for(icon in pair){
                    val active=selected==icon
                    Column(Modifier.weight(1f).clip(shape).background(if(active)Color(0xFF39251C) else panel)
                        .border(1.dp,if(active)orange9 else Color.Transparent,shape).clickable{choose9(icon)}.padding(14.dp),
                        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){
                        Image(painterResource(icon.art),icon.title,Modifier.size(64.dp))
                        Label(icon.title,14,if(active)orange9 else ink)
                        Label(if(active)"Seleccionado" else "Elegir",11,if(active)orange9 else dim)
                    }
                }
            }
        }
    }
    @Composable private fun Category9(name:String,detail:String,icon:String,action:()->Unit){
        if(skin=="ahorro"){
            Row(Modifier.fillMaxWidth().clickable(onClick=action).padding(vertical=11.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                Glyph(icon,accent,20);Label(name,15);Spacer(Modifier.weight(1f));Label("›",18,dim)
            }
            HorizontalDivider(color=line);return
        }
        if(skin=="flow"){
            Column(Modifier.fillMaxWidth().card(panel).clickable(onClick=action).padding(16.dp),horizontalAlignment=Alignment.CenterHorizontally){
                Glyph(icon,Color(0xffceafff),23);Label(name,17);Label(detail,12,dim,2)
            }
            return
        }
        Row(Modifier.fillMaxWidth().card(panel,12).clickable(onClick=action).padding(14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(13.dp)){
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(orange9.copy(.11f)),contentAlignment=Alignment.Center){Glyph(icon,orange9,23)}
            Column(Modifier.weight(1f)){Label(name,16);Label(detail,12,dim,2)}
            Label("›",23,dim)
        }
    }
    private val sub9=listOf("Apariencia","Iconos","Escucha","Biblioteca y datos","Perfil y actividad","Preferencias")
    @Composable private fun Preferences(){
        val chosen=selectedIcon9?:remember{selected9()}
        LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(9.dp)){
            item{Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Brush.linearGradient(listOf(Color(0xff472719),Color(0xff201b1a)))).clickable{page="Perfil y actividad"}.padding(18.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
                Image(painterResource(chosen.art),null,Modifier.size(56.dp))
                Column(Modifier.weight(1f)){Label(model.optString("name").ifBlank{"Mi perfil"},21);Label("Perfil y tiempo de escucha",13,Color(0xffffcdb3))}
                Label("›",24,orange9)
            }}
            item{Heading("Personalización")}
            item{Category9("Interfaz",title5+" · Cambiar diseño","library"){page="Interfaz"}}
            item{Category9("Apariencia","Inicio, animaciones y respuesta táctil","brand"){page="Apariencia"}}
            item{Category9("Iconos",chosen.title+" · Pantalla de inicio de Android","home"){page="Iconos"}}
            item{Heading("Música")}
            item{Category9("Hibi Audio","Ecualizador, efectos, calidad y transiciones","audio"){auxiliary("Audio")}}
            item{Category9("Reproducción","Precarga, temporizador y onda de audio","play"){page="Escucha"}}
            item{Category9("Letras y video","Sincronización, traducción y letras flotantes","lyrics"){auxiliary("AjustesLetras")}}
            item{Category9("Biblioteca y datos","Importar, descargas, caché y copias","folder"){page="Biblioteca y datos"}}
            item{Category9("Preferencias","Idioma, avisos y actualizaciones","settings"){page="Preferencias"}}
            item{Label("HiKibi Nova 11",12,dim);Spacer(Modifier.height(12.dp))}
        }
    }
    @Composable private fun Section9(){
        AuxHead(if(page=="Escucha")"Reproducción" else page)
        LazyColumn(Modifier.fillMaxSize().padding(top=10.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
            when(page){
                "Iconos"->{
                    item{Label("El icono se conserva al cambiar de interfaz. Android puede tardar en mostrarlo.",14,dim,3)}
                    item{IconGrid9()}
                }
                "Apariencia"->{
                    if(nova.optString("playerSkin").isNotBlank())item{Setting("Usar reproductor original","Volver al diseño de "+title5,"play"){option("playerSkin","")}}
                    if(skin!="comic")item{Heading("Pantalla de inicio")}
                    if(skin!="comic")item{Toggle("Portada destacada","Imagen completa y mix aleatorio",nova.optBoolean("hero6",true)){option("hero6",it)}}
                    if(skin!="comic")item{Toggle("Accesos rápidos","Canciones al alcance de un toque",nova.optBoolean("quick6",true)){option("quick6",it)}}
                    if(skin!="comic")item{Toggle("Tus mixes","Mostrar en el inicio",nova.optBoolean("radio6",true)){option("radio6",it)}}
                    item{Heading("Movimiento y tacto")}
                    item{Toggle("Animación de inicio","Toca la espiral para saltarla",nova.optBoolean("intro",true)){option("intro",it)}}
                    item{Toggle("Respuesta háptica","Vibrar al controlar la música",nova.optBoolean("haptic",true)){option("haptic",it)}}
                    if(skin=="ahorro")item{Toggle("Color de portada","Usar como acento",nova.optBoolean("dynamic",true)){option("dynamic",it)}}
                    if(skin=="comic")item{Setting("Personalizar Cómic","Paleta, tipografía y contornos","brand"){send("comicPalette9")}}
                    item{Setting("Estilo del reproductor","También puedes mantener pulsada la pantalla de reproducción","play"){if(song!=null){player();openGallery8()}else showNotice11("Primero elige una canción")}}
                }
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
                        Tag("TIEMPO DE ESCUCHA",orange9);Label(model.optString("listenTotal").ifBlank{"0 min"},36)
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
    @Composable private fun Hero(){
        val colors=when(skin){
            "pure"->listOf(Color.Black,Color(0xFF171717))
            "sakura"->listOf(Color(0xFF72284F),Color(0xFFCB7096),Color(0xFFFFC2D1))
            "studio"->listOf(Color(0xFF091B20),Color(0xFF116252))
            "vinyl"->listOf(Color(0xFF452319),Color(0xFFAD6037))
            "aurora"->listOf(Color(0xFF121D45),Color(0xFF394CA4),accent,color5(skin))
            else->listOf(Color(0xFF35246C),Color(0xFF6943BD),Color(0xFFE184A8))
        }
        Box(Modifier.fillMaxWidth().height(if(skin=="pure")154.dp else 182.dp).clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(colors))
            .clickable{send("mix8")}){
            Canvas(Modifier.matchParentSize()){
                val c=Offset(size.width*.86f,size.height*.42f)
                if(skin=="pure"||skin=="sakura")return@Canvas
                if(skin=="studio"){
                    for(i in 0..19){
                        val x=size.width*(.65f+i*.018f);val h=size.height*(.05f+(i*7%13)*.023f)
                        drawLine(color5("studio"),Offset(x,center.y-h),Offset(x,center.y+h),size.width*.009f)
                    }
                    return@Canvas
                }
                if(skin=="vinyl")drawCircle(Color.Black,size.height*.65f,c)
                for(i in 0..18){
                    drawCircle(Color.White.copy(alpha=.34f),size.height*(.10f+i*.028f),
                        c-Offset(i*size.width*.009f,0f),style=Stroke(1.3.dp.toPx()))
                }
                drawCircle(Color(0xFFFFD5C1),size.height*.078f,c)
            }
            if(skin=="sakura")AsyncImage("file:///android_asset/chibi.png",null,Modifier.align(Alignment.CenterEnd).fillMaxWidth(.41f),ContentScale.Fit)
            Column(Modifier.fillMaxHeight().padding(20.dp),verticalArrangement=Arrangement.SpaceBetween){
                Tag(title5.uppercase()+"  /  RADIO",Color.White)
                Label("Sorpréndeme",28,Color.White)
                Row(Modifier.clip(CircleShape).background(Color.White).padding(horizontal=16.dp,vertical=12.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    Glyph("shuffle",Color.Black,18);Label("Escuchar al azar",13,Color.Black)
                }
            }
        }
    }
    @Composable private fun Quick(){
        Row(Modifier.fillMaxWidth().padding(vertical=6.dp),horizontalArrangement=Arrangement.spacedBy(7.dp)){
            listOf(Triple("heart","Favoritas","favorites"),Triple("history","Recientes","history"),Triple("download","Descargas","downloads")).forEachIndexed{i,(icon,title,key)->
                val tone=listOf(Color(0xffffa7b6),Color(0xffc1b8ff),Color(0xff96e5cc))[i]
                Column(Modifier.weight(1f).clip(shape).background(tone.copy(.11f)).clickable{openCollection(key)}.padding(12.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
                    Glyph(icon,tone,21);Label(title,12);Label(list(key).size.toString(),13,tone)
                }
            }
        }
    }
    @Composable private fun Mixes(){
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
            (1..4).forEach{n->
                Column(Modifier.weight(1f).clickable{send("mix",(n-1).toString())}){
                    Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(shape).background(listOf(Color(0xFF374B35),Color(0xFF263E40),Color(0xFF4D3851),Color(0xFF544636))[n-1]),contentAlignment=Alignment.Center){
                        AsyncImage("file:///android_asset/mix"+n+".png","Mix "+n,Modifier.fillMaxSize(),ContentScale.Crop)
                    }
                    Spacer(Modifier.height(5.dp));Label("Mix "+n,12);Label(model.optJSONArray("mixes")?.optJSONObject(n-1)?.optString("name").orEmpty().ifBlank{"Mix "+n},10,dim,2,translate=false)
                }
            }
        }
    }
    @Composable private fun Quick10(){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            Label("Modo ahorro",16,dim);Spacer(Modifier.weight(1f));Chip("Mix aleatorio"){send("mix8")}
        }
    }
    @Composable private fun Shelf(title:String,kind:String){
        val rows=list(kind)
        if(rows.isEmpty())return
        if(skin=="ahorro"){
            Heading(title,"Ver todo"){openCollection(kind)}
            rows.take(3).forEach{Song(it,kind)}
            return
        }
        Heading(title,"Ver todo"){openCollection(kind)}
        if(classic7&&kind=="history"){
            val screen=androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
            val cols=if(screen>=760)3 else if(screen>=345)2 else 1
            Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
                rows.take(cols*2).chunked(cols).forEach{group->
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        group.forEach{track->
                            Row(Modifier.weight(1f).height(66.dp).clip(RoundedCornerShape(20.dp)).background(Color.White.copy(.075f)).clickable{
                                send("select",JSONArray().put(kind).put(track.optString("id")).toString());player()
                            }.padding(7.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                                Cover(track,Modifier.size(50.dp).clip(RoundedCornerShape(15.dp)))
                                Column(Modifier.weight(1f)){
                                    Label(track.optString("title"),13,if(song?.optString("id")==track.optString("id"))orange9 else ink,translate=false)
                                    Label(track.optString("artist"),11,dim,translate=false)
                                }
                            }
                        }
                        repeat(cols-group.size){Spacer(Modifier.weight(1f))}
                    }
                }
            }
            return
        }
        LazyRow(horizontalArrangement=Arrangement.spacedBy(if(classic7)9.dp else 14.dp)){
            items(rows.take(12)){t->
                Column(Modifier.width(if(classic7)151.dp else 146.dp).clickable{
                    send("select",JSONArray().put(kind).put(t.optString("id")).toString())
                    player()
                }){
                    Cover(t,Modifier.size(if(classic7)151.dp else 146.dp))
                    Spacer(Modifier.height(7.dp))
                    Label(t.optString("title"),15,translate=false)
                    Label(t.optString("artist"),12,dim,translate=false)
                }
            }
        }
    }
    @Composable private fun Browse(){
        val home=page=="Inicio";val search=page=="Buscar"
        val kind=if(search)"results" else section
        val rows=list(kind)
        var libQuery by remember{mutableStateOf("")}
        val width10=androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
        LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(9.dp)){
            if(home){
                if(!classic7&&skin!="flow")item{Label("Hola, "+model.optString("name").ifBlank{"oyente"},26)}
                if(classic7)item{ClassicHero7()} else if(nova.optBoolean("hero6",true))item{if(skin=="flow")Hero() else Quick10()}
                if(classic7)item{Column(Modifier.padding(horizontal=16.dp)){Shelf("Vuelve a escuchar","history")}}
                if(nova.optBoolean("quick6",true))item{Column(Modifier.padding(horizontal=if(classic7)15.dp else 0.dp)){Quick()}}
                if(!classic7)item{Shelf("Volver a escuchar","history")}
                if(skin!="ahorro"&&nova.optBoolean("radio6",true))item{Column(Modifier.padding(horizontal=if(classic7)15.dp else 0.dp)){Heading("Tus mixes");Mixes()}}
                item{Column(Modifier.padding(horizontal=if(classic7)16.dp else 0.dp)){Shelf("Elegidas para ti","suggested")}}
                item{Column(Modifier.padding(horizontal=if(classic7)15.dp else 0.dp)){Shelf("Más escuchadas","top")}}
                val radios=model.keys().asSequence().filter{it.startsWith("radio10:")}.toList()
                items(if(skin=="ahorro")radios.take(2) else radios){key10->Column(Modifier.padding(horizontal=if(classic7)15.dp else 0.dp)){Shelf(key10.substringAfter(":"),key10)}}
            }else if(search){
                if(!classic7)item{Title("Explora","Canciones y artistas")}
                if(classic7)item{
                    TextField(query,{query=it},Modifier.fillMaxWidth(),shape=CircleShape,singleLine=true,
                        colors=TextFieldDefaults.colors(focusedContainerColor=panel,unfocusedContainerColor=panel,focusedIndicatorColor=Color.Transparent,unfocusedIndicatorColor=Color.Transparent),
                        placeholder={Label("Canciones, álbumes, artistas…",14,dim)},
                        leadingIcon={KeyButton("search","Buscar"){if(query.isNotBlank())send("find",query.trim())}},
                        trailingIcon={if(query.isNotBlank()||rows.isNotEmpty())TextButton(onClick={query="";send("clearSearch")}){Label("×",22)}},
                        keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(imeAction=androidx.compose.ui.text.input.ImeAction.Search),
                        keyboardActions=androidx.compose.foundation.text.KeyboardActions(onSearch={if(query.isNotBlank())send("find",query.trim())}))
                }else item{Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    OutlinedTextField(query,{query=it},Modifier.weight(1f),shape=shape,placeholder={Label("Canción o artista",13,dim)},singleLine=true,trailingIcon={if(query.isNotEmpty()||rows.isNotEmpty())IconButton(onClick={query="";send("clearSearch")}){Label("×",26,dim)}},
                      keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(imeAction=androidx.compose.ui.text.input.ImeAction.Search),
                      keyboardActions=androidx.compose.foundation.text.KeyboardActions(onSearch={if(query.isNotBlank())send("find",query.trim())}))
                    Button(onClick={if(query.isNotBlank())send("find",query.trim())},shape=shape){Label("Buscar",13,contrast)}
                }}
                if(query.isBlank())item{
                    if(skin=="ahorro"){
                        Heading("Explora")
                        for(m in listOf("Anime","Salsa","Bachata","Rock","Pop","Concentración","Electrónica","Románticas","Para dormir")){
                            Setting(m,"","search"){query=m;send("find",m)}
                        }
                    }else if(skin=="flow"){MoodGrid(true);MoodGrid()}else{MoodGrid();MoodGrid(true)}
                }
                item{Label(clean11(model.optString("search")),12,dim,2)}
                items(rows){Song(it,kind)}
            }else{
                if(!classic7)item{Title("Biblioteca","Playlists, favoritos y descargas")}
                item{Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
                    OutlinedTextField(libQuery,{libQuery=it},Modifier.weight(1f),shape=shape,placeholder={Label("Buscar en tu biblioteca",13,dim)},singleLine=true)
                    Chip("Importar"){auxiliary("Importar")}
                }}
                item{Quick()}
                item{RowBar{Chip("Artistas"){page="Artistas"};Chip("Archivos locales"){openCollection("local")};Chip("Más escuchadas"){openCollection("top")}}}
                item{Heading("Playlists","Ver todas"){send("library")}}
                val playlists=list("lists").filter{libQuery.isBlank()||it.optString("name").contains(libQuery,true)}
                val count10=if(skin=="ahorro")1 else (width10/174).coerceIn(2,6)
                items(playlists.chunked(count10)){pair->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    pair.forEach{p->Column(Modifier.weight(1f).clickable{send("playlist",p.optString("id"))}){
                        Box(Modifier.fillMaxWidth().then(if(skin=="ahorro")Modifier.height(56.dp) else Modifier.aspectRatio(1f)).clip(shape).background(Color(0xff222229)),contentAlignment=Alignment.Center){Glyph(if(p.optString("id")=="fav")"heart" else "library",accent,34);AsyncImage(p.optString("image"),null,Modifier.fillMaxSize(),ContentScale.Crop)}
                        Label(p.optString("name"),14,translate=p.optString("id")=="fav");Label(p.optString("count")+" canciones",12,dim)
                    }}
                    repeat(count10-pair.size){Spacer(Modifier.weight(1f))}
                }}
                item{Chip("+ Nueva playlist"){newForSong=false;newOpen=true}}
                item{Heading("Colección");RowBar{
                    listOf("favorites" to "Favoritas","history" to "Historial","top" to "Más escuchadas","local" to "Locales","downloads" to "Descargas","queue" to "Cola","suggested" to "Recomendadas").forEach{(key,title)->Chip(title,key==kind){section=key}}
                }}
                if(kind=="local")item{Chip("Importar audio"){auxiliary("Importar")}}
                val filtered=rows.filter{libQuery.isBlank()|| (it.optString("title")+" "+it.optString("artist")).contains(libQuery,true)}
                if(kind=="downloads")items(list("jobs")){DownloadJob(it)}
                if(filtered.isEmpty()&&(kind!="downloads"||list("jobs").isEmpty()))item{Column(Modifier.fillMaxWidth().card(panel).padding(20.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                    Glyph(if(kind=="favorites")"heart" else "library",orange9,26)
                    Label(if(libQuery.isNotBlank())"Sin coincidencias" else if(kind=="favorites")"Guarda tus favoritas con el corazón" else "Todavía no hay canciones aquí",16,ink,2)
                    Chip("Explorar música"){page="Buscar"}
                }}
                items(filtered){Song(it,kind)}

            }
            item{Spacer(Modifier.height(12.dp))}
        }
    }
    @Composable private fun Artists(){
        val rows=list("artists")
        LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(12.dp)){
            item{Heading("Tus artistas")}
            items(rows.chunked(2)){pair->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                pair.forEach{artist->Column(Modifier.weight(1f).card(panel,9).clickable{send("artistName",artist.optString("name"))}.padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){
                    Box(Modifier.size(100.dp).clip(CircleShape).background(surface2),contentAlignment=Alignment.Center){
                        Glyph("user",accent,30);AsyncImage(artist.optString("image"),artist.optString("name"),Modifier.fillMaxSize(),ContentScale.Crop)
                    }
                    Label(artist.optString("name"),15,translate=false)
                }}
                if(pair.size==1)Spacer(Modifier.weight(1f))
            }}
        }
    }
    @Composable private fun Social(){Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(12.dp)){Label("Social",30);Label("No disponible por el momento.",14,dim,2)}}
    @Composable private fun StyledCover(t:JSONObject,mod:Modifier,design:String=style5){
        when(design){
            "vinyl"->BoxWithConstraints(mod,contentAlignment=Alignment.Center){
                val edge=minOf(maxWidth*.655f,maxHeight*.94f)
                val slide by animateFloatAsState(if(running)1f else 0f,tween(if(running)850 else 680,easing=FastOutSlowInEasing),label="Funda")
                var angle by remember{mutableFloatStateOf(0f)}
                LaunchedEffect(running,composeShown){
                    if(running&&composeShown){
                        var last=withFrameNanos{it}
                        while(true)withFrameNanos{now->angle=(angle+(now-last).coerceAtMost(100000000L)*.000000042f)%360f;last=now}
                    }
                }
                Box(Modifier.size(edge*.95f).graphicsLayer{translationX=edge.toPx()*.26f*slide;rotationZ=angle}.clip(CircleShape).background(Brush.sweepGradient(listOf(Color(0xff101013),Color(0xff47474c),Color.Black,Color(0xff343438),Color(0xff101013)))),contentAlignment=Alignment.Center){
                    Canvas(Modifier.matchParentSize()){
                        for(i in 0..30)drawCircle(Color.Black.copy(.52f),size.minDimension*(.20f+.0096f*i),style=Stroke(1.2.dp.toPx()))
                        drawCircle(Color.White.copy(.32f),size.minDimension*.496f,style=Stroke(1.dp.toPx()))
                    }
                    Cover(t,Modifier.fillMaxSize(.39f).clip(CircleShape))
                    Box(Modifier.size(9.dp).clip(CircleShape).background(Color.Black))
                }
                Box(Modifier.size(edge).graphicsLayer{translationX=-edge.toPx()*.26f*slide;shadowElevation=12.dp.toPx();shape=RoundedCornerShape(22.dp);clip=true}.background(Color(0xff212127))){
                    AnimatedContent(targetState=t.optString("image"),transitionSpec={fadeIn(tween(440)) togetherWith fadeOut(tween(320))},label="Funda del álbum"){url->
                        AsyncImage(url,null,Modifier.fillMaxSize(),ContentScale.Crop)
                    }
                }
            }
            "sakura","aurora"->Box(mod.background(Brush.linearGradient(listOf(accent,Color.White.copy(alpha=.2f),color5(style5)))).padding(6.dp)){
                Cover(t,Modifier.fillMaxSize().clip(RoundedCornerShape(if(style5=="sakura")44.dp else 24.dp)))
                if(style5=="sakura")Canvas(Modifier.matchParentSize()){
                    for(i in 0..4){
                        val a=i*1.256637
                        drawCircle(color5("sakura"),size.width*.028f,Offset(size.width*(.09f+.04f*cos(a).toFloat()),size.height*(.91f+.04f*sin(a).toFloat())))
                    }
                }
            }
            else->Cover(t,mod)
        }
    }
    @Composable private fun Player(t:JSONObject,id:String=style5){
        if(id in listOf("classic","vinyl","sleeve","clock")){Immersive8(t,id);return}
        if(id=="flow"){FlowPlayer(t);return}
        if(id=="wheel"){Wheel6(t);return}
        BoxWithConstraints(Modifier.fillMaxSize()){
            val wide=maxWidth>maxHeight
            val w=minOf(maxWidth,maxHeight*.46f,460.dp)
            val landscapeCoverSize=minOf(maxWidth*.37f,maxHeight*.78f)
            if(wide)Row(Modifier.fillMaxSize(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(18.dp)){
                Column(Modifier.weight(.42f),horizontalAlignment=Alignment.CenterHorizontally){
                    PlayerHead();StyledCover(t,Modifier.size(landscapeCoverSize).then(coverGestures()),id)
                }
                Column(Modifier.weight(.58f).verticalScroll(rememberScrollState())){Controls(t)}
            }else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),horizontalAlignment=Alignment.CenterHorizontally){
                PlayerHead()
                Spacer(Modifier.height(8.dp));StyledCover(t,Modifier.size(w).clip(RoundedCornerShape(26.dp)).then(coverGestures()),id)
                Spacer(Modifier.height(14.dp));Controls(t)
            }
        }
    }
    private fun coverGestures():Modifier=Modifier.pointerInput(Unit){
        var x=0f;var y=0f
        detectDragGestures(onDragStart={x=0f;y=0f},onDragEnd={
            if(abs(x)>abs(y)&&abs(x)>70.dp.toPx())send(if(x<0)"next" else "prev")
            else if(y< -65.dp.toPx())send("lyricsHint")
            else if(y>65.dp.toPx())backPerf()
        }){_,delta->x+=delta.x;y+=delta.y}
    }
    @Composable private fun PlayerHead(){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
            KeyButton("grab","Minimizar"){backPerf()}
            Tag("HIKIBI  /  AHORA")
            KeyButton("queue","Opciones"){menuOpen=true}
        }
    }
    @Composable private fun ActionTile(label:String,icon:String,fn:()->Unit){
        Column(Modifier.card(panel,7).clickable(onClick=fn).padding(vertical=9.dp,horizontal=4.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)){
            Glyph(icon,ink,20);Label(label,11,dim)
        }
    }
    @Composable private fun ActionButtons6(t:JSONObject){
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                listOf(Triple("Letras","lyrics","lyricsHint"),Triple("Video","video","fullAction"),Triple("Descarga","download","downloadAction")).forEach{(label,icon,action)->
                    Column(Modifier.weight(1f).card(panel,7).clickable{menuOpen=false;if(action=="downloadAction"&&t.optBoolean("saved"))removeId=t.optString("id") else send(action)}.padding(vertical=10.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(5.dp)){
                        if(action=="downloadAction"){val job=list("jobs").firstOrNull{it.optString("id")==t.optString("id")};if(!t.optBoolean("saved")&&job!=null&&job.optString("state") in listOf("running","queued","paused")){ProgressRing(job);Label(if(job.optString("state")=="paused")"Pausa" else if(job.optString("state")=="queued")"En cola" else if(job.optLong("total")>0)"%d%%".format((100*job.optLong("bytes")/job.optLong("total")).coerceIn(0L,100L)) else "Descargando",11,accent)}else{Glyph(if(t.optBoolean("saved"))"download" else icon,if(t.optBoolean("saved"))accent else ink,21);Label(if(t.optBoolean("saved"))"Descargada" else label,11,dim)}}else{Glyph(icon,ink,21);Label(label,12,dim)}
                    }
                }
            }
    }
    @Composable private fun Controls(t:JSONObject){
        Column(Modifier.fillMaxWidth()){
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f).clickable{send("artist")}){
                    Label(t.optString("title"),29,ink,2,translate=false);Label(t.optString("artist")+" ›",15,dim,2,translate=false)
                }
                Box(Modifier.size(40.dp).clickable{send("like")},contentAlignment=Alignment.Center){Glyph(if(t.optBoolean("liked"))"heartFilled" else "heart",if(t.optBoolean("liked"))accent else ink,23,if(t.optBoolean("liked"))"Quitar de favoritos" else "Favorito")}
            }
            if(style5=="studio")Chip("Ecualizador"){auxiliary("Audio")}
            Seek()
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                Box(Modifier.size(40.dp).clickable{send("shuffle")},contentAlignment=Alignment.Center){Glyph("shuffle",if(model.optBoolean("shuffle"))accent else ink,24,"Aleatorio")}
                KeyButton("prev","Anterior"){send("prev")}
                KeyButton(if(running)"pause" else "play","Reproducir o pausar",true,70){send("play")}
                KeyButton("next","Siguiente"){send("next")}
                Box(Modifier.size(40.dp).clickable{send("repeat")},contentAlignment=Alignment.Center){
                    Glyph("repeat",if(model.optInt("repeat")>0)accent else ink,24,"Repetir")
                    if(model.optInt("repeat")==2)Label("1",10,accent)
                }
            }
            Spacer(Modifier.height(12.dp))
            ActionButtons6(t)
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color=line)
            val next=model.optJSONObject("upcoming")
            if(next!=null){Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Tag("A CONTINUACIÓN");Spacer(Modifier.weight(1f));}
                Row(Modifier.fillMaxWidth().clickable{send("next")}.padding(vertical=5.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    Cover(next,Modifier.size(44.dp));Column(Modifier.weight(1f)){Label(next.optString("title"),14,translate=false);Label(next.optString("artist"),12,dim,translate=false)};Glyph("next",ink,22)
                }
            }
            Label(clean11(model.optString("status")),12,dim,2);Spacer(Modifier.height(14.dp))
        }
    }
    private fun collectionTitle(kind:String)=when(kind){
        "suggested"->"Recomendaciones";"history"->"Escuchadas recientemente";"top"->"Más escuchadas";"favorites"->"Favoritas";"downloads"->"Descargas";else->if(kind.startsWith("radio10:"))kind.substringAfter(":") else "Canciones"
    }
    @Composable private fun AuxHead(title:String,sub:String=""){
        Row(Modifier.fillMaxWidth().padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
            KeyButton("back","Volver"){backPerf()};Spacer(Modifier.width(6.dp));Column(Modifier.weight(1f)){Label(title,26);if(sub.isNotBlank())Label(sub,12,dim,2)}
        }
        HorizontalDivider(color=line)
    }
    @Composable private fun CollectionScreen(kind:String,title:String){
        AuxHead(title,list(kind).size.toString()+" canciones")
        LazyColumn(Modifier.fillMaxWidth().weightInColumnSafe(),verticalArrangement=Arrangement.spacedBy(4.dp)){
            if(kind=="downloads")items(list("jobs")){DownloadJob(it)}
            if(list(kind).isEmpty()&&(kind!="downloads"||list("jobs").isEmpty()))item{Label(if(kind=="suggested")"Buscando música para ti…" else "Todavía no hay canciones aquí.",14,dim,2)}
            items(list(kind)){Song(it,kind)}
            item{Spacer(Modifier.height(12.dp))}
        }
    }
    private fun Modifier.weightInColumnSafe()=fillMaxHeight()
    @Composable private fun StyleScreen(){
        AuxHead("Interfaz","Elige cómo quieres ver HiKibi.")
        val styles=listOf(Triple("classic","Clásica","Portadas y Hibi Audio"),Triple("ahorro","Ahorro","Diseño ligero"),Triple("comic","Cómic","Colores y viñetas"),Triple("flow","Flow","Portadas inmersivas"))
        LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(10.dp)){
            items(styles.chunked(2)){pair->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                pair.forEach{(key,title,desc)->
                    val swatch=when(key){"comic"->Color(0xFFFFD400);"deck"->Color(0xFFFFB32B);"classic"->Color.Gray;else->color5(key)}
                    Column(Modifier.weight(1f).heightIn(min=150.dp).card(panel,10).clickable{if(key!=skin)send("skin",key) else page="Ajustes"}.padding(12.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
                        Box(Modifier.size(42.dp).clip(shape).background(swatch),contentAlignment=Alignment.Center){Glyph("brand",Color.Black,27)}
                        Label(title,16);Label(desc,11,dim,2)
                        if(key==skin)Label("Actual",11,accent)
                    }
                }
            }}
        }
    }
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable private fun PlayerMenu(){
        ModalBottomSheet(onDismissRequest={menuOpen=false},containerColor=Color(0xff151517),sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)){
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal=18.dp,vertical=6.dp)){
                song?.let{Song(it,"",true)}
                song?.let{ActionButtons6(it)}
                RowBar{Chip("Aleatorio",model.optBoolean("shuffle")){send("shuffle")};Chip(if(model.optInt("repeat")==2)"Repetir una" else "Repetir",model.optInt("repeat")>0){send("repeat")}}
                Setting("Artista",song?.optString("artist").orEmpty(),"user"){menuOpen=false;send("artist")}
                Setting("Información de transmisión","Origen y formato de audio","audio"){menuOpen=false;info6=true}

                Toggle("Letras flotantes","Sobre otras aplicaciones",floatOn){enable6(it)}
                Setting("A continuación","Cola de reproducción","queue"){menuOpen=false;auxiliary("Cola")}
                Setting("Añadir a playlist","Guardar esta canción","add"){menuOpen=false;addOpen=true}
                Setting("Temporizador","Detener reproducción","timer"){menuOpen=false;auxiliary("Temporizador")}
                Setting("Hibi Audio","Ecualización y efectos","audio"){menuOpen=false;auxiliary("Audio")}
            }
        }
    }
    @Composable private fun AddDialog(){
        AlertDialog(onDismissRequest={addOpen=false},containerColor=panel,title={Label("Añadir a playlist",22)},text={
            Column(Modifier.heightIn(max=350.dp).verticalScroll(rememberScrollState())){
                list("lists").forEach{p->Setting(p.optString("name"),p.optInt("count").toString()+" canciones","library"){send("addToPlaylist",p.optString("id"));addOpen=false}}
                Setting("Nueva playlist","Crear una lista","add"){addOpen=false;newForSong=true;newOpen=true}
            }
        },confirmButton={TextButton(onClick={addOpen=false}){Label("Cerrar",14,accent)}})
    }
    @Composable private fun NewDialog(){
        var name by remember{mutableStateOf("")}
        AlertDialog(onDismissRequest={newOpen=false},containerColor=panel,title={Label("Nueva playlist",22)},text={OutlinedTextField(name,{name=it},singleLine=true,placeholder={Label("Nombre",14,dim)})},confirmButton={TextButton(onClick={if(name.isNotBlank()){send("newPlaylist",JSONArray().put(name).put(newForSong).toString());newOpen=false;newForSong=false}}){Label("Crear",14,accent)}},dismissButton={TextButton(onClick={newOpen=false}){Label("Cancelar",14,dim)}})
    }
    @Composable private fun ImportScreen(){
        AuxHead("Importar música","Trae tu música a HiKibi.")
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(top=14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
            Tag("01 / DESDE TU DISPOSITIVO")
            Setting("Seleccionar archivos","Archivos de audio","download"){send("importFiles")}
            Setting("Seleccionar carpeta","Importar canciones de una carpeta","folder"){send("importFolder")}
            Spacer(Modifier.height(8.dp));Tag("02 / DESDE OTRAS PLATAFORMAS")
            Setting("Importar playlist","Spotify, Deezer, YouTube Music y más","link"){send("playlistImport")}
            Label("Los enlaces públicos utilizan el importador existente de HiKibi.",12,dim,3)
        }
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
    @Composable private fun ClassicHero7(){
        val recent=list("history")
        val kind=if(recent.isEmpty())"suggested" else "history"
        val t=song?:list(kind).firstOrNull()
        val url=t?.optString("image").orEmpty()
        val h=if(nova.optBoolean("hero6",true))(androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp*.47f).coerceIn(302.dp,490.dp) else 68.dp
        Box(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=6.dp).height(h).clip(RoundedCornerShape(34.dp)).border(1.dp,Color.White.copy(.15f),RoundedCornerShape(34.dp))){
            if(h>70.dp){
                Box(Modifier.matchParentSize().background(Brush.linearGradient(listOf(Color(0xff743e30),Color(0xff231e2c),Color(0xff17161c)))).clickable{
                    if(t==null)send("mix8") else {
                        if(song==null)send("select",JSONArray().put(kind).put(t.optString("id")).toString())
                        player()
                    }
                }){
                    AnimatedContent(targetState=url,transitionSpec={fadeIn(tween(550)) togetherWith fadeOut(tween(480))},label="Portada"){src->
                        AsyncImage(src,null,Modifier.fillMaxSize(),ContentScale.Crop)
                    }
                    Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to Color.Black.copy(.62f),.28f to Color.Transparent,.42f to Color.Black.copy(.17f),.66f to Color.Black.copy(.64f),1f to Color(0xff16151a))))
                }
                Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal=20.dp,vertical=15.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                        Tag(if(song==null)"PARA DESCUBRIR" else if(running)"AHORA SUENA" else "CONTINUAR",orange9)
                        Label(t?.optString("title")?:"Descubre tu música",29,Color.White,2,translate=false)
                        if(t!=null)Label(t.optString("artist"),14,Color.White.copy(.93f),translate=false)
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.clip(CircleShape).background(orange9).clickable{send("mix8")}.padding(horizontal=15.dp,vertical=11.dp),verticalAlignment=Alignment.CenterVertically){
                            Glyph("shuffle",Color.Black,18);Label("  Mix aleatorio",14,Color.Black)
                        }
                    }
                    Box(Modifier.size(58.dp).clip(CircleShape).background(Color.White).clickable{
                        if(song!=null)send("play") else if(t!=null)send("select",JSONArray().put(kind).put(t.optString("id")).toString()) else send("mix8")
                    },contentAlignment=Alignment.Center){Glyph(if(running)"pause" else "play",Color.Black,27,"Reproducir o pausar")}
                }
            }
            Row(Modifier.fillMaxWidth().padding(14.dp),verticalAlignment=Alignment.CenterVertically){
                Row(Modifier.clip(CircleShape).background(Color.Black.copy(.46f)).padding(horizontal=12.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
                    Glyph("brand",orange9,24,"HiKibi");Spacer(Modifier.width(6.dp));Label("HiKibi",16,Color.White)
                }
                Spacer(Modifier.weight(1f))
                KeyButton("download","Descargas"){openCollection("downloads")}
                KeyButton("user","Perfil"){page="Perfil y actividad"}
            }
        }
    }
    private val players8=listOf("classic","vinyl","sleeve","wheel","clock","ahorro")
    var gallery8 by mutableStateOf(false)
    private var editing8 by mutableStateOf(false)
    private var corners8 by mutableIntStateOf(0)
    private var blur8 by mutableIntStateOf(32)
    private var words8 by mutableStateOf(true)
    private var font8 by mutableIntStateOf(17)
    private fun openGallery8(){
        if(gallery8||page!="Reproductor")return
        corners8=nova.optInt("corner8",0);blur8=nova.optInt("blur8",32)
        words8=nova.optBoolean("inline6",true);font8=nova.optInt("font8",17)
        editing8=false;gallery8=true
        if(nova.optBoolean("haptic",true))layer.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
    }
    private fun closeGallery8(){if(editing8)editing8=false else gallery8=false}
    @Composable private fun Stage8(t:JSONObject){
        val zoom by animateFloatAsState(if(gallery8).82f else 1f,tween(310),label="Escala")
        Box(Modifier.fillMaxSize()){
            Box(Modifier.fillMaxSize().graphicsLayer{scaleX=zoom;scaleY=zoom;alpha=((zoom-.82f)/.18f).coerceIn(0f,1f)}
                .pointerInput(Unit){
                    awaitEachGesture{
                        val down=awaitFirstDown(requireUnconsumed=false)
                        val start=down.position
                        val pressed=withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis){
                            var still=true
                            while(still){
                                val e=awaitPointerEvent(PointerEventPass.Initial)
                                still=e.changes.size==1&&e.changes[0].pressed&&(e.changes[0].position-start).getDistance()<viewConfiguration.touchSlop
                            }
                            false
                        }
                        if(pressed==null){
                            openGallery8()
                            do{val e=awaitPointerEvent(PointerEventPass.Initial);e.changes.forEach{it.consume()}}while(e.changes.any{it.pressed})
                        }
                    }
                }){
                Player(t)

            }
            androidx.compose.animation.AnimatedVisibility(visible=gallery8,enter=fadeIn(tween(270))+scaleIn(initialScale=1.11f,animationSpec=tween(320)),exit=fadeOut(tween(190))+scaleOut(targetScale=1.09f)){
                Gallery8(t)
            }
        }
    }
    @Composable private fun Gallery8(t:JSONObject){
        val pager=rememberPagerState(initialPage=players8.indexOf(style5).coerceAtLeast(0),pageCount={players8.size})
        val selected=players8[pager.currentPage]
        fun apply9(selected:String){
                                send("player8",JSONObject().put("playerSkin",selected).put("corner8",corners8).put("blur8",blur8).put("inline6",words8).put("font8",font8).toString())
                                editing8=false;gallery8=false
        }
        val scope=rememberCoroutineScope()
        BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)){
            val fullW=maxWidth;val fullH=maxHeight
            val wide=fullW>fullH
            Column(Modifier.fillMaxSize(),horizontalAlignment=Alignment.CenterHorizontally){
                Box(Modifier.fillMaxWidth().height(52.dp)){
                    Box(Modifier.align(Alignment.CenterStart).padding(start=10.dp)){KeyButton("back","Atrás"){closeGallery8()}}
                    Column(Modifier.align(Alignment.Center),horizontalAlignment=Alignment.CenterHorizontally){
                        Label(if(editing8)"Editar" else "Toca para aplicar",17,Color.White)
                        Label(names5[selected].orEmpty(),12,Color.LightGray)
                    }
                }
                HorizontalPager(state=pager,modifier=Modifier.fillMaxWidth().weight(1f),contentPadding=PaddingValues(horizontal=fullW*.086f),pageSpacing=12.dp,userScrollEnabled=!editing8){i->
                    val id=players8[i]
                    BoxWithConstraints(Modifier.fillMaxSize().graphicsLayer{
                        val distance=abs(pager.currentPage-i+pager.currentPageOffsetFraction).coerceIn(0f,1f)
                        scaleY=1f-.07f*distance;alpha=1f-.52f*distance
                    }.clip(RoundedCornerShape(30.dp)).background(Color(0xff161618))){
                        val density=LocalDensity.current
                        val ratio=minOf(maxWidth/fullW,maxHeight/fullH).coerceIn(.22f,1f)
                        CompositionLocalProvider(LocalDensity provides Density(density.density*ratio,density.fontScale)){
                            Player(t,id)
                        }
                        Box(Modifier.matchParentSize().clickable{apply9(id)})
                    }
                }
                Row(Modifier.height(26.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    players8.indices.forEach{i->Box(Modifier.size(if(i==pager.currentPage)7.dp else 5.dp).background(if(i==pager.currentPage)Color.White else Color.DarkGray,CircleShape).clickable{scope.launch{pager.animateScrollToPage(i)}})}
                }
                if(editing8){
                    Column(Modifier.heightIn(max=fullH*.32f).verticalScroll(rememberScrollState()).padding(horizontal=22.dp)){
                        AudioSlider("Desenfoque",blur8.toFloat(),0f..48f,{it.roundToInt().toString()+" dp"}){blur8=it.roundToInt()}
                        AudioSlider("Esquinas",corners8.toFloat(),0f..42f,{it.roundToInt().toString()+" dp"}){corners8=it.roundToInt()}
                        Toggle("Letra en pantalla","Durante la reproducción",words8){words8=it}
                        if(words8)AudioSlider("Letra",font8.toFloat(),13f..29f,{it.roundToInt().toString()+" sp"}){font8=it.roundToInt()}
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=if(wide)3.dp else 12.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    for(action in listOf(if(editing8)"Volver" else "Editar","Establecer")){
                        Box(Modifier.weight(1f).height(48.dp).clip(CircleShape).background(Color(0xff222225)).clickable{
                            if(action=="Establecer"){
                                apply9(selected)
                            }else editing8=!editing8
                        },contentAlignment=Alignment.Center){Label(action,14,Color.White)}
                    }
                }
            }
        }
    }
    private val radius8 get()=(if(gallery8)corners8 else nova.optInt("corner8",0)).dp
    private val shade8 get()=(if(gallery8)blur8 else nova.optInt("blur8",32)).dp
    private val showWords8 get()=if(gallery8)words8 else nova.optBoolean("inline6",true)
    private val text8 get()=if(gallery8)font8 else nova.optInt("font8",17)
    @Composable private fun Backdrop8(t:JSONObject){
        val image=t.optString("image")
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(artTone,Color(0xff191820))))){
            AnimatedContent(targetState=image,transitionSpec={fadeIn(tween(550)) togetherWith fadeOut(tween(480))},label="Ambiente"){src->
                AsyncImage(src,null,Modifier.fillMaxSize().then(if(shade8>0.dp)Modifier.blur(shade8) else Modifier),ContentScale.Crop)
            }
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Black.copy(.27f),Color.Black.copy(.55f),Color.Black.copy(.8f)))))
        }
    }
    @Composable private fun Transport8(vertical:Boolean=false){
        val content:@Composable ()->Unit={
            for((id,action,name) in listOf(Triple("prev","prev","Anterior"),Triple(if(running)"pause" else "play","play","Reproducir o pausar"),Triple("next","next","Siguiente"))){
                val pressed=remember{androidx.compose.foundation.interaction.MutableInteractionSource()}
                val held by pressed.collectIsPressedAsState()
                val scale by animateFloatAsState(if(held).8f else 1f,spring(stiffness=550f),label="Pulsación")
                Box(Modifier.size(if(vertical)46.dp else if(action=="play")68.dp else 52.dp).graphicsLayer{scaleX=scale;scaleY=scale}.clip(CircleShape).background(if(action=="play")Color.White else Color.White.copy(.10f)).clickable(interactionSource=pressed,indication=null){send(action)},contentAlignment=Alignment.Center){
                    AnimatedContent(targetState=id,transitionSpec={fadeIn()+scaleIn(initialScale=.78f) togetherWith fadeOut()},label="Control"){icon->Glyph(icon,if(action=="play")Color.Black else Color.White,if(vertical)24 else if(action=="play")36 else 29,name)}
                }
            }
        }
        if(vertical)Column(verticalArrangement=Arrangement.spacedBy(8.dp)){content()} else Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically){content()}
    }
    @Composable private fun Words8(){
        if(showWords8)Box(Modifier.fillMaxWidth().heightIn(min=46.dp).clip(RoundedCornerShape(20.dp)).background(Color.White.copy(.095f)).clickable{send("lyricsHint")}.padding(horizontal=14.dp,vertical=7.dp),contentAlignment=Alignment.CenterStart){
            AnimatedContent(targetState=line6,transitionSpec={(slideInVertically(tween(320)){it}+fadeIn(tween(320))) togetherWith (slideOutVertically(tween(270)){-it}+fadeOut(tween(230)))},label="Estrofa"){l->
                Label(l.ifBlank{"Ver letra  ›"},text8,Color.White,2,translate=false)
            }
        }
    }
    @Composable private fun Track8(t:JSONObject){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f).clickable{send("artist")}){
                Label(t.optString("title"),23,Color.White,2,translate=false)
                Label(t.optString("artist"),13,Color.White.copy(.78f),translate=false)
            }
            KeyButton(if(t.optBoolean("liked"))"heartFilled" else "heart","Favorita"){send("like")}
            Box(Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(.14f)).clickable{menuOpen=true},contentAlignment=Alignment.Center){Canvas(Modifier.size(16.dp)){drawLine(Color.White,Offset(size.width*.15f,size.height*.36f),Offset(center.x,size.height*.66f),2.dp.toPx());drawLine(Color.White,Offset(center.x,size.height*.66f),Offset(size.width*.85f,size.height*.36f),2.dp.toPx())}}
        }
    }
    @Composable private fun Immersive8(t:JSONObject,id:String){
        BoxWithConstraints(Modifier.fillMaxSize().clip(RoundedCornerShape(radius8)).background(Color.Black)){
            val h=maxHeight;val w=maxWidth
            Backdrop8(t)
            if((w>h||w>=720.dp||h<490.dp)&&id!="clock"){
                Row(Modifier.fillMaxSize().padding(16.dp),horizontalArrangement=Arrangement.spacedBy(18.dp),verticalAlignment=Alignment.CenterVertically){
                    Box(Modifier.weight(1f).aspectRatio(1f).then(coverGestures())){StyledCover(t,Modifier.fillMaxSize(),id)}
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())){Track8(t);Seek();Transport8();Words8()}
                }
            }else if(id=="clock"){
                val tone=androidx.compose.ui.graphics.lerp(artTone,Color.Black,.48f)
                Column(Modifier.fillMaxSize().background(tone).then(if(h<450.dp)Modifier.verticalScroll(rememberScrollState()) else Modifier).padding(22.dp).then(coverGestures())){
                    Track8(t);Spacer(Modifier.weight(1f))
                    fun stamp(ms:Int)="%d:%02d".format(ms/60000,ms/1000%60)
                    var instant by remember{mutableLongStateOf(System.currentTimeMillis())}
                    LaunchedEffect(Unit){while(true){instant=System.currentTimeMillis();kotlinx.coroutines.delay(60000L-instant%60000L)}}
                    Label(android.text.format.DateFormat.getTimeFormat(androidx.compose.ui.platform.LocalContext.current).format(java.util.Date(instant)),if(h<480.dp)32 else 58,Color.White)
                    HorizontalDivider(color=Color.White.copy(.52f))
                    Label(stamp(clock.intValue)+"   /   "+stamp(length.intValue),24,Color.White.copy(.72f))
                    Spacer(Modifier.weight(1f));Words8();Transport8()
                }
            }else{
                val disc=id=="vinyl";val sleeve=id=="sleeve"
                val height=if(disc)minOf(w*.78f,h*.49f) else if(sleeve)h*.414f else h*.635f
                Box(Modifier.fillMaxWidth().height(height).then(coverGestures()).graphicsLayer{compositingStrategy=androidx.compose.ui.graphics.CompositingStrategy.Offscreen}.drawWithContent{
                    drawContent()
                    if(!disc&&!sleeve)drawRect(Brush.verticalGradient(0f to Color.Black,.7f to Color.Black,1f to Color.Transparent),blendMode=androidx.compose.ui.graphics.BlendMode.DstIn)
                }){
                    if(disc){
                        StyledCover(t,Modifier.fillMaxSize().align(Alignment.Center),"vinyl")
                    }else{
                        Box(Modifier.matchParentSize().clip(RoundedCornerShape(bottomEnd=if(sleeve)170.dp else radius8))){
                            AnimatedContent(targetState=t.optString("image"),transitionSpec={fadeIn(tween(520)) togetherWith fadeOut(tween(380))},label="Arte"){url->
                                AsyncImage(url,null,Modifier.fillMaxSize(),ContentScale.Crop)
                            }
                            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Black.copy(.12f),Color.Transparent,Color.Transparent,Color.Transparent,Color.Black.copy(.24f),Color.Black.copy(if(sleeve).35f else .77f)))))
                        }
                    }
                }
                if(sleeve)Box(Modifier.fillMaxWidth().offset(y=h*.416f).padding(horizontal=24.dp)){Bands10()}
                Column(Modifier.fillMaxWidth().align(Alignment.BottomCenter).height(if(disc||sleeve)h*.5f else h*.48f).padding(horizontal=22.dp,vertical=10.dp),verticalArrangement=Arrangement.SpaceBetween){
                    Track8(t)
                    if(disc||sleeve){
                        Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically){
                            Column(Modifier.weight(1f).padding(end=14.dp)){Words8();Seek()};Transport8(true)
                        }
                    }else{
                        Seek()
                        Box(Modifier.weight(1f),contentAlignment=Alignment.Center){Transport8()}
                        Words8()
                    }
                }
            }
        }
    }
    @Composable private fun Diagram7(kind:String,on:Boolean,level:Float=.6f,mod:Modifier=Modifier.fillMaxWidth().height(116.dp)){
        val phase=if(on){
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
                            item{Column(Modifier.padding(start=8.dp,bottom=10.dp)){Label("Hibi",32,orange9);Label("Audio",46)}}
                            for((name,kind) in listOf("Ecualizador" to "EQ","Efectos de audio" to "3D","Calidad de audio" to "Velocidad","Transición" to "Transición")){
                                item{Box(Modifier.fillMaxWidth().card(panel,16).clickable{if(name=="Calidad de audio")send("settingsItem",name) else lab7=name}.padding(12.dp)){
                                    Box(Modifier.align(Alignment.CenterEnd)){Diagram7(kind,true,.6f,Modifier.width(122.dp).height(90.dp))}
                                    Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(.62f)){
                                        Tag("HIKIBI   /   AUDIO",dim);Label(name,20,ink,2)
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
            Toggle("Letras flotantes","Toca la letra para ver controles, la portada para plegar o arrastra para mover.",floatOn){enable6(it)}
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
        Row(Modifier.fillMaxWidth().padding(vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
            if(state=="failed")Glyph("download",dim,24) else ProgressRing(job)
            Column(Modifier.weight(1f)){Label(job.optString("title"),14,translate=false);Label(when(state){"paused"->"En pausa";"failed"->"Error";"queued"->"En cola";else->if(total>0)"Descargando · "+(job.optLong("bytes")*100/total).coerceIn(0,100).toString()+"%" else "Descargando"},12,dim);if(state=="running"&&job.optString("rate").isNotEmpty())Label(job.optString("rate"),11,accent,2)}
            if(state=="failed")KeyButton("download","Reintentar"){send("retryDownload",job.optString("id"))}
            if(state in listOf("queued","running","paused"))KeyButton(if(state=="paused")"play" else "pause",if(state=="paused")"Reanudar" else "Pausar"){send(if(state=="paused")"resumeDownload" else "pauseDownload",job.optString("id"))}
        };if(!classic7)HorizontalDivider(color=line)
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
    private var times6=listOf<Pair<Int,String>>()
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
    @Composable private fun MoodGrid(genres:Boolean=false){
        val moods=if(genres)listOf("Africana","Árabe","Bachata","Blues","Bollywood","Brasileña","Clásica","Country","Dance","Electrónica","Latina","Rock") else listOf("Para entrenar","Concentración","Fiesta","Románticas","Viaje","Relajación","Salsa","En vivo","Anime","Para dormir")
        val colors=listOf(0xFF793455,0xFF254565,0xFF764219,0xFF503E75,0xFF175348)
        val columns=when(androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp){in 0..319->1;in 320..599->2;in 600..839->3;else->4}
        Column(verticalArrangement=Arrangement.spacedBy(9.dp)){
            Heading(if(genres)"Géneros" else "Para cada momento")
            moods.chunked(columns).forEachIndexed{i,pair->
                Row(horizontalArrangement=Arrangement.spacedBy(9.dp)){
                    pair.forEachIndexed{j,m->
                        val idx=i*columns+j
                        val tone=Color(colors[(idx+(if(genres)2 else 0))%5])
                        Box(Modifier.weight(1f).height(96.dp).clip(shape).background(Brush.linearGradient(listOf(tone,androidx.compose.ui.graphics.lerp(tone,Color.Black,.58f)))).clickable{
                            query=if(m=="Anime")"Anime openings" else "Música "+m;send("find",query)
                        }){
                            Canvas(Modifier.matchParentSize()){
                                val c=Offset(size.width*.86f,size.height*.2f)
                                val radius=size.height*.57f
                                for(n in 0..9){
                                    val a=n*.37f+idx
                                    val point=c+Offset(kotlin.math.cos(a),kotlin.math.sin(a))*n.toFloat()*2.dp.toPx()
                                    drawCircle(Color.White.copy(.25f),radius*(1f-n*.07f),point,style=Stroke(1.dp.toPx()))
                                }
                                drawCircle(Color.White.copy(.5f),4.dp.toPx(),c)
                            }
                            Box(Modifier.align(Alignment.BottomStart).padding(12.dp)){Label(m,15,Color.White,2)}
                        }
                    }
                }
            }
        }
    }
    @Composable private fun LabelBox6(m:String){
        Box(Modifier.fillMaxSize().padding(start=10.dp,end=33.dp),contentAlignment=Alignment.CenterStart){Label(m,14,Color.White,2)}
    }
    @Composable private fun FlowPlayer(t:JSONObject){
        val image=t.optString("image")
        BoxWithConstraints(Modifier.fillMaxSize()){
            val wide=maxWidth>maxHeight
            val h=maxHeight
            AsyncImage(image,null,Modifier.matchParentSize().blur(shade8),ContentScale.Crop)
            Box(Modifier.matchParentSize().background(Color.Black.copy(.57f)))
            if(wide){
                Row(Modifier.fillMaxSize(),verticalAlignment=Alignment.CenterVertically){
                    Column(Modifier.weight(1f).padding(10.dp)){PlayerHead();Cover(t,Modifier.fillMaxWidth().heightIn(max=h*.78f).then(coverGestures()))}
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(10.dp)){FlowControls(t)}
                }
            }else{
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())){
                    Box(Modifier.fillMaxWidth().height(h*.52f).clip(RoundedCornerShape(nova.optInt("round6",24).dp)).then(coverGestures())){
                        AsyncImage(image,null,Modifier.matchParentSize(),ContentScale.Crop)
                        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Black.copy(.5f),Color.Transparent,Color.Transparent,Color.Black.copy(.76f)))))
                        PlayerHead()
                        Column(Modifier.align(Alignment.BottomStart).padding(14.dp)){
                            Label(t.optString("title"),25,Color.White,2,translate=false)
                            Label(t.optString("artist"),15,Color.White,translate=false)
                        }
                    }
                    Column(Modifier.padding(horizontal=14.dp,vertical=8.dp)){FlowControls(t)}
                }
            }
        }
    }
    @Composable private fun FlowControls(t:JSONObject){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            KeyButton(if(t.optBoolean("liked"))"heartFilled" else "heart","Favorito"){send("like")}
            Spacer(Modifier.weight(1f));Chip("Audio"){info6=true};Spacer(Modifier.width(4.dp))
            KeyButton("shuffle","Aleatorio",model.optBoolean("shuffle")){send("shuffle")}
            KeyButton("repeat","Repetir",model.optInt("repeat")>0){send("repeat")}
        }
        Seek()
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically){
            KeyButton("prev","Anterior",false,62){send("prev")}
            KeyButton(if(running)"pause" else "play","Reproducir o pausar",false,72){send("play")}
            KeyButton("next","Siguiente",false,62){send("next")}
        }
        if(showWords8)Box(Modifier.fillMaxWidth().clip(shape).background(Color.White.copy(.09f)).clickable{send("lyricsHint")}.padding(14.dp)){
            Label(line6.ifBlank{"Ver letra completa  ›"},16,Color.White,2,translate=false)
        }
        Spacer(Modifier.height(10.dp))
        ActionButtons6(t)
        RowBar{Chip("Cola"){auxiliary("Cola")};Chip("Hibi Audio"){auxiliary("Audio")}}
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
    @Composable private fun Wheel6(t:JSONObject){
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),horizontalAlignment=Alignment.CenterHorizontally){
            PlayerHead()
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(38.dp)).background(Color(0xFFEAE9E5)).padding(18.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(14.dp)){
                Row(Modifier.fillMaxWidth().clip(shape).background(Color.White).padding(14.dp).then(coverGestures()),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    Cover(t,Modifier.size(82.dp))
                    Column(Modifier.weight(1f)){Label(t.optString("title"),17,Color.Black,3,translate=false);Label(t.optString("artist"),12,Color.DarkGray,2,translate=false)}
                }
                Box(Modifier.widthIn(max=355.dp).fillMaxWidth().aspectRatio(1f).clip(CircleShape).background(Color.White),contentAlignment=Alignment.Center){
                    Box(Modifier.align(Alignment.TopCenter).padding(top=20.dp).clickable{send("fullAction")}){Label("VIDEO",14,Color.DarkGray)}
                    Box(Modifier.align(Alignment.CenterStart).padding(16.dp).clickable{send("prev")}){Glyph("prev",Color.DarkGray,32,"Anterior")}
                    Box(Modifier.align(Alignment.CenterEnd).padding(16.dp).clickable{send("next")}){Glyph("next",Color.DarkGray,32,"Siguiente")}
                    Box(Modifier.align(Alignment.BottomCenter).padding(18.dp).clickable{send("play")}){Glyph(if(running)"pause" else "play",Color.DarkGray,30,"Reproducir o pausar")}
                    Box(Modifier.fillMaxSize(.43f).clip(CircleShape).background(Color(0xFFEAE9E5)).clickable{menuOpen=true},contentAlignment=Alignment.Center){Glyph("more",Color.DarkGray,28,"Opciones")}
                }
            }
            Seek();ActionButtons6(t)
        }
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
            if(style5=="studio"||nova.optBoolean("wave")){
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
                    Box(Modifier.fillMaxHeight().fillMaxWidth((value/end).coerceIn(0f,1f)).background(Color.White,CircleShape))
                }},
                onValueChangeFinished={if(pending>=0)send("seek",pending.toInt().toString());pending=-1f})
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                Label(time(value.toInt()),12,ink,1,true);Label(time(end),12,ink,1,true)
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
