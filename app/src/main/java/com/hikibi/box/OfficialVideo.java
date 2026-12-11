package com.hikibi.box;
import java.util.*;
import org.json.*;
import org.schabi.newpipe.extractor.ServiceList;
import org.schabi.newpipe.extractor.InfoItem;
import org.schabi.newpipe.extractor.stream.StreamInfoItem;
import org.schabi.newpipe.extractor.stream.VideoStream;
final class OfficialVideo {
 static String norm(String s){return java.text.Normalizer.normalize(s,java.text.Normalizer.Form.NFD).replaceAll("\\p{M}","").toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+"," ").trim();}
 static String find(String title,String artist,int duration)throws Exception{
 String name=norm(title).replaceAll(" official (music )?(audio|video)$","").replaceAll(" audio oficial$","").trim();
 String performer=norm(artist).replaceAll(" topic$","").trim();
 if(name.isEmpty()||performer.isEmpty()||duration<=0)return "";
 var search=ServiceList.YouTube.getSearchExtractor(title+" "+artist+" official music video",Collections.emptyList(),"");search.fetchPage();
 int tried=0;
 for(InfoItem item:search.getInitialPage().getItems()){
 if(!(item instanceof StreamInfoItem))continue;StreamInfoItem t=(StreamInfoItem)item;
 String n=norm(t.getName()),channel=norm(t.getUploaderName()==null?"":t.getUploaderName());
 if(!n.contains(name)||!(channel.contains(performer)||n.contains(performer)))continue;
 if(!(n.contains("official video")||n.contains("official music video")||n.contains("video oficial")||n.contains("music video")||n.contains("videoclip")))continue;
 if(n.contains("lyrics")||n.contains("reaction")||n.contains("cover")||Math.abs(t.getDuration()-duration)>Math.max(12,duration*.08))continue;
 if(++tried>3)break;
 try{var e=ServiceList.YouTube.getStreamExtractor(t.getUrl());e.fetchPage();VideoStream best=null;int height=0;
 for(VideoStream v:e.getVideoOnlyStreams()){if(!v.isUrl()||!v.getContent().startsWith("https://")||!String.valueOf(v.getFormat()).toUpperCase(Locale.ROOT).contains("MPEG_4"))continue;int h=resolution(v.getResolution());if(h<=1080&&h>height){height=h;best=v;}}
 if(best==null)for(VideoStream v:e.getVideoStreams()){if(!v.isUrl()||!v.getContent().startsWith("https://")||!String.valueOf(v.getFormat()).toUpperCase(Locale.ROOT).contains("MPEG_4"))continue;int h=resolution(v.getResolution());if(h<=1080&&h>height){height=h;best=v;}}
 if(best!=null)return best.getContent();}catch(Exception ignored){}
 }return "";
 }
 static int resolution(String s){try{return Integer.parseInt(s.replaceAll("[^0-9].*$",""));}catch(Exception e){return 0;}}
}