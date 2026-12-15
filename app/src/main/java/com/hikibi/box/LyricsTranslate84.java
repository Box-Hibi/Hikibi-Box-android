package com.hikibi.box;
import com.google.mlkit.nl.languageid.LanguageIdentification;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;
import com.google.mlkit.common.model.DownloadConditions;
import com.google.android.gms.tasks.Tasks;
import org.json.JSONArray;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
final class LyricsTranslate84 {
 interface Result { void done(JSONArray out,String error); }
 private static final java.util.concurrent.ThreadPoolExecutor WORK=new java.util.concurrent.ThreadPoolExecutor(1,1,15,TimeUnit.SECONDS,new java.util.concurrent.LinkedBlockingQueue<>());
 private static final java.util.concurrent.atomic.AtomicInteger GENERATION=new java.util.concurrent.atomic.AtomicInteger();
 static {WORK.allowCoreThreadTimeOut(true);}
 static void cancel(){GENERATION.incrementAndGet();WORK.getQueue().clear();}
 static void translate(String raw,String target,Result callback){
  final int generation=GENERATION.incrementAndGet();WORK.getQueue().clear();WORK.execute(()->{if(generation!=GENERATION.get())return;Translator translator=null;com.google.mlkit.nl.languageid.LanguageIdentifier identifier=null;
   try{
    JSONArray lines=new JSONArray(raw);if(lines.length()>300)throw new IllegalArgumentException("Demasiadas líneas");
    String dest=TranslateLanguage.fromLanguageTag(target);if(dest==null)throw new IllegalArgumentException("Idioma no compatible");
    StringBuilder sample=new StringBuilder();for(int i=0;i<lines.length()&&sample.length()<4000;i++)sample.append(lines.optString(i)).append(' ');
    identifier=LanguageIdentification.getClient();String lang=Tasks.await(identifier.identifyLanguage(sample.toString()),20,TimeUnit.SECONDS);
    String source=TranslateLanguage.fromLanguageTag(lang);if(source==null)throw new IllegalArgumentException("No se pudo detectar el idioma");
    if(source.equals(dest)){callback.done(lines,"");return;}
    translator=Translation.getClient(new TranslatorOptions.Builder().setSourceLanguage(source).setTargetLanguage(dest).build());
    Tasks.await(translator.downloadModelIfNeeded(new DownloadConditions.Builder().build()),180,TimeUnit.SECONDS);
    if(generation!=GENERATION.get())return;JSONArray result=new JSONArray();java.util.HashMap<String,String> cache=new java.util.HashMap<>();
    for(int i=0;i<lines.length();i++){if(generation!=GENERATION.get())return;String text=lines.optString(i);String out=cache.get(text);if(out==null){out=text.trim().isEmpty()?text:Tasks.await(translator.translate(text),25,TimeUnit.SECONDS);cache.put(text,out);}result.put(out);}
    if(generation==GENERATION.get())callback.done(result,"");
   }catch(Exception e){callback.done(new JSONArray(),"No se pudo traducir. Comprueba la conexión y el idioma.");}
   finally{if(translator!=null)translator.close();if(identifier!=null)identifier.close();}
  });
 }
}