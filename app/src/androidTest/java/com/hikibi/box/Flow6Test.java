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
 @Test public void nativeScreensAndLyrics() throws Exception {
  Instrumentation ins=InstrumentationRegistry.getInstrumentation();
  Context c=ins.getTargetContext();
  if(android.os.Build.VERSION.SDK_INT>=33)ins.getUiAutomation().grantRuntimePermission(c.getPackageName(),android.Manifest.permission.POST_NOTIFICATIONS);
  MainActivity a=(MainActivity)ins.startActivitySync(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
  try{
   for(int n=0;n<120&&!a.uiReady;n++)Thread.sleep(100);
   ins.waitForIdleSync();
   JSONObject song=new JSONObject().put("title","Cielo").put("artist","Demo").put("id","local:demo");
   JSONObject cfg=new JSONObject().put("skin","flow").put("inline6",true);
   JSONObject m=new JSONObject().put("style","classic").put("current",song).put("nova",cfg);
   String lyrics=new JSONObject().put("title","Cielo").put("raw","[00:01.00]Primera\n[00:04.00]Segunda").toString();
   ins.runOnMainSync(()->{a.acceptLines6(lyrics);a.tick6(false,1500,true,null);});
   assertEquals("Primera",a.getLine6());
   for(String route:new String[]{"Inicio","Buscar","Biblioteca","Ajustes","Audio","Ecualizador","Efectos de audio","Transición","Reproductor","wheel","vinyl"}){
    boolean style=route.equals("wheel")||route.equals("vinyl");
    cfg.put("playerSkin",style?route:"classic");
    boolean lab=route.equals("Ecualizador")||route.equals("Efectos de audio")||route.equals("Transición");
    if(lab)ins.runOnMainSync(()->a.setLab7(route));
    String json=m.put("route",lab?"Audio":style?"Reproductor":route).toString();
    ins.runOnMainSync(()->a.statePerf(json,true));
    Thread.sleep(550);
    ins.runOnMainSync(()->{
     assertFalse(a.isFinishing());assertFalse(a.isDestroyed());
     assertEquals(View.GONE,a.web.getVisibility());
     assertTrue(a.getWindow().getDecorView().getWidth()>0);
    });
   }
  }finally{ins.runOnMainSync(a::finish);}
 }
}
