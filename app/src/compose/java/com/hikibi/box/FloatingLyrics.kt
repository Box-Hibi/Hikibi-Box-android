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

internal class FloatingLyrics(private val host:Activity, private val toggle:()->Unit) {
    private val prefs=host.getSharedPreferences("flow-overlay",0)
    private val wm=host.getSystemService(WindowManager::class.java)
    private fun dp(n:Int)=(host.resources.displayMetrics.density*n).roundToInt()
    private val box=LinearLayout(host).apply{gravity=Gravity.CENTER_VERTICAL;setPadding(dp(8),dp(4),dp(4),dp(4))}
    private val disc=ImageView(host).apply{scaleType=ImageView.ScaleType.CENTER_CROP;clipToOutline=true;outlineProvider=object:ViewOutlineProvider(){override fun getOutline(v:View,o:Outline){o.setOval(0,0,v.width,v.height)}}}
    private fun label(size:Int)=TextView(host).apply{setTextColor(Color.BLACK);textSize=size.toFloat();maxLines=1;ellipsize=android.text.TextUtils.TruncateAt.END;gravity=Gravity.CENTER_VERTICAL}
    private val now=label(14).apply{setTypeface(null,Typeface.BOLD)}
    private val next=label(11).apply{alpha=.65f}
    private val key=label(17).apply{gravity=Gravity.CENTER;contentDescription="Pausar o continuar";setOnClickListener{toggle()}}
    private val words=LinearLayout(host).apply{orientation=LinearLayout.VERTICAL;addView(now);addView(next)}
    private val p=WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT).apply{
        gravity=Gravity.TOP or Gravity.LEFT;x=prefs.getInt("x",dp(12));y=prefs.getInt("y",dp(190))
    }
    var dismissed=false
    private var small=false
    private var shown=false
    val visible get()=shown
    private var lastArt:Bitmap?=null
    private val close=label(19).apply{gravity=Gravity.CENTER;text="×";contentDescription="Cerrar letras";setOnClickListener{dismissed=true;hide()};setOnLongClickListener{prefs.edit().putBoolean("enabled",false).apply();hide();true}}
    init{
        box.background=GradientDrawable().apply{cornerRadius=dp(32).toFloat();setColor(0xFFE8FF3C.toInt())}
        box.addView(words,dp(174),-2);box.addView(key,dp(40),dp(48));box.addView(close,dp(34),dp(48));box.addView(disc,dp(46),dp(46))
        var sx=0f;var sy=0f;var ox=0;var oy=0;var moved=false
        box.setOnTouchListener{_,e->
            when(e.actionMasked){
                MotionEvent.ACTION_DOWN->{sx=e.rawX;sy=e.rawY;ox=p.x;oy=p.y;moved=false}
                MotionEvent.ACTION_MOVE->{val dx=e.rawX-sx;val dy=e.rawY-sy
                    if(abs(dx)+abs(dy)>dp(6))moved=true
                    if(moved){p.x=ox+dx.toInt();p.y=oy+dy.toInt();layout()}
                }
                MotionEvent.ACTION_UP->{
                    if(!moved){small=!small;listOf(words,key,close).forEach{it.visibility=if(small)View.GONE else View.VISIBLE};layout()}
                    prefs.edit().putInt("x",p.x).putInt("y",p.y).apply()
                }
            };true
        }
    }
    private fun layout(){
        val m=host.resources.displayMetrics
        p.width=min(dp(if(small)58 else 306),m.widthPixels)
        p.x=p.x.coerceIn(0,max(0,m.widthPixels-p.width));p.y=p.y.coerceIn(0,max(0,m.heightPixels-dp(88)))
        if(shown)runCatching{wm.updateViewLayout(box,p)}
    }
    fun hide(){if(shown)runCatching{wm.removeViewImmediate(box)};shown=false;disc.setImageDrawable(null);lastArt=null}
    fun show(a:String,b:String,playing:Boolean,art:Bitmap?){
        if(dismissed||!prefs.getBoolean("enabled",false)||!Settings.canDrawOverlays(host)||host.getSystemService(android.app.KeyguardManager::class.java).isKeyguardLocked){hide();return}
        if(!shown){layout();shown=runCatching{wm.addView(box,p)}.isSuccess}
        if(!shown)return
        if(now.text!=a)now.text=a
        if(next.text!=b)next.text=b
        val icon=if(playing)"Ⅱ" else "▶"
        if(key.text!=icon)key.text=icon
        if(lastArt!==art||disc.drawable==null){
            lastArt=art
            if(art!=null)disc.setImageBitmap(art) else disc.setImageResource(R.drawable.icon84_classic_dark)
        }
    }
}
