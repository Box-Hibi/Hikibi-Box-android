package com.hikibi.box;
import android.app.*;
import android.app.job.*;
import android.content.*;
import android.net.Uri;
import org.json.JSONObject;
import okhttp3.*;
import java.util.concurrent.TimeUnit;
public class UpdateCheck extends JobService {
 static final int ID=2801;
 static void schedule(Context c){JobScheduler s=c.getSystemService(JobScheduler.class);if(s.getPendingJob(ID)==null)s.schedule(new JobInfo.Builder(ID,new ComponentName(c,UpdateCheck.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(6*60*60*1000L).build());}
 volatile Thread worker;
 @Override public boolean onStartJob(JobParameters p){worker=new Thread(()->{boolean retry=false;try{OkHttpClient http=new OkHttpClient.Builder().callTimeout(20,TimeUnit.SECONDS).build();try(Response r=http.newCall(new Request.Builder().url("https://api.github.com/repos/Box-Hibi/Hikibi-Box-android/releases/latest").header("Accept","application/vnd.github+json").build()).execute()){if(r.isSuccessful()&&r.body()!=null){JSONObject release=new JSONObject(r.body().string());String tag=release.optString("tag_name");if(tag.matches("v?0\\.\\d+")){int v=Integer.parseInt(tag.substring(tag.indexOf('.')+1));long installed=getPackageManager().getPackageInfo(getPackageName(),0).getLongVersionCode();if(v>installed&&v>getSharedPreferences("updates",0).getInt("notified",0)){NotificationManager nm=getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("updates","Actualizaciones de HiKibi Box",NotificationManager.IMPORTANCE_DEFAULT));if(nm.areNotificationsEnabled()&&nm.getNotificationChannel("updates").getImportance()!=NotificationManager.IMPORTANCE_NONE){Intent open=new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/Box-Hibi/Hikibi-Box-android/releases/latest"));PendingIntent pi=PendingIntent.getActivity(this,2801,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);nm.notify(2801,new Notification.Builder(this,"updates").setSmallIcon(R.drawable.ic_notification).setContentTitle("Nueva actualización disponible").setContentText("HiKibi Box "+tag+" ya está disponible").setContentIntent(pi).setAutoCancel(true).build());getSharedPreferences("updates",0).edit().putInt("notified",v).apply();}}}}else retry=r.code()>=500;}}catch(Exception ex){retry=true;}finally{jobFinished(p,retry);}});worker.start();return true;}
 @Override public boolean onStopJob(JobParameters p){if(worker!=null)worker.interrupt();return true;}
}