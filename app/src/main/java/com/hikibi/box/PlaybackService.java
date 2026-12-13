package com.hikibi.box;
import android.app.*;
import android.content.*;
import android.os.*;
import android.util.Log;

/** Keeps the playback process foreground while music is requested. */
public final class PlaybackService extends Service {
 static PlaybackService active;
 static final int ID=71;
 private PowerManager.WakeLock wake;
 static void ensure(Context c){
  if(active!=null)return;
  try{c.startForegroundService(new Intent(c,PlaybackService.class));}
  catch(Exception e){Log.w("HiKibiAudio","Could not start playback foreground service",e);}
 }
 static void stop(Context c){c.stopService(new Intent(c,PlaybackService.class));}
 @Override public void onCreate(){super.onCreate();active=this;
  getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("music","Reproducción musical",NotificationManager.IMPORTANCE_LOW));
  wake=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"HiKibiBox:Playback");wake.setReferenceCounted(false);
 }
 @Override public int onStartCommand(Intent intent,int flags,int id){
  MusicControls c=MusicControls.active;
  Notification n=c!=null?c.buildNotification():new Notification.Builder(this,"music").setSmallIcon(R.drawable.ic_notification).setContentTitle("HiKibi Box").setContentText("Preparando audio").setOnlyAlertOnce(true).build();
  startForeground(ID,n);
  if(c==null){stopSelf();return START_NOT_STICKY;}
  keepAwake(true);return START_NOT_STICKY;
 }
 void keepAwake(boolean needed){try{if(needed&&!wake.isHeld())wake.acquire();else if(!needed&&wake.isHeld())wake.release();}catch(Exception e){Log.w("HiKibiAudio","Wake lock",e);}}
 @Override public void onDestroy(){keepAwake(false);if(active==this)active=null;stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();}
 @Override public IBinder onBind(Intent intent){return null;}
}
