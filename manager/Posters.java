package local.gtvpm.manager;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.util.LruCache;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;

final class Posters {
 static final ExecutorService pool=Executors.newFixedThreadPool(4);
 static final LruCache<String,Bitmap> cache=new LruCache<>(18);
 static byte[] read(InputStream in,int max)throws IOException{
  ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[16384];int n;
  while((n=in.read(b))>0){out.write(b,0,n);if(out.size()>max)throw new IOException("Too large");}
  return out.toByteArray();
 }
 static HttpURLConnection open(String url)throws IOException{
  HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
  c.setConnectTimeout(10000);c.setReadTimeout(15000);c.setRequestProperty("User-Agent","GTVPM");return c;
 }
 static Bitmap load(Context c,String uri,int width){
  Bitmap hit=cache.get(uri);if(hit!=null)return hit;
  HttpURLConnection h=null;
  try{
   String scheme=String.valueOf(Uri.parse(uri).getScheme());byte[] data;
   if(scheme.equals("https")||scheme.equals("http")){h=open(uri);try(InputStream in=h.getInputStream()){data=read(in,8<<20);}}
   else if(scheme.equals("content")||scheme.equals("android.resource"))try(InputStream in=c.getContentResolver().openInputStream(Uri.parse(uri))){data=read(in,8<<20);}
   else return null;
   BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(data,0,data.length,o);
   o.inSampleSize=Math.max(1,Integer.highestOneBit(Math.max(1,o.outWidth/width)));o.inJustDecodeBounds=false;
   Bitmap b=BitmapFactory.decodeByteArray(data,0,data.length,o);if(b!=null)cache.put(uri,b);return b;
  }catch(Exception e){return null;}
  finally{if(h!=null)h.disconnect();}
 }
}
