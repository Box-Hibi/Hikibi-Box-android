package com.hikibi.box;
import android.content.Context;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.DataSource;
import androidx.media3.datasource.cache.*;
import androidx.media3.database.StandaloneDatabaseProvider;
import java.io.File;
@UnstableApi final class AudioCache {
 private static SimpleCache cache;
 static synchronized DataSource.Factory factory(Context c,DataSource.Factory upstream){
  try {if(cache==null){long mb=c.getSharedPreferences("audio",0).getInt("cacheMb",512);cache=new SimpleCache(new File(c.getFilesDir(),"stream-cache"),new LeastRecentlyUsedCacheEvictor(mb*1024L*1024L),new StandaloneDatabaseProvider(c));}
  return new CacheDataSource.Factory().setCache(cache).setUpstreamDataSourceFactory(upstream).setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR);
  }catch(Exception e){android.util.Log.w("HiKibiCache","Cache unavailable",e);return upstream;}
 }
}
