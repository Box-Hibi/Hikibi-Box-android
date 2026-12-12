package com.hikibi.box;
import org.json.*;
import java.util.*;

/** Pure native library operations. Presentation and existing persisted keys remain unchanged. */
final class NativeLibrary64 {
 static JSONArray unique(JSONArray items){
  LinkedHashMap<String,JSONObject> tracks=new LinkedHashMap<>();
  for(int i=0;i<items.length();i++){JSONObject t=items.optJSONObject(i);if(t==null)continue;String url=t.optString("url"),title=t.optString("title");if(!url.isEmpty()&&!title.isEmpty())tracks.put(url,t);}
  JSONArray out=new JSONArray();for(JSONObject t:tracks.values())out.put(t);return out;
 }
 static JSONArray toggleFavorite(JSONArray old,JSONObject track){
  String url=track.optString("url");boolean found=false;JSONArray result=new JSONArray();
  for(int i=0;i<old.length();i++){JSONObject t=old.optJSONObject(i);if(t!=null&&url.equals(t.optString("url")))found=true;}
  if(!found&&!url.isEmpty()&&!track.optString("title").isEmpty())result.put(track);
  for(int i=0;i<old.length();i++){JSONObject t=old.optJSONObject(i);if(t!=null&&!url.equals(t.optString("url")))result.put(t);}return result;
 }
 static JSONArray ranked(JSONArray history,JSONArray favorites,JSONObject counts){
  JSONArray combined=new JSONArray();for(int i=0;i<history.length();i++)combined.put(history.opt(i));for(int i=0;i<favorites.length();i++)combined.put(favorites.opt(i));JSONArray all=unique(combined);
  ArrayList<JSONObject> list=new ArrayList<>();for(int i=0;i<all.length();i++){JSONObject t=all.optJSONObject(i);if(counts.optDouble(t.optString("url"),0)>0)list.add(t);}
  list.sort((a,b)->Double.compare(counts.optDouble(b.optString("url"),0),counts.optDouble(a.optString("url"),0)));JSONArray out=new JSONArray();for(JSONObject t:list)out.put(t);return out;
 }
 static JSONObject record(JSONArray history,JSONObject counts,JSONObject track)throws JSONException{
  String url=track.optString("url");if(url.isEmpty()||track.optString("title").isEmpty())throw new JSONException("Invalid track");
  counts.put(url,counts.optLong(url,0)+1);JSONArray recent=new JSONArray();recent.put(track);
  for(int i=0;i<history.length()&&recent.length()<100;i++){JSONObject t=history.optJSONObject(i);if(t!=null&&!url.equals(t.optString("url")))recent.put(t);}
  JSONObject out=new JSONObject();out.put("history",recent);out.put("counts",counts);return out;
 }
 static JSONObject newPlaylist(String name)throws JSONException{JSONObject p=new JSONObject();p.put("id",UUID.randomUUID().toString());p.put("name",name.trim().isEmpty()?"Nueva playlist":name.trim());p.put("desc","");p.put("tracks",new JSONArray());return p;}
}
