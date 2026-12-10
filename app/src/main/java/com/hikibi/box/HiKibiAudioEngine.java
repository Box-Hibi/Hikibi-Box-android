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
 private static final long TTL=90000;
 private final Map<String,Entry> urls=new ConcurrentHashMap<>();
 private final Map<String,Entry> catalog=new ConcurrentHashMap<>();
 private static final class Entry {final String value;final long at=System.currentTimeMillis();Entry(String v){value=v;}boolean valid(long ttl){return System.currentTimeMillis()-at<ttl;}}
 void clear(){urls.clear();}
 JSONArray search(String query)throws Exception{
 String key=query.trim().toLowerCase(Locale.ROOT);Entry hit=catalog.get(key);if(hit!=null&&hit.valid(300000))return new JSONArray(hit.value);
 try{JSONArray primary=InnerTubeCatalog.search(query);if(primary.length()>0){if(catalog.size()>60)catalog.clear();catalog.put(key,new Entry(primary.toString()));android.util.Log.i("HiKibiSearch","provider=innertubex results="+primary.length());return primary;}}catch(Exception ex){android.util.Log.w("HiKibiSearch","InnerTubeX catalog unavailable: "+ex.getClass().getSimpleName());}
 var extractor=ServiceList.YouTube.getSearchExtractor(query,Collections.singletonList(YoutubeSearchQueryHandlerFactory.MUSIC_SONGS),"");
 extractor.fetchPage();JSONArray out=new JSONArray();Set<String> seen=new HashSet<>();
 for(InfoItem item:extractor.getInitialPage().getItems()){if(!(item instanceof StreamInfoItem))continue;try{StreamInfoItem t=(StreamInfoItem)item;String url=t.getUrl(),title=t.getName();if(url==null||title==null||!seen.add(url)||t.getDuration()>900)continue;JSONObject j=new JSONObject();j.put("url",url);j.put("title",title);j.put("artist",t.getUploaderName()==null?"":t.getUploaderName());j.put("duration",Math.max(0,t.getDuration()));j.put("image",t.getThumbnails().isEmpty()?"":t.getThumbnails().stream().max(Comparator.comparingLong(im->(long)im.getWidth()*im.getHeight())).get().getUrl());out.put(j);if(out.length()>=30)break;}catch(Exception bad){android.util.Log.w("HiKibiSearch","Invalid item",bad);}}
 if(out.length()>0){if(catalog.size()>60)catalog.clear();catalog.put(key,new Entry(out.toString()));}android.util.Log.i("HiKibiSearch","provider=music results="+out.length());return out;
 }
 String resolve(String url,String quality)throws Exception{Uri u=Uri.parse(url);if(!"https".equals(u.getScheme())||!Arrays.asList("www.youtube.com","music.youtube.com","youtube.com","youtu.be").contains(u.getHost()))throw new IOException("Fuente inválida");String key=url+"|"+quality;Entry hit=urls.get(key);if(hit!=null&&hit.valid(TTL))return hit.value;var e=ServiceList.YouTube.getStreamExtractor(url);e.fetchPage();AudioStream best=null;for(AudioStream a:e.getAudioStreams()){if(a.isUrl()&&a.getContent().startsWith("https://")&&(best==null||score(a,quality)<score(best,quality)))best=a;}if(best==null)throw new IOException("No hay audio compatible");String src=best.getContent();if(urls.size()>100)urls.entrySet().removeIf(x->!x.getValue().valid(TTL));urls.put(key,new Entry(src));return src;}
 private int score(AudioStream a,String q){int target="low".equals(q)?64:"normal".equals(q)?128:160;String fmt=String.valueOf(a.getFormat()).toUpperCase(Locale.ROOT);return Math.abs(a.getAverageBitrate()-target)+(fmt.contains("WEBM")||fmt.contains("OPUS")?0:fmt.contains("M4A")?15:1000);}
 static String message(Throwable t){String m=String.valueOf(t.getMessage());if(m.contains("LOGIN_REQUIRED")||m.contains("not a bot"))return "YouTube solicita iniciar sesión para reproducir esta canción. El proveedor rechazó el acceso.";return m;}
}