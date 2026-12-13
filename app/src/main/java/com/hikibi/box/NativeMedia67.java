package com.hikibi.box;
import java.util.*;
import java.util.regex.*;
import org.json.*;

final class NativeMedia67 {
 private static final String[] SEEDS={"Salsa para ti","Pop latino","Electrónica","Música en vivo"};
 private static String artist(JSONObject t){return t.optString("artist").replaceFirst("(?i) - Topic$","").trim();}
 private static double log2(double x){return Math.log(x)/Math.log(2);}
 private static ArrayList<JSONObject> tracks(JSONArray a){ArrayList<JSONObject> out=new ArrayList<>();if(a!=null)for(int i=0;i<a.length();i++){JSONObject t=a.optJSONObject(i);if(t!=null&&!t.optString("url").isEmpty()&&!t.optString("title").isEmpty())out.add(t);}return out;}
 private static ArrayList<JSONObject> rec(JSONObject r,String k){JSONObject v=r.optJSONObject(k);return tracks(v==null?null:v.optJSONArray("tracks"));}
 private static ArrayList<JSONObject> unique(List<JSONObject> a){LinkedHashMap<String,JSONObject> m=new LinkedHashMap<>();for(JSONObject t:a)m.put(t.optString("url"),t);return new ArrayList<>(m.values());}
 private static double score(JSONObject t,String a,Map<String,Double> weights,JSONObject counts,Set<String> fav){return (artist(t).equals(a)&&!a.isEmpty()?8:0)+weights.getOrDefault(artist(t),0d)*.25+log2(1+Math.max(0,counts.optDouble(t.optString("url"),0)))*2+(fav.contains(t.optString("url"))?3:0);}
 static JSONArray mixes(JSONObject input)throws JSONException{
  ArrayList<JSONObject> history=tracks(input.optJSONArray("history")),favorites=tracks(input.optJSONArray("favorites"));
  JSONObject counts=input.getJSONObject("counts"),r=input.getJSONObject("rec");LinkedHashMap<String,Double> weights=new LinkedHashMap<>();Set<String> fav=new HashSet<>();
  for(int i=0;i<history.size();i++){JSONObject t=history.get(i);String a=artist(t);if(!a.isEmpty())weights.merge(a,log2(2+Math.max(0,counts.optDouble(t.optString("url"),0)))*3+Math.max(0,1-i/40d),Double::sum);}
  for(JSONObject t:favorites){fav.add(t.optString("url"));String a=artist(t);if(!a.isEmpty())weights.merge(a,2d,Double::sum);}
  ArrayList<String> artists=new ArrayList<>(weights.keySet());artists.sort((x,y)->Double.compare(weights.get(y),weights.get(x)));
  ArrayList<JSONObject> pool=new ArrayList<>();Iterator<String> it=r.keys();while(it.hasNext())pool.addAll(rec(r,it.next()));JSONArray result=new JSONArray();
  for(int i=0;i<4;i++){final String a=i<artists.size()?artists.get(i):"";ArrayList<JSONObject> all=rec(r,a.isEmpty()?SEEDS[i]:"Porque escuchas a "+a);
   if(!a.isEmpty()){all.addAll(rec(r,"Lo mejor de "+a));for(JSONObject t:history)if(artist(t).equals(a))all.add(t);}all.addAll(rec(r,SEEDS[i]));
   int pivot=Math.min(i*7,pool.size());ArrayList<JSONObject> other=new ArrayList<>(pool.subList(pivot,pool.size()));other.addAll(pool.subList(0,pivot));other.addAll(history);other.addAll(favorites);all.addAll(unique(other));
   HashSet<String> seen=new HashSet<>();ArrayList<JSONObject> candidates=unique(all);candidates.removeIf(t->!seen.add((t.optString("title")+"|"+artist(t)).toLowerCase(Locale.ROOT).replaceAll("\\s+"," ").trim()));
   candidates.sort((x,y)->Double.compare(score(y,a,weights,counts,fav),score(x,a,weights,counts,fav)));JSONArray items=new JSONArray();for(int n=0;n<Math.min(30,candidates.size());n++)items.put(candidates.get(n));JSONObject m=new JSONObject();m.put("name",a.isEmpty()?SEEDS[i]:a);m.put("tracks",items);result.put(m);
  }return result;
 }
 private static final Pattern OFFSET=Pattern.compile("\\[offset:([+-]?\\d+)\\]",Pattern.CASE_INSENSITIVE),LINE=Pattern.compile("^\\s*\\[(\\d+):(\\d+(?:[.,]\\d+)?)\\]"),WORD=Pattern.compile("<(\\d+):(\\d+(?:[.,]\\d+)?)>");
 private static long stamp(String m,String s,long offset){return Math.max(0,Math.round((Double.parseDouble(m)*60+Double.parseDouble(s.replace(',','.')))*1000+offset));}
 static JSONArray enhanced(String raw)throws JSONException{
  Matcher off=OFFSET.matcher(raw);long offset=off.find()?Long.parseLong(off.group(1)):0;ArrayList<JSONObject> out=new ArrayList<>();
  for(String row:raw.split("\\r?\\n")){Matcher l=LINE.matcher(row);if(!l.find())continue;long line=stamp(l.group(1),l.group(2),offset);String body=row.substring(l.end());Matcher w=WORD.matcher(body);if(!w.find()||!body.substring(0,w.start()).trim().isEmpty())continue;
   JSONArray words=new JSONArray();long previous=-1;boolean valid=true;int start=w.end();long time=stamp(w.group(1),w.group(2),offset);
   while(true){boolean next=w.find();String text=body.substring(start,next?w.start():body.length());if(!text.trim().isEmpty()){if(time<previous){valid=false;break;}JSONObject word=new JSONObject();word.put("ms",time);word.put("text",text);words.put(word);previous=time;}if(!next)break;start=w.end();time=stamp(w.group(1),w.group(2),offset);}
   if(valid&&words.length()>0){JSONObject item=new JSONObject();item.put("ms",line);item.put("words",words);out.add(item);}
  }out.sort(Comparator.comparingLong(x->x.optLong("ms")));return new JSONArray(out);
 }
}
