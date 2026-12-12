package com.hikibi.box;

import java.util.regex.*;
import java.util.Locale;
final class KaraokeFormats {
 static String stamp(long ms){return String.format(Locale.ROOT,"%02d:%02d.%03d",ms/60000,(ms/1000)%60,ms%1000);}
 // QRC: line start/duration, followed by text and its original (start,duration).
 static String qrc(String raw,int seconds){
   if(raw==null||raw.length()>2000000)return "";
   Pattern line=Pattern.compile("^\\[(\\d+),(\\d+)\\](.*)$");
   Pattern word=Pattern.compile("([^()]*?)\\((\\d+),(\\d+)\\)");
   StringBuilder out=new StringBuilder();int count=0;long last=-1;
   for(String row:raw.split("\\r?\\n")){
     Matcher l=line.matcher(row.trim());if(!l.matches())continue;
     try{long start=Long.parseLong(l.group(1)),length=Long.parseLong(l.group(2));if(start<last||start>36000000||length>36000000||seconds>0&&start>(seconds+5L)*1000)return "";
       Matcher w=word.matcher(l.group(3));StringBuilder body=new StringBuilder();long prev=start-1;int local=0;
       while(w.find()){long at=Long.parseLong(w.group(2)),d=Long.parseLong(w.group(3));if(at<prev||at<start||at>start+length+2000||d>36000000)return "";String text=w.group(1);if(text.isEmpty())continue;body.append('<').append(stamp(at)).append('>').append(text);prev=at;local++;}
       if(local>0){out.append('[').append(stamp(start)).append(']').append(body).append('\n');count+=local;last=start;}
     }catch(NumberFormatException ex){return "";}
   }
   return count>=2?out.toString():"";
 }
}
