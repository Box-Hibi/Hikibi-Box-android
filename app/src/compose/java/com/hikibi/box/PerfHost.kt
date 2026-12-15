package com.hikibi.box

import android.webkit.WebView
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Brush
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
    private val deck get()=model.optString("style")=="deck"
    private val comic get()=model.optString("style")=="comic"
    private val light get()=model.optString("theme")=="light"
    private val look get()=model.optJSONObject("look")
    private fun colorOf(hex:String?,fallback:Color)=runCatching{Color(android.graphics.Color.parseColor(hex?:""))}.getOrDefault(fallback)
    private fun pop(i:Int,default:Color)=colorOf(look?.optJSONArray("c")?.optString(i),default)
    private val accent get()=when{
        comic->pop(0,Color(0xFFFFD400))
        deck->colorOf(model.optString("deckColor"),if(light)Color(0xFF994600) else Color(0xFFFFB32B))
        light->Color(0xFFCF5400)
        else->Color.White
    }
    private val panel get()=when{
        comic->if(light)Color.White else Color(0xFF2D2778)
        deck->if(light)Color(0xFFFFF9ED) else Color(0xFF28231F)
        else->if(light)Color(0xFFF4F2F0) else Color(0xFF1A1A1A)
    }
    private val ink get()=if(light) Color(0xFF181510) else if(deck) Color(0xFFF6EEDF) else Color.White
    private val dark get()=when{
        comic->if(light)Color(0xFFFFF6D6) else Color(0xFF1B1745)
        deck->if(light)Color(0xFFEFE7D6) else Color(0xFF12100E)
        else->if(light)Color.White else Color.Black
    }
    private val dim get()=if(light)Color(0xFF655E56) else if(comic)Color(0xFFCFC8F5) else Color(0xFFBEB7B0)
    private val shape get()=RoundedCornerShape(if(deck)15.dp else if(comic)16.dp else 26.dp)
    private val contrast get()=if(accent.luminance()>.33f)Color.Black else Color.White
    private val edge get()=(look?.optInt("bw",3)?:3).coerceIn(2,6).dp
    private val lift get()=(look?.optInt("sh",4)?:4).coerceIn(0,10).dp
    private fun Modifier.card(bg:Color,round:Int=16):Modifier {
        val r=RoundedCornerShape(round.dp)
        val base=if(comic)padding(end=lift,bottom=lift).drawBehind{
            drawRoundRect(Color.Black,Offset(lift.toPx(),lift.toPx()),size,androidx.compose.ui.geometry.CornerRadius(round.dp.toPx()))
        }.border(edge,Color.Black,r) else if(deck)border(1.dp,ink.copy(alpha=.14f),r) else this
        return base.clip(r).background(bg)
    }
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
            page=next.optString("route","Inicio")
            if(page=="Reproductor")origin="Inicio"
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
        val headline=comic&&size>=19
        Text(if(headline)s.uppercase() else s,color=if(headline)accent else color,fontSize=size.sp,
            fontWeight=if(headline)FontWeight.Black else if(size>=16||comic)FontWeight.Bold else FontWeight.Medium,
            fontStyle=if(headline&&look?.optInt("font")!=1)FontStyle.Italic else FontStyle.Normal,
            style=androidx.compose.ui.text.TextStyle(shadow=if(headline)Shadow(Color.Black,Offset(3f,4f),1f) else null),
            fontFamily=when{headline&&look?.optInt("font")==2->FontFamily.Cursive;mono&&deck->FontFamily.Monospace;else->FontFamily.SansSerif},
            maxLines=lines,overflow=TextOverflow.Ellipsis)
    }
    @Composable private fun Chip(s:String,selected:Boolean=false,onClick:()->Unit){
        Box(Modifier.card(if(selected)accent else panel,if(deck||comic)14 else 28).clickable(onClick=onClick)
            .heightIn(min=44.dp).padding(horizontal=14.dp,vertical=9.dp),contentAlignment=Alignment.Center){
            Label(s,14,if(selected)contrast else ink)
        }
    }
    @Composable private fun RowBar(content:@Composable RowScope.()->Unit){
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically,content=content)
    }
    @Composable private fun Cover(item:JSONObject,mod:Modifier){
        Box(mod.aspectRatio(1f).clip(RoundedCornerShape(12.dp)).background(panel),contentAlignment=Alignment.Center){
            Label("♫",28,accent)
            AsyncImage(item.optString("image"),null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
        }
    }
    @Composable private fun Song(item:JSONObject,kind:String,mini:Boolean=false) {
        Row(Modifier.fillMaxWidth().clip(shape).background(if(mini)panel else Color.Transparent)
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
                KeyButton(if(running)"pause" else "play","Pausa o reproducción",true){send("play")}
                KeyButton("next","Siguiente"){send("next")}
            } else Glyph(if(item.optBoolean("liked"))"heart" else "play",accent,19)
        }
    }
    @Composable private fun Glyph(id:String,tint:Color,dp:Int=24,desc:String?=null) {
        val res=when(id){
            "home" -> if(deck) R.drawable.c2_deck_home else R.drawable.c2_classic_home
"search" -> if(deck) R.drawable.c2_deck_search else R.drawable.c2_classic_search
"library" -> if(deck) R.drawable.c2_deck_library else R.drawable.c2_classic_library
"user" -> if(deck) R.drawable.c2_deck_user else R.drawable.c2_classic_user
"lyrics" -> if(deck) R.drawable.c2_deck_lyrics else R.drawable.c2_classic_lyrics
"settings" -> if(deck) R.drawable.c2_deck_settings else R.drawable.c2_classic_settings
"heart" -> if(deck) R.drawable.c2_deck_heart else R.drawable.c2_classic_heart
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
    @Composable private fun KeyButton(id:String,label:String,selected:Boolean=false,sz:Int=44,fn:()->Unit){
        Box(Modifier.size(sz.dp).card(if(selected)accent else panel,if(deck)14 else 42).clickable(onClick=fn),contentAlignment=Alignment.Center){
            Glyph(id,if(selected)contrast else ink,if(sz>50)30 else 22,label)
        }
    }
    @Composable private fun Navigation(){
        Row(Modifier.fillMaxWidth().card(if(deck||comic)panel else dark,if(deck)21 else 35)
            .border(1.dp,ink.copy(alpha=.15f),RoundedCornerShape(if(deck)21.dp else 35.dp)).padding(5.dp),
            verticalAlignment=Alignment.CenterVertically){
            listOf("Inicio" to "home","Buscar" to "search","Biblioteca" to "library","Artistas" to "user","Social" to "lyrics","Ajustes" to "settings").forEach{(tab,id)->
                val sel=page==tab
                val tint=if(sel) {if(deck)accent else contrast} else dim
                val bg by animateColorAsState(if(sel){if(deck)accent.copy(alpha=.12f) else accent}else Color.Transparent,animationSpec=tween(140),label="tab")
                Column(Modifier.weight(1f).height(if(deck)57.dp else 47.dp).clip(if(deck)shape else CircleShape).background(bg).clickable{
                    when(tab){
                        "Artistas"->send("artists")
                        "Social"->send("social")
                        else->page=tab
                    }
                },verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){
                    Glyph(id,tint,if(deck)21 else 24,tab)
                    Label(if(deck)tab.uppercase() else tab,8,tint,1,deck)
                }
            }
        }
    }
    @Composable private fun PerfApp(){
        BackHandler{backPerf()}
        MaterialTheme(colorScheme=if(light)lightColorScheme(primary=accent,background=dark,surface=panel,onSurface=ink)
            else darkColorScheme(primary=accent,background=dark,surface=panel,onSurface=ink)){
            Column(Modifier.fillMaxSize().background(dark).drawWithCache{
                val dots=Path()
                if(comic&&look?.optBoolean("dots",true)!=false){
                    val step=15.dp.toPx()
                    var y=0f
                    while(y<size.height){
                        var x=0f
                        while(x<size.width){
                            dots.addOval(androidx.compose.ui.geometry.Rect(Offset(x,y),1.3.dp.toPx()))
                            x+=step
                        }
                        y+=step
                    }
                }
                onDrawBehind{if(comic)drawPath(dots,ink.copy(alpha=.085f))}
            }.windowInsetsPadding(WindowInsets.safeDrawing).imePadding().padding(horizontal=14.dp)){
                if(page=="Reproductor"){
                    val t=song
                    if(t==null){
                        Label(model.optString("status").ifBlank{"Elige una canción"},18,dim)
                        Chip("Volver"){backPerf()}
                    }else Player(t)
                }else{
                    if(androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp>440)
                    Row(Modifier.fillMaxWidth().padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        Glyph("brand",if(deck||comic)accent else ink,40,"HiKibi")
                        if(deck)Label("HIKIBI",21)
                        Spacer(Modifier.weight(1f))
                        KeyButton("bell","Notificaciones"){send("bell")}
                        KeyButton("user","Perfil"){send("account")}
                    }
                    if(!model.optBoolean("online",true))Label("Sin conexión · Solo música guardada",13,dim)
                    val saved=androidx.compose.runtime.saveable.rememberSaveableStateHolder()
                    Box(Modifier.weight(1f)){
                        saved.SaveableStateProvider(page){
                            if(page=="Ajustes")Preferences() else Browse()
                        }
                    }
                    song?.let{Song(it,"",true);Spacer(Modifier.height(6.dp))}
                    Navigation()
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
    @Composable private fun Preferences(){
        LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(12.dp)){
            item{Label("Configuración",30)}
            item{Label(model.optString("name"),18);Label("HiKibi · Adaptativa",13,dim)}
            item{Label("Modo de interfaz",21)}
            item{Label("Ahorro · Kotlin nativo",15,accent);Label("Animaciones ligeras y mismas funciones",13,dim,2)}
            item{Chip("Cambiar a modo Normal"){send("web")}}
            item{Label("Estilo visual",21)}
            items(listOf("classic" to "Clásica","comic" to "Edición Cómic","deck" to "HiKibi Deck")){(key,title)->
                val active=key==model.optString("style")
                Row(Modifier.fillMaxWidth().card(panel).clickable{send("skin",key)}.padding(16.dp),verticalAlignment=Alignment.CenterVertically){
                    Box(Modifier.size(34.dp).clip(shape).background(when(key){"classic"->Color.Black;"comic"->Color(0xFFFFD400);else->Color(0xFFFFB32B)}),contentAlignment=Alignment.Center){
                        Glyph("brand",if(key=="classic")Color.White else Color.Black,26)
                    }
                    Spacer(Modifier.width(12.dp));Label(title,17)
                    Spacer(Modifier.weight(1f));if(active)Label("✓",18,accent)
                }
            }
            item{Chip(if(light)"Cambiar al tema oscuro" else "Cambiar al tema claro"){send("theme")}}
            if(comic||deck)item{Chip(if(comic)"Paleta, bordes y efectos" else "Color de Deck"){send("customize")}}
            item{Chip("Perfil y personalización"){send("account")}}
            item{Chip("Todos los ajustes",true){send("settings")}}
            item{Spacer(Modifier.height(18.dp))}
        }
    }
    @Composable private fun Hero(){
        val third=pop(2,Color(0xFF19C2FF))
        val fill=when{comic->third;deck->Color(0xFF0B0C09);else->panel}
        val popColor=if(light)Color(0xFFFFCCB2) else Color(0xFF54242F)
        Box(Modifier.fillMaxWidth().padding(top=if(deck)30.dp else 16.dp,bottom=10.dp).rotate(if(comic)-1.2f else 0f)){
            Box(Modifier.fillMaxWidth().height(if(deck)188.dp else 158.dp).card(fill,26)
                .background(Brush.linearGradient(if(!deck&&!comic)listOf(popColor.copy(alpha=.55f),fill) else listOf(fill,fill))).drawBehind{
                    if(comic){
                        val star=Path()
                        for(i in 0..23){
                            val r=if(i%2==0)size.height*.64f else size.height*.40f
                            val x=size.width*.76f+cos(i*PI/12).toFloat()*r
                            val y=size.height*.56f+sin(i*PI/12).toFloat()*r
                            if(i==0)star.moveTo(x,y) else star.lineTo(x,y)
                        }
                        star.close();drawPath(star,accent)
                    }
                }.padding(start=16.dp),contentAlignment=Alignment.CenterStart){
                Column(Modifier.fillMaxWidth(.57f)){
                    if(deck)Label("▌ MODO AZAR",11,Color(0xFFFFB32B),1,true)
                    Spacer(Modifier.height(6.dp))
                    Label(if(deck)"Música\naleatoria" else "Música aleatoria",if(deck)26 else 20,if(deck)Color(0xFFFFB32B) else ink,2,true)
                    if(!deck)Label("Déjate sorprender",13,if(comic)Color.Black else dim)
                    Spacer(Modifier.height(9.dp))
                    Chip("⤨  Mezclar",true){send("random");if(list("history").isEmpty()&&list("suggested").isEmpty())page="Buscar" else player()}
                }
            }
            AsyncImage("file:///android_asset/chibi.png","Música aleatoria",Modifier.align(Alignment.CenterEnd).offset(y=if(deck)(-20).dp else 0.dp)
                .fillMaxWidth(if(deck) .50f else .46f).height(if(deck)188.dp else 158.dp).clickable{send("random");player()},ContentScale.Fit)
        }
    }
    @Composable private fun Mixes(){
        RowBar{
            (1..4).forEach{n->
                Column(Modifier.width(if(deck)162.dp else 132.dp).clickable{send("mix",(n-1).toString());player()}){
                    Column(Modifier.fillMaxWidth().card(panel).padding(if(deck)6.dp else 0.dp),horizontalAlignment=Alignment.CenterHorizontally){
                        AsyncImage("file:///android_asset/mix"+n+".png","Mix "+n,Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(12.dp)),ContentScale.Fit)
                        if(deck){Spacer(Modifier.height(4.dp));Box(Modifier.clip(shape).background(Color.Black).padding(horizontal=18.dp,vertical=3.dp)){Label("◯  ◯",14,Color(0xFFFFB32B),1,true)}}
                    }
                    Label("Mix "+n,16)
                    Label(model.optJSONArray("mixes")?.optString(n-1).orEmpty(),12,dim)
                }
            }
        }
    }
    @Composable private fun Shelf(title:String,kind:String){
        val rows=list(kind)
        if(rows.isEmpty())return
        Label(title,if(deck)14 else 21,if(deck)accent else ink,1,deck)
        LazyRow(horizontalArrangement=Arrangement.spacedBy(12.dp)){
            items(rows){t->
                Column(Modifier.width(135.dp).clickable{
                    send("select",JSONArray().put(kind).put(t.optString("id")).toString());player()
                }){
                    Cover(t,Modifier.size(135.dp).card(panel))
                    Label(t.optString("title"),15)
                    Label(t.optString("artist"),12,dim)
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
                if(deck)item{
                    val hour=java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
                    Label(when(hour){in 6..12->"BUENOS DÍAS";in 13..19->"BUENAS TARDES";else->"BUENAS NOCHES"},11,accent,1,true)
                    Label(model.optString("name")+", ¿qué suena hoy?",26,ink,2)
                }
                item{Row(Modifier.fillMaxWidth().card(panel).clickable{page="Buscar"}.padding(15.dp),verticalAlignment=Alignment.CenterVertically){
                    Glyph("search",dim,21);Spacer(Modifier.width(10.dp));Label("Buscar música",15,dim)
                }}
                item{Hero()}
                item{Label((if(deck)"▌ HECHO PARA " else "Hecho para ")+model.optString("name"),if(deck)13 else 21,if(deck)accent else ink,1,deck)}
                item{Mixes()}
                item{Shelf("Continuar escuchando","history")}
                item{Shelf("Recomendaciones","suggested")}
                item{Shelf("Favoritas","favorites")}
            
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
            if(!home)items(rows){Song(it,kind)}
            if(rows.size>=90)item{Chip("Ver todo"){send(if(search)"search" else "library")}}
            item{Spacer(Modifier.height(16.dp))}
        }
    }
    @Composable private fun Player(t:JSONObject){
        BoxWithConstraints(Modifier.fillMaxSize()){
            val wide=maxWidth>maxHeight
            val landscapeSize=minOf(maxWidth*.34f,maxHeight*(if(deck) .72f else .86f))
            val coverSize=minOf(maxWidth*(if(deck) .78f else .96f),maxHeight*(if(deck) .33f else .46f),400.dp)
            if(wide)Row(Modifier.fillMaxSize(),verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(.43f),horizontalAlignment=Alignment.CenterHorizontally){Tape(t,landscapeSize)}
                Column(Modifier.weight(.57f).verticalScroll(rememberScrollState())){Controls(t)}
            } else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),horizontalAlignment=Alignment.CenterHorizontally){
                Row(Modifier.fillMaxWidth().padding(vertical=9.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
                    KeyButton("grab","Minimizar"){backPerf()}
                    Label("REPRODUCIENDO AHORA",11,dim,1,true)
                    KeyButton("more","Opciones"){send("more")}
                }
                Tape(t,coverSize)
                Controls(t)
            }
        }
    }
    @Composable private fun Reels(){
        val spin=0f // Low-power mode: no continuous reel animation.
        Row(Modifier.clip(shape).background(Color.Black).padding(horizontal=12.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.rotate(spin)){Label("✇",20,Color(0xFFFFB32B))}
            Label("   HIKIBI · A   ",11,Color(0xFFFFB32B),1,true)
            Box(Modifier.rotate(spin)){Label("✇",20,Color(0xFFFFB32B))}
        }
    }
    @Composable private fun Tape(t:JSONObject,w:Dp){
        val handler=Modifier.pointerInput(Unit){
            var y=0f;var x=0f
            detectDragGestures(onDragStart={y=0f;x=0f},onDragEnd={
                if(abs(x)>abs(y)&&abs(x)>76.dp.toPx())send(if(x<0)"next" else "prev")
                else if(y< -68.dp.toPx())send("lyricsHint")
                else if(y>68.dp.toPx())backPerf()
            }){_,delta->y+=delta.y;x+=delta.x}
        }
        if(!deck){Cover(t,Modifier.size(w).then(handler).clip(RoundedCornerShape(24.dp)));return}
        Column(handler.card(panel,24).padding(horizontal=19.dp,vertical=12.dp),horizontalAlignment=Alignment.CenterHorizontally){
            Cover(t,Modifier.size(w));Spacer(Modifier.height(9.dp));Reels()
        }
    }
    @Composable private fun Controls(t:JSONObject){
        val wide=androidx.compose.ui.platform.LocalConfiguration.current.orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE
        Row(Modifier.fillMaxWidth().padding(vertical=9.dp).then(if(deck)Modifier.card(Color(0xFF0B0C09)).padding(8.dp) else Modifier),verticalAlignment=Alignment.CenterVertically){
            if(wide)KeyButton("grab","Minimizar"){backPerf()}
            Column(Modifier.weight(1f).padding(horizontal=8.dp).clickable{send("artist")}){
                Label(t.optString("title"),if(deck)19 else 23,if(deck)Color(0xFFFFB32B) else ink,2,deck)
                Label(t.optString("artist"),14,if(deck)Color(0xFFE9BC76) else dim)
            }
            KeyButton("heart","Favorito",t.optBoolean("liked")){send("like")}
            if(wide)KeyButton("more","Más opciones"){send("more")}
        }
        Seek()
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically){
            KeyButton("shuffle","Aleatorio",model.optBoolean("shuffle")){send("shuffle")}
            KeyButton("prev","Anterior"){send("prev")}
            KeyButton(if(running)"pause" else "play","Pausa o reproducción",true,62){send("play")}
            KeyButton("next","Siguiente"){send("next")}
            Box{
                KeyButton("repeat","Repetir",model.optInt("repeat")>0){send("repeat")}
                if(model.optInt("repeat")==2)Box(Modifier.align(Alignment.Center)){Label("1",11,contrast)}
            }
        }
        Spacer(Modifier.height(13.dp))
        RowBar{
            listOf("Letras" to "lyricsHint","Video" to "fullAction","Cola" to "queueAction","Temporizador" to "sleepAction","Hibi Audio" to "audio","Descargar" to "downloadAction").forEach{(s,key)->Chip(s){send(key)}}
        }
        Label(model.optString("status"),12,dim,2)
        val next=model.optJSONObject("upcoming")
        if(next!=null)Row(Modifier.fillMaxWidth().card(panel).clickable{send("queueAction")}.padding(8.dp),verticalAlignment=Alignment.CenterVertically){
            Cover(next,Modifier.size(46.dp));Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)){Label("A CONTINUACIÓN",10,dim,1,true);Label(next.optString("title"),15)}
            Glyph("next",ink,18)
        }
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
