package com.hikibi.box;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

// Shared PCM16 path. Track gain follows loud passages slowly, with faster attack.
final class NovaLevel {
 volatile boolean normalize,limit;
 private float gain=1f;
 private int rate=44100,channels=2;
 private ByteBuffer local;
 void format(int hz,int count){rate=hz;channels=count;gain=1f;}
 ByteBuffer localCopy(ByteBuffer data){
  if(!normalize&&!limit)return data;
  if(local==null||local.capacity()<data.remaining())local=ByteBuffer.allocateDirect(data.remaining()).order(ByteOrder.nativeOrder());
  local.clear();process(data,local);local.flip();return local;
 }
 void process(ByteBuffer src,ByteBuffer dst){
  if(!normalize&&!limit){dst.put(src);return;}
  src.order(ByteOrder.nativeOrder());dst.order(ByteOrder.nativeOrder());
  int start=src.position(),n=src.remaining()/2;
  if(n==0){dst.put(src);return;}
  double sum=0;
  for(int i=0;i<n;i++){int x=src.getShort(start+i*2);sum+=(double)x*x;}
  double rms=Math.sqrt(sum/n);
  float target=normalize?(rms<160?gain:(float)Math.max(.32,Math.min(1.45,4100/rms))):1f;
  float end=gain+(target-gain)*Math.min(1f,n/(float)(rate*channels)/(target<gain?.09f:1.6f));
  float step=(end-gain)/n;
  for(int i=0;i<n;i++){
   float x=src.getShort()*(gain+i*step);
   if(limit&&Math.abs(x)>26500){float over=Math.abs(x)-26500;x=Math.copySign(26500+5500*over/(5500+over),x);}
   dst.putShort((short)Math.max(-32768,Math.min(32767,Math.round(x))));
  }
  gain=end;if(src.hasRemaining())dst.put(src);
 }
}
