package com.hikibi.box;
import android.app.Instrumentation;
import android.content.Context;
import android.util.Base64;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.*;
import java.nio.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class Playback41Test {
 @Test public void htmlThenAudioJson()throws Exception{
  AtomicInteger calls=new AtomicInteger();
  okhttp3.OkHttpClient client=new okhttp3.OkHttpClient.Builder().addInterceptor(chain->{
   okhttp3.Request r=chain.request();
   boolean first=calls.getAndIncrement()==0;
   assertEquals(first?"youtubei.googleapis.com":"www.youtube.com",r.url().host());
   assertEquals("POST",r.method());assertEquals("prettyPrint=false",r.url().encodedQuery());
   String body=first?"<!DOCTYPE html><html>error</html>":"{\"streamingData\":{}}";
   return new okhttp3.Response.Builder().request(r).protocol(okhttp3.Protocol.HTTP_1_1).code(200).message("OK")
    .body(okhttp3.ResponseBody.create(body,okhttp3.MediaType.get(first?"text/html":"application/json"))).build();
  }).build();
  okhttp3.Request r=new okhttp3.Request.Builder().url("https://youtubei.googleapis.com/youtubei/v1/player?prettyPrint=false").post(okhttp3.RequestBody.create("{}",null)).build();
  assertTrue(PlayerTransport.fetch(client,r).responseBody().contains("streamingData"));
  assertEquals(2,calls.get());
 }
 static byte[] signal(){return signal(2);}
 static byte[] signal(int seconds){
  int hz=16000,n=hz*seconds;
  ByteBuffer b=ByteBuffer.allocate(44+n*2).order(ByteOrder.LITTLE_ENDIAN);
  b.put("RIFF".getBytes()).putInt(36+2*n).put("WAVEfmt ".getBytes()).putInt(16)
   .putShort((short)1).putShort((short)1).putInt(hz).putInt(2*hz).putShort((short)2)
   .putShort((short)16).put("data".getBytes()).putInt(n*2);
  for(int i=0;i<n;i++)b.putShort((short)(8000*Math.sin(2*Math.PI*440*i/hz)));
  return b.array();
 }
 void check(boolean effects,boolean platform,boolean wave)throws Exception{
  Instrumentation ins=InstrumentationRegistry.getInstrumentation();
  Context c=ins.getTargetContext();
  c.getSharedPreferences("audio",0).edit().clear().putBoolean("wave4",wave).putString("effects",effects?"{\"normalize\":true,\"limiter\":true}":"{}").commit();
  File file=new File(c.getCacheDir(),"nova-test.wav");
  try(FileOutputStream out=new FileOutputStream(file)){out.write(signal());}
  String src="data:audio/wav;base64,"+Base64.encodeToString(signal(),Base64.NO_WRAP);
  CountDownLatch done=new CountDownLatch(1);
  AtomicReference<FastAudioPlayer> live=new AtomicReference<>();
  AtomicReference<String> problem=new AtomicReference<>("");
  AtomicInteger position=new AtomicInteger();
  try{
   ins.runOnMainSync(()->{
    FastAudioPlayer p=new FastAudioPlayer(c,platform);live.set(p);
    p.setOnPreparedListener(m->m.start());
    p.setOnCompletionListener(m->done.countDown());
    p.setOnErrorListener((m,w,x)->{problem.set(w+" / "+x+" "+m.failureDetail);done.countDown();return true;});
    try{
     if(platform)p.prepareNativeStream(file.getAbsolutePath());
     else{p.setDataSource(src);p.prepareAsync();}
    }catch(Exception e){problem.set(e.toString());done.countDown();}
   });
   for(int i=0;i<100&&!done.await(100,TimeUnit.MILLISECONDS);i++)
    ins.runOnMainSync(()->position.set(Math.max(position.get(),live.get().getCurrentPosition())));
   assertEquals("",problem.get());assertTrue("Elapsed "+position.get(),position.get()>400);
   assertEquals("No completion",0L,done.getCount());
  }finally{ins.runOnMainSync(()->{if(live.get()!=null)live.get().release();});file.delete();}
 }
 @Test public void standardOutput()throws Exception{check(false,false,false);}
 @Test public void waveformWithoutEffects()throws Exception{check(false,false,true);}
 @Test public void pcmEffects()throws Exception{check(true,false,false);}
 @Test public void androidFallback()throws Exception{check(false,true,false);}
}
