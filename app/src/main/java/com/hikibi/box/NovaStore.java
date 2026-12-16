package com.hikibi.box;
import android.content.Context;
import androidx.room.*;
import androidx.annotation.NonNull;

@Database(entities={NovaStore.Lyric.class},version=1,exportSchema=false)
public abstract class NovaStore extends RoomDatabase {
 @Entity public static class Lyric {
  @PrimaryKey @NonNull public String id="";
  @NonNull public String body="";
  public long saved;
 }
 @Dao public interface Lyrics {
  @Query("SELECT body FROM Lyric WHERE id=:id") String read(String id);
  @Insert(onConflict=OnConflictStrategy.REPLACE) void put(Lyric row);
  @Query("DELETE FROM Lyric WHERE id NOT IN (SELECT id FROM Lyric ORDER BY saved DESC LIMIT 2000)") void trim();
 }
 public abstract Lyrics lyrics();
 private static NovaStore db;
 private static synchronized Lyrics open(Context c){
  if(db==null)db=Room.databaseBuilder(c.getApplicationContext(),NovaStore.class,"nova.db").build();
  return db.lyrics();
 }
 static String load(Context c,String key){
  try{return open(c).read(key);}catch(RuntimeException e){return null;}
 }
 static void save(Context c,String key,String body){
  if(body==null||body.length()>250000||body.trim().isEmpty())return;
  try{Lyric row=new Lyric();row.id=key;row.body=body;row.saved=System.currentTimeMillis();Lyrics dao=open(c);dao.put(row);dao.trim();}
  catch(RuntimeException e){android.util.Log.w("Nova","Lyrics cache unavailable",e);}
 }
}
