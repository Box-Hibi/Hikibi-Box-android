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
 final Context context; android.media.audiofx.Equalizer eq; final ExoPlayer exo; Prepared prepared;Completed completed;Info info;Error error;boolean initialReady=false,released=false;
 FastAudioPlayer(Context c){context=c.getApplicationContext();
 DefaultLoadControl control=new DefaultLoadControl.Builder().setBufferDurationsMs(10000,45000,650,1800).setPrioritizeTimeOverSizeThresholds(true).build();
 DefaultDataSource.Factory factory=new DefaultDataSource.Factory(c,new OkHttpDataSource.Factory(HTTP));
 exo=new ExoPlayer.Builder(c).setLoadControl(control).setMediaSourceFactory(new DefaultMediaSourceFactory(factory)).build();
 exo.setAudioAttributes(new androidx.media3.common.AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),false);
 exo.addListener(new Player.Listener(){@Override public void onPlaybackStateChanged(int state){if(released)return;if(state==Player.STATE_BUFFERING){if(info!=null)info.call(FastAudioPlayer.this,MEDIA_INFO_BUFFERING_START,0);}else if(state==Player.STATE_READY){if(!initialReady){initialReady=true;applyEffects();if(prepared!=null)prepared.call(FastAudioPlayer.this);}if(info!=null)info.call(FastAudioPlayer.this,MEDIA_INFO_BUFFERING_END,0);}else if(state==Player.STATE_ENDED&&completed!=null)completed.call(FastAudioPlayer.this);}@Override public void onPlayerError(PlaybackException e){if(!released&&error!=null)error.call(FastAudioPlayer.this,e.errorCode,0);}});
 }
 void applyEffects(){try{if(eq!=null){eq.release();eq=null;}int id=exo.getAudioSessionId();if(id<=0)return;org.json.JSONObject cfg=new org.json.JSONObject(context.getSharedPreferences("audio",Context.MODE_PRIVATE).getString("effects","{}"));if(!cfg.optBoolean("enabled"))return;eq=new android.media.audiofx.Equalizer(0,id);org.json.JSONArray levels=cfg.optJSONArray("bands");short[] range=eq.getBandLevelRange();for(short i=0;i<eq.getNumberOfBands();i++){int j=Math.min(4,Math.round(i*4f/Math.max(1,eq.getNumberOfBands()-1)));int v=levels==null?0:levels.optInt(j,0)*100;eq.setBandLevel(i,(short)Math.max(range[0],Math.min(range[1],v)));}eq.setEnabled(true);}catch(Exception ignored){}}
 void setAudioAttributes(AudioAttributes a){} void setDataSource(String s){exo.setMediaItem(MediaItem.fromUri(s.startsWith("/")?Uri.fromFile(new java.io.File(s)):Uri.parse(s)));}
 void setOnPreparedListener(Prepared l){prepared=l;}void setOnCompletionListener(Completed l){completed=l;}void setOnInfoListener(Info l){info=l;}void setOnErrorListener(Error l){error=l;}
 void prepareAsync(){exo.prepare();}void start(){exo.play();}void pause(){exo.pause();}boolean isPlaying(){return exo.getPlayWhenReady()&&exo.getPlaybackState()==Player.STATE_READY;}int getDuration(){long d=exo.getDuration();return d==C.TIME_UNSET?0:(int)Math.min(Integer.MAX_VALUE,d);}int getCurrentPosition(){return (int)Math.min(Integer.MAX_VALUE,exo.getCurrentPosition());}void seekTo(int p){exo.seekTo(p);}void setVolume(float l,float r){exo.setVolume((l+r)/2);}void release(){if(!released){released=true;if(eq!=null){eq.release();eq=null;}exo.release();}}
}
