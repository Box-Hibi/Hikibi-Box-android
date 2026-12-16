package com.hikibi.box

import android.app.Activity
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.provider.Settings
import android.view.*
import android.widget.*
import kotlin.math.*

internal class FloatingLyrics(private val host:Activity, private val control:(String)->Unit) {
    private val prefs=host.getSharedPreferences("flow-overlay",0)
    private val wm=host.getSystemService(WindowManager::class.java)
    private fun dp(n:Int)=(host.resources.displayMetrics.density*n).roundToInt()
    private val box=LinearLayout(host).apply{gravity=Gravity.CENTER_VERTICAL;setPadding(dp(15),dp(6),dp(5),dp(6))}
    private val disc=ImageView(host).apply{scaleType=ImageView.ScaleType.CENTER_CROP;clipToOutline=true;outlineProvider=object:ViewOutlineProvider(){override fun getOutline(v:View,o:Outline){o.setOval(0,0,v.width,v.height)}}}
    private fun label(size:Int)=TextView(host).apply{setTextColor(Color.WHITE);textSize=size.toFloat();maxLines=1;ellipsize=android.text.TextUtils.TruncateAt.END;gravity=Gravity.CENTER_VERTICAL}
    private val now=label(15).apply{typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL);letterSpacing=-.015f;maxLines=2}
    private val next=label(12).apply{alpha=.57f}
    private fun button10()=ImageButton(host).apply{
        background=null;scaleType=ImageView.ScaleType.FIT_CENTER;setPadding(dp(10),dp(10),dp(10),dp(10));setColorFilter(Color.WHITE)
    }
    private val key=button10().apply{contentDescription="Pausar o continuar";setOnClickListener{control("play")}}
    private val words=LinearLayout(host).apply{orientation=LinearLayout.VERTICAL;addView(now);addView(next)}
    private val p=WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT).apply{
        gravity=Gravity.TOP or Gravity.LEFT;x=prefs.getInt("x",dp(12));y=prefs.getInt("y",dp(190))
    }
    var dismissed=false
    private var small=true
    private var shown=false
    val visible get()=shown
    private var lastArt:Bitmap?=null
    private val close=label(19).apply{gravity=Gravity.CENTER;text="×";contentDescription="Cerrar letras";setOnClickListener{dismissed=true;hide()};setOnLongClickListener{prefs.edit().putBoolean("enabled",false).apply();hide();true}}
    private val bar=LinearLayout(host).apply{gravity=Gravity.CENTER}
    private var waiting=false
    private val single=Runnable{
        waiting=false
        small=!small;controls(!small);layout()
    }
    private fun tap(){
        if(waiting){
            box.removeCallbacks(single);waiting=false
            small=false;controls(false);layout()
        }else{
            waiting=true;box.postDelayed(single,ViewConfiguration.getDoubleTapTimeout().toLong())
        }
    }
    private fun controls(on:Boolean){
        bar.visibility=if(on)View.VISIBLE else View.GONE
        words.visibility=if(on||small)View.GONE else View.VISIBLE
        
    }
    private fun glide(view:TextView,value:String,opacity:Float){
        if(view.text==value)return
        view.animate().cancel()
        view.text=value
        view.translationY=dp(13).toFloat();view.alpha=0f
        view.animate().translationY(0f).alpha(opacity).setDuration(330).setInterpolator(android.view.animation.DecelerateInterpolator()).start()
    }
    init{
        box.background=GradientDrawable().apply{cornerRadius=dp(32).toFloat();setColor(0xEF17171E.toInt());setStroke(dp(1),0x55FFFFFF)}
        words.visibility=View.GONE;box.addView(words,LinearLayout.LayoutParams(0,-2,1f))
        for((action,glyph) in listOf("prev" to "◀","play" to "▶","next" to "▶|")){
            val btn=if(action=="play")key else button10().apply{
                setImageResource(if(action=="prev")R.drawable.c2_classic_prev else R.drawable.c2_classic_next)
                contentDescription=if(action=="prev")"Anterior" else "Siguiente"
                setOnClickListener{control(action)}
            }
            bar.addView(btn,dp(48),dp(46))
        }
        bar.addView(close,dp(44),dp(46));bar.visibility=View.GONE
        box.addView(bar,LinearLayout.LayoutParams(0,-2,1f))
        box.addView(disc,dp(46),dp(46))
        var sx=0f;var sy=0f;var ox=0;var oy=0;var moved=false
        box.setOnTouchListener{_,e->
            when(e.actionMasked){
                MotionEvent.ACTION_DOWN->{sx=e.rawX;sy=e.rawY;ox=p.x;oy=p.y;moved=false}
                MotionEvent.ACTION_MOVE->{val dx=e.rawX-sx;val dy=e.rawY-sy
                    if(abs(dx)+abs(dy)>dp(6))moved=true
                    if(moved){p.x=ox+dx.toInt();p.y=oy+dy.toInt();layout()}
                }
                MotionEvent.ACTION_UP->{
                    if(!moved){
                        tap()
                    }
                    prefs.edit().putInt("x",p.x).putInt("y",p.y).apply()
                }
            };true
        }
    }
    private fun layout(){
        val m=host.resources.displayMetrics
        p.width=min(dp(if(small)66 else if(bar.visibility==View.VISIBLE)260 else 318),m.widthPixels)
        p.x=p.x.coerceIn(0,max(0,m.widthPixels-p.width));p.y=p.y.coerceIn(0,max(0,m.heightPixels-dp(88)))
        if(shown)runCatching{wm.updateViewLayout(box,p)}
    }
    fun hide(){waiting=false;box.removeCallbacks(single);small=true;controls(false);if(shown)runCatching{wm.removeViewImmediate(box)};shown=false;disc.setImageDrawable(null);lastArt=null}
    fun show(a:String,b:String,playing:Boolean,art:Bitmap?){
        if(dismissed||!prefs.getBoolean("enabled",false)||!Settings.canDrawOverlays(host)||host.getSystemService(android.app.KeyguardManager::class.java).isKeyguardLocked){hide();return}
        if(!shown){layout();shown=runCatching{wm.addView(box,p)}.isSuccess}
        if(!shown)return
        glide(now,a,1f)
        glide(next,b,.57f)
        val icon=if(playing)R.drawable.c2_classic_pause else R.drawable.c2_classic_play
        if(key.tag!=icon){key.tag=icon;key.setImageResource(icon);key.contentDescription=if(playing)"Pausar" else "Reproducir"}
        if(lastArt!==art||disc.drawable==null){
            lastArt=art
            if(art!=null)disc.setImageBitmap(art) else disc.setImageResource(R.drawable.icon84_classic_dark)
        }
    }
}
