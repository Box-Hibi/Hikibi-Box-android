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
 static void band(int target){
  NovaLevel level=new NovaLevel();level.format(44100,2);level.spectrumOn=true;
  double frequency=80*Math.pow(12000.0/80,target/15.0);
  ByteBuffer samples=ByteBuffer.allocateDirect(4096).order(ByteOrder.nativeOrder());
  for(int i=0;i<1024;i++){
   short value=(short)Math.round(11500*Math.sin(2*Math.PI*frequency*i/44100));
   samples.putShort(value).putShort(value);
  }
  samples.flip();
  ByteBuffer original=samples.duplicate();
  ByteBuffer output=ByteBuffer.allocateDirect(4096);
  level.process(samples,output);
  if(!original.equals(output.flip()))throw new AssertionError("Spectrum changed audio");
  float[] values=level.spectrum();int peak=0;
  for(int i=1;i<values.length;i++)if(values[i]>values[peak])peak=i;
  if(peak!=target||values[target]<.5f)throw new AssertionError("Frequency "+target+" read as "+peak);
  float[] wave=level.wave();
  if(wave[wave.length-1]<=.2f)throw new AssertionError("No peak for timeline");
 }
 public static void main(String[] args){
 band(3);band(13);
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
