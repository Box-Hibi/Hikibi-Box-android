package com.hikibi.box;
import java.io.*;
import org.json.JSONObject;
import android.net.Uri;
import com.yausername.youtubedl_android.YoutubeDL;
import com.yausername.youtubedl_android.YoutubeDLRequest;
final class DlpAudio {
 static boolean initialized;
 static synchronized void init(MainActivity a)throws Exception{if(!initialized){YoutubeDL.getInstance().init(a.getApplicationContext());initialized=true;}}
 static void save(MainActivity a,JSONObject t,File dir,String key)throws Exception{
 String link=t.optString("url");Uri u=Uri.parse(link);if(!"https".equals(u.getScheme())||!java.util.Arrays.asList("www.youtube.com","youtube.com","music.youtube.com","youtu.be","vimeo.com","www.vimeo.com","soundcloud.com","www.soundcloud.com").contains(u.getHost()))throw new IOException("Fuente no compatible");
 init(a);if(!dir.mkdirs())throw new IOException("No se pudo crear directorio");String process=java.util.UUID.randomUUID().toString();
 YoutubeDLRequest req=new YoutubeDLRequest(link);req.addOption("--no-playlist");req.addOption("--no-config");req.addOption("-f","bestaudio");req.addOption("--max-filesize","150M");req.addOption("--retries","3");req.addOption("-o",new File(dir,"audio.%(ext)s").getAbsolutePath());
 YoutubeDL.getInstance().execute(req,process,(progress,eta,line)->{a.downloadProgress(key,Math.max(0,Math.min(100,progress.intValue())),100,"running");if(Boolean.TRUE.equals(a.pausedDownloads.get(key)))YoutubeDL.getInstance().destroyProcessById(process);return kotlin.Unit.INSTANCE;});
 File[] files=dir.listFiles(f->f.isFile()&&f.getName().matches("audio\\.(m4a|webm|opus|ogg|mp3|aac|wav|flac)"));if(files==null||files.length!=1)throw new IOException("No se obtuvo un archivo de audio completo");
 File dest=new File(a.musicDir(),"download_"+java.util.UUID.randomUUID()+"_"+files[0].getName());if(!files[0].renameTo(dest))throw new IOException("No se pudo almacenar audio");try{a.linkOffline(t,dest);}catch(Exception ex){dest.delete();throw ex;}a.downloadProgress(key,100,100,"done");
 }
}