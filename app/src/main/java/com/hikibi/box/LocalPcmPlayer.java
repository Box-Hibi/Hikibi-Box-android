package com.hikibi.box;

import android.media.*;
import android.os.Handler;
import android.os.Looper;
import java.nio.ByteBuffer;

/** Owns local decoding and output; no network, streaming cache, or audio effects. */
final class LocalPcmPlayer {
 interface Listener {void ready();void ended();void error(Exception e);}
 private final String path;
 private final Listener listener;
 private final Handler main=new Handler(Looper.getMainLooper());
 private final Object lock=new Object();
 private volatile boolean closed, playing, prepared;
 private volatile int duration, position;
 private volatile float volume=1f;
 private int pendingSeek=-1;
 private Thread worker;
 final NovaLevel level;
 LocalPcmPlayer(String path,NovaLevel level,Listener listener){this.level=level;this.path=path;this.listener=listener;}
 void prepare(){worker=new Thread(this::decode,"HiKibi-local-PCM");worker.start();}
 void start(){synchronized(lock){playing=true;lock.notifyAll();}}
 void pause(){synchronized(lock){playing=false;lock.notifyAll();}}
 void seek(int ms){synchronized(lock){pendingSeek=Math.max(0,Math.min(duration,ms));position=pendingSeek;lock.notifyAll();}}
 void volume(float v){volume=Math.max(0f,Math.min(1f,v));}
 boolean isPlaying(){return prepared&&playing&&!closed;}
 int duration(){return duration;}
 int position(){return position;}
 void release(){synchronized(lock){closed=true;playing=false;lock.notifyAll();}if(worker!=null)worker.interrupt();}
 private void post(Runnable r){main.post(()->{if(!closed)r.run();});}
 private static int channelMask(int channels){if(channels==1)return AudioFormat.CHANNEL_OUT_MONO;if(channels==2)return AudioFormat.CHANNEL_OUT_STEREO;if(channels==6)return AudioFormat.CHANNEL_OUT_5POINT1;if(channels==8)return AudioFormat.CHANNEL_OUT_7POINT1_SURROUND;throw new IllegalArgumentException("Canales de audio no compatibles: "+channels);}
 private void decode(){
 MediaExtractor extractor=null;MediaCodec codec=null;AudioTrack out=null;
 try{
 extractor=new MediaExtractor();extractor.setDataSource(path);MediaFormat format=null;
 for(int i=0;i<extractor.getTrackCount();i++){MediaFormat f=extractor.getTrackFormat(i);String mime=f.getString(MediaFormat.KEY_MIME);if(mime!=null&&mime.startsWith("audio/")){format=f;extractor.selectTrack(i);break;}}
 if(format==null)throw new IllegalArgumentException("Archivo sin pista de audio");
 if(format.containsKey(MediaFormat.KEY_DURATION))duration=(int)Math.min(Integer.MAX_VALUE,format.getLong(MediaFormat.KEY_DURATION)/1000L);
 format.setInteger(MediaFormat.KEY_PCM_ENCODING,AudioFormat.ENCODING_PCM_16BIT);
 codec=MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME));codec.configure(format,null,null,0);codec.start();
 prepared=true;post(listener::ready);
 MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
 boolean inputEnd=false,outputEnd=false,outputPlaying=false,logged=false;
 int held=-1,rate=0,frameBytes=0;long anchorUs=0,writtenFrames=0,headBase=0,seekUs=0;boolean anchorSet=false;float appliedVolume=-1;
 boolean pcm16=false;ByteBuffer pcm=null;
 while(!closed){
 int requested; synchronized(lock){requested=pendingSeek;pendingSeek=-1;}
 if(requested>=0){
 if(out!=null){out.pause();out.flush();outputPlaying=false;headBase=Integer.toUnsignedLong(out.getPlaybackHeadPosition());}
 codec.flush();extractor.seekTo(requested*1000L,MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
 held=-1;pcm=null;inputEnd=false;outputEnd=false;anchorSet=false;writtenFrames=0;seekUs=requested*1000L;position=requested;
 }
 if(out!=null){
 if(volume!=appliedVolume){out.setVolume(volume);appliedVolume=volume;}
 if(playing&&!outputPlaying){out.play();outputPlaying=true;}
 else if(!playing&&outputPlaying){out.pause();outputPlaying=false;}
 if(anchorSet&&rate>0){long frames=(Integer.toUnsignedLong(out.getPlaybackHeadPosition())-headBase)&0xffffffffL;frames=Math.min(frames,writtenFrames);position=(int)Math.min(duration>0?duration:Integer.MAX_VALUE,(anchorUs+frames*1000000L/rate)/1000L);}
 }
 if(!playing){synchronized(lock){if(!closed&&!playing&&pendingSeek<0)lock.wait(40);}continue;}
 if(held>=0&&pcm!=null&&pcm.hasRemaining()){
 int n=out.write(pcm,pcm.remaining(),AudioTrack.WRITE_NON_BLOCKING);
 if(n<0)throw new IllegalStateException("Error de salida PCM: "+n);
 if(n==0){Thread.sleep(8);continue;}
 writtenFrames+=n/frameBytes;
 if(!logged){logged=true;android.util.Log.i("HiKibiAudio","Local PCM frames submitted to AudioTrack");}
 continue;
 }
 if(held>=0){codec.releaseOutputBuffer(held,false);held=-1;pcm=null;}
 if(outputEnd){long played=out==null?writtenFrames:(Integer.toUnsignedLong(out.getPlaybackHeadPosition())-headBase)&0xffffffffL;if(played>=writtenFrames){playing=false;position=duration;post(listener::ended);synchronized(lock){while(!closed&&pendingSeek<0)lock.wait();}continue;}Thread.sleep(10);continue;}
 if(!inputEnd){int idx=codec.dequeueInputBuffer(0);if(idx>=0){ByteBuffer b=codec.getInputBuffer(idx);if(b==null)throw new IllegalStateException("Buffer de entrada no disponible");b.clear();int n=extractor.readSampleData(b,0);if(n<0){codec.queueInputBuffer(idx,0,0,0,MediaCodec.BUFFER_FLAG_END_OF_STREAM);inputEnd=true;}else{codec.queueInputBuffer(idx,0,n,extractor.getSampleTime(),0);extractor.advance();}}}
 int idx=codec.dequeueOutputBuffer(info,10000);
 if(idx==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){
 MediaFormat f=codec.getOutputFormat();int newRate=f.getInteger(MediaFormat.KEY_SAMPLE_RATE),channels=f.getInteger(MediaFormat.KEY_CHANNEL_COUNT),encoding=f.containsKey(MediaFormat.KEY_PCM_ENCODING)?f.getInteger(MediaFormat.KEY_PCM_ENCODING):AudioFormat.ENCODING_PCM_16BIT;
 if(encoding!=AudioFormat.ENCODING_PCM_16BIT&&encoding!=AudioFormat.ENCODING_PCM_FLOAT)throw new IllegalStateException("Formato PCM no compatible");
 int mask=channelMask(channels),min=AudioTrack.getMinBufferSize(newRate,mask,encoding);if(min<=0)throw new IllegalStateException("Salida de audio no compatible");
 if(out!=null){out.release();}
 pcm16=encoding==AudioFormat.ENCODING_PCM_16BIT;level.format(newRate,channels);rate=newRate;frameBytes=channels*(encoding==AudioFormat.ENCODING_PCM_FLOAT?4:2);
 out=new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()).setAudioFormat(new AudioFormat.Builder().setSampleRate(rate).setChannelMask(mask).setEncoding(encoding).build()).setBufferSizeInBytes(Math.max(min,rate*frameBytes/4)).setTransferMode(AudioTrack.MODE_STREAM).build();
 if(out.getState()!=AudioTrack.STATE_INITIALIZED)throw new IllegalStateException("No se pudo inicializar AudioTrack");
 headBase=Integer.toUnsignedLong(out.getPlaybackHeadPosition());writtenFrames=0;anchorSet=false;outputPlaying=false;appliedVolume=-1;continue;
 }
 if(idx<0)continue;
 outputEnd=(info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;
 if(info.size<=0||(info.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG)!=0){codec.releaseOutputBuffer(idx,false);continue;}
 if(out==null)throw new IllegalStateException("Salida PCM no inicializada");
 ByteBuffer data=codec.getOutputBuffer(idx);if(data==null){codec.releaseOutputBuffer(idx,false);continue;}
 data.position(info.offset);data.limit(info.offset+info.size);
 long pts=info.presentationTimeUs;
 if(pts<seekUs){long skipFrames=Math.min(info.size/frameBytes,((seekUs-pts)*rate+999999)/1000000L);data.position(data.position()+(int)(skipFrames*frameBytes));pts+=skipFrames*1000000L/rate;}
 if(!data.hasRemaining()){codec.releaseOutputBuffer(idx,false);continue;}
 if(!anchorSet){anchorUs=Math.max(0,pts);anchorSet=true;}
 held=idx;pcm=pcm16?level.localCopy(data):data;
 }
 }catch(InterruptedException e){if(!closed)post(()->listener.error(e));}
 catch(Exception e){if(!closed)post(()->listener.error(e));}
 finally{playing=false;if(out!=null){try{out.release();}catch(Exception ignored){}}if(codec!=null){try{codec.release();}catch(Exception ignored){}}if(extractor!=null){try{extractor.release();}catch(Exception ignored){}}}
 }
}
