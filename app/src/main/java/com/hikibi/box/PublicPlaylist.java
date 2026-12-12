package com.hikibi.box;
import java.io.IOException;
import java.util.regex.*;
import org.json.*;
import okhttp3.*;
final class PublicPlaylist {
 static JSONObject spotify(MainActivity a,String id)throws Exception{
 String html;try(Response r=a.http.newCall(new Request.Builder().url("https://open.spotify.com/embed/playlist/"+id).build()).execute()){if(!r.isSuccessful()||r.body()==null)throw new IOException("Spotify no ofrece los datos públicos");html=r.body().string();}
 Matcher m=Pattern.compile("<script[^>]*id=\"__NEXT_DATA__\"[^>]*>(.*?)</script>",Pattern.DOTALL).matcher(html);if(!m.find())throw new IOException("Spotify no expone las canciones de esta playlist");
 JSONObject entity=new JSONObject(m.group(1)).getJSONObject("props").getJSONObject("pageProps").getJSONObject("state").getJSONObject("data").getJSONObject("entity");JSONArray list=entity.optJSONArray("trackList");if(list==null||list.length()==0)throw new IOException("Lista no disponible");
 JSONArray tracks=new JSONArray();int missing=0;for(int n=0;n<Math.min(300,list.length());n++){JSONObject t=list.optJSONObject(n);if(t==null)continue;a.emit("importProgress",new JSONObject().put("processed",n+1).put("total",Math.min(300,list.length())));String title=t.optString("title"),artist=t.optString("subtitle");if(title.isEmpty()||artist.isEmpty()){missing++;continue;}try{JSONArray matches=a.service.engine.search(title+" "+artist);if(matches.length()>0)tracks.put(matches.getJSONObject(0));else missing++;}catch(Exception ex){missing++;}}
 if(tracks.length()==0)throw new IOException("No se encontraron coincidencias");JSONObject out=new JSONObject();out.put("name",entity.optString("title","Spotify"));out.put("sourceId","spotify:"+id);Matcher cover=Pattern.compile("<meta[^>]+(?:property|name)=\"og:image\"[^>]+content=\"([^\"]+)\"",Pattern.CASE_INSENSITIVE).matcher(html);if(cover.find())out.put("cover",cover.group(1).replace("&amp;","&"));out.put("tracks",tracks);out.put("missing",missing);return out;
 }
}