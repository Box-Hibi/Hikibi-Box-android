package com.hikibi.box;

import java.util.concurrent.TimeUnit;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.json.JSONArray;
import org.json.JSONObject;

/** Optional display metadata. No playback URLs or user library data are sent. */
final class ArtistCatalog12 {
    private final OkHttpClient client;
    private static final String API = "https://api.deezer.com/";

    ArtistCatalog12(OkHttpClient http) {
        client = http.newBuilder().callTimeout(6, TimeUnit.SECONDS).build();
    }

    private JSONArray read(HttpUrl url) throws Exception {
        try (Response response = client.newCall(new Request.Builder().url(url).build()).execute()) {
            if (!response.isSuccessful() || response.body() == null) return new JSONArray();
            if (response.body().source().request(1_048_577)) return new JSONArray();
            return new JSONObject(response.body().string()).optJSONArray("data");
        }
    }

    JSONObject lookup(String name) {
        JSONObject profile = new JSONObject();
        if (name == null || name.trim().isEmpty() || name.length() > 160) return profile;
        long id = 0;
        try {
            JSONArray artists = read(HttpUrl.get(API+"search/artist").newBuilder()
                .addQueryParameter("q",name).addQueryParameter("limit","6").build());
            for (int i=0; artists!=null && i<artists.length(); i++) {
                JSONObject item = artists.optJSONObject(i);
                if (item!=null && item.optString("name").trim().equalsIgnoreCase(name.trim())) {
                    id = item.optLong("id");
                    break;
                }
            }
        } catch (Exception ignored) { return profile; }
        if (id<=0) return profile;
        try {
            JSONArray albums = read(HttpUrl.get(API+"artist/"+id+"/albums?limit=48"));
            JSONArray releases = new JSONArray();
            for (int i=0; albums!=null && i<albums.length(); i++) {
                JSONObject item = albums.optJSONObject(i);
                if (item==null || item.optString("title").trim().isEmpty()) continue;
                releases.put(new JSONObject().put("title",item.optString("title"))
                    .put("date",item.optString("release_date")).put("kind",item.optString("record_type"))
                    .put("image",item.optString("cover_medium")));
            }
            profile.put("releases",releases);
        } catch (Exception ignored) { /* Related artists can still be available. */ }
        try {
            JSONArray related = read(HttpUrl.get(API+"artist/"+id+"/related?limit=10"));
            JSONArray people = new JSONArray();
            for (int i=0; related!=null && i<related.length(); i++) {
                JSONObject item = related.optJSONObject(i);
                if (item==null || item.optString("name").trim().isEmpty()) continue;
                people.put(new JSONObject().put("title",item.optString("name"))
                    .put("image",item.optString("picture_medium")));
            }
            profile.put("related",people);
        } catch (Exception ignored) { /* Discography is independent of related artists. */ }
        return profile;
    }
}
