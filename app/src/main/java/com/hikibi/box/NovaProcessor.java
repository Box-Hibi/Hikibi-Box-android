package com.hikibi.box;
import androidx.media3.common.C;
import androidx.media3.common.audio.BaseAudioProcessor;
import androidx.media3.common.util.UnstableApi;
import java.nio.ByteBuffer;
@UnstableApi final class NovaProcessor extends BaseAudioProcessor {
 final NovaLevel level;
 NovaProcessor(NovaLevel level){this.level=level;}
 @Override protected AudioFormat onConfigure(AudioFormat f){
  if(f.encoding!=C.ENCODING_PCM_16BIT)return AudioFormat.NOT_SET;
  level.format(f.sampleRate,f.channelCount);return f;
 }
 @Override public void queueInput(ByteBuffer input){
  // Media3 drains the pipeline with a shared empty buffer. Never copy it onto itself.
  if(!input.hasRemaining())return;
  ByteBuffer output=replaceOutputBuffer(input.remaining());level.process(input,output);output.flip();
 }
}
