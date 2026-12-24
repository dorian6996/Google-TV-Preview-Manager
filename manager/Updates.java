package local.gtvpm.manager;
import android.content.*;
import android.content.pm.*;
import java.io.*;
import java.net.*;
import java.util.*;
import org.json.*;

/** Self-update from GitHub Releases. Android asks for confirmation before every install. */
final class Updates {
 static final String REPO="dorian6996/Google-TV-Preview-Manager";
 static final String WEB="https://github.com/"+REPO;
 static String commit(Context c){
  try(InputStream in=c.getAssets().open("revision.txt")){return new String(Posters.read(in,64),"UTF-8").trim();}
  catch(IOException e){return "—";}
 }
 static final String API="https://api.github.com/repos/"+REPO+"/releases/latest";
 static final String FILES="https://github.com/"+REPO+"/releases/download/";
 static boolean on(){return !REPO.isEmpty();}
 static String version(Context c){
  try{return c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName;}catch(Exception e){return "";}
 }
 static boolean validVersion(String v){return v!=null&&v.matches("v?[0-9]{1,8}([.][0-9]{1,8}){1,2}");}
 static boolean newer(String a,String b){
  if(!validVersion(a)||!validVersion(b))return false;
  String[] x=a.replaceFirst("^v","").split("[.]"),y=b.replaceFirst("^v","").split("[.]");
  for(int i=0;i<Math.max(x.length,y.length);i++){
   int d=(i<x.length?Integer.parseInt(x[i]):0)-(i<y.length?Integer.parseInt(y[i]):0);if(d!=0)return d>0;
  }
  return false;
 }
 static String available(Context c){
  String v=Feeds.prefs(c).getString("update","");return on()&&newer(v,version(c))?v:"";
 }
 static void check(Context c)throws Exception{
  if(!on())return;
  HttpURLConnection h=Posters.open(API);
  try{
   SharedPreferences.Editor e=Feeds.prefs(c).edit().remove("update").remove("updateUrl");
   int code=h.getResponseCode();
   if(code==404)throw new FileNotFoundException();
   if(code!=200)throw new IOException("HTTP "+code);
   JSONObject r;try(InputStream in=h.getInputStream()){r=new JSONObject(new String(Posters.read(in,1<<20),"UTF-8"));}
   String tag=r.getString("tag_name");
   if(!validVersion(tag)||r.optBoolean("prerelease")||r.optBoolean("draft"))throw new IOException("Unexpected release");
   String version=tag.replaceFirst("^v","");
   String expected=FILES+tag+"/Google-TV-Preview-Manager-"+version+".apk";
   JSONArray files=r.getJSONArray("assets");
   boolean found=false;
   for(int i=0;i<files.length();i++){
    if(expected.equals(files.getJSONObject(i).getString("browser_download_url"))){found=true;break;}
   }
   if(!found)throw new FileNotFoundException();
   e.putString("update",version).putString("updateUrl",expected);
   e.putLong("checked",System.currentTimeMillis()).apply();
  }finally{h.disconnect();}
 }
 static void download(Context c)throws Exception{
  String url=Feeds.prefs(c).getString("updateUrl","");
  String wanted=available(c);
  if(wanted.isEmpty()||!url.startsWith(FILES))throw new IOException("Unexpected address");
  File f=new File(c.getCacheDir(),"update.apk");
  HttpURLConnection h=Posters.open(url);
  try(InputStream in=h.getInputStream();OutputStream out=new FileOutputStream(f)){out.write(Posters.read(in,64<<20));}
  finally{h.disconnect();}
  PackageManager pm=c.getPackageManager();
  PackageInfo mine=pm.getPackageInfo(c.getPackageName(),PackageManager.GET_SIGNATURES),next=pm.getPackageArchiveInfo(f.getPath(),PackageManager.GET_SIGNATURES);
  if(next==null||!mine.packageName.equals(next.packageName)||!wanted.equals(next.versionName)||next.versionCode<=mine.versionCode||!Arrays.equals(mine.signatures,next.signatures)){f.delete();throw new SecurityException("Signature or version mismatch");}
 }
}
