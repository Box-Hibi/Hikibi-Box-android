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
    private val deck get()=false
    private val light get()=model.optString("theme")=="light"
    private val accent get()=if(light)Color(0xFF315B24) else Color(0xFFC6F56E)
    private val panel get()=if(light)Color(0xFFE3E9DC) else Color(0xFF19211C)
    private val surface2 get()=if(light)Color(0xFFD7E1CE) else Color(0xFF222D25)
    private val ink get()=if(light)Color(0xFF17251B) else Color(0xFFF1F4EB)
    private val dark get()=if(light)Color(0xFFF1F3E9) else Color(0xFF101512)
    private val dim get()=if(light)Color(0xFF536655) else Color(0xFFA1B2A4)
    private val line get()=if(light)Color(0xFFBDcBB9) else Color(0xFF344238)
    private val contrast get()=if(light)Color.White else Color(0xFF17220C)
    private val shape=RoundedCornerShape(8.dp)
    private fun Modifier.card(bg:Color,round:Int=8):Modifier {
        val r=RoundedCornerShape(round.dp)
        return clip(r).background(bg).border(1.dp,line,r)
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
    @Composable private fun Label(s:String,size:Int=14,color:Color=ink,lines:Int=1,mono:Boolean=false){
        Text(s,color=color,fontSize=size.sp,fontWeight=if(size>=16)FontWeight.Bold else FontWeight.Medium,
            fontFamily=FontFamily.SansSerif,letterSpacing=if(size>=28)(-1).sp else 0.sp,maxLines=lines,overflow=TextOverflow.Ellipsis)
    }
    @Composable private fun Tag(s:String,color:Color=accent){Text(s,fontSize=10.sp,fontWeight=FontWeight.Bold,color=color,letterSpacing=1.4.sp)}
    @Composable private fun Chip(s:String,selected:Boolean=false,onClick:()->Unit){
        Box(Modifier.card(if(selected)surface2 else panel,7).clickable(onClick=onClick)
            .heightIn(min=36.dp).padding(horizontal=11.dp,vertical=8.dp),contentAlignment=Alignment.Center){
            Label(s,12,if(selected)accent else dim)
        }
    }
    @Composable private fun RowBar(content:@Composable RowScope.()->Unit){
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically,content=content)
    }
    @Composable private fun Cover(item:JSONObject,mod:Modifier){
        Box(mod.aspectRatio(1f).clip(shape).background(surface2),contentAlignment=Alignment.Center){
            Label("♫",28,accent)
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
                Cover(item,Modifier.size(44.dp))
                Column(Modifier.weight(1f)){
                    Label(item.optString("title"),14,if(item.optString("id")==song?.optString("id"))accent else ink)
                    Label(item.optString("artist"),12,dim)
                }
            }
            if(mini){
                KeyButton(if(running)"pause" else "play","Reproducir o pausar",true,38){send("play")}
                KeyButton("next","Siguiente",false,36){send("next")}
            }else Box(Modifier.size(34.dp).clickable{send("favoriteTrack",JSONArray().put(kind).put(item.optString("id")).toString())},contentAlignment=Alignment.Center){Glyph("heart",if(item.optBoolean("liked"))accent else dim,20,"Favorito")}
        }
        if(!mini)HorizontalDivider(color=line)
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
    @Composable private fun KeyButton(id:String,label:String,selected:Boolean=false,sz:Int=40,fn:()->Unit){
        Box(Modifier.size(sz.dp).clip(if(selected)CircleShape else shape)
            .background(if(selected)accent else Color.Transparent).clickable(onClick=fn),contentAlignment=Alignment.Center){
            Glyph(id,if(selected)contrast else ink,if(sz>50)30 else 22,label)
        }
    }
    @Composable private fun Navigation(){
        HorizontalDivider(color=line)
        Row(Modifier.fillMaxWidth().padding(vertical=5.dp),verticalAlignment=Alignment.CenterVertically){
            listOf("Inicio" to "home","Buscar" to "search","Biblioteca" to "library","Artistas" to "user","Social" to "lyrics","Ajustes" to "settings").forEach{(tab,id)->
                val sel=page==tab
                Column(Modifier.weight(1f).height(48.dp).clip(shape).background(if(sel)panel else Color.Transparent).clickable{
                    page=tab
                },verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){
                    Glyph(id,if(sel)accent else dim,21,tab)
                    Spacer(Modifier.height(3.dp));Label(tab,9,if(sel)accent else dim)
                }
            }
        }
    }
    @Composable private fun PerfApp(){
        BackHandler{backPerf()}
        MaterialTheme(colorScheme=if(light)lightColorScheme(primary=accent,background=dark,surface=panel,onSurface=ink) else darkColorScheme(primary=accent,background=dark,surface=panel,onSurface=ink)){
            Column(Modifier.fillMaxSize().background(dark).windowInsetsPadding(WindowInsets.safeDrawing).imePadding().padding(horizontal=16.dp)){
                if(page=="Reproductor"){
                    val t=song
                    if(t==null){Label(model.optString("status").ifBlank{"Elige una canción"},18,dim);Chip("Volver"){backPerf()}}
                    else Player(t)
                }else{
                    Row(Modifier.fillMaxWidth().padding(vertical=14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
                        Glyph("brand",ink,31,"HiKibi")
                        Column{Label("HiKibi.",21);Tag("AHORRO")}
                        Spacer(Modifier.weight(1f))
                        Chip("AHORRO",true){page="Ajustes"}
                        KeyButton("bell","Notificaciones",false,34){send("bell")}
                        KeyButton("user","Perfil",false,34){send("account")}
                    }
                    if(!model.optBoolean("online",true))Label("Sin conexión · Solo música guardada",12,dim)
                    val saved=androidx.compose.runtime.saveable.rememberSaveableStateHolder()
                    Box(Modifier.weight(1f)){saved.SaveableStateProvider(page){
                        when(page){"Ajustes"->Preferences();"Artistas"->Artists();"Social"->Social();else->Browse()}
                    }}
                    song?.let{
                        HorizontalDivider(color=line)
                        LinearProgressIndicator(progress={if(length.intValue>0)(clock.intValue.toFloat()/length.intValue).coerceIn(0f,1f) else 0f},modifier=Modifier.fillMaxWidth().height(2.dp),color=accent,trackColor=panel)
                        Song(it,"",true)
                    }
                    Navigation()
                }
            }
        }
    }
    @Composable private fun Title(title:String,sub:String){
        Label(title,37,ink,2);Label(sub,13,dim,2)
    }
    @Composable private fun Heading(s:String,action:String="",fn:()->Unit={}){
        Row(Modifier.fillMaxWidth().padding(top=13.dp,bottom=2.dp),verticalAlignment=Alignment.CenterVertically){
            Label(s,21);Spacer(Modifier.weight(1f))
            if(action.isNotEmpty())TextButton(onClick=fn){Label(action,12,accent)}
        }
    }
    @Composable private fun Setting(name:String,detail:String,icon:String="settings",fn:()->Unit){
        Row(Modifier.fillMaxWidth().clickable(onClick=fn).heightIn(min=56.dp).padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
            Glyph(icon,accent,21)
            Column(Modifier.weight(1f)){Label(name,14);Label(detail,12,dim,2)}
            Label("›",22,dim)
        };HorizontalDivider(color=line)
    }
    @Composable private fun Toggle(name:String,detail:String,checked:Boolean,fn:(Boolean)->Unit){
        Row(Modifier.fillMaxWidth().heightIn(min=56.dp).padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
            Glyph("settings",accent,21)
            Column(Modifier.weight(1f)){Label(name,14);Label(detail,12,dim,2)}
            Switch(checked=checked,onCheckedChange=fn,colors=SwitchDefaults.colors(checkedThumbColor=contrast,checkedTrackColor=accent,uncheckedTrackColor=surface2,uncheckedBorderColor=line))
        };HorizontalDivider(color=line)
    }
    @Composable private fun Preferences(){
        LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(5.dp)){
            item{Title("Ajustes.","Personaliza tu experiencia.")}
            item{Column(Modifier.fillMaxWidth().card(panel,10).padding(18.dp)){
                Tag("TIEMPO TOTAL DE ESCUCHA");Label(model.optString("listenTotal").ifBlank{"0 min"},38)
                Label("Hoy · "+model.optString("listenToday")+"     Últimos 7 días · "+model.optString("listenWeek"),12,dim,2)
            }}
            item{Heading("Perfil y apariencia")}
            item{Setting("Perfil local",model.optString("name"),"user"){send("account")}}
            item{Toggle("Interfaz Ahorro","Desactiva para regresar a la interfaz original",true){if(!it)send("web")}}
            item{Toggle("Tema oscuro","Apariencia clara u oscura",!light){send("theme")}}
            item{Toggle("Precarga inteligente","Preparar próximas canciones",model.optBoolean("preload",true)){send("preload",it.toString())}}
            item{Heading("Biblioteca y almacenamiento")}
            item{Setting("Importar audio","Archivos de tu dispositivo","library"){send("importAudio")}}
            item{Setting("Música local","Archivos importados","library"){section="local";page="Biblioteca"}}
            item{Setting("Descargas","Música disponible sin conexión","library"){section="downloads";page="Biblioteca"}}
            item{Setting("Tamaño de caché",model.optInt("cacheMB",512).toString()+" MB · Calidad de audio"){send("settingsItem","Calidad de audio")}}
            item{Setting("Almacenamiento","Gestionar archivos y espacio libre"){send("settingsItem","Almacenamiento")}}
            item{Heading("Más ajustes")}
            item{Setting("Gibi Audio","Ecualización y efectos"){send("settingsItem","Hibi Audio")}}
            item{Setting("Temporizador","Programar la pausa"){send("sleepAction")}}
            item{Setting("Letras","Preferencias de visualización","lyrics"){send("settingsItem","Letras")}}
            item{Setting("Idioma","Cambiar idioma"){send("settingsItem","Idioma")}}
            item{Setting("Actualizaciones","Consultar nuevas versiones","bell"){send("updates")}}
            item{Setting("Todos los ajustes","Abrir configuración completa"){send("settings")}}
            item{Label("HiKibi Ahorro · B2",12,dim);Spacer(Modifier.height(12.dp))}
        }
    }
    @Composable private fun Hero(){
        Box(Modifier.fillMaxWidth().height(158.dp).clip(RoundedCornerShape(12.dp)).background(accent)){
            Canvas(Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(.48f)){
                val center=Offset(size.width*.78f,size.height*.5f)
                for(f in listOf(.56f,.42f,.28f,.14f))drawCircle(contrast.copy(alpha=.25f),radius=size.height*f,center=center,style=Stroke(6.dp.toPx()))
            }
            Column(Modifier.fillMaxHeight().padding(16.dp),verticalArrangement=Arrangement.SpaceBetween){
                Tag("01 / DESCUBRE",contrast)
                Column{Label("Déjate llevar.",33,contrast);Label("Una mezcla inesperada.",13,contrast)}
                Row(Modifier.clip(shape).background(contrast).clickable{send("random")}.padding(10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
                    Glyph("shuffle",accent,18);Label("Música aleatoria",13,accent)
                }
            }
        }
    }
    @Composable private fun Quick(){
        Row(Modifier.fillMaxWidth().card(panel,12).padding(10.dp)){
            listOf(Triple("heart","Favoritas","favorites"),Triple("repeat","Recientes","history"),Triple("library","Descargas","downloads")).forEachIndexed{i,(icon,title,key)->
                if(i>0)Spacer(Modifier.width(1.dp).height(46.dp).background(line))
                Column(Modifier.weight(1f).clickable{section=key;page="Biblioteca"}.padding(horizontal=5.dp),verticalArrangement=Arrangement.spacedBy(3.dp)){
                    Glyph(icon,accent,18);Label(title,11);Label(if(key=="history")"Tu actividad" else list(key).size.toString()+" canciones",9,dim)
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
                    Spacer(Modifier.height(5.dp));Label("Mix "+n,12);Label(listOf("A tu ritmo","Enfoque","Noche","Descubrir")[n-1],10,dim)
                }
            }
        }
    }
    @Composable private fun Shelf(title:String,kind:String){
        val rows=list(kind)
        if(rows.isEmpty())return
        Heading(title,"Ver todo"){section=kind;page="Biblioteca"}
        HorizontalDivider(color=line)
        rows.take(4).forEach{Song(it,kind)}
    }
    @Composable private fun Browse(){
        val home=page=="Inicio";val search=page=="Buscar"
        val kind=if(search)"results" else section
        val rows=list(kind)
        var libQuery by remember{mutableStateOf("")}
        LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(9.dp)){
            if(home){
                item{Tag("TU FRECUENCIA / 01");Title("Hola, "+model.optString("name").ifBlank{"ti"}+".","Menos ruido. Más música.")}
                item{Hero()};item{Quick()}
                item{Heading("Tus mixes");Mixes()}
                item{Shelf("Continuar escuchando","history")}
                item{Shelf("Recomendado para ti","suggested")}
                item{Shelf("Más escuchadas","top")}
            }else if(search){
                item{Title("Buscar.","Descubre algo que te acompañe.")}
                item{Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    OutlinedTextField(query,{query=it},Modifier.weight(1f),placeholder={Label("Canción, artista o playlist",13,dim)},singleLine=true,
                      keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(imeAction=androidx.compose.ui.text.input.ImeAction.Search),
                      keyboardActions=androidx.compose.foundation.text.KeyboardActions(onSearch={if(query.isNotBlank())send("find",query.trim())}))
                    Button(onClick={if(query.isNotBlank())send("find",query.trim())},shape=shape){Label("Buscar",13,contrast)}
                }}
                item{Label(model.optString("search"),12,dim,2)}
                items(rows){Song(it,kind)}
                item{Heading("Estados de ánimo")}
                item{RowBar{listOf("Concentración","Relajación","Energía","Noche").forEach{g->Chip(g){query=g;send("find",g)}}}}
                item{Heading("Géneros")}
                item{Column(verticalArrangement=Arrangement.spacedBy(7.dp)){
                    listOf("Pop","Rock","Electrónica","Anime","Indie","Instrumental").chunked(2).forEach{pair->Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        pair.forEach{g->Box(Modifier.weight(1f).card(panel).clickable{query=g;send("find",g)}.padding(16.dp)){Label(g,14)}}
                    }}
                }}
                item{Chip("Explorar catálogo completo"){send("search")}}
            }else{
                item{Title("Tu biblioteca.","Todo lo tuyo, en un solo lugar.")}
                item{Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
                    OutlinedTextField(libQuery,{libQuery=it},Modifier.weight(1f),placeholder={Label("Buscar en tu biblioteca",13,dim)},singleLine=true)
                    Chip("+"){send("newPlaylist")};Chip("Importar"){send("playlistImport")}
                }}
                item{Heading("Playlists","Ver todas"){send("library")}}
                val playlists=list("lists")
                items(playlists.chunked(2)){pair->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    pair.forEach{p->Column(Modifier.weight(1f).clickable{send("playlist",p.optString("id"))}){
                        Box(Modifier.fillMaxWidth().aspectRatio(1.35f).card(surface2),contentAlignment=Alignment.Center){Glyph("library",accent,34)}
                        Label(p.optString("name"),14);Label(p.optString("count")+" canciones",12,dim)
                    }}
                    if(pair.size==1)Spacer(Modifier.weight(1f))
                }}
                item{Chip("+ Nueva playlist"){send("newPlaylist")}}
                item{Heading("Colección");RowBar{
                    listOf("favorites" to "Favoritas","history" to "Historial","top" to "Más escuchadas","local" to "Locales","downloads" to "Descargas","queue" to "Cola","suggested" to "Recomendadas").forEach{(key,title)->Chip(title,key==kind){section=key}}
                }}
                if(kind=="local")item{Chip("Importar audio"){send("importAudio")}}
                val filtered=rows.filter{libQuery.isBlank()|| (it.optString("title")+" "+it.optString("artist")).contains(libQuery,true)}
                if(filtered.isEmpty())item{Label("Todavía no hay canciones aquí",14,dim)}
                items(filtered){Song(it,kind)}
                if(rows.size>=90)item{Chip("Ver todo"){send("library")}}
            }
            item{Spacer(Modifier.height(12.dp))}
        }
    }
    @Composable private fun Artists(){
        val rows=list("artists")
        LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(12.dp)){
            item{Title("Artistas.","Sigue las voces que te acompañan.")}
            item{Heading("Tus artistas")}
            if(rows.isEmpty())item{Label("Todavía no sigues artistas.",14,dim)}
            items(rows.chunked(2)){pair->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                pair.forEach{artist->Column(Modifier.weight(1f).card(panel,9).clickable{send("artistName",artist.optString("name"))}.padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){
                    Box(Modifier.size(100.dp).clip(CircleShape).background(surface2),contentAlignment=Alignment.Center){
                        Glyph("user",accent,30);AsyncImage(artist.optString("image"),artist.optString("name"),Modifier.fillMaxSize(),ContentScale.Crop)
                    }
                    Label(artist.optString("name"),15)
                    Chip("Siguiendo",true){send("artistName",artist.optString("name"))}
                }}
                if(pair.size==1)Spacer(Modifier.weight(1f))
            }}
            item{Heading("Explorar");Setting("Buscar artistas","Encuentra más música","search"){page="Buscar"}}
            item{Chip("Gestionar artistas"){send("artists")}}
        }
    }
    @Composable private fun Social(){
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)){
            Title("Social.","Conecta a través de la música.")
            Heading("Amigos");Label("El servicio social aún no está conectado.",14,dim,2)
            Chip("Añadir amigos"){send("social")}
            Heading("Actividad reciente");Label("Aquí aparecerá la actividad de tus amigos.",14,dim,2)
            Heading("Mensajes");Setting("Conversaciones","Servicio pendiente de conexión","user"){send("social")}
        }
    }
    @Composable private fun Player(t:JSONObject){
        BoxWithConstraints(Modifier.fillMaxSize()){
            val wide=maxWidth>maxHeight
            val w=minOf(maxWidth,maxHeight*.40f,400.dp)
            val landscapeCoverSize=minOf(maxWidth*.37f,maxHeight*.78f)
            if(wide)Row(Modifier.fillMaxSize(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(18.dp)){
                Column(Modifier.weight(.42f),horizontalAlignment=Alignment.CenterHorizontally){
                    PlayerHead();Cover(t,Modifier.size(landscapeCoverSize).then(coverGestures()))
                }
                Column(Modifier.weight(.58f).verticalScroll(rememberScrollState())){Controls(t)}
            }else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),horizontalAlignment=Alignment.CenterHorizontally){
                PlayerHead()
                Spacer(Modifier.height(8.dp));Cover(t,Modifier.size(w).then(coverGestures()))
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
            Label("Reproduciendo ahora",15)
            KeyButton("more","Más opciones"){send("more")}
        }
    }
    @Composable private fun ActionTile(label:String,icon:String,fn:()->Unit){
        Column(Modifier.card(panel,7).clickable(onClick=fn).padding(vertical=9.dp,horizontal=4.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)){
            Glyph(icon,ink,20);Label(label,11,dim)
        }
    }
    @Composable private fun Controls(t:JSONObject){
        Column(Modifier.fillMaxWidth()){
            Tag("EN REPRODUCCIÓN")
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f).clickable{send("artist")}){
                    Label(t.optString("title"),29,ink,2);Label(t.optString("artist")+" ›",15,dim,2)
                }
                Box(Modifier.size(40.dp).clickable{send("like")},contentAlignment=Alignment.Center){Glyph("heart",if(t.optBoolean("liked"))accent else ink,23,"Favorito")}
            }
            Seek()
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                Box(Modifier.size(40.dp).clickable{send("shuffle")},contentAlignment=Alignment.Center){Glyph("shuffle",if(model.optBoolean("shuffle"))accent else ink,24,"Aleatorio")}
                KeyButton("prev","Anterior"){send("prev")}
                KeyButton(if(running)"pause" else "play","Reproducir o pausar",true,64){send("play")}
                KeyButton("next","Siguiente"){send("next")}
                Box(Modifier.size(40.dp).clickable{send("repeat")},contentAlignment=Alignment.Center){
                    Glyph("repeat",if(model.optInt("repeat")>0)accent else ink,24,"Repetir")
                    if(model.optInt("repeat")==2)Label("1",10,accent)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                listOf(Triple("Letras","lyrics","lyricsHint"),Triple("Video","play","fullAction"),Triple("Descarga","library","downloadAction"),Triple("Cola","library","queueAction")).forEach{(label,icon,action)->
                    Box(Modifier.weight(1f),contentAlignment=Alignment.Center){Box(Modifier.fillMaxWidth()){Column(Modifier.fillMaxWidth().card(panel,7).clickable{send(action)}.padding(vertical=9.dp),horizontalAlignment=Alignment.CenterHorizontally){Glyph(icon,ink,20);Label(label,11,dim)}}}
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical=7.dp),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                Box(Modifier.weight(1f)){Column(Modifier.fillMaxWidth().card(panel,7).clickable{send("audio")}.padding(9.dp),horizontalAlignment=Alignment.CenterHorizontally){Glyph("settings",ink,20);Label("Gibi Audio",12,dim)}}
                Box(Modifier.weight(1f)){Column(Modifier.fillMaxWidth().card(panel,7).clickable{send("sleepAction")}.padding(9.dp),horizontalAlignment=Alignment.CenterHorizontally){Glyph("repeat",ink,20);Label("Temporizador",12,dim)}}
            }
            HorizontalDivider(color=line)
            val next=model.optJSONObject("upcoming")
            if(next!=null){Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Tag("A CONTINUACIÓN");Spacer(Modifier.weight(1f));TextButton(onClick={send("queueAction")}){Label("Ver cola",12,accent)}}
                Row(Modifier.fillMaxWidth().clickable{send("next")}.padding(vertical=5.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    Cover(next,Modifier.size(44.dp));Column(Modifier.weight(1f)){Label(next.optString("title"),14);Label(next.optString("artist"),12,dim)};Glyph("next",ink,22)
                }
            }
            Label(model.optString("status"),12,dim,2);Spacer(Modifier.height(14.dp))
        }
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
