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
 static boolean embed(MainActivity a,File f,JSONObject t){if(!f.getName().toLowerCase(Locale.ROOT).endsWith(".m4a"))return false;File tmp=new File(f.getParentFile(),f.getName()+".tagtmp");try(RandomAccessFile in=new RandomAccessFile(f,"r")){long moov=-1,moovSize=0;while(in.getFilePointer()+8<=in.length()){long pos=in.getFilePointer(),size=Integer.toUnsignedLong(in.readInt());byte[] type=new byte[4];in.readFully(type);String kind=new String(type,StandardCharsets.ISO_8859_1);if(size==1){size=in.readLong();}else if(size==0){size=in.length()-pos;}if(size<8||size>in.length()-pos)throw new IOException("MP4 size");if(kind.equals("moov")){if(moov!=-1||size>16000000||size<8)throw new IOException("MP4 moov");moov=pos;moovSize=size;}in.seek(pos+size);}if(moov<0)return false;in.seek(moov);if(in.readInt()!=moovSize)return false;in.skipBytes(4);byte[] raw=new byte[(int)moovSize-8];in.readFully(raw);
 String image=OfflineCover.read(a,t.getString("url"));byte[] cover=image.isEmpty()?new byte[0]:atom("covr",data(13,android.util.Base64.decode(image.substring(image.indexOf(',')+1),android.util.Base64.DEFAULT)));
 byte[] ilst=atom("ilst",join(tag("©nam",t.optString("title")),tag("©ART",t.optString("artist")),tag("©alb",t.optString("album")),cover));
 byte[] handler=atom("hdlr",join(new byte[8],"mdir".getBytes(StandardCharsets.ISO_8859_1),"appl".getBytes(StandardCharsets.ISO_8859_1),new byte[9]));
 byte[] updated=atom("moov",join(childrenWithout(raw,"udta"),atom("udta",atom("meta",join(new byte[4],handler,ilst)))));
 in.seek(0);try(OutputStream out=new BufferedOutputStream(new FileOutputStream(tmp))){byte[] buf=new byte[65536];long pos=0;while(pos<in.length()){if(pos==moov){out.write(ByteBuffer.allocate(8).putInt((int)moovSize).put("free".getBytes(StandardCharsets.ISO_8859_1)).array());in.seek(pos+8);pos+=8;}int n=in.read(buf,0,(int)Math.min(buf.length,pos<moov?moov-pos:in.length()-pos));if(n<=0)break;out.write(buf,0,n);pos+=n;}out.write(updated);}if(!tmp.renameTo(f))throw new IOException("Tag replacement failed");return true;
 }catch(Exception e){android.util.Log.w("HiKibiTags","Original audio preserved",e);return false;}finally{tmp.delete();}}
}