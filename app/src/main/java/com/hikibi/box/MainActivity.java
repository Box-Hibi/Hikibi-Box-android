package com.hikibi.box;
import android.app.Activity;import android.os.*;import android.media.*;import android.webkit.*;import android.net.Uri;import org.json.*;import java.util.*;import java.util.concurrent.*;import java.io.*;import okhttp3.*;import org.schabi.newpipe.extractor.*;import org.schabi.newpipe.extractor.downloader.Downloader;import org.schabi.newpipe.extractor.stream.*;import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory;
public class MainActivity extends PerfHost {
 @Override public float[] spectrum10(boolean enabled){
  if(player==null)return new float[0];
  player.level.spectrumOn=enabled;
  return enabled?player.level.spectrum():new float[0];
 }
 @Override public float[] wave4(){return player==null?new float[0]:player.level.wave();}
 boolean hybrid,preciseUi;
 long sentProgress;
 Future<?> foregroundResolve;
 void cancelResolve(){
  Future<?> f=foregroundResolve;foregroundResolve=null;
  if(f!=null&&!f.isDone())f.cancel(true);
 }
 String perfEdition;
 final java.util.concurrent.ConcurrentHashMap<String,FutureTask<String>> resolving = new java.util.concurrent.ConcurrentHashMap<>();
 private void refreshTick(){h.removeCallbacks(tick);h.post(tick);}
 private int cadence(){
  if(sleepDeadline>0 && sleepDeadline-SystemClock.elapsedRealtime()<1100)return 120;
  if(crossfadeEnabled && nextReady && ready && wantsPlay)return 150;
  if(background74&&bubbleActive6())return ready&&wantsPlay?230:600; if(!ready||!wantsPlay)return background74?2500:900;
  if(background74)return nextReady&&crossfadeEnabled?700:2000;
  return preciseUi?150:350;
 }
 @Override public void onTrimMemory(int level){
  super.onTrimMemory(level);if(level>=20){warmCache.clear();warmTimes.clear();if(!lyricIo.isShutdown())lyricIo.execute(()->novaBridge.lyrics58Cache.clear());engine.clear();}
  if(level>=android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN && web!=null && !destroyed){
   web.evaluateJavascript("window.perfTrim?.()",null);
  }
 }

 long controlsUpdate76; long checkpointAt; boolean background74=false; long recoveryAt; int recoveryCount; String recoveryTrack;
 void restore75(){PlaybackService service=PlaybackService.active;if(service==null||!service.owns())return;FastAudioPlayer restoredPlayer=service.take();if(restoredPlayer==null){h.postDelayed(()->{if(!destroyed&&player==null)restore75();},500);return;}if(player!=null){restoredPlayer.release();return;}player=restoredPlayer;activeTrack=service.currentTrack();wantsPlay=service.intended();ready=true;int token=++generation;attachPlayback(player,token,SystemClock.elapsedRealtime());focus();try{JSONObject state=new JSONObject(getSharedPreferences("hibi-ui-state",MODE_PRIVATE).getString("hb-session","{}"));state.put("position",player.getCurrentPosition());state.put("duration",player.getDuration());state.put("playing",wantsPlay);emit("nativeRestore75",state);}catch(Exception ignored){}emit("ready",player.getDuration());emit("playing",player.isPlaying());}
 void checkpoint74(){if(!ready||player==null||activeTrack==null)return;long now=SystemClock.elapsedRealtime();if(now-checkpointAt<(background74?15000:10000))return;checkpointAt=now;try{getSharedPreferences("playback74",MODE_PRIVATE).edit().putString("track",activeTrack).putInt("position",player.getCurrentPosition()).putBoolean("playing",wantsPlay).apply();}catch(Exception ignored){}}
 void service74(){boolean needed=wantsPlay&&activeTrack!=null;if(needed&&PlaybackService.active!=null)PlaybackService.active.keepAwake(true);else if(!needed&&PlaybackService.active!=null)PlaybackService.active.keepAwake(false);}

 final ExecutorService artist66Io=Executors.newFixedThreadPool(2), artwork56Io=Executors.newSingleThreadExecutor();
 final HiKibiAudioEngine engine=new HiKibiAudioEngine(); boolean uiReady=false; final ArrayList<String> pendingEvents=new ArrayList<>();
 final ExecutorService offlineIo=Executors.newFixedThreadPool(3); final ConcurrentHashMap<String,Boolean> pausedDownloads=new ConcurrentHashMap<>(); String pendingOfflineTrack; android.net.ConnectivityManager connectivity; android.net.ConnectivityManager.NetworkCallback netCallback; MusicControls controls; ValueCallback<Uri[]> imagePicker; WebView web; FastAudioPlayer player; boolean ready=false; boolean smokeLogged=false; boolean wantsPlay=true; boolean resumeFocus=false; final ExecutorService fileIo=Executors.newSingleThreadExecutor(); AudioManager am; final AudioManager.OnAudioFocusChangeListener focusListener=this::onAudioFocus12;
 void onAudioFocus12(int change){
  if(destroyed||activeTrack==null)return;
  try{
   switch(change){
    case AudioManager.AUDIOFOCUS_LOSS:
    case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT:
     // Android can report the same temporary interruption more than once.
     resumeFocus=change==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT&&(resumeFocus||wantsPlay);
     wantsPlay=false;finishFade();
     if(ready&&player!=null)player.pause();
     break;
    case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK:
     if(ready&&player!=null)player.setVolume(.25f,.25f);
     if(fadingOut!=null)fadingOut.setVolume(.25f,.25f);
     return;
    case AudioManager.AUDIOFOCUS_GAIN:
     if(ready&&player!=null)player.setVolume(1f,1f);
     if(!resumeFocus)return;
     resumeFocus=false;
     if(player==null&&foregroundResolve==null)return;
     wantsPlay=true;
     if(ready&&player!=null)player.start();
     break;
    default:return;
   }
   emit("playing",ready&&player!=null&&player.isPlaying());
   sentProgress=0;refreshTick();
   if(controls!=null)controls.update();
  }catch(Exception e){android.util.Log.w("HiKibiAudio","Audio focus transition",e);}
 }
 @Override public void overlayPlay12(){
  // The floating control stays usable when the WebView is suspended.
  if(!destroyed)novaBridge.control9("toggle");
 }
 volatile int generation=0; volatile int searchGen=0; volatile boolean destroyed=false; final Handler h=new Handler(Looper.getMainLooper()); final ExecutorService searchIo=Executors.newFixedThreadPool(2); final ExecutorService io=Executors.newFixedThreadPool(2); final ExecutorService audioIo=Executors.newFixedThreadPool(3); final ExecutorService lyricIo=Executors.newSingleThreadExecutor(); final ExecutorService warmIo=Executors.newFixedThreadPool(2); final Map<String,String> warmCache=new ConcurrentHashMap<>(); final Map<String,Long> warmTimes=new ConcurrentHashMap<>(); volatile long warmAt=0; FastAudioPlayer nextPlayer; volatile String nextUrl; boolean nextReady; volatile int nextGeneration; volatile int warmGen=0; final OkHttpClient http=new OkHttpClient.Builder().callTimeout(25,TimeUnit.SECONDS).build();

 @Override public void onCreate(Bundle b){super.onCreate(b);perfEdition="B";hybrid=true;if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED&&!getPreferences(0).getBoolean("askedNotifications",false)){getPreferences(0).edit().putBoolean("askedNotifications",true).apply();requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},95);}am=(AudioManager)getSystemService(AUDIO_SERVICE);setVolumeControlStream(AudioManager.STREAM_MUSIC); NewPipe.init(new Downloader(){@Override public org.schabi.newpipe.extractor.downloader.Response execute(org.schabi.newpipe.extractor.downloader.Request r)throws IOException {Request.Builder q=new Request.Builder().url(r.url()); for(var e:r.headers().entrySet())for(String v:e.getValue())q.addHeader(e.getKey(),v); byte[] data=r.dataToSend(); if(q.build().header("User-Agent")==null)q.header("User-Agent","Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36");q.method(r.httpMethod(),data==null?(r.httpMethod().equals("POST")?RequestBody.create(new byte[0],null):null):RequestBody.create(data,null));return PlayerTransport.fetch(http,q.build());}});
 web=new WebView(this);web.getSettings().setJavaScriptEnabled(true);web.getSettings().setDomStorageEnabled(true);web.getSettings().setSupportZoom(false);web.getSettings().setBuiltInZoomControls(false);web.getSettings().setDisplayZoomControls(false);web.getSettings().setAllowFileAccess(false);web.getSettings().setAllowContentAccess(true);web.setOnLongClickListener(v->true);web.setLongClickable(false);web.setWebViewClient(new WebViewClient(){@Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest req){String url=req.getUrl().toString();if(url.startsWith("https://hikibi.local/motion.mp4")){try{File f=new File(getFilesDir(),"motion.mp4");long size=f.length(),start=0,end=size-1;String range=req.getRequestHeaders().get("Range");if(range==null)range=req.getRequestHeaders().get("range");boolean partial=range!=null&&range.matches("bytes=[0-9]+-[0-9]*");if(partial){String[] parts=range.substring(6).split("-",-1);start=Long.parseLong(parts[0]);if(!parts[1].isEmpty())end=Math.min(end,Long.parseLong(parts[1]));}if(start> end||size==0)throw new IOException("Range");FileInputStream in=new FileInputStream(f);in.getChannel().position(start);final long limit=end-start+1;InputStream bounded=new FilterInputStream(in){long left=limit;public int read()throws IOException{if(left<=0)return -1;int n=super.read();if(n>=0)left--;return n;}public int read(byte[] b,int off,int len)throws IOException{if(left<=0)return -1;int n=super.read(b,off,(int)Math.min(left,len));if(n>0)left-=n;return n;}};Map<String,String> headers=new HashMap<>();headers.put("Accept-Ranges","bytes");headers.put("Content-Length",String.valueOf(limit));headers.put("Access-Control-Allow-Origin","*");if(partial)headers.put("Content-Range","bytes "+start+"-"+end+"/"+size);return new WebResourceResponse("video/mp4",null,partial?206:200,partial?"Partial Content":"OK",headers,bounded);}catch(Exception e){return new WebResourceResponse("text/plain","UTF-8",404,"Not Found",Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));}}return super.shouldInterceptRequest(v,req);}@Override public void onPageFinished(WebView v,String url){if(getIntent().getBooleanExtra("smoke",false))h.postDelayed(()->v.evaluateJavascript("window.hbSmoke && window.hbSmoke()",null),2000);}@Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return !r.getUrl().toString().startsWith("file:///android_asset/");}});web.setWebChromeClient(new WebChromeClient(){@Override public boolean onConsoleMessage(ConsoleMessage msg){android.util.Log.w("HiKibiWeb",msg.message()+" @ "+msg.sourceId()+":"+msg.lineNumber());return true;}@Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams params){if(imagePicker!=null)imagePicker.onReceiveValue(null);imagePicker=cb;android.content.Intent i=new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);i.setType(java.util.Arrays.asList(params.getAcceptTypes()).contains("application/json")?"application/json":"image/*");i.addCategory(android.content.Intent.CATEGORY_OPENABLE);try{startActivityForResult(i,92);}catch(Exception e){imagePicker=null;cb.onReceiveValue(null);}return true;}});web.addJavascriptInterface(novaBridge,"Native");setContentView(web);bindPerf(web);web.loadUrl("file:///android_asset/index.html");controls=new MusicControls(this);connectivity=(android.net.ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);netCallback=new android.net.ConnectivityManager.NetworkCallback(){@Override public void onAvailable(android.net.Network n){h.post(()->publishNetwork());}@Override public void onLost(android.net.Network n){h.post(()->publishNetwork());}@Override public void onCapabilitiesChanged(android.net.Network n,android.net.NetworkCapabilities c){h.post(()->publishNetwork());}};try{connectivity.registerDefaultNetworkCallback(netCallback);}catch(Exception ignored){}h.post(tick);}
 void emit(String event,Object data){String js="window.receive("+JSONObject.quote(event)+","+(data instanceof String?JSONObject.quote((String)data):data.toString())+")";h.post(()->{if(destroyed||web==null)return;if(!uiReady){if(pendingEvents.size()<200)pendingEvents.add(js);return;}web.evaluateJavascript(js,null);});}
 void fail(String s){emit("status",s);} void diag(String s){android.util.Log.i("HiKibiAudio",s);emit("diagnostic",s);} void playbackError(String s){resumeFocus=false;clockPerf(0,0,false);checkpoint74();wantsPlay=false;generation++;android.util.Log.e("HiKibiAudio",s);String failedTrack=activeTrack;if(failedTrack!=null&&!failedTrack.startsWith("local:")){engine.invalidate(failedTrack);warmCache.remove(failedTrack);warmTimes.remove(failedTrack);}release();fail(s);emit("audioError",s);} boolean focus(){return am.requestAudioFocus(focusListener,AudioManager.STREAM_MUSIC,AudioManager.AUDIOFOCUS_GAIN)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED;} void release(){finishFade();ready=false;if(player!=null){player.release();player=null;}}
 FastAudioPlayer fadingOut; boolean fadeWaiting=false; long fadeStart; int fadeLength; boolean fadeRequested=false; boolean crossfadeEnabled=true; int crossfadeMs=5000;
 void finishFade(){fadeWaiting=false;h.removeCallbacks(fadeRamp);if(fadingOut!=null){try{fadingOut.release();}catch(Exception ignored){}fadingOut=null;}if(player!=null)try{player.setVolume(1f,1f);}catch(Exception ignored){}}
 final Runnable fadeRamp=new Runnable(){public void run(){if(destroyed||fadingOut==null||fadeWaiting||player==null)return;try{if(!player.isPlaying()){if(!wantsPlay||!fadingOut.isPlaying()){finishFade();return;}fadeStart=SystemClock.elapsedRealtime();try{fadingOut.setVolume(1f,1f);player.setVolume(0f,0f);}catch(Exception ignored){}h.postDelayed(this,40);return;}float x=Math.max(0f,Math.min(1f,(SystemClock.elapsedRealtime()-fadeStart)/(float)Math.max(1,fadeLength)));fadingOut.setVolume((float)Math.cos(x*Math.PI/2),(float)Math.cos(x*Math.PI/2));player.setVolume((float)Math.sin(x*Math.PI/2),(float)Math.sin(x*Math.PI/2));if(x>=1f)finishFade();else h.postDelayed(this,40);}catch(Exception e){finishFade();}}};
 void fadeTick(){if(fadingOut!=null||activeTrack!=null&&activeTrack.startsWith("local:"))return;if(!crossfadeEnabled||sleepAtTrackEnd||sleepDeadline>0||fadeRequested||!ready||!wantsPlay||player==null||!nextReady||nextPlayer==null||nextUrl==null||nextUrl.equals(activeTrack))return;try{int d=player.getDuration(),p=player.getCurrentPosition(),n=nextPlayer.getDuration();if(player.isPlaying()&&d>0&&n>0&&d-p>350&&d-p<=Math.min(crossfadeMs,Math.min(d/5,n/5))){fadeRequested=true;emit("crossfadeReady",nextUrl);}}catch(Exception ignored){}}
 long sleepDeadline=0; boolean sleepAtTrackEnd=false; final Runnable tick=new Runnable(){public void run(){if(destroyed)return;fadeTick();if(sleepDeadline>0&&SystemClock.elapsedRealtime()>=sleepDeadline){sleepDeadline=0;finishFade();wantsPlay=false;resumeFocus=false;if(player!=null&&ready)try{player.pause();}catch(Exception ignored){}emit("playing",false);emit("sleepEnded",true);fail("En pausa");}if(ready&&player!=null)try{if(getIntent().getBooleanExtra("smoke",false)&&!smokeLogged&&player.isPlaying()&&player.getCurrentPosition()>1500){smokeLogged=true;android.util.Log.i("HiKibiAudio","playback advanced");}JSONObject j=new JSONObject();j.put("position",player.getCurrentPosition());j.put("duration",player.getDuration());j.put("playing",player.isPlaying());long stamp=SystemClock.elapsedRealtime();
   tick6(background74,j.optInt("position"),j.optBoolean("playing"),controls==null?null:controls.cover);
 if(!background74 || stamp-sentProgress>= (hybrid?5000:1800)){
   if(!background74)clockPerf(j.optInt("position"),j.optInt("duration"),j.optBoolean("playing"));
   emit("progress",j);sentProgress=stamp;
 }}catch(Exception ignored){}checkpoint74();service74();if(controls!=null&&SystemClock.elapsedRealtime()-controlsUpdate76>=(hybrid?(background74?5000:1300):(background74?3200:1000))){controlsUpdate76=SystemClock.elapsedRealtime();controls.update();}h.postDelayed(this,cadence());}};
 int audioScore(AudioStream a){String fmt=String.valueOf(a.getFormat()).toUpperCase(Locale.ROOT);return (fmt.contains("WEBM")||fmt.contains("OPUS")?0:fmt.contains("M4A")?500:1000)+Math.abs(a.getAverageBitrate()-("low".equals(getSharedPreferences("audio",MODE_PRIVATE).getString("quality","high"))?64:"normal".equals(getSharedPreferences("audio",MODE_PRIVATE).getString("quality","high"))?128:160));}
 String resolve(String url)throws Exception{
   String quality=getSharedPreferences("audio",MODE_PRIVATE).getString("quality","high");
   String key=quality+"|"+url;
   FutureTask<String> task=new FutureTask<>(()->engine.resolve(url,quality));
   FutureTask<String> active=resolving.putIfAbsent(key,task);
   if(active==null){active=task;task.run();}
   try{return active.get();}
   catch(ExecutionException e){if(e.getCause() instanceof Exception)throw (Exception)e.getCause();throw e;}
   finally{if(active==task)resolving.remove(key,task);}
 }
 File musicDir(){File f=new File(getFilesDir(),"music");f.mkdirs();return f;}
 File localFile(String id)throws IOException{String name=id.substring(6);if(!name.matches("[A-Za-z0-9._-]+"))throw new IOException("Archivo inválido");File f=new File(musicDir(),name);if(!f.isFile())throw new IOException("Archivo local no disponible");return f;}
 File storeAudio(InputStream input,String name,String kind)throws IOException{String safe=(name==null?"audio":name).replaceAll("[^A-Za-z0-9._-]","_");if(safe.length()>100)safe=safe.substring(safe.length()-100);File f=new File(musicDir(),kind+"_"+UUID.randomUUID()+"_"+safe);try(InputStream in=input;OutputStream out=new FileOutputStream(f)){byte[] buf=new byte[32768];long total=0;int n;while((n=in.read(buf))!=-1){total+=n;if(total>150L*1024*1024)throw new IOException("Archivo demasiado grande");out.write(buf,0,n);}if(total==0)throw new IOException("Archivo vacío");}catch(Exception e){f.delete();throw new IOException(e);}return f;}
 void publishLocal(){
  Set<String> managed=new HashSet<>();
  for(Object value:offlinePrefs().getAll().values())try{
   managed.add(new JSONObject(String.valueOf(value)).getString("localUrl"));
  }catch(JSONException ignored){}
  JSONArray arr=new JSONArray();File[] files=musicDir().listFiles();if(files!=null)for(File f:files){if(!f.isFile()||managed.contains("local:"+f.getName()))continue;MediaMetadataRetriever m=new MediaMetadataRetriever();try{m.setDataSource(f.getAbsolutePath());String title=m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE),artist=m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST),d=m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);JSONObject o=new JSONObject();o.put("url","local:"+f.getName());o.put("title",title==null?f.getName().replaceFirst("^(import|download)_[0-9a-f-]{36}_",""):title);o.put("artist",artist==null?"Audio local":artist);o.put("duration",d==null?0:Long.parseLong(d)/1000);byte[] picture=m.getEmbeddedPicture();o.put("image",picture!=null&&picture.length<2000000?"data:image/jpeg;base64,"+android.util.Base64.encodeToString(picture,android.util.Base64.NO_WRAP):"");o.put("download",f.getName().startsWith("download_"));arr.put(o);}catch(Exception ignored){}finally{try{m.release();}catch(Exception ignored){}}}emit("localTracks",arr);}
 String exportData;
 @Override public void onActivityResult(int req,int result,android.content.Intent data){super.onActivityResult(req,result,data);
 if(req==832){if(result==RESULT_OK&&data!=null&&data.getData()!=null)readNovaBackup(data.getData());return;}if(req==831){String body=exportData;exportData=null;
 if(result==RESULT_OK&&body!=null&&data!=null&&data.getData()!=null){
   fileIo.execute(()->{try(OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){
    out.write(body.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    emit("perfBackup","Copia guardada");
   }catch(Exception e){emit("perfBackup","No se pudo guardar la copia");}});
 }return;}if(req==96){if(result==RESULT_OK&&data!=null&&data.getData()!=null){Uri u=data.getData();fileIo.execute(()->{File tmp=new File(getFilesDir(),"motion.tmp"),dest=new File(getFilesDir(),"motion.mp4");try(InputStream in=getContentResolver().openInputStream(u);OutputStream out=new FileOutputStream(tmp)){if(in==null)throw new IOException("Video no disponible");byte[] buf=new byte[65536];long size=0;int n;while((n=in.read(buf))!=-1){size+=n;if(size>200L*1024*1024)throw new IOException("Video demasiado grande");out.write(buf,0,n);}if(size==0)throw new IOException("Video vacío");out.flush();if(!tmp.renameTo(dest))throw new IOException("No se pudo guardar video");emit("motionReady",true);}catch(Exception e){tmp.delete();emit("motionError",e.getMessage());}});}return;}if(req==94){if(result==RESULT_OK&&data!=null&&data.getData()!=null){Uri root=data.getData();fileIo.execute(()->{int count=importTree(root,android.provider.DocumentsContract.getTreeDocumentId(root),0);emit("localMessage",count+" archivos importados");publishLocal();});}return;}if(req==93){String raw=pendingOfflineTrack;pendingOfflineTrack=null;if(raw!=null&&result==RESULT_OK&&data!=null&&data.getData()!=null){Uri u=data.getData();offlineIo.execute(()->{String key="";File f=null;try{JSONObject t=new JSONObject(raw);key=t.getString("url");String name="audio";try(android.database.Cursor c=getContentResolver().query(u,new String[]{android.provider.OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst())name=c.getString(0);}InputStream in=getContentResolver().openInputStream(u);if(in==null)throw new IOException("Archivo no disponible");f=storeAudio(in,name,"download");linkOffline(t,f);}catch(Exception e){if(f!=null)f.delete();offlineResult(key,"No se pudo guardar: "+e.getMessage());}});}return;}if(req==92){if(imagePicker!=null){imagePicker.onReceiveValue(result==RESULT_OK&&data!=null&&data.getData()!=null?new Uri[]{data.getData()}:null);imagePicker=null;}return;}if(req!=91||result!=RESULT_OK||data==null)return;ArrayList<Uri> uris=new ArrayList<>();if(data.getClipData()!=null){for(int i=0;i<data.getClipData().getItemCount();i++)uris.add(data.getClipData().getItemAt(i).getUri());}else if(data.getData()!=null)uris.add(data.getData());fileIo.execute(()->{int count=0;for(Uri u:uris)try{String name="audio";try(android.database.Cursor c=getContentResolver().query(u,new String[]{android.provider.OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst())name=c.getString(0);}InputStream in=getContentResolver().openInputStream(u);if(in!=null){storeAudio(in,name,"import");count++;}}catch(Exception ignored){}emit("localMessage",count+" archivos importados");publishLocal();});}
 int importTree(Uri root,String id,int depth){if(depth>20)return 0;int count=0;Uri children=android.provider.DocumentsContract.buildChildDocumentsUriUsingTree(root,id);try(android.database.Cursor c=getContentResolver().query(children,new String[]{"document_id","_display_name","mime_type"},null,null,null)){if(c!=null)while(c.moveToNext()){String child=c.getString(0),name=c.getString(1),mime=c.getString(2);if("vnd.android.document/directory".equals(mime))count+=importTree(root,child,depth+1);else if(mime!=null&&mime.startsWith("audio/"))try{Uri u=android.provider.DocumentsContract.buildDocumentUriUsingTree(root,child);InputStream in=getContentResolver().openInputStream(u);if(in!=null){storeAudio(in,name,"import");count++;}}catch(Exception ignored){}}}catch(Exception ignored){}return count;}
 void publishNetwork(){boolean online=false;try{android.net.Network n=connectivity.getActiveNetwork();android.net.NetworkCapabilities c=connectivity.getNetworkCapabilities(n);online=c!=null&&c.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)&&c.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED);}catch(Exception ignored){}emit("network",online);if(online&&uiReady&&!destroyed)novaBridge.pumpAudio();}
 android.content.SharedPreferences offlinePrefs(){return getSharedPreferences("offline_index",MODE_PRIVATE);}
 synchronized void publishOffline(){JSONArray a=new JSONArray();for(String k:offlinePrefs().getAll().keySet())try{JSONObject o=new JSONObject(offlinePrefs().getString(k,""));localFile(o.getString("localUrl"));JSONObject track=o.getJSONObject("track");String cover=OfflineCover.read(this,k);if(!cover.isEmpty())track.put("cachedImage",cover);a.put(o);}catch(Exception ignored){}emit("offlineIndex",a);}
 void downloadProgress(String key,long bytes,long total,String state){downloadProgress(key,bytes,total,state,"");}
 void downloadProgress(String key,long bytes,long total,String state,String rate){try{JSONObject j=new JSONObject();j.put("url",key);j.put("bytes",bytes);j.put("total",total);j.put("state",state);j.put("rate",rate);emit("downloadProgress",j);}catch(Exception ignored){}}
 void offlineResult(String url,String message){JSONObject o=new JSONObject();try{o.put("url",url);o.put("message",message);emit("offlineResult",o);}catch(Exception ignored){}}
 void linkOffline(JSONObject track,File f)throws Exception{String url=track.getString("url");
 if(!f.isFile()||f.length()<64)throw new IOException("Audio incompleto");
 android.media.MediaExtractor check=new android.media.MediaExtractor();
 try{check.setDataSource(f.getAbsolutePath());boolean audio=false;for(int i=0;i<check.getTrackCount();i++){
  String mime=check.getTrackFormat(i).getString(android.media.MediaFormat.KEY_MIME);
  if(mime!=null&&mime.startsWith("audio/")){check.selectTrack(i);audio=check.getSampleTime()>=0;break;}
 }if(!audio)throw new IOException("Audio sin muestras");}finally{check.release();}
 downloadProgress(url,99,100,"running","Guardando en el dispositivo…");OfflineCover.save(this,track);if(!AudioTags.embed(this,f,track))android.util.Log.w("HiKibiTags","Metadata kept in offline index");JSONObject o=new JSONObject();o.put("track",track);o.put("localUrl","local:"+f.getName());String previous=offlinePrefs().getString(url,null);if(!offlinePrefs().edit().putString(url,o.toString()).commit()){f.delete();throw new IOException("No se pudo guardar el índice");}if(previous!=null)try{File old=localFile(new JSONObject(previous).getString("localUrl"));if(!old.equals(f))old.delete();}catch(Exception ignored){}publishOffline();offlineResult(url,"Canción guardada sin conexión");}
 void clearNext(){clearGap();fadeRequested=false;nextGeneration++;nextReady=false;nextUrl=null;if(nextPlayer!=null){nextPlayer.release();nextPlayer=null;}}
 void beginPlayback(FastAudioPlayer m,int seq,long started){if(m!=player||seq!=generation||destroyed)return;ready=true;try{if(fadingOut!=null&&fadeWaiting&&wantsPlay){m.setVolume(0f,0f);m.start();fadeWaiting=false;fadeStart=SystemClock.elapsedRealtime();h.removeCallbacks(fadeRamp);h.post(fadeRamp);}else{if(fadingOut!=null)finishFade();if(wantsPlay){if(focus()){m.setVolume(1f,1f);m.start();}else{wantsPlay=false;fail("Audio ocupado por otra aplicación");}}}emit("ready",m.getDuration());emit("playing",m.isPlaying());fail(wantsPlay?"Reproduciendo":"En pausa");emit("started",SystemClock.elapsedRealtime()-started);if(controls!=null)controls.update();android.util.Log.i("HiKibiAudio","player ready");}catch(Exception e){playbackError("Error al iniciar: "+e.getMessage());}}
 String activeTrack; boolean fallbackUsed; int fallbackPosition;
 void fallbackPlayback(int seq,int position,String reason){if(destroyed||seq!=generation)return;String original=activeTrack;engine.invalidate(original);if(fallbackUsed||original==null||original.startsWith("local:")||reason.contains("LOGIN_REQUIRED")||reason.contains("not a bot")||reason.contains("rechazó el acceso")||reason.contains("403")||reason.contains("401")){playbackError(reason);return;}fallbackUsed=true;boolean intended=wantsPlay;release();fail("Buscando versión equivalente en YouTube…");audioIo.execute(()->{try{String alternative=engine.alternative(original);String src=resolve(alternative);h.post(()->{if(destroyed||seq!=generation)return;try{FastAudioPlayer p=new FastAudioPlayer(MainActivity.this);player=p;p.setDataSource(src);fallbackPosition=position;attachPlayback(p,seq,SystemClock.elapsedRealtime());p.prepareAsync();}catch(Exception ex){playbackError("No se pudo preparar el respaldo: "+ex.getMessage());}});}catch(Exception ex){h.post(()->{if(!destroyed&&seq==generation)playbackError(reason+" · "+HiKibiAudioEngine.message(ex));});}});}
 void stopRuntime41(String detail){
  clearNext();
  String why="Error de audio 1004 · "+detail;
  playbackError(why);
 }
 void retryNative41(FastAudioPlayer failed){
  String src=failed.remoteSource,detail=failed.failureDetail;
  int pos=failed.getCurrentPosition();
  if(failed.exo!=null){
   androidx.media3.common.MediaItem item=failed.exo.getCurrentMediaItem();
   if(item!=null&&item.localConfiguration!=null)src=item.localConfiguration.uri.toString();
  }
  if(src==null||!src.startsWith("https://")){stopRuntime41(detail);return;}
  clearNext();release();int seq=++generation;
  FastAudioPlayer replacement=new FastAudioPlayer(this,true);player=replacement;
  replacement.failureDetail=detail;fallbackPosition=pos;
  attachPlayback(replacement,seq,SystemClock.elapsedRealtime());
  try{
   replacement.prepareNativeStream(src);
   h.postDelayed(()->{if(!destroyed&&seq==generation&&player==replacement&&!ready)stopRuntime41(detail+" · Tiempo agotado");},15000);
  }catch(Exception ex){stopRuntime41(detail+" · "+ex.getClass().getSimpleName());}
 }
 void attachPlayback(FastAudioPlayer p,int seq,long started){
 if(p.exo!=null){
 if(p.gapListener!=null)p.exo.removeListener(p.gapListener);
 p.gapListener=new androidx.media3.common.Player.Listener(){
  @Override public void onMediaItemTransition(androidx.media3.common.MediaItem item,int reason){
   if(reason==androidx.media3.common.Player.MEDIA_ITEM_TRANSITION_REASON_AUTO&&item!=null)onGap(p,item.mediaId);
  }
 };p.exo.addListener(p.gapListener);}p.setOnPreparedListener(m->{if(m==player&&seq==generation&&fallbackPosition>0){m.seekTo(fallbackPosition);fallbackPosition=0;}beginPlayback(m,seq,started);});p.setOnCompletionListener(m->{if(m==player&&seq==generation){wantsPlay=false;resumeFocus=false;emit("playing",false);if(sleepAtTrackEnd){sleepAtTrackEnd=false;sleepDeadline=0;resumeFocus=false;try{m.pause();}catch(Exception ignored){}emit("sleepEnded",true);}else emit("ended",true);}});p.setOnInfoListener((m,w,x)->{if(m==player){if(w==FastAudioPlayer.MEDIA_INFO_BUFFERING_START)fail("Almacenando audio…");if(w==FastAudioPlayer.MEDIA_INFO_BUFFERING_END){fail("Audio listo");emit("playing",m.isPlaying());}}return false;});p.setOnErrorListener((m,w,x)->{if(m==player&&seq==generation){
 if(m.nativeRetry){stopRuntime41(m.failureDetail+" · Android "+w+"/"+x);return true;}
 if(w==1004){h.post(()->{if(!destroyed&&seq==generation&&m==player)retryNative41(m);});return true;}
 warmCache.clear();warmTimes.clear();fallbackPlayback(seq,m.getCurrentPosition(),m.localError!=null?"Audio local: "+m.localError:"Error de audio "+w+" / "+x);}return true;});}
  @Override public String stream6(){
  try{
   if(player==null)return "Sin reproducción";
   if(player.pcm!=null)return "Audio local · PCM";
   if(player.disk!=null)return "Audio local · Android";
   if(player.exo==null)return "Sin formato disponible";
   androidx.media3.common.Format f=player.exo.getAudioFormat();
   if(f==null)return "Esperando el formato del audio";
   String info=f.sampleMimeType==null?"Audio":f.sampleMimeType.replace("audio/","").toUpperCase(Locale.ROOT);
   if(f.sampleRate>0)info+=" · "+(f.sampleRate/1000.0)+" kHz";
   if(f.averageBitrate>0)info+=" · "+(f.averageBitrate/1000)+" kbps";
   if(f.channelCount>0)info+=" · "+f.channelCount+" canales";
   return info;
  }catch(Exception ignored){return "Formato no disponible";}
 }
 final Bridge novaBridge=new Bridge();
 String gapNext,gapAck;
 volatile int videoCeiling=1080;
 void clearGap(){
  gapNext=null;
  if(player!=null&&player.exo!=null){
   androidx.media3.exoplayer.ExoPlayer x=player.exo;
   if(x.getMediaItemCount()>x.getCurrentMediaItemIndex()+1)x.removeMediaItems(x.getCurrentMediaItemIndex()+1,x.getMediaItemCount());
  }
 }
 boolean gapEnabled(){
  try{return new JSONObject(getSharedPreferences("audio",0).getString("effects","{}")).optBoolean("gapless")&&!crossfadeEnabled&&!sleepAtTrackEnd&&sleepDeadline==0;}
  catch(Exception e){return false;}
 }
 void queueGap(FastAudioPlayer p,String url,String src){
  clearGap();gapNext=url;
  p.exo.addMediaItem(new androidx.media3.common.MediaItem.Builder().setMediaId(url).setUri(src).build());
 }
 void onGap(FastAudioPlayer p,String id){
  if(destroyed||p!=player||gapNext==null||!gapNext.equals(id))return;
  gapNext=null;gapAck=id;activeTrack=id;nextUrl=null;nextGeneration++;fallbackUsed=false;fallbackPosition=0;
  emit("crossfadeReady",id);
  h.post(()->{if(!destroyed&&player==p&&p.exo.getCurrentMediaItemIndex()>0)p.exo.removeMediaItem(0);});
 }
 void toastNova(String msg){h.post(()->{if(!destroyed)showNotice11(msg);});}
 void readNovaBackup(Uri u){
  fileIo.execute(()->{
   try(InputStream in=getContentResolver().openInputStream(u);ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
    byte[] buf=new byte[16384];int n;
    while((n=in.read(buf))!=-1){if(bytes.size()+n>12000000)throw new IOException();bytes.write(buf,0,n);}
    JSONObject o=new JSONObject(bytes.toString("UTF-8"));
    if(o.optInt("nova")!=4||o.optJSONArray("favorites")==null||o.optJSONArray("playlists")==null)throw new IOException();
    emit("novaImport",o);
   }catch(Exception e){toastNova("Copia no válida o demasiado grande");}
  });
 }

 class Bridge {
 @JavascriptInterface public void waveEnabled41(boolean enabled){getSharedPreferences("audio",0).edit().putBoolean("wave4",enabled).apply();}
 @JavascriptInterface public void notice4(String msg){if(msg!=null&&msg.length()<140)toastNova(msg);}
 @JavascriptInterface public void videoQuality4(int max){videoCeiling=max==360||max==480||max==720?max:1080;}
 @JavascriptInterface public void import4(){h.post(()->{
  try{startActivityForResult(new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT).setType("application/json").addCategory(android.content.Intent.CATEGORY_OPENABLE),832);}
  catch(Exception ex){toastNova("No se pudo abrir el selector");}
 });}
 boolean restoredJobs=false;
 final Map<String,Integer> attempts=new HashMap<>();
 final Set<String> delayed=new HashSet<>();
 void saveJobs(){
  JSONArray jobs=new JSONArray();
  for(Map.Entry<String,JSONObject> e:queuedAudio.entrySet())try{
   jobs.put(new JSONObject().put("track",e.getValue()).put("paused",Boolean.TRUE.equals(pausedDownloads.get(e.getKey()))));
  }catch(Exception ignored){}
  getSharedPreferences("nova-queue",0).edit().putString("items",jobs.toString()).apply();
 }
 void restoreJobs(){
  if(restoredJobs)return;restoredJobs=true;
  try{
   JSONArray jobs=new JSONArray(getSharedPreferences("nova-queue",0).getString("items","[]"));
   for(int i=0;i<jobs.length();i++){
    JSONObject row=jobs.getJSONObject(i),track=row.getJSONObject("track");String id=track.getString("url");
    if(offlinePrefs().contains(id)||pausedDownloads.putIfAbsent(id,row.optBoolean("paused"))!=null)continue;
    queuedAudio.put(id,track);emit("novaQueued",track);
    downloadProgress(id,0,-1,row.optBoolean("paused")?"paused":"queued");
   }
  }catch(Exception ignored){}
  pumpAudio();
 }
 int slots(){
  if(!initialNetwork())return 0;
  try{if(connectivity.isActiveNetworkMetered())return 1;}catch(Exception ignored){}
  return wantsPlay&&activeTrack!=null?(ready?2:1):3;
 }
 void retryLater(String key){
  int count=attempts.getOrDefault(key,0);
  if(initialNetwork())attempts.put(key,count+1);
  delayed.add(key);downloadProgress(key,0,-1,"queued");
  h.postDelayed(()->{delayed.remove(key);pumpAudio();},3000L*(count+1));
 }

 @JavascriptInterface public String edition(){return perfEdition;}
 @JavascriptInterface public void perfScreen(boolean precise){h.post(()->{if(destroyed)return;preciseUi=precise;sentProgress=0;refreshTick();});}
  @JavascriptInterface public boolean overlayEnabled6(){return MainActivity.this.overlayEnabled6();}
  @JavascriptInterface public void flowLines(String raw){if(raw!=null&&raw.length()<180000)h.post(()->{if(!destroyed){
 acceptLines6(raw);
 if(background74&&bubbleActive6())tick6(true,ready&&player!=null?player.getCurrentPosition():0,ready&&player!=null&&player.isPlaying(),null);
}});}
 @JavascriptInterface public void perfMeta(String raw){if(raw==null||raw.length()>40960)return;h.post(()->{if(!destroyed&&controls!=null){
 controls.accept(raw);
 if(background74&&bubbleActive6())tick6(true,0,controls.playing,controls.cover);
}});}
 @JavascriptInterface public void perfState(String raw,boolean show){if(!"B".equals(perfEdition)||raw==null||raw.length()>6000000)return;h.post(()->{if(!destroyed)statePerf(raw,show);});}
 @JavascriptInterface public void exportPerf(String raw){if(raw==null||raw.length()>4000000){toastNova("Copia demasiado grande");return;}h.post(()->{if(destroyed)return;exportData=raw;try{startActivityForResult(new android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT).setType("application/json").addCategory(android.content.Intent.CATEGORY_OPENABLE).putExtra(android.content.Intent.EXTRA_TITLE,"HiKibi-Nova-4.json"),831);}catch(Exception ex){exportData=null;fail("No se pudo abrir el selector");}});}

 @JavascriptInterface public String mixPlan67(String raw){if(raw==null||raw.length()>8000000)return "";try{return NativeMedia67.mixes(new JSONObject(raw)).toString();}catch(Exception e){return "";}}
 @JavascriptInterface public String parseEnhanced67(String raw){if(raw==null||raw.length()>1048576)return "";try{return NativeMedia67.enhanced(raw).toString();}catch(Exception e){return "";}}

 @JavascriptInterface public int chooseQueue65(int size,int index,int planned,int repeat,boolean shuffle,String playable,String unvisited){try{return NativeQueue65.choose(size,index,planned,repeat,shuffle,new JSONArray(playable),new JSONArray(unvisited));}catch(Exception e){return -2;}}
 @JavascriptInterface public String extendQueue65(String raw){if(raw==null||raw.length()>8000000)return "";try{JSONObject a=new JSONObject(raw);return NativeQueue65.extend(a.getJSONArray("input"),a.getJSONArray("queue"),a.getJSONArray("history")).toString();}catch(Exception e){return "";}}

 @JavascriptInterface public String libraryOperation64(String action,String raw){if(raw==null||raw.length()>8000000)return "";try{JSONObject a=new JSONObject(raw);switch(action){case "favorite":return NativeLibrary64.toggleFavorite(a.getJSONArray("items"),a.getJSONObject("track")).toString();case "ranked":return NativeLibrary64.ranked(a.getJSONArray("history"),a.getJSONArray("favorites"),a.getJSONObject("counts")).toString();case "record":return NativeLibrary64.record(a.getJSONArray("history"),a.getJSONObject("counts"),a.getJSONObject("track")).toString();case "playlist":return NativeLibrary64.newPlaylist(a.getString("name")).toString();default:return "";}}catch(Exception e){android.util.Log.w("HiKibiLibrary","Native operation failed: "+action,e);return "";}}

 @JavascriptInterface public String readLocalState(){return new JSONObject(getSharedPreferences("hibi-ui-state",MODE_PRIVATE).getAll()).toString();}
 @JavascriptInterface public void writeLocalState(String key,String value){if(key==null||value==null||key.length()>160||value.length()>8000000)return;getSharedPreferences("hibi-ui-state",MODE_PRIVATE).edit().putString(key,value).apply();}
 @JavascriptInterface public boolean initialNetwork(){try{android.net.ConnectivityManager cm=(android.net.ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);android.net.NetworkCapabilities c=cm.getNetworkCapabilities(cm.getActiveNetwork());return c!=null&&c.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED);}catch(Exception e){return false;}}
 @JavascriptInterface public String initialOffline(){try{org.json.JSONArray a=new org.json.JSONArray();for(Object raw:offlinePrefs().getAll().values()){if(raw instanceof String){try{JSONObject o=new JSONObject((String)raw);localFile(o.getString("localUrl"));a.put(o);}catch(Exception ignored){}}}return a.toString();}catch(Exception e){return "[]";}}

 @JavascriptInterface public void artistProfile52(String name,String lang,String token){searchIo.execute(()->{JSONObject out=new JSONObject();String language=java.util.Arrays.asList("es","en","pt","ja","fr","de","it","ko").contains(lang)?lang:"en";try{HttpUrl u=HttpUrl.get("https://"+language+".wikipedia.org/w/api.php").newBuilder().addQueryParameter("action","query").addQueryParameter("format","json").addQueryParameter("prop","extracts|pageimages|pageprops").addQueryParameter("ppprop","disambiguation").addQueryParameter("exintro","1").addQueryParameter("explaintext","1").addQueryParameter("piprop","thumbnail").addQueryParameter("pithumbsize","800").addQueryParameter("redirects","1").addQueryParameter("titles",name).build();try(Response r=http.newCall(new Request.Builder().url(u).header("User-Agent","HiKibiBox/0.52 (Box-Hibi/Hikibi-Box-android)").build()).execute()){if(r.isSuccessful()&&r.body()!=null){JSONObject pages=new JSONObject(r.body().string()).getJSONObject("query").getJSONObject("pages");Iterator<String> keys=pages.keys();if(keys.hasNext()){JSONObject p=pages.getJSONObject(keys.next());String desc=p.optString("description").toLowerCase(Locale.ROOT);if(!p.has("missing") && (p.optJSONObject("pageprops")==null || !p.optJSONObject("pageprops").has("disambiguation")) && p.optString("extract").toLowerCase(Locale.ROOT).matches("(?s).*(music|sing|band|rapper|cant|músic|musicien|chanteur|sänger|musiker|歌手|音楽|バンド|가수|음악).*")){out.put("bio",p.optString("extract"));JSONObject im=p.optJSONObject("thumbnail");if(im!=null)out.put("photo",im.optString("source"));out.put("source","Wikipedia · "+language);}}}}}catch(Exception ignored){}emit("artistProfile52:"+token,out);});}
 
 @JavascriptInterface public void catalog12(String name,int token){
  artist66Io.execute(()->emit("catalog12:"+token,new ArtistCatalog12(http).lookup(name)));
 }
 @JavascriptInterface public void artistDetails(String name,String token){artist66Io.execute(()->{JSONObject result=new JSONObject();try{var e=ServiceList.YouTube.getSearchExtractor(name,Collections.singletonList("channels"),"");e.fetchPage();for(InfoItem item:e.getInitialPage().getItems()){if(!(item instanceof org.schabi.newpipe.extractor.channel.ChannelInfoItem))continue;var c=(org.schabi.newpipe.extractor.channel.ChannelInfoItem)item;String a=c.getName().replaceAll("(?i) - Topic$","").trim();if(!a.equalsIgnoreCase(name.trim()))continue;var thumbs=c.getThumbnails();if(!thumbs.isEmpty())result.put("photo",thumbs.stream().max(java.util.Comparator.comparingLong(im->(long)im.getWidth()*im.getHeight())).get().getUrl());result.put("source","YouTube");try{var channel=ServiceList.YouTube.getChannelExtractor(c.getUrl());channel.fetchPage();var banners=channel.getBanners();if(!banners.isEmpty())result.put("banner",banners.stream().max(java.util.Comparator.comparingLong(im->(long)im.getWidth()*im.getHeight())).get().getUrl());}catch(Exception ignoredBanner){}break;}}catch(Exception ignored){}try{if(!result.has("photo")){var e=ServiceList.SoundCloud.getSearchExtractor(name,Collections.singletonList("users"),"");e.fetchPage();for(InfoItem item:e.getInitialPage().getItems()){if(!(item instanceof org.schabi.newpipe.extractor.channel.ChannelInfoItem))continue;var c=(org.schabi.newpipe.extractor.channel.ChannelInfoItem)item;if(!c.getName().trim().equalsIgnoreCase(name.trim()))continue;var thumbs=c.getThumbnails();if(!thumbs.isEmpty())result.put("photo",thumbs.get(0).getUrl());result.put("source","SoundCloud");break;}}}catch(Exception ignored){}emit("artistDetails:"+token,result);});}

 
 @JavascriptInterface public void enhanceArtwork56(String source,String token){artwork56Io.execute(()->{android.graphics.Bitmap original=null,scaled=null;String result="";try{byte[] data;if(source.startsWith("data:image/")){if(source.length()>4000000)throw new IOException("Artwork too large");data=android.util.Base64.decode(source.substring(source.indexOf(',')+1),android.util.Base64.DEFAULT);}else{HttpUrl url=HttpUrl.get(source);String host=url.host();if(!url.isHttps()||!(host.endsWith(".ytimg.com")||host.endsWith(".googleusercontent.com")||host.endsWith(".ggpht.com")||host.endsWith(".sndcdn.com")))throw new IOException("Unsupported image host");try(Response response=http.newCall(new Request.Builder().url(url).build()).execute()){if(!response.isSuccessful()||response.body()==null||response.body().contentLength()>4000000)throw new IOException("Invalid artwork");try(InputStream input=response.body().byteStream();ByteArrayOutputStream output=new ByteArrayOutputStream()){byte[] buffer=new byte[8192];int n;while((n=input.read(buffer))!=-1){if(output.size()+n>4000000)throw new IOException("Artwork too large");output.write(buffer,0,n);}data=output.toByteArray();}}}android.graphics.BitmapFactory.Options bounds=new android.graphics.BitmapFactory.Options();bounds.inJustDecodeBounds=true;android.graphics.BitmapFactory.decodeByteArray(data,0,data.length,bounds);if(bounds.outWidth<32||bounds.outHeight<32||Math.min(bounds.outWidth,bounds.outHeight)>=650||Math.max(bounds.outWidth,bounds.outHeight)>1600)throw new IOException("No scaling needed");original=android.graphics.BitmapFactory.decodeByteArray(data,0,data.length);if(original==null)throw new IOException("Invalid bitmap");float scale=Math.min(2.5f,Math.min(1000f/original.getWidth(),1000f/original.getHeight()));if(scale<=1.02f)throw new IOException("No scaling needed");int w=Math.round(original.getWidth()*scale),h=Math.round(original.getHeight()*scale);scaled=android.graphics.Bitmap.createScaledBitmap(original,w,h,true);int[] pixels=new int[w*h];scaled.getPixels(pixels,0,w,0,0,w,h);int[] sharpen=pixels.clone();for(int y=1;y<h-1;y++)for(int x=1;x<w-1;x++){int k=y*w+x,c=pixels[k],a=pixels[k-1],b=pixels[k+1],d=pixels[k-w],e=pixels[k+w];int r=sharp56((c>>16)&255,(a>>16)&255,(b>>16)&255,(d>>16)&255,(e>>16)&255),g=sharp56((c>>8)&255,(a>>8)&255,(b>>8)&255,(d>>8)&255,(e>>8)&255),bl=sharp56(c&255,a&255,b&255,d&255,e&255);sharpen[k]=0xff000000|(r<<16)|(g<<8)|bl;}android.graphics.Bitmap out=android.graphics.Bitmap.createBitmap(sharpen,w,h,android.graphics.Bitmap.Config.ARGB_8888);try{ByteArrayOutputStream buffer=new ByteArrayOutputStream();out.compress(android.graphics.Bitmap.CompressFormat.JPEG,90,buffer);result="data:image/jpeg;base64,"+android.util.Base64.encodeToString(buffer.toByteArray(),android.util.Base64.NO_WRAP);}finally{out.recycle();}}catch(Exception ignored){}finally{if(scaled!=null&&scaled!=original)scaled.recycle();if(original!=null)original.recycle();}emit("enhanceArtwork56:"+token,result);});}
 int sharp56(int c,int a,int b,int d,int e){return Math.max(0,Math.min(255,Math.round(c+.14f*(4*c-a-b-d-e))));}
 @JavascriptInterface public void coverPalette(String source,String token){io.execute(()->{JSONArray colors=new JSONArray();android.graphics.Bitmap bmp=null;try{if(source.startsWith("data:image/")){byte[] bytes=android.util.Base64.decode(source.substring(source.indexOf(',')+1),android.util.Base64.DEFAULT);bmp=android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.length);}else if(source.startsWith("https://")){HttpUrl u=HttpUrl.get(source);String host=u.host();if(host.endsWith(".ytimg.com")||host.endsWith(".googleusercontent.com")||host.endsWith(".ggpht.com")||host.endsWith(".sndcdn.com"))try(Response r=http.newCall(new Request.Builder().url(u).build()).execute()){if(r.isSuccessful()&&r.body()!=null)bmp=android.graphics.BitmapFactory.decodeStream(r.body().byteStream());}}if(bmp!=null){android.graphics.Bitmap tiny=android.graphics.Bitmap.createScaledBitmap(bmp,24,24,true);int[] pixels=new int[576];tiny.getPixels(pixels,0,24,0,0,24,24);Map<Integer,Integer> buckets=new HashMap<>();for(int p:pixels){int red=android.graphics.Color.red(p),green=android.graphics.Color.green(p),blue=android.graphics.Color.blue(p);int max=Math.max(red,Math.max(green,blue)),min=Math.min(red,Math.min(green,blue));if(max<35||min>220||max-min<18)continue;int k=(red/32<<6)|(green/32<<3)|blue/32;buckets.put(k,buckets.getOrDefault(k,0)+1);}var ranked=new ArrayList<>(buckets.entrySet());ranked.sort((a,b)->Integer.compare(b.getValue(),a.getValue()));for(int i=0;i<Math.min(3,ranked.size());i++){int k=ranked.get(i).getKey();colors.put(String.format(Locale.ROOT,"#%02x%02x%02x",((k>>6)&7)*32+16,((k>>3)&7)*32+16,(k&7)*32+16));}if(tiny!=bmp)tiny.recycle();}}catch(Exception ignored){}finally{if(bmp!=null)bmp.recycle();}emit("coverPalette:"+token,colors);});}
 @JavascriptInterface public void officialVideo(String title,String artist,int duration,String token){searchIo.execute(()->{try{emit("officialVideo:"+token,OfficialVideo.find(title,artist,duration,videoCeiling));}catch(Exception e){emit("officialVideo:"+token,OfficialVideo.result("unplayable",""));}});}
 @JavascriptInterface public void uiReady(){
  // A WebView from the previous Activity may finish loading after onDestroy.
  if(destroyed)return;
  h.post(()->{
   if(destroyed||isFinishing()||web==null||offlineIo.isShutdown())return;
   uiReady=true;
   // Prepare the bundled downloader after the first frame, never on the audio or UI thread.
   h.postDelayed(()->{
    if(!destroyed&&!offlineIo.isShutdown())offlineIo.execute(()->{
     try{DlpAudio.init(MainActivity.this);}catch(Exception e){android.util.Log.w("HiKibiDownload","Cold start deferred",e);}
    });
   },1800);
   if(background74)web.evaluateJavascript("window.novaBackground?.(true)",null);restore75();restoreJobs();for(String js:pendingEvents)web.evaluateJavascript(js,null);pendingEvents.clear();if(getIntent().getBooleanExtra("showUpdates",false)){getIntent().removeExtra("showUpdates");web.evaluateJavascript("window.hbOpenUpdates87 ? window.hbOpenUpdates87() : document.getElementById(\"bell\")?.click()",null);}publishNetwork();offlineIo.execute(()->publishOffline());});}

 @JavascriptInterface public void openReleaseApk(){toastNova("Las versiones de prueba se instalan manualmente");}

 @JavascriptInterface public void uiError(String message){android.util.Log.e("HiKibiWeb",message);}

 @JavascriptInterface public void crossfadeSettings(boolean enabled,int seconds){h.post(()->{if(crossfadeEnabled!=enabled)clearNext();crossfadeEnabled=enabled;crossfadeMs=Math.max(1000,Math.min(12000,seconds*1000));if(!enabled){finishFade();fadeRequested=false;}});}
 @JavascriptInterface public void audioEffects(String json){getSharedPreferences("audio",MODE_PRIVATE).edit().putString("effects",json).apply();h.post(()->{if(player!=null)player.applyEffects();if(nextPlayer!=null)nextPlayer.applyEffects();if(fadingOut!=null)fadingOut.applyEffects();});}
 @JavascriptInterface public void testUpdateNotification(){h.post(()->{if(!UpdateCheck.test(MainActivity.this)){android.content.Intent i=new android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS);i.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName());startActivity(i);}else emit("notificationTest","Notificación de prueba enviada");});}

 @JavascriptInterface public void checkVersion(){}

 @JavascriptInterface public void importFolder(){h.post(()->{android.content.Intent i=new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT_TREE);startActivityForResult(i,94);});}
 @JavascriptInterface public void storageStats(){fileIo.execute(()->{try{long audio=0;File[] a=musicDir().listFiles();if(a!=null)for(File f:a)if(f.isFile())audio+=f.length();JSONObject o=new JSONObject();o.put("audio",audio);o.put("apk",new File(getApplicationInfo().sourceDir).length());o.put("free",getFilesDir().getUsableSpace());o.put("total",getFilesDir().getTotalSpace());emit("storageStats",o);}catch(Exception ignored){}});}
 @JavascriptInterface public void audioQuality(String quality){getSharedPreferences("audio",MODE_PRIVATE).edit().putString("quality",quality).apply();warmCache.clear();warmTimes.clear();engine.clear();h.post(()->clearNext());}

 @JavascriptInterface public void networkState(){h.post(()->publishNetwork());}
 @JavascriptInterface public void offlineIndex(){
  offlineIo.execute(()->{
   publishOffline();
   if(destroyed||artwork56Io.isShutdown())return;
   artwork56Io.execute(()->{
    boolean changed=false;
    for(String k:offlinePrefs().getAll().keySet()){
     if(destroyed||Thread.currentThread().isInterrupted())return;
     try{
      if(OfflineCover.file(MainActivity.this,k).isFile())continue;
      JSONObject o=new JSONObject(offlinePrefs().getString(k,""));
      OfflineCover.save(MainActivity.this,o.getJSONObject("track"));
      changed|=OfflineCover.file(MainActivity.this,k).isFile();
     }catch(Exception ignored){}
    }
    if(changed&&!destroyed)publishOffline();
   });
  });
 }
 @JavascriptInterface public void associateAudio(String track){h.post(()->{pendingOfflineTrack=track;try{android.content.Intent i=new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);i.setType("audio/*");i.addCategory(android.content.Intent.CATEGORY_OPENABLE);startActivityForResult(i,93);}catch(Exception e){pendingOfflineTrack=null;offlineResult("","No se pudo abrir el selector");}});}
 final LinkedHashMap<String,JSONObject> queuedAudio=new LinkedHashMap<>();
 final Map<String,File> partialAudio=new HashMap<>();
 final Set<String> runningAudio=new HashSet<>();
 void pumpAudio(){if(destroyed)return;int limit=slots();for(String key:new ArrayList<>(queuedAudio.keySet())){if(runningAudio.size()>=limit)break;if(delayed.contains(key)||runningAudio.contains(key)||Boolean.TRUE.equals(pausedDownloads.get(key)))continue;JSONObject t=queuedAudio.get(key);File dir=partialAudio.computeIfAbsent(key,k->new File(getCacheDir(),"partial_"+UUID.nameUUIDFromBytes(k.getBytes(java.nio.charset.StandardCharsets.UTF_8))));runningAudio.add(key);offlineIo.execute(()->{boolean failed=false;boolean blocked=false;
 downloadProgress(key,0,-1,"running","Preparando audio…");
 try{if(t.optString("downloadUrl").startsWith("https://"))directAudio(t,dir,key);else DlpAudio.save(MainActivity.this,t,dir,key);}catch(Exception ex){failed=true;blocked=DlpAudio.restricted(ex);android.util.Log.w("HiKibiDownload","Download failed",ex);}
 final boolean error=failed,restricted=blocked;h.post(()->{if(destroyed)return;runningAudio.remove(key);if(error&&!restricted&&!offlinePrefs().contains(key)&&!Boolean.TRUE.equals(pausedDownloads.get(key))&&attempts.getOrDefault(key,0)<2){retryLater(key);pumpAudio();return;}if(!offlinePrefs().contains(key)&&Boolean.TRUE.equals(pausedDownloads.get(key))){downloadProgress(key,0,-1,"paused");}else if(!offlinePrefs().contains(key)&&!error){downloadProgress(key,0,-1,"queued");}else{queuedAudio.remove(key);partialAudio.remove(key);pausedDownloads.remove(key);attempts.remove(key);saveJobs();if(error){String reason=restricted?"La fuente no permite descargar esta canción":"No se pudo descargar la canción";
 downloadProgress(key,0,-1,"failed",reason);offlineResult(key,reason);}File[] fs=dir.listFiles();if(fs!=null)for(File f:fs)f.delete();dir.delete();}pumpAudio();});});}}
 @JavascriptInterface public void downloadTrack(String raw){h.post(()->{try{JSONObject t=new JSONObject(raw);String key=t.getString("url");if(offlinePrefs().contains(key)||pausedDownloads.putIfAbsent(key,false)!=null)return;queuedAudio.put(key,t);saveJobs();downloadProgress(key,0,-1,"queued");pumpAudio();}catch(Exception ex){offlineResult("","Solicitud inválida");}});}
 @JavascriptInterface public void pauseDownload(String key){h.post(()->{if(pausedDownloads.computeIfPresent(key,(k,v)->true)!=null){saveJobs();DlpAudio.cancel(key);downloadProgress(key,0,-1,"paused");pumpAudio();}});}
 @JavascriptInterface public void resumeDownload(String key){h.post(()->{if(pausedDownloads.computeIfPresent(key,(k,v)->false)!=null){saveJobs();downloadProgress(key,0,-1,"queued");pumpAudio();}});}
 @JavascriptInterface public void prioritizeDownload(String key){h.post(()->{JSONObject t=queuedAudio.remove(key);if(t==null)return;LinkedHashMap<String,JSONObject> sorted=new LinkedHashMap<>();sorted.put(key,t);sorted.putAll(queuedAudio);queuedAudio.clear();queuedAudio.putAll(sorted);saveJobs();pumpAudio();});}
 @JavascriptInterface public void saveOffline(String raw,String link){
  try{JSONObject track=new JSONObject(raw);track.put("downloadUrl",link);downloadTrack(track.toString());}
  catch(Exception e){offlineResult("","Solicitud inválida");}
 }
 void directAudio(JSONObject t,File dir,String key)throws Exception{
  HttpUrl u=HttpUrl.get(t.getString("downloadUrl"));
  if(!u.isHttps()||u.host().equals("localhost")||u.host().endsWith(".local"))throw new IOException("Enlace de audio inválido");
  if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Sin espacio para la descarga");
  File part=new File(dir,"audio.part"),tag=new File(dir,"validator");
  long offset=tag.isFile()?part.length():0;
  Request.Builder req=new Request.Builder().url(u).header("Accept-Encoding","identity");
  if(offset>0){
   String validator=new String(java.nio.file.Files.readAllBytes(tag.toPath()),java.nio.charset.StandardCharsets.UTF_8);
   if(!validator.isEmpty())req.header("Range","bytes="+offset+"-").header("If-Range",validator);
   else offset=0;
  }
  try(Response response=http.newBuilder().callTimeout(0,TimeUnit.SECONDS).readTimeout(40,TimeUnit.SECONDS).build().newCall(req.build()).execute()){
   if(response.code()==401||response.code()==403)throw new IOException("HTTP "+response.code());
   if(response.code()==416){part.delete();tag.delete();throw new IOException("Descarga desactualizada");}
   if(!response.isSuccessful()||response.body()==null||!response.header("Content-Type","").toLowerCase(Locale.ROOT).startsWith("audio/"))throw new IOException("Respuesta de audio inválida");
   if(response.code()!=206)offset=0;
   else if(!response.header("Content-Range","").startsWith("bytes "+offset+"-")){part.delete();tag.delete();throw new IOException("Rango no válido");}
   String validator=response.header("ETag","");
   if(validator.isEmpty()||validator.startsWith("W/"))validator=response.header("Last-Modified","");
   long size=response.body().contentLength(),total=size<0?-1:size+offset;
   long done=offset,start=SystemClock.elapsedRealtime(),last=start;
   try(InputStream in=response.body().byteStream();OutputStream out=new BufferedOutputStream(new FileOutputStream(part,offset>0),65536)){
    java.nio.file.Files.write(tag.toPath(),validator.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    byte[] buf=new byte[65536];int n;
    while((n=in.read(buf))!=-1){
     if(destroyed||Boolean.TRUE.equals(pausedDownloads.get(key)))return;
     done+=n;if(done>150L*1024*1024)throw new IOException("Audio demasiado grande");
     out.write(buf,0,n);
     long now=SystemClock.elapsedRealtime();
     if(now-last>=450){
      double rate=(done-offset)*1000.0/(now-start);
      String speed=String.format(Locale.ROOT,"%.2f MB/s",rate/1000000.0);
      if(total>0)speed+=" · "+(int)Math.ceil((total-done)/rate)+" s restantes";
      downloadProgress(key,done,total,"running",speed);last=now;
     }
    }
   }
   if(done==0||total>=0&&done!=total)throw new IOException("Descarga incompleta");
   String name=u.pathSegments().get(u.pathSegments().size()-1).replaceAll("[^A-Za-z0-9._-]","_");
   if(name.length()>100)name=name.substring(name.length()-100);
   File dest=new File(musicDir(),"download_"+UUID.randomUUID()+"_"+name);
   if(!part.renameTo(dest))throw new IOException("No se pudo guardar el archivo");
   try{linkOffline(t,dest);}catch(Exception e){dest.delete();throw e;}
   downloadProgress(key,done,done,"done");
  }
 }
 void deleteDownload(String key)throws Exception{String raw=offlinePrefs().getString(key,null);if(raw!=null){JSONObject o=new JSONObject(raw);String local=o.getString("localUrl");if(!local.startsWith("local:download_"))throw new IOException("No es una descarga");File f=new File(musicDir(),local.substring(6));if(!f.getName().equals(local.substring(6)))throw new IOException("Archivo inválido");if(f.exists()&&!localFile(local).delete())throw new IOException("No se pudo eliminar el archivo");if(!offlinePrefs().edit().remove(key).commit())throw new IOException("No se pudo actualizar el índice");}else if(key.startsWith("local:download_")){for(Object value:offlinePrefs().getAll().values()){try{if(key.equals(new JSONObject(String.valueOf(value)).optString("localUrl")))throw new IOException("Usa el identificador de la canción");}catch(JSONException ignored){}}File f=localFile(key);if(!f.delete())throw new IOException("No se pudo eliminar el archivo");}}
 @JavascriptInterface public void removeOffline(String key){removeDownloads(new JSONArray(java.util.Collections.singletonList(key)).toString());}
 @JavascriptInterface public void removeDownloads(String raw){offlineIo.execute(()->{JSONArray removed=new JSONArray(),failed=new JSONArray();try{JSONArray keys=new JSONArray(raw);for(int i=0;i<keys.length();i++){String key=keys.getString(i);try{deleteDownload(key);removed.put(key);}catch(Exception ex){failed.put(key);android.util.Log.w("HiKibiDownload","Delete failed",ex);}}}catch(Exception ex){android.util.Log.w("HiKibiDownload","Invalid deletion request",ex);}publishOffline();publishLocal();try{JSONObject result=new JSONObject();result.put("removed",removed);result.put("failed",failed);emit("downloadsRemoved",result);}catch(Exception ignored){}});}
 
 @JavascriptInterface public void importPublic(String url){try{Uri u=Uri.parse(url);String host=u.getHost();if(!"https".equals(u.getScheme())||host==null)throw new IOException("Enlace HTTPS inválido");if(Arrays.asList("www.youtube.com","music.youtube.com","youtube.com","youtu.be","m.youtube.com").contains(host)){String id=u.getQueryParameter("list");if(id==null||!id.matches("[A-Za-z0-9_-]+"))throw new IOException("El enlace no contiene una playlist pública");importList("https://www.youtube.com/playlist?list="+Uri.encode(id));return;}if(Arrays.asList("www.deezer.com","deezer.com").contains(host)){importDeezer(url);return;}if(host.equals("open.spotify.com")){String id=u.getLastPathSegment();if(id==null||!id.matches("[A-Za-z0-9]{22}")||!u.getPathSegments().contains("playlist"))throw new IOException("Enlace de playlist Spotify inválido");io.execute(()->{try{emit("importList",PublicPlaylist.spotify(MainActivity.this,id));}catch(Exception ex){emit("importError","Spotify: "+String.valueOf(ex.getMessage()));}});return;}throw new IOException("Servicio de música no compatible");}catch(Exception ex){emit("importError",String.valueOf(ex.getMessage()));}}
 @JavascriptInterface public void importText(String name,String input){io.execute(()->{try{JSONArray out=new JSONArray();int missing=0;for(String line:input.split("\\r?\\n")){String q=line.trim();if(q.isEmpty())continue;if(out.length()>=300)break;try{JSONArray matches=songs(q);if(matches.length()>0)out.put(matches.getJSONObject(0));else missing++;}catch(Exception e){missing++;}}if(out.length()==0)throw new IOException("No se encontraron coincidencias");JSONObject result=new JSONObject();result.put("name",name);result.put("tracks",out);result.put("missing",missing);emit("importList",result);}catch(Exception e){emit("importError",e.getMessage());}});}
 @JavascriptInterface public void importDeezer(String url){io.execute(()->{try{Uri u=Uri.parse(url);if(!"https".equals(u.getScheme())||!Arrays.asList("www.deezer.com","deezer.com").contains(u.getHost()))throw new IOException("Usa el enlace completo de Deezer");String id=u.getLastPathSegment();if(id==null||!id.matches("[0-9]+")||!u.getPathSegments().contains("playlist"))throw new IOException("Playlist inválida");JSONObject root;try(Response resp=http.newCall(new Request.Builder().url("https://api.deezer.com/playlist/"+id).build()).execute()){if(!resp.isSuccessful()||resp.body()==null)throw new IOException("Deezer no disponible");root=new JSONObject(resp.body().string());}JSONObject page=root.optJSONObject("tracks");if(page==null)throw new IOException("Playlist privada o no disponible");JSONArray out=new JSONArray();int missing=0;while(page!=null&&out.length()<300){JSONArray a=page.optJSONArray("data");if(a==null)break;for(int i=0;i<a.length()&&out.length()<300;i++){JSONObject t=a.getJSONObject(i);JSONObject artist=t.optJSONObject("artist");try{JSONArray m=songs(t.optString("title")+" "+(artist==null?"":artist.optString("name")));if(m.length()>0)out.put(m.getJSONObject(0));else missing++;}catch(Exception e){missing++;}emit("importProgress",new JSONObject().put("processed",out.length()+missing).put("total",Math.min(300,root.optInt("nb_tracks",0))));}String next=page.optString("next");page=null;if(!next.isEmpty()&&next.startsWith("https://api.deezer.com/")){try(Response resp=http.newCall(new Request.Builder().url(next).build()).execute()){if(resp.isSuccessful()&&resp.body()!=null)page=new JSONObject(resp.body().string());}}}if(out.length()==0)throw new IOException("No se encontraron canciones");JSONObject result=new JSONObject();result.put("name",root.optString("title","Deezer"));result.put("cover",root.optString("picture_xl",root.optString("picture_big")));result.put("sourceId","deezer:"+id);result.put("tracks",out);result.put("missing",missing);emit("importList",result);}catch(Exception e){emit("importError",e.getMessage());}});}

 JSONArray songs(String query)throws Exception{return engine.search(query);}
 JSONArray searchCatalog(String query,boolean music)throws Exception{var e=ServiceList.YouTube.getSearchExtractor(music?query:query+" music",music?Collections.singletonList(YoutubeSearchQueryHandlerFactory.MUSIC_SONGS):Collections.emptyList(),"");e.fetchPage();JSONArray out=new JSONArray();Set<String> seen=new HashSet<>();for(InfoItem item:e.getInitialPage().getItems()){if(!(item instanceof StreamInfoItem))continue;try{StreamInfoItem t=(StreamInfoItem)item;String title=t.getName(),artist=t.getUploaderName(),url=t.getUrl();long d=t.getDuration();if(title==null||url==null||!seen.add(url)||d>900||(!music&&d<30))continue;if(artist==null||artist.trim().isEmpty())artist="Artista desconocido";JSONObject j=new JSONObject();j.put("url",url);j.put("title",title);j.put("artist",artist);j.put("duration",Math.max(0,d));j.put("image",t.getThumbnails().isEmpty()?"":t.getThumbnails().stream().max(java.util.Comparator.comparingLong(im->(long)im.getWidth()*im.getHeight())).get().getUrl());out.put(j);if(out.length()>=30)break;}catch(Exception bad){android.util.Log.w("HiKibiSearch","Skipped malformed item",bad);}}return out;}
 @JavascriptInterface public void search(String query){int seq=++searchGen;android.util.Log.i("HiKibiSearch","request received");h.postDelayed(()->{if(seq==searchGen){searchGen++;emit("searchError","El catálogo no respondió en 45 segundos.");}},45000);searchIo.execute(()->{try{JSONArray out=songs(query);if(seq==searchGen){searchGen++;android.util.Log.i("HiKibiSearch","results="+out.length());emit("results",out);}}catch(Throwable x){android.util.Log.e("HiKibiSearch","request failed",x);if(seq==searchGen){searchGen++;emit("searchError",x.getClass().getSimpleName()+": "+String.valueOf(x.getMessage()));}}});}
 @JavascriptInterface public void recommend(String key,String query){io.execute(()->{JSONObject j=new JSONObject();try{j.put("key",key);j.put("tracks",songs(query));emit("recommend",j);}catch(Exception x){try{j.put("key",key);j.put("tracks",new JSONArray());emit("recommend",j);}catch(Exception ignored){}}});}
 @JavascriptInterface public void prepareNext(String json){h.post(()->{try{JSONArray urls=new JSONArray(json);if(urls.length()==0){clearNext();return;}String url=urls.getString(0);if(url.equals(activeTrack)||url.startsWith("local:")||activeTrack!=null&&activeTrack.startsWith("local:")){clearNext();return;}if(url.equals(nextUrl)&&((gapNext!=null)==gapEnabled()||!ready))return;clearNext();nextUrl=url;int token=nextGeneration;
 String second=urls.optString(1,"");
 warmIo.execute(()->{if(destroyed||token!=nextGeneration)return;try{String src=url.startsWith("local:")?localFile(url).getAbsolutePath():warmTimes.getOrDefault(url,0L)>System.currentTimeMillis()-90000?warmCache.get(url):null;if(src==null)src=resolve(url);final String source=src;h.post(()->{if(destroyed||token!=nextGeneration)return;
 if(!second.isEmpty()&&!second.startsWith("local:")&&!second.equals(url)&&connectivity!=null&&!connectivity.isActiveNetworkMetered())
 warmIo.execute(()->{if(!destroyed&&token==nextGeneration)try{resolve(second);}catch(Exception ignored){}});
 if(gapEnabled()&&player!=null&&player.exo!=null&&ready){queueGap(player,url,source);return;}
 try{FastAudioPlayer n=new FastAudioPlayer(MainActivity.this);nextPlayer=n;n.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());n.setDataSource(source);n.setOnPreparedListener(m->{if(m==nextPlayer&&token==nextGeneration)nextReady=true;});n.setOnErrorListener((m,w,x)->{if(m==nextPlayer)clearNext();return true;});n.prepareAsync();}catch(Exception e){clearNext();}});}catch(Exception e){h.post(()->{if(token==nextGeneration)clearNext();});}});}catch(Exception e){clearNext();}});}
 @JavascriptInterface public void shareList(String json){h.post(()->{android.content.Intent i=new android.content.Intent(android.content.Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(android.content.Intent.EXTRA_TEXT,json);startActivity(android.content.Intent.createChooser(i,"Compartir playlist"));});}
 @JavascriptInterface public void importList(String url){io.execute(()->{try{Uri u=Uri.parse(url);if(!"https".equals(u.getScheme())||!Arrays.asList("www.youtube.com","music.youtube.com","youtube.com").contains(u.getHost())||u.getQueryParameter("list")==null)throw new IOException("Solo se admiten playlists públicas de YouTube Music o YouTube");var e=ServiceList.YouTube.getPlaylistExtractor("https://www.youtube.com/playlist?list="+Uri.encode(u.getQueryParameter("list")));e.fetchPage();JSONArray arr=new JSONArray();var page=e.getInitialPage();for(int n=0;n<10;n++){for(var t:page.getItems()){JSONObject o=new JSONObject();o.put("url",t.getUrl());o.put("title",t.getName());o.put("artist",t.getUploaderName());o.put("duration",t.getDuration());o.put("image",t.getThumbnails().isEmpty()?"":t.getThumbnails().get(0).getUrl());arr.put(o);if(arr.length()>=300)break;}emit("importProgress",new JSONObject().put("processed",arr.length()).put("total",0));if(arr.length()>=300||!page.hasNextPage())break;page=e.getPage(page.getNextPage());}JSONObject out=new JSONObject();out.put("name",e.getName());var covers=e.getThumbnails();if(!covers.isEmpty())out.put("cover",covers.stream().max(java.util.Comparator.comparingLong(im->(long)im.getWidth()*im.getHeight())).get().getUrl());out.put("sourceId","youtube:"+u.getQueryParameter("list"));out.put("tracks",arr);emit("importList",out);}catch(Exception ex){emit("importError","No se pudo importar: "+ex.getMessage());}});}
 @JavascriptInterface public void warm(String url){int seq=++warmGen;if(warmCache.containsKey(url)&&System.currentTimeMillis()-warmAt<120000)return;warmIo.execute(()->{if(seq!=warmGen||destroyed||url.equals(nextUrl)||url.startsWith("local:")||url.equals(activeTrack))return;try{String src=resolve(url);if(seq==warmGen){warmCache.clear();warmTimes.clear();warmAt=System.currentTimeMillis();warmCache.put(url,src);warmTimes.put(url,warmAt);}}catch(Exception ignored){}});}
 @JavascriptInterface public void play(String url){h.post(()->{
 if(destroyed)return;
 if(url.equals(gapAck)&&player!=null&&url.equals(activeTrack)){
  gapAck=null;emit("ready",player.getDuration());emit("started",0);emit("playing",player.isPlaying());if(controls!=null)controls.update();return;
 }
 gapAck=null;cancelResolve();
 if(PlaybackService.active!=null&&PlaybackService.active.owns()){FastAudioPlayer old=PlaybackService.active.take();if(old!=null)old.release();}PlaybackService.ensure(MainActivity.this);if(!url.equals(recoveryTrack)){recoveryTrack=url;recoveryCount=0;}if(sleepAtTrackEnd&&!url.equals(activeTrack)){sleepAtTrackEnd=false;emit("sleepCanceled",true);}int seq=++generation;boolean overlap=crossfadeEnabled&&(activeTrack==null||!activeTrack.startsWith("local:"))&&!url.startsWith("local:")&&!sleepAtTrackEnd&&ready&&wantsPlay&&player!=null&&player.isPlaying()&&!url.equals(activeTrack);fadeRequested=false;if(overlap){finishFade();fadingOut=player;fadeLength=Math.max(100,Math.min(crossfadeMs,player.getDuration()-player.getCurrentPosition()));fadeWaiting=true;player=null;ready=false;}else release();activeTrack=url;resumeFocus=false;fallbackUsed=false;fallbackPosition=0;wantsPlay=true;if(controls!=null)controls.update();fail("Conectando…");long started=SystemClock.elapsedRealtime();h.postDelayed(()->{if(seq==generation&&!ready&&!destroyed){cancelResolve();generation++;playbackError("No se pudo iniciar el audio: tiempo de conexión agotado");}},30000);if(nextPlayer!=null&&url.equals(nextUrl)){boolean prepared=nextReady;FastAudioPlayer p=nextPlayer;nextPlayer=null;nextUrl=null;nextReady=false;nextGeneration++;player=p;try{if(overlap)p.setVolume(0f,0f);attachPlayback(p,seq,started);if(prepared)beginPlayback(p,seq,started);else h.postDelayed(()->{if(seq==generation&&player==p&&!ready)fallbackPlayback(seq,0,"Tiempo de preparación agotado");},12000);}catch(Exception e){playbackError("Error al iniciar: "+e.getMessage());}return;}clearNext();if(url.startsWith("local:")){fileIo.execute(()->{try{File original=localFile(url);File source=AudioTags.playbackCopy(original,getCacheDir());h.post(()->{if(destroyed||seq!=generation)return;try{FastAudioPlayer p=new FastAudioPlayer(MainActivity.this,true);player=p;p.setDataSource(source.getAbsolutePath());attachPlayback(p,seq,started);p.prepareAsync();}catch(Exception e){playbackError("No se pudo abrir el archivo local: "+e.getMessage());}});}catch(Exception e){h.post(()->{if(seq==generation&&!destroyed)playbackError("No se pudo preparar archivo local: "+e.getMessage());});}});return;}foregroundResolve=audioIo.submit(()->{if(seq!=generation||destroyed)return;try{String cached=warmTimes.getOrDefault(url,0L)>System.currentTimeMillis()-60000?warmCache.get(url):null;String src=cached!=null?cached:resolve(url);h.post(()->{if(destroyed||seq!=generation)return;try{FastAudioPlayer p=new FastAudioPlayer(MainActivity.this);player=p;p.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());p.setDataSource(src);attachPlayback(p,seq,started);p.prepareAsync();h.postDelayed(()->{if(seq==generation&&player==p&&!ready)fallbackPlayback(seq,p.getCurrentPosition(),"Tiempo de preparación agotado");},12000);}catch(Exception e){playbackError("Error al preparar: "+e.getMessage());}});}catch(Exception e){h.post(()->{if(seq==generation&&!destroyed)fallbackPlayback(seq,0,"No se pudo reproducir: "+HiKibiAudioEngine.message(e));});}});});}
 @JavascriptInterface public void toggle(){control9("");}
 @JavascriptInterface public void control9(String action){h.post(()->{
  if(destroyed)return;
  try{
   boolean playing=ready&&player!=null&&player.isPlaying();
   boolean pause="pause".equals(action)||(!"resume".equals(action)&&playing);
   if(pause){
    finishFade();wantsPlay=false;resumeFocus=false;
    if(ready&&player!=null)player.pause();
    emit("playing",false);fail("En pausa");
   }else if(player==null||!ready){
    if(player==null&&activeTrack!=null&&(!wantsPlay||foregroundResolve==null||foregroundResolve.isDone()))novaBridge.play(activeTrack);
    else wantsPlay=true;
   }else{
    finishFade();PlaybackService.ensure(MainActivity.this);
    if(!focus()){fail("Audio ocupado por otra aplicación");return;}
    int duration=player.getDuration();
    if((duration>0&&player.getCurrentPosition()>=duration-80)||(player.exo!=null&&player.exo.getPlaybackState()==androidx.media3.common.Player.STATE_ENDED)){
     if(activeTrack!=null){novaBridge.play(activeTrack);return;}
     player.seekTo(0);
    }
    resumeFocus=false;wantsPlay=true;player.setVolume(1f,1f);player.start();
    emit("playing",player.isPlaying());fail("Reproduciendo");
   }
   sentProgress=0;refreshTick();if(controls!=null)controls.update();
  }catch(Exception e){playbackError("Error de control: "+e.getMessage());}
 });}
 @JavascriptInterface public void seek(int ms){h.post(()->{finishFade();fadeRequested=false;if(ready&&player!=null)try{player.seekTo(Math.max(0,Math.min(ms,player.getDuration())));sentProgress=0;refreshTick();}catch(Exception e){fail("No se pudo adelantar");}});}
 @JavascriptInterface public void sleepAfter(int seconds){h.post(()->{clearGap();sleepAtTrackEnd=false;sleepDeadline=seconds>0&&seconds<=604800?SystemClock.elapsedRealtime()+seconds*1000L:0;});}
 @JavascriptInterface public void sleepAtEnd(){h.post(()->{finishFade();fadeRequested=false;sleepDeadline=0;sleepAtTrackEnd=true;clearGap();});}
 @JavascriptInterface public void pause(){h.post(()->{resumeFocus=false;finishFade();wantsPlay=false;if(ready&&player!=null){try{player.pause();emit("playing",false);fail("En pausa");}catch(Exception e){playbackError("Error al pausar");}}});}
 @JavascriptInterface public void artwork(String url){if(url.startsWith("local:"))return;io.execute(()->{try{Uri u=Uri.parse(url);if(!"https".equals(u.getScheme())||!Arrays.asList("www.youtube.com","music.youtube.com","youtube.com","youtu.be").contains(u.getHost()))return;var e=ServiceList.YouTube.getStreamExtractor(url);e.fetchPage();var images=e.getThumbnails();if(images.isEmpty())return;JSONObject o=new JSONObject();o.put("url",url);o.put("image",images.stream().max(java.util.Comparator.comparingLong(im->(long)im.getWidth()*im.getHeight())).get().getUrl());emit("artwork",o);}catch(Exception ignored){}});}
 @JavascriptInterface public void importAudio(){h.post(()->{android.content.Intent i=new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT);i.setType("audio/*");i.addCategory(android.content.Intent.CATEGORY_OPENABLE);i.putExtra(android.content.Intent.EXTRA_ALLOW_MULTIPLE,true);startActivityForResult(i,91);});}
 @JavascriptInterface public void localTracks(){fileIo.execute(()->publishLocal());}
 @JavascriptInterface public void downloadAudio(String url){fileIo.execute(()->{try{HttpUrl u=HttpUrl.get(url);if(!u.isHttps()||u.host().equals("localhost")||u.host().endsWith(".local"))throw new IOException("Se requiere un enlace HTTPS de audio autorizado");try(Response r=http.newBuilder().callTimeout(5,TimeUnit.MINUTES).build().newCall(new Request.Builder().url(u).build()).execute()){if(!r.isSuccessful()||r.body()==null)throw new IOException("HTTP "+r.code());String mime=r.header("Content-Type","").toLowerCase(Locale.ROOT);if(!mime.startsWith("audio/"))throw new IOException("El enlace no entrega un archivo de audio");String name=u.pathSegments().get(u.pathSegments().size()-1);storeAudio(r.body().byteStream(),name,"download");emit("localMessage","Archivo guardado sin conexión");publishLocal();}}catch(Exception e){emit("localMessage","No se pudo descargar: "+e.getMessage());}});}
 @JavascriptInterface public void openCommunity(String service){h.post(()->{String url="discord".equals(service)?"https://discord.gg/4P532p78KM":"tiktok".equals(service)?"https://www.tiktok.com/@hikibi.box?_r=1&_t=ZS-9C9Qly20xuu":null;if(url==null)return;try{startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception ignored){emit("status","No se pudo abrir el enlace");}});}
 @JavascriptInterface public void updates(){h.post(()->{try{startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,Uri.parse("https://github.com/Box-Hibi/Hikibi-Box-android/releases/latest")));}catch(Exception ignored){}});}
 @JavascriptInterface public void themeIcon(String theme){ }
 @JavascriptInterface public void cancelSearch84(){searchGen++;}
 @JavascriptInterface public void cancelLyricsTranslation84(){LyricsTranslate84.cancel();}
 @JavascriptInterface public void translateLyrics84(String raw,String target,String token){
  if(raw==null||raw.length()>80000||token==null||token.length()>60)return;
  LyricsTranslate84.translate(raw,target,(out,error)->{try{JSONObject result=new JSONObject();result.put("token",token);result.put("lines",out);result.put("error",error);emit("lyricsTranslation84",result);}catch(Exception ignored){}});
 }
 String lyricText(JSONObject o){String s=o.optString("syncedLyrics","");if(s.isEmpty()||"null".equals(s))s=o.optString("plainLyrics","");return "null".equals(s)?"":s;}
 String tidy(String s){return s.replaceAll("(?i) - Topic$","").replaceAll("(?i)\\s*\\((official video|official audio|audio oficial|video oficial|lyrics|letra)\\)","").trim();}

 static String stamp77(long ms){return String.format(java.util.Locale.US,"%02d:%02d.%03d",ms/60000,(ms/1000)%60,ms%1000);}
 String lyricsPlus77(String title,String artist,int seconds){if(seconds<=0)return "";for(String base:new String[]{"https://lyricsplus.binimum.org","https://lyricsplus.atomix.one"})try{HttpUrl u=HttpUrl.get(base+"/v2/lyrics/get").newBuilder().addQueryParameter("title",tidy(title)).addQueryParameter("artist",tidy(artist)).addQueryParameter("duration",String.valueOf(seconds)).addQueryParameter("source","apple,lyricsplus,musixmatch-word,musixmatch,spotify").build();try(Response r=http.newBuilder().callTimeout(5,TimeUnit.SECONDS).build().newCall(new Request.Builder().url(u).header("User-Agent","HiKibiBox/0.77").build()).execute()){if(!r.isSuccessful()||r.body()==null)continue;JSONObject data=new JSONObject(r.body().string());JSONArray lines=data.optJSONArray("lyrics");if(lines==null||lines.length()<2)continue;JSONObject meta=data.optJSONObject("metadata");if(meta!=null){String d=meta.optString("totalDuration","");try{String[] parts=d.split(":");double total=0;for(String p:parts)total=total*60+Double.parseDouble(p);if(total>0&&Math.abs(total-seconds)>4)continue;}catch(Exception ignored){}}StringBuilder out=new StringBuilder();long previous=-1;int words=0;for(int i=0;i<lines.length();i++){JSONObject line=lines.optJSONObject(i);if(line==null)continue;long time=line.optLong("time",-1);String text=line.optString("text","");if(time<previous||time<0||time>seconds*1000L+1000||text.trim().isEmpty())continue;previous=time;out.append('[').append(stamp77(time)).append(']');JSONArray syll=line.optJSONArray("syllabus");StringBuilder rich=new StringBuilder(),plain=new StringBuilder();long last=-1;boolean valid=syll!=null&&syll.length()>1;if(valid)for(int j=0;j<syll.length();j++){JSONObject w=syll.optJSONObject(j);if(w==null){valid=false;break;}long t=w.optLong("time",-1);String v=w.optString("text","");if(t<last||t<0||t>seconds*1000L+1000){valid=false;break;}last=t;rich.append('<').append(stamp77(t)).append('>').append(v);plain.append(v);}if(valid&&plain.toString().trim().equals(text.trim())){out.append(rich);words++;}else out.append(text);out.append('\n');}if(out.length()>0&&words>0)return out.toString();}}catch(Exception e){android.util.Log.d("HiKibiLyrics","LyricsPlus unavailable",e);}return "";}
 final java.util.LinkedHashMap<String,String> lyrics58Cache=new java.util.LinkedHashMap<String,String>(32,.75f,true){protected boolean removeEldestEntry(java.util.Map.Entry<String,String> e){return size()>32;}};
 String stamp58(long ms){return String.format(java.util.Locale.ROOT,"%02d:%02d.%03d",ms/60000,(ms/1000)%60,ms%1000);}
 long ttmlTime58(String s){try{if(s.endsWith("ms"))return Math.round(Double.parseDouble(s.substring(0,s.length()-2)));if(s.endsWith("s"))return Math.round(Double.parseDouble(s.substring(0,s.length()-1))*1000);String[] a=s.split(":");double n=0;for(String part:a)n=n*60+Double.parseDouble(part);return Math.round(n*1000);}catch(Exception e){return -1;}}
 String ttml58(String xml)throws Exception{if(xml==null||xml.length()>2000000||xml.contains("<!DOCTYPE")||xml.contains("<!ENTITY"))return "";org.xmlpull.v1.XmlPullParser p=android.util.Xml.newPullParser();p.setFeature(org.xmlpull.v1.XmlPullParser.FEATURE_PROCESS_NAMESPACES,true);p.setInput(new java.io.StringReader(xml));StringBuilder result=new StringBuilder(),line=null;long begin=-1;int pd=-1,sd=-1,skip=-1,words=0;for(int e=p.getEventType();e!=org.xmlpull.v1.XmlPullParser.END_DOCUMENT;e=p.next()){if(e==org.xmlpull.v1.XmlPullParser.START_TAG){String name=p.getName();if("p".equals(name)){begin=ttmlTime58(p.getAttributeValue(null,"begin")==null?"":p.getAttributeValue(null,"begin"));line=new StringBuilder();pd=p.getDepth();sd=-1;skip=-1;}else if(line!=null&&"span".equals(name)){String role=p.getAttributeValue("http://www.w3.org/ns/ttml#metadata","role");if(skip<0&&role!=null&&(role.contains("translation")||role.contains("roman")||role.contains("background")))skip=p.getDepth();String t=p.getAttributeValue(null,"begin");if(skip<0&&sd<0&&t!=null){long at=ttmlTime58(t);if(at>=0){line.append('<').append(stamp58(at)).append('>');sd=p.getDepth();words++;}}}}else if(e==org.xmlpull.v1.XmlPullParser.TEXT&&line!=null&&skip<0){line.append(p.getText().replace('\n',' '));}else if(e==org.xmlpull.v1.XmlPullParser.END_TAG&&line!=null){if(p.getDepth()==skip)skip=-1;if(p.getDepth()==sd)sd=-1;if(p.getDepth()==pd){if(begin>=0&&line.toString().trim().length()>0)result.append('[').append(stamp58(begin)).append(']').append(line.toString().trim()).append('\n');line=null;}}}return words>1?result.toString():"";}
 String betterLyrics58(String title,String artist,int seconds){if(seconds<=0)return "";try{HttpUrl url=HttpUrl.get("https://api.betterlyrics.org/getLyrics").newBuilder().addQueryParameter("s",title).addQueryParameter("a",artist).addQueryParameter("al","").addQueryParameter("d",String.valueOf(seconds)).build();try(Response r=http.newBuilder().callTimeout(5,java.util.concurrent.TimeUnit.SECONDS).build().newCall(new Request.Builder().url(url).header("User-Agent","HiKibiBox/0.58 (https://github.com/Box-Hibi/Hikibi-Box-android)").build()).execute()){if(!r.isSuccessful()||r.body()==null)return "";JSONObject obj=new JSONObject(r.body().string());if(obj.has("score")&&obj.optDouble("score",0)<.85)return "";return ttml58(obj.optString("ttml",""));}}catch(Exception ignored){return "";}}
 @JavascriptInterface public void lyrics(String title,String artist,String token,int seconds){lyricIo.execute(()->{String cacheKey=title+"|"+artist+"|"+seconds;String event=(token.startsWith("video57-")?"videoLyrics57:":"lyrics:")+token;String cached=lyrics58Cache.get(cacheKey);if(cached==null)cached=NovaStore.load(MainActivity.this,cacheKey);if(cached!=null){emit(event,cached);return;}String rich=lyricsPlus77(title,artist,seconds);if(rich.isEmpty())rich=betterLyrics58(title,artist,seconds);if(!rich.isEmpty()){NovaStore.save(MainActivity.this,cacheKey,rich);lyrics58Cache.put(cacheKey,rich);emit(event,rich);return;}String bestSync="",bestPlain="";double bestScore=-1;try{String t=tidy(title),a=tidy(artist);HttpUrl.Builder b=HttpUrl.get("https://lrclib.net/api/get").newBuilder().addQueryParameter("track_name",t).addQueryParameter("artist_name",a);if(seconds>0)b.addQueryParameter("duration",String.valueOf(seconds));try(Response r=http.newCall(new Request.Builder().url(b.build()).header("User-Agent","HiKibiBox/0.11").build()).execute()){if(r.isSuccessful()&&r.body()!=null){JSONObject o=new JSONObject(r.body().string());bestSync=o.optString("syncedLyrics","");bestPlain=o.optString("plainLyrics","");if("null".equals(bestSync))bestSync="";if("null".equals(bestPlain))bestPlain="";}}catch(Exception ignored){}if(bestSync.isEmpty()){HttpUrl u=HttpUrl.get("https://lrclib.net/api/search").newBuilder().addQueryParameter("track_name",t).addQueryParameter("artist_name",a).build();try(Response r=http.newCall(new Request.Builder().url(u).header("User-Agent","HiKibiBox/0.11").build()).execute()){if(r.isSuccessful()&&r.body()!=null){JSONArray arr=new JSONArray(r.body().string());for(int i=0;i<arr.length();i++){JSONObject o=arr.getJSONObject(i);if(!t.equalsIgnoreCase(tidy(o.optString("trackName")))||!a.equalsIgnoreCase(tidy(o.optString("artistName"))))continue;double d=o.optDouble("duration",0),diff=seconds>0&&d>0?Math.abs(d-seconds):0;if(diff>4)continue;String syn=o.optString("syncedLyrics",""),plain=o.optString("plainLyrics","");if(bestPlain.isEmpty()&&!plain.isEmpty()&&!"null".equals(plain))bestPlain=plain;if(!syn.isEmpty()&&!"null".equals(syn)){double score=100-diff;if(score>bestScore){bestScore=score;bestSync=syn;}}}}}catch(Exception ignored){}}}catch(Exception ignored){}String selected=!bestSync.isEmpty()?bestSync:!bestPlain.isEmpty()?bestPlain:"No hay letras disponibles para esta versión.";if(!bestSync.isEmpty()||!bestPlain.isEmpty()){NovaStore.save(MainActivity.this,cacheKey,selected);lyrics58Cache.put(cacheKey,selected);}emit(event,selected);});}


 }
 @Override public void onBackPressed(){if(backPerf())return;if(web!=null)web.evaluateJavascript("window.hbBack ? window.hbBack() : (typeof openView==='function'&&openView('home'))",null);}

 @Override public void onNewIntent(android.content.Intent intent){super.onNewIntent(intent);setIntent(intent);if(intent.getBooleanExtra("showUpdates",false)&&uiReady&&web!=null){intent.removeExtra("showUpdates");web.evaluateJavascript("window.hbOpenUpdates87 ? window.hbOpenUpdates87() : document.getElementById(\"bell\")?.click()",null);}}

 @Override protected void onPause(){background74=true;
 if(web!=null&&uiReady)web.evaluateJavascript("window.novaBackground?.(true)",null);
 checkpointAt=0;checkpoint74();android.util.Log.i("HiKibiAudio","UI background; playback requested="+wantsPlay);super.onPause();}
 @Override protected void onResume(){super.onResume();background74=false;resume6();if(web!=null&&uiReady)web.evaluateJavascript("window.novaBackground?.(false)",null);android.util.Log.i("HiKibiAudio","UI resumed; playback requested="+wantsPlay);sentProgress=0;refreshTick();}
 @Override protected void onDestroy(){hide6();for(String id:new ArrayList<>(novaBridge.runningAudio))DlpAudio.cancel(id);checkpointAt=0;checkpoint74();android.util.Log.w("HiKibiAudio","Activity destroyed; playback requested="+wantsPlay);boolean transfer=PlaybackService.active!=null&&ready&&player!=null&&wantsPlay&&!isChangingConfigurations();if(transfer){clearGap();if(player.exo!=null&&player.gapListener!=null){player.exo.removeListener(player.gapListener);player.gapListener=null;}finishFade();PlaybackService.active.adopt(player,activeTrack,true);player=null;}if(controls!=null)controls.close(!transfer);try{am.abandonAudioFocus(focusListener);}catch(Exception ignored){}destroyed=true;try{if(connectivity!=null&&netCallback!=null)connectivity.unregisterNetworkCallback(netCallback);}catch(Exception ignored){}offlineIo.shutdownNow();generation++;clearNext();release();h.removeCallbacksAndMessages(null);searchIo.shutdownNow();io.shutdownNow();audioIo.shutdownNow();warmIo.shutdownNow();lyricIo.shutdownNow();fileIo.shutdownNow();artist66Io.shutdownNow();artwork56Io.shutdownNow();web.destroy();super.onDestroy();}
}
