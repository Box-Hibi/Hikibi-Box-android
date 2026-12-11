package com.hikibi.box;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import android.content.Context;
import android.graphics.*;
import android.util.Base64;
import org.json.JSONObject;
final class OfflineCover {
 static File file(Context c,String key)throws Exception{File d=new File(c.getFilesDir(),"offline_covers");d.mkdirs();byte[] h=MessageDigest.getInstance("SHA-256").digest(key.getBytes(java.nio.charset.StandardCharsets.UTF_8));StringBuilder s=new StringBuilder();for(byte b:h)s.append(String.format(java.util.Locale.ROOT,"%02x",b&255));return new File(d,s+".jpg");}
 static String read(Context c,String key){try{File f=file(c,key);if(!f.isFile()||f.length()>600000)return "";try(InputStream in=new FileInputStream(f);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);return "data:image/jpeg;base64,"+Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP);}}catch(Exception e){return "";}}
 static synchronized void save(Context c,JSONObject t){try{String key=t.getString("url"),image=t.optString("image");File f=file(c,key);if(f.isFile()||!image.startsWith("https://"))return;URL url=new URL(image);String host=url.getHost();if(!(host.endsWith(".googleusercontent.com")||host.endsWith(".ytimg.com")||host.equals("i.ytimg.com")||host.endsWith(".ggpht.com")))return;
 if(host.endsWith(".googleusercontent.com"))image=image.replaceFirst("=(?:w[0-9]+-h[0-9]+|s[0-9]+)[^&]*$","=w1080-h1080-l90-rj");
 HttpURLConnection conn=(HttpURLConnection)new URL(image).openConnection();conn.setConnectTimeout(5000);conn.setReadTimeout(5000);conn.setInstanceFollowRedirects(false);try{if(conn.getResponseCode()!=200)return;ByteArrayOutputStream bytes=new ByteArrayOutputStream();try(InputStream in=conn.getInputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(bytes.size()+n>6000000)return;bytes.write(b,0,n);}}byte[] raw=bytes.toByteArray();BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(raw,0,raw.length,opts);if(opts.outWidth<1||opts.outHeight<1)return;opts.inSampleSize=1;while(Math.max(opts.outWidth,opts.outHeight)/opts.inSampleSize>1800)opts.inSampleSize*=2;opts.inJustDecodeBounds=false;Bitmap bmp=BitmapFactory.decodeByteArray(raw,0,raw.length,opts);if(bmp==null)return;File tmp=new File(f.getPath()+".tmp");try(FileOutputStream out=new FileOutputStream(tmp)){bmp.compress(Bitmap.CompressFormat.JPEG,85,out);}finally{bmp.recycle();}if(tmp.length()>600000||!tmp.renameTo(f))tmp.delete();}finally{conn.disconnect();}}catch(Exception ignored){}}
}