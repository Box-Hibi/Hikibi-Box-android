package com.hikibi.box;

import java.io.IOException;
import okhttp3.*;
import org.json.JSONObject;

final class PlayerTransport {
 static boolean isPlayer(HttpUrl u){
  return u.isHttps() && u.encodedPath().equals("/youtubei/v1/player") &&
   (u.host().equals("youtubei.googleapis.com") || u.host().equals("www.youtube.com") || u.host().equals("music.youtube.com"));
 }
 static boolean invalid(int status,String body){
  String s=body.trim();
  return status==404 || status>=500 || s.isEmpty() || s.startsWith("<");
 }
 static org.schabi.newpipe.extractor.downloader.Response fetch(OkHttpClient client,Request original)throws IOException{
  boolean player=isPlayer(original.url());
  String[] hosts={original.url().host(),"www.youtube.com","music.youtube.com"};
  IOException last=null;
  for(int i=0;i<(player?hosts.length:1);i++){
   if(i>0&&hosts[i].equals(hosts[0]))continue;
   Request.Builder req=original.newBuilder();
   if(player){
    req.header("Accept","application/json").header("Content-Type","application/json");
    if(i>0)req.removeHeader("Host").url(original.url().newBuilder().host(hosts[i]).build());
   }
   try(Response r=client.newCall(req.build()).execute()){
    String body=r.body()==null?"":r.body().string();
    if(player&&invalid(r.code(),body)){
     last=new IOException("El servicio de música no devolvió datos de audio (HTTP "+r.code()+").");
     if(r.code()==403||r.code()==429)throw last;
     continue;
    }
    return new org.schabi.newpipe.extractor.downloader.Response(r.code(),r.message(),r.headers().toMultimap(),body,r.request().url().toString());
   }catch(IOException e){
    if(!player||last==e||Thread.currentThread().isInterrupted())throw e;
    last=e;
   }
  }
  throw last;
 }
}
