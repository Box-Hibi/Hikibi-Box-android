package com.hikibi.box;
import java.nio.*;
public class NovaLevelTest {
 static int amplitude(NovaLevel l,int n){
  ByteBuffer b=ByteBuffer.allocateDirect(8192).order(ByteOrder.nativeOrder());
  for(int i=0;i<4096;i++)b.putShort((short)(i%2==0?n:-n));
  b.flip();ByteBuffer o=ByteBuffer.allocateDirect(8192).order(ByteOrder.nativeOrder());l.process(b,o);
  if(b.remaining()!=0||o.position()!=8192)throw new AssertionError();
  return o.getShort(8188);
 }
 public static void main(String[] args){
 NovaLevel l=new NovaLevel();
 ByteBuffer empty=ByteBuffer.allocateDirect(0);l.process(empty,empty);l.limit=true;l.process(empty,empty);l.limit=false;
 if(amplitude(l,22001)!=22001)throw new AssertionError("bypass");
 l.limit=true;if(amplitude(l,32767)>=32000)throw new AssertionError("peak");
 l.normalize=true;for(int i=0;i<60;i++)amplitude(l,20000);
 int v=amplitude(l,20000);if(v<6320||v>6480)throw new AssertionError("gain "+v);
 if(amplitude(l,0)!=0)throw new AssertionError("silence");
 NovaLevel f=new NovaLevel();f.format(44100,2);f.mono=true;
 if(amplitude(f,12345)!=0)throw new AssertionError("mono");
 f.mono=false;f.mixer=true;f.balance=1;if(amplitude(f,1500)!=0)throw new AssertionError("pan");
 f.mixer=false;f.room=true;f.orbit=true;for(int i=0;i<12;i++)amplitude(f,2000);
 if(amplitude(f,0)==0)throw new AssertionError("room");
 System.out.println("PCM16 bypass, soft limit, gain and silence OK");
 }
}
