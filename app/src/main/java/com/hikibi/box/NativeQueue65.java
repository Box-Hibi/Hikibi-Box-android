package com.hikibi.box;
import org.json.*;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/** Queue decisions are independent of the UI and never control the audio engine directly. */
final class NativeQueue65 {
 static int choose(int size,int index,int planned,int repeat,boolean shuffle,JSONArray playable,JSONArray unvisited){
  if(size<=0)return -1;
  if(repeat==2)return index>=0&&index<size?index:-1;
  if(shuffle){
   ArrayList<Integer> choices=new ArrayList<>();
   for(int i=0;i<unvisited.length();i++){int n=unvisited.optInt(i,-1);if(n>=0&&n<size&&n!=index)choices.add(n);}
   if(choices.contains(planned))return planned;
   if(!choices.isEmpty())return choices.get(ThreadLocalRandom.current().nextInt(choices.size()));
   if(repeat==1){for(int i=0;i<playable.length();i++){int n=playable.optInt(i,-1);if(n>=0&&n<size&&n!=index)return n;}}
   return -1;
  }
  for(int i=0;i<playable.length();i++){int n=playable.optInt(i,-1);if(n>index&&n<size)return n;}
  if(repeat==1&&playable.length()>0){int n=playable.optInt(0,-1);if(n>=0&&n<size)return n;}
  return -1;
 }
 static String identity(JSONObject t){return (t.optString("title")+"|"+t.optString("artist")).toLowerCase(Locale.ROOT).replaceAll("\\s+"," ").trim();}
 static JSONArray extend(JSONArray input,JSONArray queue,JSONArray history)throws JSONException{
  HashSet<String> urls=new HashSet<>(),names=new HashSet<>(),recent=new HashSet<>();
  for(int i=0;i<queue.length();i++){JSONObject t=queue.optJSONObject(i);if(t!=null){urls.add(t.optString("url"));names.add(identity(t));}}
  for(int i=0;i<Math.min(25,history.length());i++){JSONObject t=history.optJSONObject(i);if(t!=null)recent.add(t.optString("url"));}
  JSONArray result=new JSONArray(),unique=NativeLibrary64.unique(input);
  for(int i=0;i<unique.length()&&result.length()<20;i++){JSONObject t=unique.getJSONObject(i);if(urls.contains(t.optString("url"))||names.contains(identity(t))||recent.contains(t.optString("url")))continue;JSONObject copy=new JSONObject(t.toString());copy.put("hbAuto",true);result.put(copy);}
  return result;
 }
}
