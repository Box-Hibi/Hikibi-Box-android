package com.hikibi.box;
import android.app.*;import android.content.*;import android.media.MediaMetadata;import android.media.session.*;import android.os.*;import org.json.*;
final class MusicControls {
 static MusicControls active; final MainActivity a;final MediaSession session; final NotificationManager nm;String title="HiKibi Box",artist="",artUrl="";android.graphics.Bitmap cover; boolean playing=false,closed=false,busy=false;long duration=0;String published="";
 MusicControls(MainActivity a){this.a=a;active=this;nm=a.getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("music","Reproducción musical",NotificationManager.IMPORTANCE_LOW));session=new MediaSession(a,"HiKibi Box");session.setCallback(new MediaSession.Callback(){public void onPlay(){if(!closed)a.novaBridge.control9("resume");}public void onPause(){if(!closed)a.novaBridge.control9("pause");}public void onSkipToNext(){command("next");}public void onCustomAction(String action,Bundle args){if("shuffle".equals(action)||"like".equals(action))command(action);}public void onSkipToPrevious(){command("previous");}public void onSeekTo(long p){a.h.post(()->{if(a.ready&&a.player!=null)try{a.player.seekTo((int)Math.max(0,Math.min(p,a.player.getDuration())));}catch(Exception ignored){}});}});}
 void command(String c){a.h.post(()->{if(closed)return;if(c.equals("toggle")){a.new Bridge().toggle();return;}String js=c.equals("like")||c.equals("shuffle")?"window.hbp("+JSONObject.quote(c)+")":c.equals("next")?"step(1)":"step(-1)";if(a.web!=null)a.web.evaluateJavascript(js,null);});}
 void refreshWidget(){MusicWidget.refresh(a,title,artist,playing,cover);}
 boolean liked10,shuffle10; JSONObject meta;String artKey="";int artGeneration=0;
 void accept(String raw){try{meta=new JSONObject(raw);update();}catch(Exception e){android.util.Log.w("HiKibiControls","Invalid metadata",e);}}
 JSONObject savedTrack(){try{return new JSONObject(a.getSharedPreferences("hibi-ui-state",0).getString("hb-session","{}")).optJSONObject("track");}catch(Exception e){return null;}}
 void update(){
  if(closed)return;
  JSONObject t=meta;
  if(t==null)t=savedTrack();
  if(t==null)return;
  String id=t.optString("id",t.optString("url","")),url=t.optString("image","");
  liked10=t.optBoolean("liked");shuffle10=t.optBoolean("shuffle");title=t.optString("title","HiKibi Box");artist=t.optString("artist","");
  String key=id+"\n"+url;
  if(!key.equals(artKey)){
   artKey=key;artUrl=url;cover=null;final int gen=++artGeneration;
   try{a.fileIo.execute(()->{android.graphics.Bitmap bm=NotificationArt86.load(a,a.http,id,url);a.h.post(()->{if(!closed&&gen==artGeneration&&bm!=null){cover=bm;published="";update();}});});}catch(Exception ignored){}
  }
  long pos=0;playing=false;duration=0;
  try{if(a.ready&&a.player!=null){playing=a.player.isPlaying();pos=a.player.getCurrentPosition();duration=a.player.getDuration();}else if(a.wantsPlay)duration=(long)(t.optDouble("duration",0)*1000);}catch(Exception ignored){}
  int state=playing?PlaybackState.STATE_PLAYING:a.wantsPlay&&!a.ready?PlaybackState.STATE_BUFFERING:PlaybackState.STATE_PAUSED;
  session.setActive(true);
  session.setPlaybackState(new PlaybackState.Builder().addCustomAction("shuffle",shuffle10?"Desactivar aleatorio":"Aleatorio",R.drawable.c2_classic_shuffle).addCustomAction("like",liked10?"Quitar de favoritos":"Favorito",liked10?R.drawable.ah_heart_filled87:R.drawable.c2_classic_heart).setActions(PlaybackState.ACTION_PLAY|PlaybackState.ACTION_PAUSE|PlaybackState.ACTION_PLAY_PAUSE|PlaybackState.ACTION_SKIP_TO_NEXT|PlaybackState.ACTION_SKIP_TO_PREVIOUS|PlaybackState.ACTION_SEEK_TO).setState(state,pos,playing?1f:0f).build());
  String fingerprint=id+"\n"+title+"\n"+artist+"\n"+state+"\n"+duration+"\n"+artKey+liked10+shuffle10;
  if(!fingerprint.equals(published)){
   published=fingerprint;MediaMetadata.Builder b=new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_MEDIA_ID,id).putString(MediaMetadata.METADATA_KEY_TITLE,title).putString(MediaMetadata.METADATA_KEY_ARTIST,artist).putLong(MediaMetadata.METADATA_KEY_DURATION,duration);
   if(cover!=null)b.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART,cover).putBitmap(MediaMetadata.METADATA_KEY_ART,cover).putBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON,cover);
   session.setMetadata(b.build());refreshWidget();notifyMusic();
  }
 }
 Notification buildNotification(){Intent open=a.getPackageManager().getLaunchIntentForPackage(a.getPackageName());Notification.Builder b=new Notification.Builder(a,"music").setSmallIcon(R.drawable.ic_notification)
    .setColor(0xff00f5bc).setColorized(true).setCategory(Notification.CATEGORY_TRANSPORT)
    .setSubText("HiKibi Box")
    .setContentTitle(title).setContentText(artist).setVisibility(Notification.VISIBILITY_PUBLIC).setOnlyAlertOnce(true).setOngoing(playing).setStyle(new Notification.MediaStyle().setMediaSession(session.getSessionToken()).setShowActionsInCompactView(0,1,2))
    .addAction(new Notification.Action.Builder(R.drawable.c2_classic_prev,"Anterior",MusicWidget.action(a,"previous",1)).build())
    .addAction(new Notification.Action.Builder(playing?R.drawable.c2_classic_pause:R.drawable.c2_classic_play,playing?"Pausa":"Reproducir",MusicWidget.action(a,"toggle",2)).build())
    .addAction(new Notification.Action.Builder(R.drawable.c2_classic_next,"Siguiente",MusicWidget.action(a,"next",3)).build())
    .addAction(new Notification.Action.Builder(R.drawable.c2_classic_shuffle,"Aleatorio",MusicWidget.action(a,"shuffle",6)).build())
    .addAction(new Notification.Action.Builder(liked10?R.drawable.ah_heart_filled87:R.drawable.c2_classic_heart,liked10?"Quitar de favoritos":"Favorito",MusicWidget.action(a,"like",7)).build());
  if(cover!=null)b.setLargeIcon(cover);if(open!=null)b.setContentIntent(PendingIntent.getActivity(a,5,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));return b.build();}
 void notifyMusic(){try{nm.notify(71,buildNotification());}catch(SecurityException ignored){}}
 void close(boolean stop){if(stop)PlaybackService.stop(a);closed=true;if(active==this)active=null;session.release();if(stop){nm.cancel(71);MusicWidget.refresh(a,"HiKibi Box","Abre la aplicación",false);}}
}