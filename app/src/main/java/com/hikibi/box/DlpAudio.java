package com.hikibi.box;
import java.io.*;
import org.json.JSONObject;
import android.net.Uri;
import com.yausername.youtubedl_android.YoutubeDL;
import com.yausername.youtubedl_android.YoutubeDLRequest;
final class DlpAudio {
 static final java.util.concurrent.ConcurrentHashMap<String,String> processes=new java.util.concurrent.ConcurrentHashMap<>(); static void cancel(String key){String id=processes.get(key);if(id!=null)try{YoutubeDL.getInstance().destroyProcessById(id);}catch(Exception ignored){}} static boolean initialized; static long lastCheck;
 static synchronized void init(MainActivity a)throws Exception{if(!initialized){YoutubeDL.getInstance().init(a.getApplicationContext());initialized=true;}}
 static boolean restricted(Throwable ex){
  String s=String.valueOf(ex.getMessage()).toLowerCase(java.util.Locale.ROOT);
  for(String reason:new String[]{"http 401","http 403","http error 403","http error 401",
      "private video","not available in your country","sign in","login required","copyright",
      "drm protected","members-only","subscription required","fuente no compatible"})
   if(s.contains(reason))return true;
  return false;
 }
 static synchronized boolean refreshAfterFailure(MainActivity a,long started){
 if(lastCheck>started)return true;
 if(System.currentTimeMillis()-lastCheck>86400000L){try{YoutubeDL.getInstance().updateYoutubeDL(a.getApplicationContext(),YoutubeDL.UpdateChannel.STABLE.INSTANCE);lastCheck=System.currentTimeMillis();return true;}catch(Exception ex){android.util.Log.w("HiKibiDownload","Engine update failed",ex);}}return false;}
 static void save(MainActivity a,JSONObject t,File dir,String key)throws Exception{
 String link=t.optString("url");Uri u=Uri.parse(link);if(!"https".equals(u.getScheme())||!java.util.Arrays.asList("www.youtube.com","youtube.com","music.youtube.com","youtu.be","vimeo.com","www.vimeo.com","soundcloud.com","www.soundcloud.com").contains(u.getHost()))throw new IOException("Fuente no compatible");
 saveAttempt(a,t,dir,key,link,true);
 }
 static void saveAttempt(MainActivity a,JSONObject t,File dir,String key,String link,boolean retry)throws Exception{
 long started=System.currentTimeMillis();
 init(a);if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("No se pudo crear directorio");String process=java.util.UUID.randomUUID().toString();
 YoutubeDLRequest req=new YoutubeDLRequest(link);req.addOption("--no-playlist");req.addOption("--extractor-retries","1");req.addOption("--concurrent-fragments","3");req.addOption("--buffer-size","64K");req.addOption("--continue");req.addOption("--part");req.addOption("--socket-timeout","30");req.addOption("--fragment-retries","10");req.addOption("--no-config");req.addOption("-f","bestaudio[ext=m4a]/bestaudio");req.addOption("--max-filesize","150M");req.addOption("--retries","3");req.addOption("-o",new File(dir,"audio.%(ext)s").getAbsolutePath());
 final int[] lastPercent={-1};
 processes.put(key,process);try{if(Boolean.TRUE.equals(a.pausedDownloads.get(key)))return;YoutubeDL.getInstance().execute(req,process,(progress,eta,line)->{int percent=Math.max(0,Math.min(99,progress.intValue()));
 if((progress.floatValue()>0||String.valueOf(line).contains("% of"))&&percent!=lastPercent[0]){lastPercent[0]=percent;String detail=((Number)eta).intValue()>0?eta+" s restantes":"";
 java.util.regex.Matcher speed=java.util.regex.Pattern.compile("([0-9.]+)\\s*([KMG]?i?B/s)").matcher(String.valueOf(line));
 if(speed.find())detail=speed.group(1)+" "+speed.group(2)+(detail.isEmpty()?"":" · "+detail);
 a.downloadProgress(key,percent,100,"running",detail);}if(Boolean.TRUE.equals(a.pausedDownloads.get(key)))YoutubeDL.getInstance().destroyProcessById(process);return kotlin.Unit.INSTANCE;});}catch(Exception ex){if(Boolean.TRUE.equals(a.pausedDownloads.get(key)))return;if(restricted(ex))throw ex;if(retry&&refreshAfterFailure(a,started)&&!Boolean.TRUE.equals(a.pausedDownloads.get(key))){
   processes.remove(key,process);saveAttempt(a,t,dir,key,link,false);return;
 }throw ex;}finally{processes.remove(key,process);}if(Boolean.TRUE.equals(a.pausedDownloads.get(key)))return;
 File[] files=dir.listFiles(f->f.isFile()&&f.getName().matches("audio\\.(m4a|webm|opus|ogg|mp3|aac|wav|flac)"));if(files==null||files.length!=1)throw new IOException("No se obtuvo un archivo de audio completo");
 String title=t.optString("title","Cancion")+" - "+t.optString("artist","Artista");String safe=java.text.Normalizer.normalize(title,java.text.Normalizer.Form.NFD).replaceAll("\\p{M}","").replaceAll("[^A-Za-z0-9._-]+","_");if(safe.length()>100)safe=safe.substring(0,100);String ext=files[0].getName().substring(5);File dest=new File(a.musicDir(),"download_"+java.util.UUID.randomUUID()+"_"+safe+ext);if(!files[0].renameTo(dest))throw new IOException("No se pudo almacenar audio");try{a.linkOffline(t,dest);}catch(Exception ex){dest.delete();throw ex;}a.downloadProgress(key,100,100,"done");
 }
}