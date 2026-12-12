package com.hikibi.box;
import android.app.Activity;import android.os.*;import android.media.*;import android.webkit.*;import android.net.Uri;import org.json.*;import java.util.*;import java.util.concurrent.*;import java.io.*;import okhttp3.*;import org.schabi.newpipe.extractor.*;import org.schabi.newpipe.extractor.downloader.Downloader;import org.schabi.newpipe.extractor.stream.*;import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory;
import android.content.*;
import androidx.media3.session.MediaSessionService;
import androidx.media3.session.MediaSession;
public final class PlaybackService extends MediaSessionService {
final HiKibiAudioEngine engine=new HiKibiAudioEngine(); FastAudioPlayer player; boolean ready=false; boolean smokeLogged=false; boolean wantsPlay=false; boolean resumeFocus=false; final ExecutorService fileIo=Executors.newSingleThreadExecutor(); AudioManager am; final AudioManager.OnAudioFocusChangeListener focusListener=f->{if((player==null||!ready)&&this.fadingOut==null)return;if(f==AudioManager.AUDIOFOCUS_LOSS||f==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT){finishFade();resumeFocus=f==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT&&wantsPlay;wantsPlay=false;try{if(player!=null)player.pause();}catch(Exception ignored){}emit("playing",false);}else if(f==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK){if(player!=null)player.setVolume(.25f,.25f);if(this.fadingOut!=null)this.fadingOut.setVolume(.25f,.25f);}else if(f==AudioManager.AUDIOFOCUS_GAIN){if(player!=null){player.setVolume(1f,1f);if(resumeFocus){resumeFocus=false;wantsPlay=true;player.start();}}}}; volatile int generation=0; volatile int searchGen=0; volatile boolean destroyed=false; final Handler h=new Handler(Looper.getMainLooper());  final ExecutorService audioIo=Executors.newFixedThreadPool(3);  final ExecutorService warmIo=Executors.newSingleThreadExecutor(); final Map<String,String> warmCache=new ConcurrentHashMap<>(); final Map<String,Long> warmTimes=new ConcurrentHashMap<>(); volatile long warmAt=0; FastAudioPlayer nextPlayer; String nextUrl; boolean nextReady; int nextGeneration; volatile int warmGen=0; final OkHttpClient http=new OkHttpClient.Builder().callTimeout(25,TimeUnit.SECONDS).build();
 void fail(String s){emit("status",s);} void diag(String s){android.util.Log.i("HiKibiAudio",s);emit("diagnostic",s);} void playbackError(String s){if(retrySameTrack(s))return;generation++;wantsPlay=false;android.util.Log.e("HiKibiAudio",s);release();fail(s);emit("audioError",s);if(observer==null&&backgroundFailures++<3&&queue.length()>1){int next=target(1);if(next>=0&&next!=index)advance(1);}} boolean focus(){return am.requestAudioFocus(focusListener,AudioManager.STREAM_MUSIC,AudioManager.AUDIOFOCUS_GAIN)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED;} void release(){finishFade();ready=false;if(player!=null){player.release();player=null;}}
 FastAudioPlayer fadingOut; boolean fadeWaiting=false; long fadeStart; int fadeLength; boolean fadeRequested=false; boolean crossfadeEnabled=true; int crossfadeMs=5000;
 void finishFade(){fadeWaiting=false;h.removeCallbacks(fadeRamp);if(fadingOut!=null){try{fadingOut.release();}catch(Exception ignored){}fadingOut=null;}if(player!=null)try{player.setVolume(1f,1f);}catch(Exception ignored){}}
 final Runnable fadeRamp=new Runnable(){public void run(){if(destroyed||fadingOut==null||fadeWaiting||player==null)return;try{if(!player.isPlaying()){fadeStart=SystemClock.elapsedRealtime();try{fadingOut.setVolume(1f,1f);player.setVolume(0f,0f);}catch(Exception ignored){}h.postDelayed(this,40);return;}float x=Math.max(0f,Math.min(1f,(SystemClock.elapsedRealtime()-fadeStart)/(float)Math.max(1,fadeLength)));fadingOut.setVolume((float)Math.cos(x*Math.PI/2),(float)Math.cos(x*Math.PI/2));player.setVolume((float)Math.sin(x*Math.PI/2),(float)Math.sin(x*Math.PI/2));if(x>=1f)finishFade();else h.postDelayed(this,40);}catch(Exception e){finishFade();}}};
 void fadeTick(){if(fadingOut!=null||activeTrack!=null&&activeTrack.startsWith("local:"))return;if(!crossfadeEnabled||sleepAtTrackEnd||sleepDeadline>0||fadeRequested||!ready||!wantsPlay||player==null||!nextReady||nextPlayer==null||nextUrl==null||nextUrl.equals(activeTrack))return;try{int d=player.getDuration(),p=player.getCurrentPosition(),n=nextPlayer.getDuration();if(player.isPlaying()&&d>0&&n>0&&d-p>350&&d-p<=Math.min(crossfadeMs,Math.min(d/3,n/3))){fadeRequested=true;if(observer!=null)emit("crossfadeReady",nextUrl);else advance(1);}}catch(Exception ignored){}}
 long sleepDeadline=0; boolean sleepAtTrackEnd=false; final Runnable tick=new Runnable(){public void run(){if(destroyed)return;fadeTick();if(sleepDeadline>0&&SystemClock.elapsedRealtime()>=sleepDeadline){sleepDeadline=0;finishFade();wantsPlay=false;resumeFocus=false;if(player!=null&&ready)try{player.pause();}catch(Exception ignored){}emit("playing",false);emit("sleepEnded",true);fail("En pausa");}if(ready&&player!=null&&observer!=null)try{JSONObject j=new JSONObject();j.put("position",player.getCurrentPosition());j.put("duration",player.getDuration());j.put("playing",player.isPlaying());emit("progress",j);}catch(Exception ignored){}checkpoint(false); if((wantsPlay&&!waitingNetwork)||sleepDeadline>0)h.postDelayed(this,observer!=null||nextReady?300:1000);}};
 String resolve(String url)throws Exception{return engine.resolve(url,getSharedPreferences("audio",MODE_PRIVATE).getString("quality","high"));}
 File musicDir(){File f=new File(getFilesDir(),"music");f.mkdirs();return f;}
 File localFile(String id)throws IOException{String name=id.substring(6);if(!name.matches("[A-Za-z0-9._-]+"))throw new IOException("Archivo inválido");File f=new File(musicDir(),name);if(!f.isFile())throw new IOException("Archivo local no disponible");return f;}
 void clearNext(){fadeRequested=false;nextGeneration++;nextReady=false;nextUrl=null;if(nextPlayer!=null){nextPlayer.release();nextPlayer=null;}}
 void beginPlayback(FastAudioPlayer m,int seq,long started){if(m!=player||seq!=generation||destroyed)return;ready=true;backgroundFailures=0;try{if(fadingOut!=null&&fadeWaiting&&wantsPlay){m.setVolume(0f,0f);m.start();fadeWaiting=false;fadeStart=SystemClock.elapsedRealtime();h.removeCallbacks(fadeRamp);h.post(fadeRamp);}else{if(fadingOut!=null)finishFade();if(wantsPlay){focus();m.setVolume(1f,1f);m.start();}}emit("ready",m.getDuration());emit("playing",m.isPlaying());fail(wantsPlay?"Reproduciendo":"En pausa");emit("started",SystemClock.elapsedRealtime()-started);android.util.Log.i("HiKibiAudio","player ready");}catch(Exception e){playbackError("Error al iniciar: "+e.getMessage());}}
 String activeTrack; boolean fallbackUsed; int fallbackPosition;
 int sameTrackRetries=0,backgroundFailures=0;
 boolean retrySameTrack(String reason){
   final String url=activeTrack;
   if(destroyed||!wantsPlay||url==null||url.startsWith("local:")||sameTrackRetries>=1)return false;
   if(!online()){waitingNetwork=true;resumeMs=Math.max(position(),fallbackPosition);generation++;release();fail("Sin conexión");return true;}
   sameTrackRetries++;
   int pos=Math.max(position(),fallbackPosition);
   engine.invalidate(url);warmCache.remove(url);warmTimes.remove(url);clearNext();
   generation++;release();resumeMs=pos;
   fail("Reintentando la misma canción…");
   android.util.Log.w("HiKibiAudio","Retry same track: "+reason);
   playAttempt(url,true);
   return true;
 }

 void fallbackPlayback(int seq,int position,String reason){if(destroyed||seq!=generation)return;String original=activeTrack;engine.invalidate(original);if(original!=null&&!original.startsWith("local:")&&!online()){waitingNetwork=true;resumeMs=Math.max(position,fallbackPosition);generation++;release();fail("Sin conexión");return;}if(!fallbackUsed&&retrySameTrack(reason))return;if(fallbackUsed||original==null||original.startsWith("local:")||reason.contains("LOGIN_REQUIRED")||reason.contains("not a bot")||reason.contains("rechazó el acceso")||reason.contains("403")||reason.contains("401")){playbackError(reason);return;}fallbackUsed=true;boolean intended=wantsPlay;release();fail("Buscando versión equivalente en YouTube…");audioIo.execute(()->{try{String alternative=engine.alternative(original);String src=resolve(alternative);h.post(()->{if(destroyed||seq!=generation)return;try{FastAudioPlayer p=new FastAudioPlayer(PlaybackService.this);player=p;p.setDataSource(src);fallbackPosition=position;attachPlayback(p,seq,SystemClock.elapsedRealtime());p.prepareAsync();}catch(Exception ex){playbackError("No se pudo preparar el respaldo: "+ex.getMessage());}});}catch(Exception ex){h.post(()->{if(!destroyed&&seq==generation)playbackError(reason+" · "+HiKibiAudioEngine.message(ex));});}});}
 void attachPlayback(FastAudioPlayer p,int seq,long started){p.setOnPreparedListener(m->{if(m==player&&seq==generation&&fallbackPosition>0){if(m.getDuration()<=0||fallbackPosition<m.getDuration()-250)m.seekTo(fallbackPosition);fallbackPosition=0;}beginPlayback(m,seq,started);});p.setOnCompletionListener(m->{if(m==player&&seq==generation){wantsPlay=false;emit("playing",false);if(sleepAtTrackEnd){sleepAtTrackEnd=false;sleepDeadline=0;resumeFocus=false;try{m.pause();}catch(Exception ignored){}emit("sleepEnded",true);}else if(observer!=null)emit("ended",true);else advance(1);checkpoint(true);}});p.setOnInfoListener((m,w,x)->{if(m==player){if(w==FastAudioPlayer.MEDIA_INFO_BUFFERING_START)fail("Almacenando audio…");if(w==FastAudioPlayer.MEDIA_INFO_BUFFERING_END){fail("Audio listo");emit("playing",m.isPlaying());}}return false;});p.setOnErrorListener((m,w,x)->{if(m==player&&seq==generation){warmCache.clear();warmTimes.clear();fallbackPlayback(seq,m.getCurrentPosition(),m.localError!=null?"Audio local: "+m.localError:"Error de audio "+w+" / "+x);}return true;});}
 public void audioEffects(String json){getSharedPreferences("audio",MODE_PRIVATE).edit().putString("effects",json).apply();h.post(()->{if(player!=null)player.applyEffects();if(nextPlayer!=null)nextPlayer.applyEffects();if(fadingOut!=null)fadingOut.applyEffects();});}
 public void audioQuality(String quality){getSharedPreferences("audio",MODE_PRIVATE).edit().putString("quality",quality).apply();warmCache.clear();warmTimes.clear();engine.clear();h.post(()->clearNext());}
 public void prepareNext(String json){h.post(()->{try{JSONArray urls=new JSONArray(json);if(urls.length()==0){clearNext();return;}String url=urls.getString(0);if(url.equals(activeTrack)||url.startsWith("local:")||activeTrack!=null&&activeTrack.startsWith("local:")){clearNext();return;}if(url.equals(nextUrl))return;clearNext();nextUrl=url;int token=nextGeneration;warmIo.execute(()->{try{String src=url.startsWith("local:")?localFile(url).getAbsolutePath():warmTimes.getOrDefault(url,0L)>System.currentTimeMillis()-90000?warmCache.get(url):null;if(src==null)src=resolve(url);final String source=src;h.post(()->{if(destroyed||token!=nextGeneration)return;try{FastAudioPlayer n=new FastAudioPlayer(PlaybackService.this);nextPlayer=n;n.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());n.setDataSource(source);n.setOnPreparedListener(m->{if(m==nextPlayer&&token==nextGeneration)nextReady=true;});n.setOnErrorListener((m,w,x)->{if(m==nextPlayer)clearNext();return true;});n.prepareAsync();}catch(Exception e){clearNext();}});}catch(Exception e){h.post(()->{if(token==nextGeneration)clearNext();});}});}catch(Exception e){clearNext();}});}
 public void warm(String url){int seq=++warmGen;if(warmCache.containsKey(url)&&System.currentTimeMillis()-warmAt<120000)return;warmIo.execute(()->{if(seq!=warmGen||destroyed||url.startsWith("local:")||url.equals(activeTrack))return;try{String src=resolve(url);if(seq==warmGen){warmCache.clear();warmTimes.clear();warmAt=System.currentTimeMillis();warmCache.put(url,src);warmTimes.put(url,warmAt);}}catch(Exception ignored){}});}
 public void play(String url){playAttempt(url,false);}
 private void playAttempt(String url,boolean retry){h.post(()->{if(destroyed||(retry&&(!wantsPlay||!url.equals(activeTrack))))return;if(!retry)sameTrackRetries=0;try{startService(new Intent(this,PlaybackService.class));}catch(IllegalStateException ignored){}waitingNetwork=false;if(!url.equals(activeTrack))resumeMs=0;if(sleepAtTrackEnd&&!url.equals(activeTrack)){sleepAtTrackEnd=false;emit("sleepCanceled",true);}int seq=++generation;boolean overlap=crossfadeEnabled&&(activeTrack==null||!activeTrack.startsWith("local:"))&&!url.startsWith("local:")&&!sleepAtTrackEnd&&ready&&wantsPlay&&player!=null&&player.isPlaying()&&!url.equals(activeTrack);fadeRequested=false;if(overlap){finishFade();fadingOut=player;fadeLength=Math.max(100,Math.min(crossfadeMs,player.getDuration()-player.getCurrentPosition()));fadeWaiting=true;player=null;ready=false;}else release();activeTrack=url;fallbackUsed=false;fallbackPosition=resumeMs;resumeMs=0;wantsPlay=true;wake();emit("playing",false);fail("Conectando…");long started=SystemClock.elapsedRealtime();h.postDelayed(()->{if(seq==generation&&!ready&&!destroyed&&wantsPlay){playbackError("No se pudo iniciar el audio: tiempo de conexión agotado");}},30000);if(nextPlayer!=null&&url.equals(nextUrl)){boolean prepared=nextReady;FastAudioPlayer p=nextPlayer;nextPlayer=null;nextUrl=null;nextReady=false;nextGeneration++;player=p;try{if(overlap)p.setVolume(0f,0f);attachPlayback(p,seq,started);if(prepared)beginPlayback(p,seq,started);else h.postDelayed(()->{if(seq==generation&&player==p&&!ready)fallbackPlayback(seq,0,"Tiempo de preparación agotado");},12000);}catch(Exception e){playbackError("Error al iniciar: "+e.getMessage());}return;}clearNext();if(url.startsWith("local:")){fileIo.execute(()->{try{File original=localFile(url);File source=AudioTags.playbackCopy(original,getCacheDir());h.post(()->{if(destroyed||seq!=generation)return;try{FastAudioPlayer p=new FastAudioPlayer(PlaybackService.this,true);player=p;p.setDataSource(source.getAbsolutePath());attachPlayback(p,seq,started);p.prepareAsync();}catch(Exception e){playbackError("No se pudo abrir el archivo local: "+e.getMessage());}});}catch(Exception e){h.post(()->{if(seq==generation&&!destroyed)playbackError("No se pudo preparar archivo local: "+e.getMessage());});}});return;}audioIo.execute(()->{if(seq!=generation||destroyed)return;try{String cached=warmTimes.getOrDefault(url,0L)>System.currentTimeMillis()-60000?warmCache.get(url):null;String src=cached!=null?cached:resolve(url);h.post(()->{if(destroyed||seq!=generation)return;try{FastAudioPlayer p=new FastAudioPlayer(PlaybackService.this);player=p;p.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());p.setDataSource(src);attachPlayback(p,seq,started);p.prepareAsync();h.postDelayed(()->{if(seq==generation&&player==p&&!ready)fallbackPlayback(seq,p.getCurrentPosition(),"Tiempo de preparación agotado");},12000);}catch(Exception e){playbackError("Error al preparar: "+e.getMessage());}});}catch(Exception e){h.post(()->{if(seq==generation&&!destroyed)fallbackPlayback(seq,0,"No se pudo reproducir: "+HiKibiAudioEngine.message(e));});}});});}
 public void toggle(){h.post(()->{wake();if(player==null&&activeTrack!=null){if(wantsPlay){pause();return;}play(activeTrack);return;}if(player==null||!ready){if(fadingOut!=null){finishFade();wantsPlay=false;emit("playing",false);}return;}try{if(wantsPlay){finishFade();wantsPlay=false;player.pause();}else{wantsPlay=true;player.start();}emit("playing",player.isPlaying());fail(player.isPlaying()?"Reproduciendo":"En pausa");}catch(Exception e){playbackError("Error de control: "+e.getMessage());}});}
 public void seek(int ms){h.post(()->{finishFade();fadeRequested=false;if(ready&&player!=null)try{player.seekTo(Math.max(0,Math.min(ms,player.getDuration())));}catch(Exception e){fail("No se pudo adelantar");}});}
 public void sleepAfter(int seconds){h.post(()->{sleepAtTrackEnd=false;sleepDeadline=seconds>0&&seconds<=604800?SystemClock.elapsedRealtime()+seconds*1000L:0;});}
 public void sleepAtEnd(){h.post(()->{finishFade();fadeRequested=false;sleepDeadline=0;sleepAtTrackEnd=true;});}
 public void pause(){h.post(()->{queueRevision++;recommendationPending=false;waitingForRecommendation=false;waitingNetwork=false;finishFade();wantsPlay=false;if(!ready)emit("playing",false);if(ready&&player!=null){try{player.pause();emit("playing",false);fail("En pausa");}catch(Exception e){playbackError("Error al pausar");}}});}
 public void crossfadeSettings(boolean enabled,int seconds){h.post(()->{crossfadeEnabled=enabled;crossfadeMs=Math.max(1000,Math.min(12000,seconds*1000));settingsReceived=true;PlaybackOptions.save(this,enabled,crossfadeMs);if(!enabled){finishFade();fadeRequested=false;}});}
void initPipe(){NewPipe.init(new Downloader(){@Override public org.schabi.newpipe.extractor.downloader.Response execute(org.schabi.newpipe.extractor.downloader.Request r)throws IOException {Request.Builder q=new Request.Builder().url(r.url()); for(var e:r.headers().entrySet())for(String v:e.getValue())q.addHeader(e.getKey(),v); byte[] data=r.dataToSend(); if(q.build().header("User-Agent")==null)q.header("User-Agent","Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36");q.method(r.httpMethod(),data==null?(r.httpMethod().equals("POST")?RequestBody.create(new byte[0],null):null):RequestBody.create(data,null));try(Response s=pipeHttp.newCall(q.build()).execute()){android.util.Log.i("HiKibiNetwork",s.request().url().host()+" HTTP "+s.code());return new org.schabi.newpipe.extractor.downloader.Response(s.code(),s.message(),s.headers().toMultimap(),s.body()==null?"":s.body().string(),s.request().url().toString());}}});}
static final OkHttpClient pipeHttp=new OkHttpClient.Builder().callTimeout(25,TimeUnit.SECONDS).build();
 static PlaybackService active;
 MainActivity observer;
 SessionPlayer facade;
 MediaSession session;
 android.net.ConnectivityManager network;
 int resumeMs;
 boolean waitingNetwork,settingsReceived;
 long lastSave;
 JSONObject state=new JSONObject();
 JSONArray queue=new JSONArray();
 int index=-1;
 final class Local extends Binder { PlaybackService owner(){return PlaybackService.this;} }
 @Override public IBinder onBind(Intent i){return "local".equals(i.getAction())?new Local():super.onBind(i);}
 @Override public MediaSession onGetSession(MediaSession.ControllerInfo controller){return session;}
 SharedPreferences prefs(){return getSharedPreferences("native_session",MODE_PRIVATE);}
 boolean online(){android.net.NetworkCapabilities caps=network.getNetworkCapabilities(network.getActiveNetwork());return caps!=null&&caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED);}
 final android.net.ConnectivityManager.NetworkCallback callback=new android.net.ConnectivityManager.NetworkCallback(){
   void reconnect(){h.post(()->{if(!destroyed&&waitingNetwork&&wantsPlay&&activeTrack!=null&&online()){waitingNetwork=false;playAttempt(activeTrack,true);}});}
   @Override public void onAvailable(android.net.Network n){reconnect();}
   @Override public void onCapabilitiesChanged(android.net.Network n,android.net.NetworkCapabilities c){if(c.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED))reconnect();}
 };
 @Override public void onCreate(){
   super.onCreate();
   active=this;
   am=getSystemService(AudioManager.class);
   network=getSystemService(android.net.ConnectivityManager.class);
   network.registerDefaultNetworkCallback(callback);
   initPipe();
   PlaybackOptions.load(this);
   try{
     state=new JSONObject(prefs().getString("queue","{}"));
     if(state.has("items")){
       queue=state.getJSONArray("items");
       index=prefs().getInt("index",-1);
       activeTrack=item().optString("source",null);
       resumeMs=prefs().getInt("position",0);
     }
   }catch(Exception ignored){}
   facade=new SessionPlayer(this);
   Intent launch=getPackageManager().getLaunchIntentForPackage(getPackageName());
   MediaSession.Builder builder=new MediaSession.Builder(this,facade);
   if(launch!=null)builder.setSessionActivity(android.app.PendingIntent.getActivity(this,0,launch,android.app.PendingIntent.FLAG_IMMUTABLE|android.app.PendingIntent.FLAG_UPDATE_CURRENT));
   session=builder.build();
   refreshWidget();
 }
 void wake(){h.removeCallbacks(tick);h.post(tick);}
 void attach(MainActivity a){queueRevision++;recommendationPending=false;waitingForRecommendation=false;observer=a;publish();if(ready){a.emit("ready",player.getDuration());a.emit("playing",player.isPlaying());}wake();}
 void detach(MainActivity a){if(observer==a){observer=null;checkpoint(true);if(wantsPlay&&ready)preload();else if(!wantsPlay&&!resumeFocus)stopSelf();}}
 JSONObject item(){JSONObject t=queue.optJSONObject(index);return t==null?new JSONObject():t;}
 int position(){return ready&&player!=null?player.getCurrentPosition():Math.max(resumeMs,fallbackPosition);}
 void publish(){
   if(observer==null||activeTrack==null||queue.length()==0)return;
   try{observer.emit("nativeSession",new JSONObject().put("items",queue).put("index",index).put("position",position()).put("live",player!=null||wantsPlay));}catch(JSONException ignored){}
 }
 void checkpoint(boolean force){
   long now=SystemClock.elapsedRealtime();
   if(activeTrack==null||(!force&&now-lastSave<5000)||!activeTrack.equals(item().optString("source")))return;
   lastSave=now;
   prefs().edit().putInt("index",index).putInt("position",position()).apply();
 }
 void syncQueue(String raw){
   h.post(()->{
     if(destroyed)return;
     try{
       JSONObject data=new JSONObject(raw);
       JSONArray items=data.getJSONArray("items");
       int cursor=data.getInt("index");
       if(items.optJSONObject(cursor)==null)return;
       if(!data.optBoolean("selecting")&&activeTrack!=null&&!activeTrack.equals(items.getJSONObject(cursor).optString("source")))return;
       queueRevision++;recommendationPending=false;waitingForRecommendation=false;recommendationAttempt=0;state=data;queue=items;index=cursor;played.clear();for(int i=0;i<items.length();i++)if(items.optJSONObject(i).optBoolean("visited"))played.add(i);
       prefs().edit().putString("queue",raw).putInt("index",index).putInt("position",item().optString("source").equals(activeTrack)?position():0).apply();
       facade.refresh();
     }catch(JSONException ignored){}
   });
 }
 void emit(String event,Object data){
   if(destroyed)return;
   if(observer!=null)observer.emit(event,data);if(event.equals("playing")&&wantsPlay&&!waitingNetwork)wake();
   if(event.equals("playing")||event.equals("ready")||event.equals("audioError")){
     facade.refresh();refreshWidget();checkpoint(true);
     if(event.equals("ready")&&observer==null)preload();if(!wantsPlay&&!resumeFocus&&!event.equals("ready"))h.postDelayed(()->{if(!wantsPlay&&!resumeFocus&&observer==null)stopSelf();},30000);
   }
 }
 int target(int direction){
   int size=queue.length();
   int mode=state.optInt("repeat");
   int planned=state.optInt("planned",-1);
   if(direction>0&&mode==2)return index;
   if(direction>0&&available(planned))return planned;
   if(direction>0&&state.optBoolean("shuffle")){
     ArrayList<Integer> remaining=new ArrayList<>();
     for(int i=0;i<size;i++)if(i!=index&&available(i)&&!played.contains(i))remaining.add(i);
     if(remaining.isEmpty()&&mode==1){
       played.clear();
       for(int i=0;i<size;i++)if(i!=index&&available(i))remaining.add(i);
     }
     if(remaining.isEmpty())return -1;
     int chosen=remaining.get(ThreadLocalRandom.current().nextInt(remaining.size()));
     try{state.put("planned",chosen);}catch(JSONException ignored){}
     return chosen;
   }
   int cursor=index;
   for(int i=0;i<size;i++){
     cursor=NativeQueue.target(cursor,size,direction,mode,-1);
     if(cursor<0||available(cursor))return cursor;
   }
   return -1;
 }
 final Set<Integer> played=new HashSet<>();
 boolean available(int i){
   JSONObject t=queue.optJSONObject(i);
   return t!=null&&t.optBoolean("available",true);
 }
 final ExecutorService recommendationIo=Executors.newSingleThreadExecutor();
 boolean recommendationPending=false,waitingForRecommendation=false;
 int recommendationAttempt=0,queueRevision=0;
 boolean nativeAutoEnabled(){return observer==null&&state.optBoolean("autoplay",false)&&state.optInt("repeat")==0&&online();}
 JSONArray recentHistory(){try{return new JSONArray(getSharedPreferences("hibi-ui-state",MODE_PRIVATE).getString("history","[]"));}catch(Exception e){return new JSONArray();}}
 void extendNative(boolean waiting){
   if(!nativeAutoEnabled()||activeTrack==null)return;
   if(waiting)waitingForRecommendation=true;
   if(recommendationPending||recommendationAttempt>=15)return;
   int remaining=0;for(int i=index+1;i<queue.length();i++)if(available(i)&&!played.contains(i))remaining++;
   if(!waiting&&remaining>5)return;
   final int revision=queueRevision;
   final String query=QueueRecommendations.query(item(),recentHistory(),recommendationAttempt++);
   if(query.isEmpty())return;
   recommendationPending=true;
   recommendationIo.execute(()->{
     JSONArray result;try{result=engine.search(query);}catch(Exception e){result=new JSONArray();}
     final JSONArray found=result;
     h.post(()->{
       if(destroyed||revision!=queueRevision)return;
       recommendationPending=false;
       if(!nativeAutoEnabled())return;
       JSONArray extra=QueueRecommendations.select(queue,recentHistory(),found);
       for(int i=0;i<extra.length();i++)queue.put(extra.optJSONObject(i));
       if(extra.length()>0){
         recommendationAttempt=0;
         prefs().edit().putString("queue",state.toString()).apply();
         if(waitingForRecommendation){waitingForRecommendation=false;advance(1);}else preload();
       }else if(recommendationAttempt<15)h.postDelayed(()->{if(revision==queueRevision)extendNative(waitingForRecommendation);},1800);
     });
   });
 }
 void preload(){
   int next=target(1);
   if(next>=0&&next!=index&&state.optBoolean("preload",true))prepareNext(new JSONArray().put(queue.optJSONObject(next).optString("source")).toString());
   extendNative(false);
 }
 void advance(int direction){
   int next=target(direction);
   if(next<0){if(direction>0)extendNative(true);return;}
   played.add(index);index=next;state.remove("planned");try{state.put("index",index);for(int i=0;i<queue.length();i++){JSONObject entry=queue.optJSONObject(i);if(entry!=null)entry.put("visited",played.contains(i));}}catch(JSONException ignored){}prefs().edit().putString("queue",state.toString()).putInt("index",index).putInt("position",0).apply();
   resumeMs=0;
   play(item().optString("source"));
   h.post(()->{publish();preload();});
 }
 void command(String cmd){
   if(cmd.equals("toggle"))toggle();
   else if(observer!=null)observer.emit("nativeStep",cmd.equals("next")?1:-1);
   else advance(cmd.equals("next")?1:-1);
 }
 android.graphics.Bitmap widgetCover;
 String widgetUrl="";
 void refreshWidget(){
   String url=item().optString("image");
   if(!widgetUrl.equals(url)){
     widgetUrl=url;
     widgetCover=null;
     android.appwidget.AppWidgetManager manager=android.appwidget.AppWidgetManager.getInstance(this);
     if(url.startsWith("https://")&&manager.getAppWidgetIds(new ComponentName(this,MusicWidget.class)).length>0){
       fileIo.execute(()->{
         android.graphics.Bitmap image=Artwork.widget(this,url);
         h.post(()->{if(!destroyed&&widgetUrl.equals(url)&&image!=null){widgetCover=image;refreshWidget();}});
       });
     }
   }
   MusicWidget.refresh(this,item().optString("title","HiKibi Box"),item().optString("artist"),ready&&player.isPlaying(),widgetCover);
 }
 @Override public void onDestroy(){
   checkpoint(true);destroyed=true;active=null;observer=null;
   network.unregisterNetworkCallback(callback);
   generation++;clearNext();release();am.abandonAudioFocus(focusListener);
   h.removeCallbacksAndMessages(null);
   audioIo.shutdownNow();warmIo.shutdownNow();fileIo.shutdownNow();recommendationIo.shutdownNow();
   session.release();facade.release();super.onDestroy();
 }
}
