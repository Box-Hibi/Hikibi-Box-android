package com.hikibi.box;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

// Shared PCM16 path. Track gain follows loud passages slowly, with faster attack.
final class NovaLevel {
 volatile boolean normalize,limit;
 private final float[] peaks=new float[52];private volatile int cursor;
 float[] wave(){float[] out=new float[52];int start=cursor;for(int i=0;i<52;i++)out[i]=peaks[(start+i)%52];return out;}
 private float gain=1f;
 private int rate=44100,channels=2;
 private ByteBuffer local;
 void format(int hz,int count){rate=hz;channels=count;gain=1f;}
 ByteBuffer localCopy(ByteBuffer data){
  if(!normalize&&!limit){data.order(ByteOrder.nativeOrder());int peak=0;for(int i=data.position();i+1<data.limit();i+=64)peak=Math.max(peak,Math.abs((int)data.getShort(i)));peaks[cursor]=peak/32768f;cursor=(cursor+1)%52;return data;}
  if(local==null||local.capacity()<data.remaining())local=ByteBuffer.allocateDirect(data.remaining()).order(ByteOrder.nativeOrder());
  local.clear();process(data,local);local.flip();return local;
 }
 void process(ByteBuffer src,ByteBuffer dst){
  if(!src.hasRemaining())return;
  if(!normalize&&!limit){src.order(ByteOrder.nativeOrder());int peak=0;for(int i=src.position();i+1<src.limit();i+=64)peak=Math.max(peak,Math.abs((int)src.getShort(i)));peaks[cursor]=peak/32768f;cursor=(cursor+1)%52;dst.put(src);return;}
  src.order(ByteOrder.nativeOrder());dst.order(ByteOrder.nativeOrder());
  int start=src.position(),n=src.remaining()/2;
  if(n==0){dst.put(src);return;}
  double sum=0;
  for(int i=0;i<n;i++){int x=src.getShort(start+i*2);sum+=(double)x*x;}
  double rms=Math.sqrt(sum/n);peaks[cursor]=(float)(rms/12500);cursor=(cursor+1)%52;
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
