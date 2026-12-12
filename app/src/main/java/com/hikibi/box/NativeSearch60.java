package com.hikibi.box;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;

/** First native screen; search uses the same catalog engine without WebView. */
final class NativeSearch60 extends LinearLayout {
 private final MainActivity host;
 private final EditText query;
 private final TextView status;
 private final LinearLayout results;
 private final int fg, bg, soft, muted;
 private int request=0;
 private boolean disposed=false;
 NativeSearch60(MainActivity activity, boolean light) {
  super(activity);host=activity;
  fg=light?Color.rgb(20,20,20):Color.WHITE;
  bg=light?Color.WHITE:Color.BLACK;
  soft=light?Color.rgb(238,238,238):Color.rgb(28,28,28);
  muted=light?Color.rgb(85,85,85):Color.rgb(175,175,175);
  setOrientation(VERTICAL);setBackgroundColor(bg);setClickable(true);setPadding(dp(16),dp(12),dp(16),dp(12));
  LinearLayout bar=new LinearLayout(host);bar.setGravity(Gravity.CENTER_VERTICAL);
  TextView back=text("‹",32,fg);back.setGravity(Gravity.CENTER);back.setContentDescription("Volver");bar.addView(back,new LayoutParams(dp(48),dp(48)));back.setOnClickListener(v->host.closeNativeSearch60());
  TextView title=text("Buscar",26,fg);title.setTypeface(null,Typeface.BOLD);bar.addView(title,new LayoutParams(0,dp(48),1));addView(bar);
  LinearLayout input=new LinearLayout(host);input.setGravity(Gravity.CENTER_VERTICAL);input.setBackground(round(soft,18));
  query=new EditText(host);query.setSingleLine(true);query.setTextColor(fg);query.setHintTextColor(muted);query.setHint("Canciones y artistas");query.setTextSize(16);query.setPadding(dp(14),0,dp(8),0);query.setBackgroundColor(Color.TRANSPARENT);query.setImeOptions(EditorInfo.IME_ACTION_SEARCH);input.addView(query,new LayoutParams(0,dp(52),1));
  TextView go=text("Buscar",15,fg);go.setGravity(Gravity.CENTER);go.setContentDescription("Buscar canciones");input.addView(go,new LayoutParams(dp(82),dp(52)));go.setOnClickListener(v->search());query.setOnEditorActionListener((v,id,event)->{if(id==EditorInfo.IME_ACTION_SEARCH){search();return true;}return false;});addView(input,new LayoutParams(-1,dp(52)));
  status=text("Encuentra tu música",13,muted);status.setPadding(dp(4),dp(14),dp(4),dp(10));addView(status);
  ScrollView scroll=new ScrollView(host);scroll.setFillViewport(true);results=new LinearLayout(host);results.setOrientation(VERTICAL);scroll.addView(results);addView(scroll,new LayoutParams(-1,0,1));
  setFocusableInTouchMode(true);requestFocus();
 }
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private TextView text(String value,int size,int color){TextView t=new TextView(host);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);return t;}
 private GradientDrawable round(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
 private void hideKeyboard(){InputMethodManager keyboard=(InputMethodManager)host.getSystemService(Context.INPUT_METHOD_SERVICE);if(keyboard!=null)keyboard.hideSoftInputFromWindow(query.getWindowToken(),0);}
 void dispose(){disposed=true;request++;hideKeyboard();}
 private void search(){
  String q=query.getText().toString().trim();if(q.isEmpty())return;hideKeyboard();int id=++request;results.removeAllViews();status.setText("Buscando canciones…");
  host.h.postDelayed(()->{if(!disposed&&id==request){request++;status.setText("El catálogo no respondió. Intenta nuevamente.");}},45000);
  host.searchIo.execute(()->{try{JSONArray items=host.engine.search(q);host.h.post(()->{if(!disposed&&id==request){request++;showResults(items);}});}catch(Exception e){host.h.post(()->{if(!disposed&&id==request){request++;status.setText("No se pudo buscar. Intenta nuevamente.");}});}});
 }
 private void showResults(JSONArray items){
  results.removeAllViews();status.setText(items.length()==0?"No se encontraron canciones":items.length()+" canciones");
  for(int i=0;i<items.length();i++){
   JSONObject item=items.optJSONObject(i);if(item==null)continue;final int selected=i;
   LinearLayout row=new LinearLayout(host);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(8),dp(8),dp(8),dp(8));
   TextView icon=text("♪",26,fg);icon.setGravity(Gravity.CENTER);icon.setBackground(round(soft,10));row.addView(icon,new LayoutParams(dp(48),dp(48)));
   LinearLayout labels=new LinearLayout(host);labels.setOrientation(VERTICAL);labels.setPadding(dp(12),0,dp(8),0);
   TextView title=text(item.optString("title","Canción"),16,fg);title.setSingleLine(true);title.setEllipsize(android.text.TextUtils.TruncateAt.END);labels.addView(title);
   TextView artist=text(item.optString("artist",""),13,muted);artist.setSingleLine(true);artist.setEllipsize(android.text.TextUtils.TruncateAt.END);labels.addView(artist);row.addView(labels,new LayoutParams(0,-2,1));
   TextView play=text("▶",19,fg);play.setGravity(Gravity.CENTER);row.addView(play,new LayoutParams(dp(38),dp(48)));row.setContentDescription("Reproducir "+item.optString("title"));
   row.setOnClickListener(v->{if(disposed)return;String json=items.toString();host.closeNativeSearch60();host.web.evaluateJavascript("window.hbNativePick60(JSON.parse("+JSONObject.quote(json)+"),"+selected+")",null);});results.addView(row,new LayoutParams(-1,-2));
  }
 }
}
