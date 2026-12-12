package com.hikibi.box

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Entity(tableName="library_tracks",primaryKeys=["collectionId","ordinal"])
data class LibraryTrack(val collectionId:String,val ordinal:Int,val url:String,val title:String,val artist:String,val json:String)
@Entity(tableName="library_collections")
data class LibraryCollection(@PrimaryKey val id:String,val ordinal:Int,val name:String,val json:String)
@Dao
interface LibraryDao {
 @Query("SELECT * FROM library_collections ORDER BY ordinal") fun observeCollections():Flow<List<LibraryCollection>>
 @Query("SELECT * FROM library_tracks WHERE collectionId=:id ORDER BY ordinal") fun observeTracks(id:String):Flow<List<LibraryTrack>>
 @Query("SELECT * FROM library_tracks WHERE collectionId=:id ORDER BY ordinal") fun tracks(id:String):List<LibraryTrack>
 @Query("SELECT * FROM library_collections ORDER BY ordinal") fun collections():List<LibraryCollection>
 @Query("DELETE FROM library_tracks WHERE collectionId=:id") fun clearTracks(id:String)
 @Query("DELETE FROM library_tracks WHERE collectionId NOT IN ('fav','hist')") fun clearPlaylistTracks()
 @Query("DELETE FROM library_collections") fun clearCollections()
 @Insert(onConflict=OnConflictStrategy.REPLACE) fun insertTracks(rows:List<LibraryTrack>)
 @Insert(onConflict=OnConflictStrategy.REPLACE) fun insertCollections(rows:List<LibraryCollection>)
}
object LibraryRepository {
 @JvmField val MIGRATION_1_2=object:Migration(1,2){
   override fun migrate(db:SupportSQLiteDatabase){
     db.execSQL("CREATE TABLE IF NOT EXISTS library_tracks (collectionId TEXT NOT NULL, ordinal INTEGER NOT NULL, url TEXT NOT NULL, title TEXT NOT NULL, artist TEXT NOT NULL, json TEXT NOT NULL, PRIMARY KEY(collectionId, ordinal))")
     db.execSQL("CREATE TABLE IF NOT EXISTS library_collections (id TEXT NOT NULL PRIMARY KEY, ordinal INTEGER NOT NULL, name TEXT NOT NULL, json TEXT NOT NULL)")
   }
 }
 private fun parse(raw:String)=JSONArray(raw)
 private fun rows(id:String,items:JSONArray):List<LibraryTrack> =
   (0 until items.length()).mapNotNull{i->
     val t=items.optJSONObject(i)?:return@mapNotNull null
     val url=t.optString("url")
     if(url.isBlank())return@mapNotNull null
     LibraryTrack(id,i,url,t.optString("title"),t.optString("artist"),t.toString())
   }
 // Called on the existing serialized migration executor, inside its transaction.
 internal fun replace(db:NativeLibraryDb,key:String,raw:String){
   if(key !in listOf("favorites","history","hb-playlists"))return
   val items=parse(raw)
   val dao=db.library()
   if(key!="hb-playlists"){
     val id=if(key=="favorites")"fav" else "hist"
     val tracks=rows(id,items)
     dao.clearTracks(id);dao.insertTracks(tracks)
   }else{
     val playlists=mutableListOf<LibraryCollection>()
     val tracks=mutableListOf<LibraryTrack>()
     val seen=mutableSetOf<String>()
     for(i in 0 until items.length()){
       val p=items.optJSONObject(i)?:continue
       val id=p.optString("id")
       if(id.isBlank()||id=="fav"||id=="hist"||!seen.add(id))continue
       playlists.add(LibraryCollection(id,i,p.optString("name"),p.toString()))
       tracks.addAll(rows(id,p.optJSONArray("tracks")?:JSONArray()))
     }
     dao.clearPlaylistTracks();dao.clearCollections()
     dao.insertCollections(playlists);dao.insertTracks(tracks)
   }
 }
 @JvmStatic fun toggleFavorite(raw:String,track:String):String{
   val items=parse(raw);val song=JSONObject(track);val id=song.optString("url")
   require(id.isNotBlank())
   val found=(0 until items.length()).any{items.optJSONObject(it)?.optString("url")==id}
   val result=JSONArray()
   if(!found)result.put(song)
   for(i in 0 until items.length()){val item=items.opt(i);if((item as? JSONObject)?.optString("url")!=id)result.put(item)}
   return result.toString()
 }
 @JvmStatic fun newPlaylist(name:String):String=JSONObject().put("id",UUID.randomUUID().toString()).put("name",name.trim().ifBlank{"Nueva playlist"}).put("desc","").put("tracks",JSONArray()).toString()
}
