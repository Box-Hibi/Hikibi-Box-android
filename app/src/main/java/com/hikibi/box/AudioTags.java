package com.hikibi.box;
import java.io.*;
import java.nio.*;
import java.nio.charset.*;
import java.util.*;
import org.json.JSONObject;
final class AudioTags {
 static byte[] join(byte[]... parts)throws IOException{ByteArrayOutputStream b=new ByteArrayOutputStream();for(byte[] p:parts)b.write(p);return b.toByteArray();}
 static byte[] atom(String name,byte[] data)throws IOException{ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream d=new DataOutputStream(b);d.writeInt(data.length+8);d.write(name.getBytes(StandardCharsets.ISO_8859_1));d.write(data);return b.toByteArray();}
 static byte[] data(int type,byte[] value)throws IOException{return atom("data",join(ByteBuffer.allocate(8).putInt(type).putInt(0).array(),value));}
 static byte[] tag(String name,String v)throws IOException{return v.isEmpty()?new byte[0]:atom(name,data(1,v.getBytes(StandardCharsets.UTF_8)));}
 static byte[] childrenWithout(byte[] raw,String excluded)throws IOException{ByteArrayOutputStream out=new ByteArrayOutputStream();int i=0;while(i+8<=raw.length){long size=Integer.toUnsignedLong(ByteBuffer.wrap(raw,i,4).getInt());if(size<8||size>raw.length-i)throw new IOException("MP4 atom");int n=(int)size;String type=new String(raw,i+4,4,StandardCharsets.ISO_8859_1);if(!type.equals(excluded))out.write(raw,i,n);i+=n;}if(i!=raw.length)throw new IOException("MP4 children");return out.toByteArray();}
 // Preserve original audio; metadata and cover remain in the offline index.
 static boolean embed(MainActivity a,File f,JSONObject t){return false;}
 // Earlier versions moved moov to EOF and retained the original as a free atom.
 // Restore that original atom in a private copy, leaving the user's download untouched.
 static File playbackCopy(File source,File cache)throws IOException{
 if(!source.getName().toLowerCase(Locale.ROOT).endsWith(".m4a"))return source;
 long old=-1,oldSize=0,last=-1;String lastKind="";
 try(RandomAccessFile in=new RandomAccessFile(source,"r")){
 while(in.getFilePointer()+8<=in.length()){
 long pos=in.getFilePointer(),size=Integer.toUnsignedLong(in.readInt());byte[] type=new byte[4];in.readFully(type);String kind=new String(type,StandardCharsets.ISO_8859_1);
 if(size==1)size=in.readLong();if(size<8||size>in.length()-pos)return source;
 if(kind.equals("free")&&size>16&&size<16000000&&old<0){long childSize=Integer.toUnsignedLong(in.readInt());in.readFully(type);String child=new String(type,StandardCharsets.ISO_8859_1);if(childSize>=8&&childSize<=size-8&&(child.equals("mvhd")||child.equals("trak")||child.equals("udta"))){old=pos;oldSize=size;}}
 last=pos;lastKind=kind;in.seek(pos+size);
 }
 if(old<0||!lastKind.equals("moov")||last<=old+oldSize||in.getFilePointer()!=in.length())return source;
 File dir=new File(cache,"local-playback");if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("No se pudo preparar audio");
 File dest=new File(dir,source.getName()+"."+source.length()+"."+source.lastModified()+".m4a");if(dest.isFile()&&dest.length()==last)return dest;
 File tmp=File.createTempFile("repair-",".tmp",dir);
 try{in.seek(0);try(RandomAccessFile out=new RandomAccessFile(tmp,"rw")){byte[] buf=new byte[65536];long left=last;while(left>0){int n=in.read(buf,0,(int)Math.min(left,buf.length));if(n<0)throw new EOFException();out.write(buf,0,n);left-=n;}out.seek(old+4);out.writeBytes("moov");}if(!tmp.renameTo(dest))throw new IOException("No se pudo preparar copia local");return dest;}finally{tmp.delete();}
 }
 }
}
