package com.hikibi.box

import android.content.Context
import androidx.room.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.core.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.json.JSONObject

@Entity
data class CachedProfile(@PrimaryKey val id:String, val json:String, val updated:Long)

@Dao
interface Profiles {
    @Query("SELECT * FROM CachedProfile WHERE id=:id") fun get(id:String):CachedProfile?
    @Insert(onConflict=OnConflictStrategy.REPLACE) fun store(profile:CachedProfile)
    @Query("DELETE FROM CachedProfile WHERE updated < :cutoff") fun prune(cutoff:Long)
}

@Database(entities=[CachedProfile::class],version=1,exportSchema=false)
abstract class CatalogDb:RoomDatabase(){
    abstract fun profiles():Profiles
    companion object {
        @Volatile private var instance:CatalogDb?=null
        fun open(context:Context):CatalogDb=instance?:synchronized(this){
            instance?:Room.databaseBuilder(context.applicationContext,CatalogDb::class.java,"native-artists.db").build().also{instance=it}
        }
    }
}

private val Context.options by preferencesDataStore("native_playback")
object PlaybackOptions {
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.IO.limitedParallelism(1))
    private val enabled=booleanPreferencesKey("fade")
    private val length=intPreferencesKey("duration")
    @JvmStatic fun save(context:Context,fade:Boolean,ms:Int){
        val app=context.applicationContext
        scope.launch { runCatching {app.options.edit{it[enabled]=fade;it[length]=ms}}.onFailure{android.util.Log.w("PlaybackOptions","Settings unavailable",it)}; Unit }
    }
    @JvmStatic fun load(service:PlaybackService){
        scope.launch {
            val options=runCatching{service.applicationContext.options.data.first()}.getOrNull()?:return@launch
            service.h.post {
                if(!service.destroyed&&!service.settingsReceived){
                    service.crossfadeEnabled=options[enabled]?:true
                    service.crossfadeMs=options[length]?:5000
                }
            }
        }
    }
}
