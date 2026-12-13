package com.hikibi.box;
import android.content.Context;import android.graphics.*;import android.view.View;
final class DownloadRing70 extends View {
 private final Paint p=new Paint(3);private String label="";private int value=-1;private final RectF bounds=new RectF();
 DownloadRing70(Context c){super(c);setContentDescription("Progreso de descarga");}
 void show(String s){s=s==null?"":s;if(s.equals(label))return;label=s;try{value=Integer.parseInt(s.replace("%",""));}catch(Exception e){value=-1;}setContentDescription("Descarga "+s);invalidate();}
 protected void onDraw(Canvas c){super.onDraw(c);if(label.isEmpty())return;float d=Math.min(getWidth(),getHeight()),x=getWidth()/2f,y=getHeight()/2f,r=d*.39f;p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(d*.075f);p.setStrokeCap(Paint.Cap.ROUND);p.setColor(0x5535ce72);c.drawCircle(x,y,r,p);p.setColor(0xff35ce72);bounds.set(x-r,y-r,x+r,y+r);c.drawArc(bounds,-90,value>=0?360*Math.max(0,Math.min(100,value))/100f:label.equals("✓")?360:85,false,p);p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));p.setTextSize(d*(label.equals("✓")?.45f:.24f));c.drawText(label,x,y-(p.ascent()+p.descent())/2,p);}
}