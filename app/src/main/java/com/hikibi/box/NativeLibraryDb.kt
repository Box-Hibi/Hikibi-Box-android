package com.hikibi.box
import android.content.Context
import androidx.room.*
import java.util.concurrent.Executors
import org.json.JSONObject

@Entity
data class LegacyEntry(@PrimaryKey val key:String,val originalWeb:String?,val originalNative:String?,val current:String?,val updated:Long)
@Dao
interface LegacyEntries {
 @Query("SELECT * FROM LegacyEntry WHERE `key`=:key") fun find(key:String):LegacyEntry?
 @Insert(onConflict=OnConflictStrategy.REPLACE) fun save(entry:LegacyEntry)
 @Query("SELECT COUNT(*) FROM LegacyEntry") fun count():Int
}
@Database(entities=[LegacyEntry::class],version=1,exportSchema=false)
abstract class NativeLibraryDb:RoomDatabase(){
 abstract fun entries():LegacyEntries
 companion object {
   @Volatile private var db:NativeLibraryDb?=null
   fun open(c:Context):NativeLibraryDb=db?:synchronized(this){db?:Room.databaseBuilder(c.applicationContext,NativeLibraryDb::class.java,"native-library.db").build().also{db=it}}
 }
}
object LibraryMigration {
 private val io=Executors.newSingleThreadExecutor()
 @JvmStatic fun snapshot(context:Context,web:String){
   if(web.length>24000000)return
   val c=context.applicationContext
   val native=c.getSharedPreferences("hibi-ui-state",Context.MODE_PRIVATE).all.toMap()
   io.execute{runCatching{
     val input=JSONObject(web)
     val db=NativeLibraryDb.open(c)
     val dao=db.entries()
     db.runInTransaction{
       val keys=input.keys().asSequence().toSet()+native.keys
       for(key in keys){if(key.length>160)continue;val old=dao.find(key);val w=input.optString(key).takeIf{input.has(key)};val n=native[key] as? String
         dao.save(LegacyEntry(key,old?.originalWeb?:w,old?.originalNative?:n,n?:w?:old?.current,System.currentTimeMillis()))
       }
     }
   }.onFailure{android.util.Log.w("NativeLibrary","Snapshot failed",it)}}
 }
 @JvmStatic fun write(context:Context,key:String,value:String){
   val c=context.applicationContext
   io.execute{runCatching{
     val dao=NativeLibraryDb.open(c).entries();val old=dao.find(key)
     dao.save(LegacyEntry(key,old?.originalWeb,old?.originalNative,value,System.currentTimeMillis()))
   }.onFailure{android.util.Log.w("NativeLibrary","Mirror failed",it)}}
 }
}
