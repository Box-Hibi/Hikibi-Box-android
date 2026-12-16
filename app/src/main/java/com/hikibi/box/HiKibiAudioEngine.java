package com.hikibi.box;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.io.IOException;
import org.json.*;
import org.schabi.newpipe.extractor.*;
import org.schabi.newpipe.extractor.stream.*;
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory;
import android.net.Uri;
final class HiKibiAudioEngine {
 private static final long TTL=300000;
 private final Map<String,Entry> urls=new ConcurrentHashMap<>();
 private final Map<String,Entry> catalog=new ConcurrentHashMap<>();
 private static final class Entry {final String value;final long at=System.currentTimeMillis();Entry(String v){value=v;}boolean valid(long ttl){return System.currentTimeMillis()-at<ttl;}}
 void clear(){urls.clear();}
 private final Map<String,JSONObject> metadata=new ConcurrentHashMap<>();
 private static final java.util.concurrent.ExecutorService providers=java.util.concurrent.Executors.newFixedThreadPool(4);
 private static String id(String url){try{Uri u=Uri.parse(url);String v=u.getQueryParameter("v");return v==null?u.getLastPathSegment():v;}catch(Exception x){return url;}}
 private JSONArray youtube(String query)throws Exception{
 var extractor=ServiceList.YouTube.getSearchExtractor(query,Collections.emptyList(),"");
 extractor.fetchPage();JSONArray out=new JSONArray();
 for(InfoItem item:extractor.getInitialPage().getItems()){if(!(item instanceof StreamInfoItem))continue;try{StreamInfoItem t=(StreamInfoItem)item;String url=t.getUrl();if(url==null||t.getName()==null||t.getDuration()<20||t.getDuration()>900)continue;JSONObject j=new JSONObject();j.put("url",url);j.put("title",t.getName());j.put("artist",t.getUploaderName()==null?"":t.getUploaderName());j.put("duration",t.getDuration());j.put("image",t.getThumbnails().isEmpty()?"":t.getThumbnails().stream().max(java.util.Comparator.comparingLong(im->(long)im.getWidth()*im.getHeight())).get().getUrl());j.put("provider","youtube");out.put(j);if(out.length()>=20)break;}catch(Exception ignored){}}
 return out;}
 private JSONArray await(java.util.concurrent.Future<JSONArray> f,long deadline){try{return f.get(Math.max(1,deadline-System.nanoTime()),java.util.concurrent.TimeUnit.NANOSECONDS);}catch(Exception ex){f.cancel(true);return new JSONArray();}}
 JSONArray search(String query)throws Exception{
 String key=query.trim().toLowerCase(Locale.ROOT);Entry hit=catalog.get(key);if(hit!=null&&hit.valid(300000))return new JSONArray(hit.value);
 long deadline=System.nanoTime()+java.util.concurrent.TimeUnit.SECONDS.toNanos(9);
 var music=providers.submit(()->InnerTubeCatalog.search(query));var video=providers.submit(()->youtube(query));
 JSONArray primary=await(music,deadline),secondary=await(video,deadline),out=new JSONArray();Set<String> seen=new HashSet<>();
 if(metadata.size()>2000)metadata.clear();
 for(JSONArray a:new JSONArray[]{primary,secondary})for(int n=0;n<a.length();n++){JSONObject t=a.optJSONObject(n);if(t==null)continue;String url=t.optString("url");if(url.isEmpty()||!seen.add(id(url)))continue;if(a==primary)t.put("provider","music");metadata.put(id(url),t);out.put(t);}
 if(out.length()>0){if(catalog.size()>60)catalog.clear();catalog.put(key,new Entry(out.toString()));}return out;}
 private static String normalized(String s){return java.text.Normalizer.normalize(s,java.text.Normalizer.Form.NFD).replaceAll("\\p{M}","").toLowerCase(Locale.ROOT).replaceAll("(?i)official (audio|video)|lyrics|lyric video|audio oficial|video oficial| - topic","").replaceAll("[^\\p{L}\\p{N}]+"," ").trim();}
 private static boolean same(String a,String b){String x=normalized(a),y=normalized(b);return !x.isEmpty()&&(x.equals(y)||(" "+y+" ").contains(" "+x+" "));}
 String alternative(String url)throws Exception{JSONObject t=metadata.get(id(url));if(t==null)throw new IOException("No hay metadatos para buscar una versión equivalente");String title=t.optString("title"),artist=t.optString("artist");int duration=t.optInt("duration");if(title.isEmpty()||artist.isEmpty()||duration<=0)throw new IOException("No se puede verificar una versión equivalente");JSONArray a=youtube(title+" "+artist+" official audio");for(int n=0;n<a.length();n++){JSONObject c=a.getJSONObject(n);String alt=c.optString("url");if(id(url).equals(id(alt)))continue;if(Math.abs(duration-c.optInt("duration"))>Math.max(5,duration*.04))continue;if(!same(title,c.optString("title")))continue;if(!same(artist,c.optString("artist"))&&!same(artist,c.optString("title")))continue;return alt;}throw new IOException("No se encontró una versión equivalente en YouTube");}
 void invalidate(String url){if(url!=null)urls.keySet().removeIf(k->k.startsWith(url+"|"));}
 String resolve(String url,String quality)throws Exception{Uri u=Uri.parse(url);if(!"https".equals(u.getScheme())||!Arrays.asList("www.youtube.com","music.youtube.com","youtube.com","youtu.be").contains(u.getHost()))throw new IOException("Fuente inválida");String key=url+"|"+quality;Entry hit=urls.get(key);if(hit!=null&&hit.valid(TTL)){
 String expiry=Uri.parse(hit.value).getQueryParameter("expire");
 try{if(expiry==null||Long.parseLong(expiry)>System.currentTimeMillis()/1000+45)return hit.value;}catch(NumberFormatException ignored){}
 }var e=ServiceList.YouTube.getStreamExtractor(url);e.fetchPage();AudioStream best=null;for(AudioStream a:e.getAudioStreams()){if(a.isUrl()&&a.getContent().startsWith("https://")&&(best==null||score(a,quality)<score(best,quality)))best=a;}if(best==null)throw new IOException("No hay audio compatible");String src=best.getContent();if(urls.size()>100)urls.entrySet().removeIf(x->!x.getValue().valid(TTL));urls.put(key,new Entry(src));return src;}
 private int score(AudioStream a,String q){int target="low".equals(q)?64:"normal".equals(q)?128:160;String fmt=String.valueOf(a.getFormat()).toUpperCase(Locale.ROOT);return Math.abs(a.getAverageBitrate()-target)+(fmt.contains("WEBM")||fmt.contains("OPUS")?0:fmt.contains("M4A")?15:1000);}
 static String message(Throwable t){String m=String.valueOf(t.getMessage());if(m.contains("LOGIN_REQUIRED")||m.contains("not a bot"))return "YouTube solicita iniciar sesión para reproducir esta canción. El proveedor rechazó el acceso.";return m;}
}