package com.hikibi.box;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.*;
import okhttp3.*;
final class NotificationArt86 {
 static Bitmap load(Context c,OkHttpClient http,String id,String url){
  try{if(!id.isEmpty()){File f=OfflineCover.file(c,id);if(f.isFile()){Bitmap b=decode(java.nio.file.Files.readAllBytes(f.toPath()));if(b!=null)return b;}}}catch(Exception ignored){}
  if(!url.startsWith("https://"))return null;
  try(Response r=http.newCall(new Request.Builder().url(url).build()).execute()){
   if(!r.isSuccessful()||r.body()==null)return null;
   try(InputStream in=r.body().byteStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
    byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){if(out.size()+n>6*1024*1024)return null;out.write(buf,0,n);}return decode(out.toByteArray());
   }
  }catch(Exception e){return null;}
 }
 private static Bitmap decode(byte[] data){
  BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(data,0,data.length,o);if(o.outWidth<1||o.outHeight<1)return null;o.inJustDecodeBounds=false;o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>768)o.inSampleSize*=2;return BitmapFactory.decodeByteArray(data,0,data.length,o);
 }
}
