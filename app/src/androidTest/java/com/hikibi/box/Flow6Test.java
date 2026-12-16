package com.hikibi.box;

import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import androidx.test.platform.app.InstrumentationRegistry;
import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class Flow6Test {
 static void capture(Instrumentation ins,String title)throws Exception{
   android.graphics.Bitmap bmp=ins.getUiAutomation().takeScreenshot();
   assertNotNull(bmp);
   android.content.ContentValues values=new android.content.ContentValues();
   values.put("_display_name","nova8-"+title+".png");
   values.put("mime_type","image/png");
   android.content.ContentResolver resolver=ins.getTargetContext().getContentResolver();
   android.net.Uri uri=resolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI,values);
   try(java.io.OutputStream out=resolver.openOutputStream(uri)){bmp.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);}
   bmp.recycle();
 }
 static String js(Instrumentation ins,MainActivity a,String body)throws Exception{
   java.util.concurrent.CompletableFuture<String> result=new java.util.concurrent.CompletableFuture<>();
   ins.runOnMainSync(()->a.web.evaluateJavascript("(()=>{try{"+body+";return 'ok'}catch(e){return String(e)+' '+e.stack}})()",result::complete));
   return result.get(8,java.util.concurrent.TimeUnit.SECONDS);
 }
 static void verifyAudio(Instrumentation ins,MainActivity a,boolean local)throws Exception{
   String id=local?"local:nova9.wav":"https://www.youtube.com/watch?v=ABCDEFGHIJK";
   byte[] bytes=Playback41Test.signal(12);
   if(local){try(java.io.FileOutputStream out=new java.io.FileOutputStream(new java.io.File(a.musicDir(),"nova9.wav"))){out.write(bytes);}}
   else{a.warmCache.put(id,"data:audio/wav;base64,"+android.util.Base64.encodeToString(bytes,android.util.Base64.NO_WRAP));a.warmTimes.put(id,System.currentTimeMillis());}
   String track=new JSONObject().put("title","Prueba de señal").put("artist","HiKibi").put("url",id).put("duration",12).toString();
   String script="window.receive('network',true);"+(local?"local=["+track+"];":"tracks=["+track+"];")+"window.hbp('select',JSON.stringify(['"+(local?"local":"results")+"','"+id+"']))";
   assertEquals("\"ok\"",js(ins,a,script));
   java.util.concurrent.atomic.AtomicInteger pos=new java.util.concurrent.atomic.AtomicInteger();
   for(int n=0;n<85&&pos.get()<450;n++){
     Thread.sleep(100);
     ins.runOnMainSync(()->{if(id.equals(a.activeTrack)&&a.ready&&a.player!=null&&a.player.isPlaying())pos.set(a.player.getCurrentPosition());});
   }
   if(pos.get()<450)fail("No audio "+id+" native="+a.activeTrack+" state="+js(ins,a,"return [current?.url,document.getElementById('status').textContent]"));
   assertEquals("\"ok\"",js(ins,a,"window.hbp('play','pause')"));
   Thread.sleep(180);
   ins.runOnMainSync(()->{assertFalse("Pedido de pausa",a.wantsPlay);assertFalse(a.player.isPlaying());});
   assertEquals("\"ok\"",js(ins,a,"window.hbp('play','resume')"));
   int paused=pos.get();
   java.util.concurrent.atomic.AtomicBoolean resumed=new java.util.concurrent.atomic.AtomicBoolean();
   for(int k=0;k<30&&!resumed.get();k++){
    Thread.sleep(100);
    ins.runOnMainSync(()->{if(a.player!=null&&a.player.isPlaying()&&a.player.getCurrentPosition()>paused+120)resumed.set(true);});
   }
   assertTrue("Resume "+id,resumed.get());
   assertEquals("\"ok\"",js(ins,a,"window.hbp('play','pause')"));

 }
 @Test public void nativeScreensAndLyrics() throws Exception {
  Instrumentation ins=InstrumentationRegistry.getInstrumentation();
  Context c=ins.getTargetContext();
  if(android.os.Build.VERSION.SDK_INT>=33)ins.getUiAutomation().grantRuntimePermission(c.getPackageName(),android.Manifest.permission.POST_NOTIFICATIONS);
  MainActivity a=(MainActivity)ins.startActivitySync(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
  try{
   for(int n=0;n<120&&!a.uiReady;n++)Thread.sleep(100);
   Thread.sleep(6000);
   ins.waitForIdleSync();
   JSONObject song=new JSONObject().put("image","file:///android_asset/mix1.png").put("title","Luz de madrugada").put("artist","HiKibi").put("id","local:demo");
   JSONObject cfg=new JSONObject().put("skin","flow").put("inline6",true);
   JSONObject m=new JSONObject().put("style","classic").put("current",song).put("nova",cfg);
   org.json.JSONArray list=new org.json.JSONArray().put(song);
   for(int n=2;n<=4;n++)list.put(new JSONObject().put("title","Canción "+n).put("artist","HiKibi").put("id","local:"+n).put("image","file:///android_asset/mix"+n+".png"));
   m.put("history",list).put("suggested",list).put("name","Josua");
   String lyrics=new JSONObject().put("title","Cielo").put("raw","[00:01.00]Primera\n[00:04.00]Segunda").toString();
   ins.runOnMainSync(()->{a.acceptLines6(lyrics);a.tick6(false,1500,true,null);});
   assertEquals("Primera",a.getLine6());
   for(String route:new String[]{"Inicio","Buscar","Biblioteca","Ajustes","Iconos","Apariencia","Audio","Ecualizador","Efectos de audio","Transición","Reproductor","wheel","vinyl"}){
    boolean style=route.equals("wheel")||route.equals("vinyl");
    cfg.put("playerSkin",style?route:"classic");
    boolean lab=route.equals("Ecualizador")||route.equals("Efectos de audio")||route.equals("Transición");
    if(lab)ins.runOnMainSync(()->a.setLab7(route));
    String json=m.put("route",lab?"Audio":style?"Reproductor":route).toString();
    ins.runOnMainSync(()->{a.statePerf(json,true);a.clockPerf(71000,205000,true);});
    Thread.sleep(route.equals("Inicio")||route.equals("Buscar")?2900:1200);
    if(route.equals("Inicio")||route.equals("Reproductor")||route.equals("Buscar")||route.equals("Ajustes")||route.equals("Iconos"))capture(ins,route);
    if(style)capture(ins,route+"-activo");
    if(route.equals("Biblioteca"))capture(ins,"Biblioteca");
    if(route.equals("vinyl")){
     ins.runOnMainSync(()->a.showNotice11("No se pudo reproducir: Got HTML document expected JSON https://example.com"));
     Thread.sleep(550);capture(ins,"Aviso");
    }
    if(route.equals("vinyl")){
     ins.runOnMainSync(()->a.clockPerf(71000,205000,false));Thread.sleep(950);capture(ins,"vinyl-pausa");
    }
    if(route.equals("Iconos")){
     int w=a.getWindow().getDecorView().getWidth(),h=a.getWindow().getDecorView().getHeight();
     for(int x:new int[]{w*3/4,w/4}){
      try(android.os.ParcelFileDescriptor fd=ins.getUiAutomation().executeShellCommand("input tap "+x+" "+(h*36/100))){
       new android.os.ParcelFileDescriptor.AutoCloseInputStream(fd).read();
      }
      Thread.sleep(500);
      String alias=x>w/2?"LightLauncher":"DarkLauncher";
      android.content.ComponentName name=new android.content.ComponentName(a,"com.hikibi.box."+alias);
      assertEquals(alias,1,a.getPackageManager().getComponentEnabledSetting(name));
      assertFalse(a.isFinishing());
     }
    }
    if(route.equals("Reproductor")){
     int w=a.getWindow().getDecorView().getWidth(),h=a.getWindow().getDecorView().getHeight();
     try(android.os.ParcelFileDescriptor fd=ins.getUiAutomation().executeShellCommand("input swipe "+w/2+" "+h/3+" "+w/2+" "+h/3+" 880")){
       new android.os.ParcelFileDescriptor.AutoCloseInputStream(fd).read();
     }
     Thread.sleep(850);
     capture(ins,"Estilos");
     assertTrue("Long press",a.getGallery8());
     try(android.os.ParcelFileDescriptor fd=ins.getUiAutomation().executeShellCommand("input swipe "+(w*8/10)+" "+h/2+" "+w/5+" "+h/2+" 430")){
       new android.os.ParcelFileDescriptor.AutoCloseInputStream(fd).read();
     }
     Thread.sleep(1100);
     capture(ins,"Vinilo");
     try(android.os.ParcelFileDescriptor fd=ins.getUiAutomation().executeShellCommand("input tap "+w/2+" "+h/2)){
       new android.os.ParcelFileDescriptor.AutoCloseInputStream(fd).read();
     }
     Thread.sleep(600);
     assertEquals("\"vinyl\"",js(ins,a,"return JSON.parse(localStorage.getItem('nova-ui')).playerSkin"));
     Thread.sleep(350);
     assertFalse(a.getGallery8());
    }
    ins.runOnMainSync(()->{
     assertFalse(a.isFinishing());assertFalse(a.isDestroyed());
     assertEquals(View.GONE,a.web.getVisibility());
     assertTrue(a.getWindow().getDecorView().getWidth()>0);
    });
   }
   verifyAudio(ins,a,false);verifyAudio(ins,a,true);
  }finally{ins.runOnMainSync(a::finish);}
 }
}
