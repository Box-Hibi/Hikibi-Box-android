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
 static void windowSize(Instrumentation ins,String size)throws Exception{
   try(var in=new android.os.ParcelFileDescriptor.AutoCloseInputStream(ins.getUiAutomation().executeShellCommand("wm size "+size))){
     while(in.read()!=-1){}
   }
   Thread.sleep(950);
 }
 static void tap(Instrumentation ins,int x,int y)throws Exception{
   android.os.ParcelFileDescriptor fd=ins.getUiAutomation().executeShellCommand("input tap "+x+" "+y);
   try(java.io.InputStream in=new android.os.ParcelFileDescriptor.AutoCloseInputStream(fd)){in.read();}
 }
 static void capture(Instrumentation ins,String title)throws Exception{
   android.graphics.Bitmap bmp=ins.getUiAutomation().takeScreenshot();
   assertNotNull(bmp);
   android.content.ContentValues values=new android.content.ContentValues();
   values.put("_display_name","nova12-"+title+".png");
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
   int temporary=android.media.AudioManager.AUDIOFOCUS_LOSS_TRANSIENT;
   int gain=android.media.AudioManager.AUDIOFOCUS_GAIN;
   ins.runOnMainSync(()->{
     a.focusListener.onAudioFocusChange(temporary);a.focusListener.onAudioFocusChange(temporary);
     assertTrue("Resume intent survives repeated loss",a.resumeFocus);assertFalse(a.wantsPlay);
     a.focusListener.onAudioFocusChange(gain);assertTrue(a.wantsPlay);
     a.focusListener.onAudioFocusChange(temporary);
     a.novaBridge.control9("pause");
   });
   ins.waitForIdleSync();
   ins.runOnMainSync(()->{
     a.focusListener.onAudioFocusChange(gain);assertFalse("Respect manual pause",a.wantsPlay);
     a.overlayPlay12();
   });
   Thread.sleep(400);
   ins.runOnMainSync(()->{
     assertTrue("Native floating resume",a.wantsPlay);assertTrue(a.player.isPlaying());
     a.focusListener.onAudioFocusChange(android.media.AudioManager.AUDIOFOCUS_LOSS);
     a.focusListener.onAudioFocusChange(gain);
     assertFalse("No restart after permanent loss",a.wantsPlay);
   });
   assertTrue(DlpAudio.restricted(new Exception("HTTP Error 403")));
   assertFalse(DlpAudio.restricted(new Exception("Temporary network error")));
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
   JSONObject cfg=new JSONObject().put("accent12","Menta").put("inline6",true);
   JSONObject m=new JSONObject().put("style","nova12").put("current",song).put("nova",cfg);
   org.json.JSONArray list=new org.json.JSONArray().put(song);
   String[] titles={"","", "Otra dimensión", "Satélite", "Días de verano"};
   for(int n=2;n<=4;n++)list.put(new JSONObject().put("title",titles[n]).put("artist","HiKibi").put("liked",n==2).put("id","local:"+n).put("image","file:///android_asset/mix"+n+".png"));
   m.put("upNext",new org.json.JSONArray().put(list.get(1)).put(list.get(2)).put(list.get(3))).put("all12",list).put("history",list).put("suggested",list).put("name","Nova").put("favorites",list).put("downloads",list).put("lists",new org.json.JSONArray().put(new JSONObject().put("id","fav").put("name","Mis favoritas").put("count",4))).put("artists",new org.json.JSONArray().put(new JSONObject().put("name","HiKibi").put("image","file:///android_asset/mix2.png")));
   String[] playlists={"Medianoche","En bucle","Viaje nocturno","Pausa"};
   for(int k=0;k<4;k++)m.getJSONArray("lists").put(new JSONObject().put("name",playlists[k]).put("id","list"+k)
     .put("image","file:///android_asset/mix"+(k+1)+".png").put("count",13+k).put("pinned",k<2));
   song.put("people",new org.json.JSONArray().put("HiKibi").put("Luna"));
   String lyrics=new JSONObject().put("title","Cielo").put("raw","[00:01.00]Primera\n[00:04.00]Segunda").toString();
   ins.runOnMainSync(()->{a.acceptLines6(lyrics);a.tick6(false,1500,true,null);});
   assertEquals("Primera",a.getLine6());
   for(String route:new String[]{"Inicio","Buscar","Biblioteca","Importar","Artistas","Coleccion:history","Coleccion:downloads","Coleccion:all12","Ajustes","Iconos","Apariencia","Audio","Ecualizador","Efectos de audio","Transición","AjustesLetras","Temporizador","Cola","Reproductor"}){
    boolean lab=route.equals("Ecualizador")||route.equals("Efectos de audio")||route.equals("Transición");
    if(lab)ins.runOnMainSync(()->a.setLab7(route));
    String json=m.put("route",lab?"Audio":route).toString();
    ins.runOnMainSync(()->{a.statePerf(json,true);a.clockPerf(71000,205000,true);});
    Thread.sleep(route.equals("Inicio")||route.equals("Buscar")?2900:1200);
    if(route.equals("Coleccion:all12")||route.equals("Biblioteca")||route.equals("Artistas")){
     // Inject the synthetic rows after the WebView sends the on-demand library.
     ins.runOnMainSync(()->a.statePerf(json,false));
     Thread.sleep(650);
    }
    capture(ins,route.replace("Coleccion:downloads","Descargas").replace("Coleccion:all12","Todas").replace("Coleccion:history","Catalogo"));
    if(route.equals("Coleccion:all12")){
     int w=a.getWindow().getDecorView().getWidth(),h=a.getWindow().getDecorView().getHeight();
     try(var in=new android.os.ParcelFileDescriptor.AutoCloseInputStream(ins.getUiAutomation().executeShellCommand(
          "input swipe "+w/5+" "+h*47/100+" "+w*4/5+" "+h*47/100+" 325"))){while(in.read()!=-1){}}
     Thread.sleep(680);capture(ins,"Gesto");
    }
    if(route.equals("Ajustes")){
     cfg.put("showMini12",false);
     String hidden=m.toString();
     ins.runOnMainSync(()->a.statePerf(hidden,true));
     Thread.sleep(600);capture(ins,"SinBarra");
     cfg.put("showMini12",true);
    }
    if(route.equals("Inicio")){
     int w=a.getWindow().getDecorView().getWidth(),h=a.getWindow().getDecorView().getHeight();
     for(String name:new String[]{"Mix","Ruleta","Marcador"}){
      try(var in=new android.os.ParcelFileDescriptor.AutoCloseInputStream(ins.getUiAutomation().executeShellCommand(
        "input swipe "+w*4/5+" "+h/3+" "+w/5+" "+h/3+" 370"))){while(in.read()!=-1){}}
      Thread.sleep(650);capture(ins,name);
     }
     tap(ins,w/2,h/3);Thread.sleep(900);capture(ins,"Accesos");
     ins.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);Thread.sleep(550);
    }
    if(route.equals("Iconos")){
     int w=a.getWindow().getDecorView().getWidth(),h=a.getWindow().getDecorView().getHeight();
     for(int x:new int[]{w*3/4,w/4}){
      try(android.os.ParcelFileDescriptor fd=ins.getUiAutomation().executeShellCommand("input tap "+x+" "+(h*30/100))){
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
     capture(ins,"Personalizar");
     assertTrue("Long press",a.getEditorOpen());
     try(var in=new android.os.ParcelFileDescriptor.AutoCloseInputStream(ins.getUiAutomation().executeShellCommand(
       "input swipe "+w*4/5+" "+h/2+" "+w/5+" "+h/2+" 390"))){while(in.read()!=-1){}}
     Thread.sleep(850);capture(ins,"Estilos");
     tap(ins,w/4,h-(int)(c.getResources().getDisplayMetrics().density*56));
     Thread.sleep(780);capture(ins,"Editor");
     assertTrue(a.getEditorOpen());
     ins.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
     Thread.sleep(600);
     assertTrue("Editor returns to gallery",a.getEditorOpen());
     ins.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
     Thread.sleep(700);
     assertFalse(a.getEditorOpen());
     tap(ins,w-43*(int)Math.round(c.getResources().getDisplayMetrics().density), (int)(h*.09));
     Thread.sleep(850);
     capture(ins,"Opciones");
     assertTrue("Track actions",a.getMenuVisible12());
     ins.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
     Thread.sleep(650);
     ins.runOnMainSync(()->a.showNotice11("No se pudo reproducir: Got HTML document expected JSON https://example.com"));
     Thread.sleep(550);capture(ins,"Aviso");
    }
    ins.runOnMainSync(()->{
     assertFalse(a.isFinishing());assertFalse(a.isDestroyed());
     assertEquals(View.GONE,a.web.getVisibility());
     assertTrue(a.getWindow().getDecorView().getWidth()>0);
    });
   }
   for(int i=1;i<=8;i++){
     cfg.put("style12",i).put("accent12",i==1?"Sakura":"Glaciar").put("face12",i==2?1:0);
     String preview=m.put("route","Reproductor").toString();
     ins.runOnMainSync(()->{a.statePerf(preview,true);a.clockPerf(71000,205000,true);});
     Thread.sleep(950);capture(ins,"Estilo-"+i);
     assertFalse(a.isDestroyed());
   }
   cfg.put("style12",3).put("orbitMode12",2);
   String trace=m.put("route","Reproductor").toString();
   ins.runOnMainSync(()->{a.statePerf(trace,true);a.clockPerf(95000,205000,true);});
   Thread.sleep(650);capture(ins,"Progreso");
   String verses=new JSONObject().put("title","Luz de madrugada").put("raw","[00:55.00]Mira las luces\n[01:01.00]Cruzan la ciudad\n[01:05.00]En la madrugada\n[01:09.00]Vuelve a sonar\n[01:13.00]Nuestra melodía\n[01:19.00]Una vez más\n[01:23.00]Cerca del mar").toString();
   String full=m.put("route","Versos").toString();
   ins.runOnMainSync(()->{a.statePerf(full,true);a.acceptLines6(verses);a.clockPerf(71000,205000,true);a.tick6(false,71000,true,null);});
   Thread.sleep(1300);capture(ins,"Versos");
   assertEquals("Vuelve a sonar",a.getLine6());
   cfg.put("style12",0).put("accent12","Menta");
   // Only the CI virtual device is resized. Restore its display even on failure.
   if(android.os.Build.MODEL.contains("sdk")||android.os.Build.HARDWARE.contains("ranchu")){
     try{
       for(String size:new String[]{"860x1024","800x390"}){
         windowSize(ins,size);
         for(String route:new String[]{"Inicio","Reproductor"}){
           String json=m.put("route",route).toString();
           ins.runOnMainSync(()->{a.statePerf(json,true);a.clockPerf(71000,205000,true);});
           Thread.sleep(1500);
           assertFalse(a.isDestroyed());
           capture(ins,route+"-"+size);
           if(route.equals("Reproductor")){
             cfg.put("style12",5);
             String clock=m.toString();
             ins.runOnMainSync(()->a.statePerf(clock,true));
             Thread.sleep(850);capture(ins,"Reloj-"+size);cfg.put("style12",0);
           }
         }
       }
     }finally{windowSize(ins,"reset");}
   }
   boolean virtual=android.os.Build.MODEL.contains("sdk")||android.os.Build.HARDWARE.contains("ranchu");
   try{
     if(virtual)windowSize(ins,"408x880");
     for(String dest:new String[]{"Biblioteca","Ajustes","Obsidiana","Orbita"}){
       cfg.put("style12",dest.equals("Obsidiana")?8:3).put("orbitMode12",1).put("accent12","Glaciar");
       String snapshot=m.put("route",dest.equals("Biblioteca")||dest.equals("Ajustes")?dest:"Reproductor").toString();
       ins.runOnMainSync(()->{a.statePerf(snapshot,true);a.clockPerf(71000,205000,true);});
       Thread.sleep(540);
       ins.runOnMainSync(()->a.statePerf(snapshot,false));
       Thread.sleep(720);capture(ins,dest+"-alto");
     }
     assertEquals("\"ok\"",js(ins,a,"const field=$('wName');if(field){field.value='Nova';field.dispatchEvent(new Event('input'));$('wGo').click()}"));
     Thread.sleep(2650);
     assertEquals("Profile completed","false",js(ins,a,"return !!document.querySelector('.hbWelcome')"));
   assertEquals("\"ok\"",js(ins,a,"window.hbConnected=false;const demo=newList('Medianoche');demo.id='demo122';demo.cover='mix1.png';demo.tracks=['Luz de madrugada','Satélite','Otra dimensión'].map((title,i)=>({title,artist:'HiKibi',url:'local:demo'+i}));hbp('playlist','demo122','Biblioteca');document.querySelectorAll('#playlistTracks img').forEach((el,i)=>el.src='mix'+(1+i)+'.png')"));
   Thread.sleep(950);assertEquals("Playlist visible","true",js(ins,a,"return $('playlistHero').getBoundingClientRect().height>0"));capture(ins,"Playlist");
   assertEquals("\"ok\"",js(ins,a,"hbBack()"));
   Thread.sleep(500);
   assertEquals("\"ok\"",js(ins,a,"hbp('artistName','HiKibi','Biblioteca');receive('recommend',{key:artistKey,tracks:collections.find(p=>p.id==='demo122').tracks});const im=document.createElement('img');im.src='mix2.png';$('hbArtistPortrait').replaceChildren(im);document.querySelectorAll('#artistTracks img').forEach((el,i)=>el.src='mix'+(1+i)+'.png')"));
   Thread.sleep(950);assertEquals("Artist visible","true",js(ins,a,"return $('artistPlay12').getBoundingClientRect().height>0"));capture(ins,"Artista");
   assertEquals("\"ok\"",js(ins,a,"hbBack();window.hbConnected=true"));
   Thread.sleep(450);
   }finally{if(virtual)windowSize(ins,"reset");}
   verifyAudio(ins,a,false);verifyAudio(ins,a,true);
  }finally{ins.runOnMainSync(a::finish);}
 }
}
