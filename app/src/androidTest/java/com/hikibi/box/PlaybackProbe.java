package com.hikibi.box;
import android.app.*;
import android.content.*;
import android.os.*;
import java.io.*;
import java.nio.*;
import org.json.*;

public class PlaybackProbe extends Instrumentation {
 boolean recover,fade,network;
 @Override public void onCreate(Bundle args){network=args.containsKey("network");fade=args.containsKey("fade");recover=args.containsKey("recover");super.onCreate(args);start();}
 void tone(File file,int hz)throws Exception {
   int bytes=(hz==330?8:25)*16000;
   ByteBuffer b=ByteBuffer.allocate(bytes+44).order(ByteOrder.LITTLE_ENDIAN);
   b.put("RIFF".getBytes()).putInt(bytes+36).put("WAVEfmt ".getBytes()).putInt(16)
    .putShort((short)1).putShort((short)1).putInt(8000).putInt(16000)
    .putShort((short)2).putShort((short)16).put("data".getBytes()).putInt(bytes);
   for(int i=0;i<bytes/2;i++)b.putShort((short)(600*Math.sin(i*hz*Math.PI/4000)));
   try(FileOutputStream out=new FileOutputStream(file)){out.write(b.array());}
 }
 private String snapshot(){
   String[] out={""};
   runOnMainSync(()->{
     PlaybackService s=PlaybackService.active;
     out[0]=s==null?"stopped":s.index+" "+s.position()+" "+(s.ready&&s.player.isPlaying())+" "+(s.observer==null);
   });
   return out[0];
 }
 @Override public void onStart(){
   Bundle result=new Bundle();
   try{
     Context c=getTargetContext();
     if(!Build.MODEL.contains("sdk")&&!Build.FINGERPRINT.contains("generic"))throw new Exception("emulator only");
     File dir=new File(c.getFilesDir(),"music");dir.mkdirs();
     JSONArray items=new JSONArray();
     for(int i=0;i<2;i++){
       String name="probe"+i+".wav";
       tone(new File(dir,name),330+i*110);
       items.put(new JSONObject().put("url","local:"+name).put("title",name).put("source","local:"+name));
     }
     MainActivity a=(MainActivity)startActivitySync(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
     for(int i=0;i<100&&!a.uiReady;i++)Thread.sleep(200);
     if(network){
       PlaybackService s=a.service;
       JSONArray songs=s.engine.search("Beethoven Fur Elise");
       JSONObject first=songs.getJSONObject(0);
       result.putString("provider",first.optString("provider","youtube"));
       result.putString("title",first.getString("title"));
       result.putInt("credits",first.optJSONArray("credits")==null?0:first.optJSONArray("credits").length());
       String url=first.getString("url");
       first.put("source",url);
       String selection=new JSONObject().put("items",new JSONArray().put(first)).put("index",0).put("selecting",true).toString();
       runOnMainSync(()->{s.syncQueue(selection);s.play(url);});
       for(int i=0;i<150&&!snapshot().contains(" true ");i++)Thread.sleep(200);
       String start=snapshot();
       result.putString("start",start);
       if(!start.contains(" true "))throw new Exception("stream did not start");
       runOnMainSync(a::finish);
       Thread.sleep(10500);
       String later=snapshot();
       result.putString("background",later);
       if(!later.endsWith("true true")||Integer.parseInt(later.split(" ")[1])-Integer.parseInt(start.split(" ")[1])<9000)throw new Exception("stream stalled");
       finish(Activity.RESULT_OK,result);return;
     }
     if(recover){
       String saved=snapshot();result.putString("recovered",saved);
       if(!saved.startsWith("1 ")||Integer.parseInt(saved.split(" ")[1])<=0)throw new Exception("lost position");
       finish(Activity.RESULT_OK,result);return;
     }
     if(!KaraokeFormats.qrc("[1000,2000]one(1000,500) two(1600,900)",10).contains("<00:01.600>"))throw new Exception("bad QRC");
     if(!KaraokeFormats.qrc("[1000,2000]one(900,500) two(1600,900)",10).isEmpty())throw new Exception("invalid QRC accepted");
     if(!a.new Bridge().lyricsPayload59(new JSONObject().put("lyrics","<tt><body><p begin='1s'><span begin='1s'>one</span> <span begin='2s'>two</span></p></body></tt>")).contains("<00:02.000>"))throw new Exception("bad Better Lyrics payload");
     if(!a.new Bridge().ttml58("<tt><body><p><span begin='1.2s'>one</span> <span begin='2.4s'>two</span></p></body></tt>").contains("[00:01.200]<00:01.200>"))throw new Exception("bad TTML");
     if(fade){
       for(int i=0;i<2;i++){
         String id="probe:"+i;
         items.getJSONObject(i).put("source",id);
         a.service.warmCache.put(id,"data:audio/wav;base64,"+android.util.Base64.encodeToString(java.nio.file.Files.readAllBytes(new File(dir,"probe"+i+".wav").toPath()),android.util.Base64.NO_WRAP));
         a.service.warmTimes.put(id,System.currentTimeMillis());
       }
     }
     String raw=new JSONObject().put("items",items).put("index",0).put("selecting",true).toString();
     runOnMainSync(()->{a.service.syncQueue(raw);a.service.play(fade?"probe:0":"local:probe0.wav");if(fade)a.service.prepareNext("[\"probe:1\"]");});
     for(int i=0;i<150&&!snapshot().contains(" true ");i++)Thread.sleep(200);Thread.sleep(650);
     result.putString("start",snapshot());
     runOnMainSync(a::finish);
     if(fade){
       boolean[] overlap={false};
       for(int i=0;i<100&&!overlap[0];i++){
         Thread.sleep(100);
         runOnMainSync(()->{PlaybackService s=PlaybackService.active;
           overlap[0]=s!=null&&s.observer==null&&s.fadingOut!=null&&s.fadingOut.isPlaying()&&s.player!=null&&s.player.isPlaying();
         });
       }
       result.putBoolean("overlap",overlap[0]);result.putString("second",snapshot());
       if(!overlap[0])throw new Exception("no overlap");
       finish(Activity.RESULT_OK,result);return;
     }
     Thread.sleep(2700);
     String mid=snapshot();result.putString("background",mid);
     Thread.sleep(5900);
     String next=snapshot();result.putString("next",next);
     if(!a.isDestroyed()||!mid.matches("0 [0-9]+ true true")||!next.matches("1 [0-9]+ true true"))throw new Exception("continuity failed");
     MainActivity b=(MainActivity)startActivitySync(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
     for(int i=0;i<40&&!snapshot().endsWith("true false");i++)Thread.sleep(100);
     result.putString("return",snapshot());
     if(!snapshot().matches("1 [0-9]+ true false"))throw new Exception("reattach failed");
     runOnMainSync(()->b.service.checkpoint(true));Thread.sleep(500);finish(Activity.RESULT_OK,result);
   }catch(Throwable t){result.putString("error",t.toString());finish(Activity.RESULT_CANCELED,result);}
 }
}
