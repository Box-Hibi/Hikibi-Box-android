package com.hikibi.box;
import android.content.Context;
import android.net.Uri;
import android.media.AudioAttributes;
import androidx.media3.common.*;
import androidx.media3.exoplayer.*;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.datasource.DefaultDataSource;
import androidx.media3.datasource.okhttp.OkHttpDataSource;
import androidx.media3.common.util.UnstableApi;
import okhttp3.OkHttpClient;
import java.util.concurrent.TimeUnit;
@UnstableApi
final class FastAudioPlayer {
 static final int MEDIA_INFO_BUFFERING_START=701,MEDIA_INFO_BUFFERING_END=702;
 interface Prepared {void call(FastAudioPlayer p);}
 interface Completed {void call(FastAudioPlayer p);}
 interface Info {boolean call(FastAudioPlayer p,int w,int x);}
 interface Error {boolean call(FastAudioPlayer p,int w,int x);}
 private static final OkHttpClient HTTP=new OkHttpClient.Builder().connectTimeout(8,TimeUnit.SECONDS).readTimeout(20,TimeUnit.SECONDS).build();
 String remoteSource, failureDetail="";
 boolean nativeRetry;
 Player.Listener gapListener; final NovaLevel level=new NovaLevel(); final Context context; android.media.audiofx.Equalizer eq; android.media.audiofx.BassBoost bass; android.media.audiofx.Virtualizer spatial; android.media.audiofx.LoudnessEnhancer loud; ExoPlayer exo; LocalPcmPlayer pcm; android.media.MediaPlayer disk; boolean diskReady=false; boolean diskFallback=false; String diskPath; String localError; Prepared prepared;Completed completed;Info info;Error error;boolean initialReady=false,released=false,localSource=false,localPrimed=false; int retries=0; long lastPosition=-1,lastAdvance=0; int stallRetries=0; boolean retryPending=false; final android.os.Handler retryHandler=new android.os.Handler(android.os.Looper.getMainLooper());
 FastAudioPlayer(Context c){this(c,false);}
 FastAudioPlayer(Context c,boolean local){context=c.getApplicationContext();configureLevel();if(local)return;
 DefaultLoadControl control=new DefaultLoadControl.Builder().setBufferDurationsMs(15000,45000,500,1500).setPrioritizeTimeOverSizeThresholds(true).build();
 DefaultDataSource.Factory factory=new DefaultDataSource.Factory(c,new OkHttpDataSource.Factory(HTTP));
 androidx.media3.datasource.DataSource.Factory cached=AudioCache.factory(c,factory);
 DefaultRenderersFactory renderers=new DefaultRenderersFactory(context){
 @Override protected androidx.media3.exoplayer.audio.AudioSink buildAudioSink(Context ctx,boolean floatOutput,boolean playbackParams){
 return new androidx.media3.exoplayer.audio.DefaultAudioSink.Builder(ctx)
   .setAudioProcessors(new androidx.media3.common.audio.AudioProcessor[]{new NovaProcessor(level)}).build();
 }};
 boolean effects=(level.studio()||level.normalize||level.limit||context.getSharedPreferences("audio",0).getBoolean("wave4",false))
     &&!context.getSharedPreferences("audio",0).getBoolean("safe41",false);
 exo=(effects?new ExoPlayer.Builder(c,renderers):new ExoPlayer.Builder(c)).setLoadControl(control).setMediaSourceFactory(new DefaultMediaSourceFactory(cached)).build();
 exo.setWakeMode(C.WAKE_MODE_LOCAL);
 exo.setAudioAttributes(new androidx.media3.common.AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),false);
 retryHandler.postDelayed(watchdog,3000);
 exo.addListener(new Player.Listener(){@Override public void onPlaybackStateChanged(int state){if(released||disk!=null)return;if(state==Player.STATE_BUFFERING){if(info!=null)info.call(FastAudioPlayer.this,MEDIA_INFO_BUFFERING_START,0);}else if(state==Player.STATE_READY){retries=0;if(!initialReady){initialReady=true;applyEffects();if(prepared!=null)prepared.call(FastAudioPlayer.this);}if(info!=null)info.call(FastAudioPlayer.this,MEDIA_INFO_BUFFERING_END,0);}else if(state==Player.STATE_ENDED&&completed!=null)completed.call(FastAudioPlayer.this);}@Override public void onPlayerError(PlaybackException e){if(released||disk!=null)return; if(e.errorCode==PlaybackException.ERROR_CODE_FAILED_RUNTIME_CHECK){
 Throwable cause=e.getCause();if(cause==null)cause=e;
 failureDetail=cause.getClass().getSimpleName();
 StackTraceElement[] stack=cause.getStackTrace();
 if(stack.length>0)failureDetail+=" "+stack[0].getFileName()+":"+stack[0].getLineNumber();
 android.util.Log.e("HiKibiAudio","Media3 1004 "+failureDetail);
 context.getSharedPreferences("audio",0).edit().putBoolean("safe41",true).apply();
 }
 if(e.errorCode>=2000&&e.errorCode<3000&&e.errorCode!=PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS&&retries<2){long delay=Math.min(15000,1000L<<retries++);scheduleRecovery(delay);if(info!=null)info.call(FastAudioPlayer.this,MEDIA_INFO_BUFFERING_START,0);}else if(error!=null)error.call(FastAudioPlayer.this,e.errorCode,0);}});
 }
 private void scheduleRecovery(long delay){if(released||retryPending)return;retryPending=true;retryHandler.postDelayed(()->{retryPending=false;if(released)return;long pos=exo.getCurrentPosition();boolean play=exo.getPlayWhenReady();exo.stop();exo.seekTo(Math.max(0,pos));exo.prepare();exo.setPlayWhenReady(play);lastAdvance=android.os.SystemClock.elapsedRealtime();},delay);}
 private final Runnable watchdog=new Runnable(){public void run(){if(released||disk!=null)return;long now=android.os.SystemClock.elapsedRealtime(),pos=exo.getCurrentPosition();int state=exo.getPlaybackState();if(!exo.getPlayWhenReady()||state==Player.STATE_ENDED||exo.getPlaybackSuppressionReason()!=Player.PLAYBACK_SUPPRESSION_REASON_NONE){lastPosition=pos;lastAdvance=now;stallRetries=0;}else if(pos!=lastPosition){lastPosition=pos;lastAdvance=now;stallRetries=0;}else if(lastAdvance==0){lastAdvance=now;}else if(!retryPending&&now-lastAdvance>12000&&stallRetries<2&&(state==Player.STATE_BUFFERING||state==Player.STATE_READY)){stallRetries++;lastAdvance=now;android.util.Log.w("HiKibiAudio","Playback stalled; recovering at "+pos);scheduleRecovery(1000);}retryHandler.postDelayed(this,3000);}};
 private void releaseEffects(){if(eq!=null){eq.release();eq=null;}if(bass!=null){bass.release();bass=null;}if(spatial!=null){spatial.release();spatial=null;}if(loud!=null){loud.release();loud=null;}}
 void configureLevel(){
 try{org.json.JSONObject cfg=new org.json.JSONObject(context.getSharedPreferences("audio",Context.MODE_PRIVATE).getString("effects","{}"));
 level.mono=cfg.optBoolean("mono7");level.room=cfg.optBoolean("room7");level.mixer=cfg.optBoolean("mix7");level.orbit=cfg.optBoolean("orbit7");
 level.mix=fraction7(cfg,"wet7",35);level.size=fraction7(cfg,"size7",55);level.damp=fraction7(cfg,"damp7",30);
 level.width=fraction7(cfg,"width7",50)*2;level.balance=fraction7(cfg,"pan7",50)*2-1;
 level.depth=fraction7(cfg,"depth7",65);level.period=Math.max(2,Math.min(30,cfg.optInt("period7",8)));
 level.trim=(float)Math.pow(10,Math.max(-12,Math.min(6,cfg.optInt("pre7",0)))/20.0);
 level.normalize=cfg.optBoolean("normalize");level.limit=cfg.optBoolean("limiter");}catch(Exception ignored){}
 }
 float fraction7(org.json.JSONObject c,String k,int v){return Math.max(0,Math.min(100,c.optInt(k,v)))/100f;}
 void applyEffects(){configureLevel();if(localSource)return;org.json.JSONObject cfg;try{cfg=new org.json.JSONObject(context.getSharedPreferences("audio",Context.MODE_PRIVATE).getString("effects","{}"));}catch(Exception e){return;}
 try{float speed=(float)Math.max(.1,Math.min(8,cfg.optDouble("speed",1)));float pitch=(float)Math.pow(2,Math.max(-12,Math.min(12,cfg.optInt("pitch7",0)))/12.0);if(disk!=null){if(diskReady&&disk.isPlaying())disk.setPlaybackParams(new android.media.PlaybackParams().setSpeed(speed).setPitch(cfg.optBoolean("preservePitch",true)?pitch:speed));}else exo.setPlaybackParameters(new PlaybackParameters(speed,cfg.optBoolean("preservePitch",true)?pitch:speed));}catch(Exception e){android.util.Log.w("HiKibiAudio","Speed unsupported",e);}
 try{releaseEffects();}catch(Exception ignored){}int id=disk!=null?disk.getAudioSessionId():exo.getAudioSessionId();if(id<=0)return;
 if(cfg.optBoolean("enabled"))try{eq=new android.media.audiofx.Equalizer(0,id);org.json.JSONArray levels=cfg.optJSONArray("bands");if(cfg.optBoolean("useTen")&&cfg.optJSONArray("ten")!=null)levels=cfg.optJSONArray("ten");short[] range=eq.getBandLevelRange();for(short i=0;i<eq.getNumberOfBands();i++){int last=levels==null?4:levels.length()-1;int j=Math.round(i*(float)last/Math.max(1,eq.getNumberOfBands()-1));int v=levels==null?0:levels.optInt(j,0)*100;eq.setBandLevel(i,(short)Math.max(range[0],Math.min(range[1],v)));}eq.setEnabled(true);}catch(Exception e){android.util.Log.w("HiKibiAudio","EQ unavailable",e);}
 if(cfg.optBoolean("bassEnabled"))try{bass=new android.media.audiofx.BassBoost(0,id);if(bass.getStrengthSupported())bass.setStrength((short)Math.max(0,Math.min(1000,cfg.optInt("bass",400))));bass.setEnabled(true);}catch(Exception e){android.util.Log.w("HiKibiAudio","Bass unavailable",e);}
 if(cfg.optBoolean("spatialEnabled"))try{spatial=new android.media.audiofx.Virtualizer(0,id);if(spatial.getStrengthSupported())spatial.setStrength((short)Math.max(0,Math.min(1000,cfg.optInt("spatial",500))));spatial.setEnabled(true);}catch(Exception e){android.util.Log.w("HiKibiAudio","Virtualizer unavailable",e);}
 if(cfg.optBoolean("loudEnabled"))try{loud=new android.media.audiofx.LoudnessEnhancer(id);loud.setTargetGain(Math.max(0,Math.min(600,cfg.optInt("loudGain",200))));loud.setEnabled(true);}catch(Exception e){android.util.Log.w("HiKibiAudio","Loudness unavailable",e);}
 }
 void setAudioAttributes(AudioAttributes a){}
 void setDataSource(String s){localSource=s.startsWith("/")||s.startsWith("file:");if(localSource){diskPath=s.startsWith("file:")?Uri.parse(s).getPath():s;pcm=new LocalPcmPlayer(diskPath,level,new LocalPcmPlayer.Listener(){public void ready(){if(released)return;initialReady=true;android.util.Log.i("HiKibiAudio","Local PCM player ready");if(prepared!=null)prepared.call(FastAudioPlayer.this);}public void ended(){if(!released&&completed!=null)completed.call(FastAudioPlayer.this);}public void error(Exception e){android.util.Log.e("HiKibiAudio","Local PCM failure",e);if(released)return;localError=e.getClass().getSimpleName()+": "+String.valueOf(e.getMessage());if(pcm!=null){pcm.release();pcm=null;}try{openLocalFallback();}catch(Exception ex){localError+="; respaldo: "+ex.getMessage();if(error!=null)error.call(FastAudioPlayer.this,-1,0);}}});return;}remoteSource=s;exo.setMediaItem(MediaItem.fromUri(Uri.parse(s)));}
 void prepareNativeStream(String src)throws Exception{
  nativeRetry=true;remoteSource=src;diskPath=src;
  openLocalFallback();
 }
 private void openLocalFallback()throws Exception{disk=new android.media.MediaPlayer();disk.setWakeMode(context,android.os.PowerManager.PARTIAL_WAKE_LOCK);disk.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());disk.setDataSource(diskPath);disk.setOnPreparedListener(m->{if(released||m!=disk)return;diskReady=true;initialReady=true;if(prepared!=null)prepared.call(this);});disk.setOnCompletionListener(m->{if(!released&&completed!=null)completed.call(this);});disk.setOnErrorListener((m,w,x)->{localError=(nativeRetry?"Android":String.valueOf(localError))+" "+w+"/"+x;if(error!=null)error.call(this,w,x);return true;});disk.prepareAsync();}
 private void fallbackDisk(int w,int x){if(error!=null)error.call(this,w,x);}
 void setOnPreparedListener(Prepared l){prepared=l;}void setOnCompletionListener(Completed l){completed=l;}void setOnInfoListener(Info l){info=l;}void setOnErrorListener(Error l){error=l;}
 void prepareAsync(){if(pcm!=null){pcm.prepare();return;}if(disk!=null){try{disk.prepareAsync();}catch(Exception e){fallbackDisk(-1,0);}}else exo.prepare();}
 void start(){if(pcm!=null){pcm.start();return;}if(disk!=null){disk.start();}else exo.play();}
 void pause(){if(pcm!=null){pcm.pause();return;}if(disk!=null){if(diskReady)disk.pause();}else exo.pause();}
 boolean isPlaying(){if(pcm!=null)return pcm.isPlaying();if(disk!=null){try{return diskReady&&disk.isPlaying();}catch(Exception e){return false;}}return exo.isPlaying();}
 int getDuration(){if(pcm!=null)return pcm.duration();if(disk!=null){try{return diskReady?disk.getDuration():0;}catch(Exception e){return 0;}}long d=exo.getDuration();return d==C.TIME_UNSET?0:(int)Math.min(Integer.MAX_VALUE,d);}
 int getCurrentPosition(){if(pcm!=null)return pcm.position();if(disk!=null){try{return diskReady?disk.getCurrentPosition():0;}catch(Exception e){return 0;}}return (int)Math.min(Integer.MAX_VALUE,exo.getCurrentPosition());}
 void seekTo(int p){if(pcm!=null){pcm.seek(p);return;}if(disk!=null){if(diskReady)disk.seekTo(p);}else exo.seekTo(p);}
 void setVolume(float l,float r){if(pcm!=null){pcm.volume((l+r)/2);return;}if(disk!=null){if(diskReady)disk.setVolume(l,r);}else exo.setVolume((l+r)/2);}
 void release(){if(!released){released=true;retryHandler.removeCallbacksAndMessages(null);releaseEffects();if(pcm!=null){pcm.release();pcm=null;}if(disk!=null){disk.release();disk=null;}if(exo!=null)exo.release();}}
}
