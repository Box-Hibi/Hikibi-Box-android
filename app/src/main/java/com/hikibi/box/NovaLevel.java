package com.hikibi.box;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

// Shared PCM16 path. Track gain follows loud passages slowly, with faster attack.
final class NovaLevel {
 private final float[] bands10=new float[16];
 volatile boolean spectrumOn; private long next10;
 float[] spectrum(){synchronized(bands10){return bands10.clone();}}
 void analyze(ByteBuffer input){
  long now=System.nanoTime();
  if(now<next10||channels<1||rate<1)return;
  int n=Math.min(1024,input.remaining()/(2*channels));
  if(n<128)return;
  next10=now+48000000L;
  input.order(ByteOrder.nativeOrder());
  synchronized(bands10){
   for(int i=0;i<16;i++){
    double f=80*Math.pow(Math.min(12000,rate*.45)/80,i/15.0);
    double c=2*Math.cos(2*Math.PI*f/rate),a=0,b=0;
    for(int k=0;k<n;k++){
     double t=input.getShort(input.position()+k*channels*2)/32768.0+c*a-b;
     b=a;a=t;
    }
    double power=Math.max(0,a*a+b*b-c*a*b);
    bands10[i]=Math.max(bands10[i]*.7f,(float)Math.min(1,Math.log1p(90*Math.sqrt(power)/n)/3));
   }
  }
 }
 volatile boolean normalize,limit;
 private final float[] peaks=new float[52];private volatile int cursor;
 float[] wave(){float[] out=new float[52];int start=cursor;for(int i=0;i<52;i++)out[i]=peaks[(start+i)%52];return out;}
 volatile boolean mono,room,orbit,mixer;
 volatile float mix=.35f,size=.55f,damp=.3f,width=1f,balance=0,depth=.65f,period=8f,trim=1f;
 private float[] echo;
 private int cursor7;
 private float phase,lowL,lowR;
 boolean studio(){return room||mono||orbit||mixer||trim!=1f;}
 private float gain=1f;
 private int rate=44100,channels=2;
 private ByteBuffer local;
 void format(int hz,int count){rate=hz;channels=count;gain=1f;echo=null;cursor7=0;lowL=lowR=0;}
 ByteBuffer localCopy(ByteBuffer data){
  if(spectrumOn)analyze(data);
  if(!normalize&&!limit&&!studio()){data.order(ByteOrder.nativeOrder());int peak=0;for(int i=data.position();i+1<data.limit();i+=64)peak=Math.max(peak,Math.abs((int)data.getShort(i)));peaks[cursor]=peak/32768f;cursor=(cursor+1)%52;return data;}
  if(local==null||local.capacity()<data.remaining())local=ByteBuffer.allocateDirect(data.remaining()).order(ByteOrder.nativeOrder());
  local.clear();process(data,local);local.flip();return local;
 }
 void process(ByteBuffer src,ByteBuffer dst){
  if(!src.hasRemaining())return;
  if(spectrumOn)analyze(src);
  if(!normalize&&!limit&&!studio()){src.order(ByteOrder.nativeOrder());int peak=0;for(int i=src.position();i+1<src.limit();i+=64)peak=Math.max(peak,Math.abs((int)src.getShort(i)));peaks[cursor]=peak/32768f;cursor=(cursor+1)%52;dst.put(src);return;}
  src.order(ByteOrder.nativeOrder());dst.order(ByteOrder.nativeOrder());
  int start=src.position(),n=src.remaining()/2;
  if(n==0){dst.put(src);return;}
  double sum=0;
  for(int i=0;i<n;i++){int x=src.getShort(start+i*2);sum+=(double)x*x;}
  double rms=Math.sqrt(sum/n);peaks[cursor]=(float)(rms/12500);cursor=(cursor+1)%52;
  float target=normalize?(rms<160?gain:(float)Math.max(.32,Math.min(1.45,4100/rms))):1f;
  float end=gain+(target-gain)*Math.min(1f,n/(float)(rate*channels)/(target<gain?.09f:1.6f));
  float step=(end-gain)/n;
  boolean fx=studio()&&channels==2;
  boolean reverb=room&&fx;
  if(reverb&&echo==null)echo=new float[Math.max(16,rate/2*2)];
  if(!reverb&&echo!=null){echo=null;cursor7=0;lowL=lowR=0;}
  int delay=Math.max(2,(int)(rate*(.026f+size*.119f))*2);
  float delta=6.2831853f/(Math.max(1,rate)*Math.max(1,period));
  float pan=0;
  for(int i=0;i<n;){
   float g=(gain+i*step)*trim;
   float left=src.getShort()*g;
   if(!fx||i+1>=n){write(dst,left);i++;continue;}
   float right=src.getShort()*g;
   float center=(left+right)*.5f;
   float side=mono?0f:(left-right)*.5f*(mixer?width:1f);
   left=center+side;right=center-side;
   if(reverb){
    int read=(cursor7-delay+echo.length)%echo.length;
    int other=(cursor7-delay*3/4/2*2+echo.length)%echo.length;
    float smooth=1f-damp*.88f;
    lowL+=(echo[read]-lowL)*smooth;lowR+=(echo[other+1]-lowR)*smooth;
    echo[cursor7]=left+lowR*(.25f+.47f*size);
    echo[cursor7+1]=right+lowL*(.25f+.47f*size);
    cursor7=(cursor7+2)%echo.length;
    left=left*(1-.5f*mix)+lowL*mix*.5f;
    right=right*(1-.5f*mix)+lowR*mix*.5f;
   }
   if(orbit){if((i&31)==0)pan=(float)Math.sin(phase)*depth;phase+=delta;if(phase>=6.2831853f)phase-=6.2831853f;}
   float shift=Math.max(-1,Math.min(1,pan+(mixer?balance:0)));
   write(dst,left*(1-Math.max(0,shift)));write(dst,right*(1+Math.min(0,shift)));
   i+=2;
  }
  gain=end;if(src.hasRemaining())dst.put(src);
 }
 private void write(ByteBuffer dst,float x){
  if(limit&&Math.abs(x)>26500){float over=Math.abs(x)-26500;x=Math.copySign(26500+5500*over/(5500+over),x);}
  dst.putShort((short)Math.max(-32768,Math.min(32767,Math.round(x))));
 }
}
