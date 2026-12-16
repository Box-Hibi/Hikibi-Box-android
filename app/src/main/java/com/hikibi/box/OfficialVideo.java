package com.hikibi.box;
import java.util.*;
import org.json.*;
import org.schabi.newpipe.extractor.ServiceList;
import org.schabi.newpipe.extractor.InfoItem;
import org.schabi.newpipe.extractor.stream.StreamInfoItem;
import org.schabi.newpipe.extractor.stream.VideoStream;
final class OfficialVideo {
 static final Map<String,String> matches=Collections.synchronizedMap(new LinkedHashMap<String,String>(64,.75f,true){protected boolean removeEldestEntry(Map.Entry<String,String> e){return size()>160;}});
 static String norm(String s){return java.text.Normalizer.normalize(s==null?"":s,java.text.Normalizer.Form.NFD).replaceAll("\\p{M}","").toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+"," ").trim();}
 static String clean(String s){return norm(s).replaceAll("\\b(official music video|official video|video oficial|official audio|audio oficial|lyrics|letra|lyric video|hd|4k)\\b"," ").replaceAll("\\s+"," ").trim();}
 static boolean denied(Throwable e){for(Throwable x=e;x!=null;x=x.getCause()){String t=(x.getClass().getSimpleName()+" "+x.getMessage()).toLowerCase(Locale.ROOT);if(t.contains("403")||t.contains("401")||t.contains("access denied")||t.contains("login required")||t.contains("sign in")||t.contains("age restricted")||t.contains("age-restricted")||t.contains("not available in your country")||t.contains("captcha")||t.contains("bot detection")||t.contains("contentnotavailable")||t.contains("private video"))return true;}return false;}
 static JSONObject result(String status,String url){JSONObject j=new JSONObject();try{j.put("status",status);j.put("url",url);}catch(Exception ignored){}return j;}
 static boolean containsPhrase(String a,String b){return !b.isEmpty()&&(" "+a+" ").contains(" "+b+" ");}
 static int score(StreamInfoItem t,String name,String artist,int duration){
 String n=norm(t.getName()),channel=norm(t.getUploaderName());String simple=clean(t.getName());
 if(!containsPhrase(simple,name))return -1;
 if(n.matches(".*\\b(reaction|cover|karaoke|instrumental|sped up|slowed|nightcore|lyrics|lyric video|letra|tutorial|live|en vivo|concert|remix)\\b.*")&&!name.matches(".*\\b(live|remix|instrumental|cover|en vivo)\\b.*"))return -1;
 if(n.matches(".*\\b(official audio|audio oficial|visualizer|visualiser)\\b.*"))return -1;
 boolean official=n.matches(".*\\b(official video|official music video|video oficial|videoclip|music video|mv|m v)\\b.*");
 boolean performer=containsPhrase(n,artist)||containsPhrase(channel,artist);
 boolean primary=containsPhrase(channel,artist);
 if(!performer){String lead=artist.split(" feat | ft | featuring | with | x | and | y ")[0].trim();performer=containsPhrase(n,lead)||containsPhrase(channel,lead);primary=containsPhrase(channel,lead);}
 if(!performer)return -1;
 if(channel.endsWith(" topic"))return -1;
 if(!official&&!primary&&!channel.contains("vevo"))return -1;
 long length=t.getDuration();if(length<=0)return -1;
 long diff=duration>0?Math.abs(length-duration):0;
 // Strong matches may have an introduction or credits, but avoid long alternate performances.
 if(duration>0&&diff>Math.min(95,Math.max(28,duration*.22)))return -1;
 return 45+(official?35:0)+(primary?25:0)+(channel.contains("vevo")?8:0)+(diff<=5?20:diff<=15?12:3);
 }
 static class Candidate{final String url;final int score;Candidate(String u,int s){url=u;score=s;}}
 static String playable(String url,int ceiling)throws Exception{var e=ServiceList.YouTube.getStreamExtractor(url);e.fetchPage();VideoStream best=null;int highest=-1;ArrayList<VideoStream> streams=new ArrayList<>();streams.addAll(e.getVideoOnlyStreams());streams.addAll(e.getVideoStreams());for(VideoStream v:streams){if(!v.isUrl()||!v.getContent().startsWith("https://"))continue;String fmt=String.valueOf(v.getFormat()).toUpperCase(Locale.ROOT);if(!fmt.contains("MPEG_4")&&!fmt.contains("WEBM"))continue;int h=resolution(v.getResolution());if(h<144||h>ceiling)continue;int rank=h+(fmt.contains("MPEG_4")?45:0);if(rank>highest){highest=rank;best=v;}}return best==null?"":best.getContent();}
 static JSONObject find(String title,String artist,int duration,int ceiling)throws Exception{
 String name=clean(title),performer=norm(artist).replaceAll(" topic$","").trim();if(name.isEmpty()||performer.isEmpty())return result("metadata","");
 String key=name+"|"+performer+"|"+duration,prior=matches.get(key);boolean failed=false;long end=System.currentTimeMillis()+35000;Set<String> seen=new HashSet<>();
 if(prior!=null){try{String url=playable(prior,ceiling);if(!url.isEmpty())return result("ok",url);failed=true;}catch(Exception e){if(denied(e))return result("restricted","");failed=true;}matches.remove(key);seen.add(prior);}
 String[] queries={title+" "+artist+" official music video",title+" "+artist+" video oficial",title+" "+artist};
 Map<String,Candidate> candidates=new LinkedHashMap<>();int searches=0;
 for(String q:queries){if(System.currentTimeMillis()>end)break;try{var s=ServiceList.YouTube.getSearchExtractor(q,Collections.emptyList(),"");s.fetchPage();searches++;for(InfoItem item:s.getInitialPage().getItems()){if(!(item instanceof StreamInfoItem))continue;StreamInfoItem t=(StreamInfoItem)item;int rank=score(t,name,performer,duration);if(rank<0||seen.contains(t.getUrl()))continue;Candidate c=candidates.get(t.getUrl());if(c==null||rank>c.score)candidates.put(t.getUrl(),new Candidate(t.getUrl(),rank));}if(candidates.values().stream().anyMatch(c->c.score>=112))break;}catch(Exception e){if(denied(e))return result("restricted","");failed=true;}}
 ArrayList<Candidate> sorted=new ArrayList<>(candidates.values());sorted.sort((a,b)->Integer.compare(b.score,a.score));int tried=0;for(Candidate c:sorted){if(tried++>=6||System.currentTimeMillis()>end)break;try{String url=playable(c.url,ceiling);if(!url.isEmpty()){matches.put(key,c.url);return result("ok",url);}failed=true;}catch(Exception e){if(denied(e))return result("restricted","");failed=true;}}
 return result(failed||searches==0||!sorted.isEmpty()?"unplayable":"no_match","");
 }
 static int resolution(String s){try{return Integer.parseInt(s.replaceAll("[^0-9].*$",""));}catch(Exception e){return 0;}}
}