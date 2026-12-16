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
   for(String route:new String[]{"Inicio","Buscar","Biblioteca","Ajustes","Audio","Ecualizador","Efectos de audio","Transición","Reproductor","wheel","vinyl"}){
    boolean style=route.equals("wheel")||route.equals("vinyl");
    cfg.put("playerSkin",style?route:"classic");
    boolean lab=route.equals("Ecualizador")||route.equals("Efectos de audio")||route.equals("Transición");
    if(lab)ins.runOnMainSync(()->a.setLab7(route));
    String json=m.put("route",lab?"Audio":style?"Reproductor":route).toString();
    ins.runOnMainSync(()->{a.statePerf(json,true);a.clockPerf(71000,205000,true);});
    Thread.sleep(route.equals("Inicio")||route.equals("Buscar")?2900:1200);
    if(route.equals("Inicio")||route.equals("Reproductor")||route.equals("Buscar")||route.equals("Ajustes"))capture(ins,route);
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
     ins.runOnMainSync(a::backPerf);
     Thread.sleep(350);
     assertFalse(a.getGallery8());
    }
    ins.runOnMainSync(()->{
     assertFalse(a.isFinishing());assertFalse(a.isDestroyed());
     assertEquals(View.GONE,a.web.getVisibility());
     assertTrue(a.getWindow().getDecorView().getWidth()>0);
    });
   }
  }finally{ins.runOnMainSync(a::finish);}
 }
}
