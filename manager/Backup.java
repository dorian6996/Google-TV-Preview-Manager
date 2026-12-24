package local.gtvpm.manager;
import android.content.*;
import android.os.Environment;
import java.io.*;
import java.util.*;
import org.json.*;

/** Settings and row list in one file that survives removal of the manager. */
final class Backup {
 static File file(){return new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),"GTVPM-settings.json");}
 static int save(Feeds db)throws Exception{
  SharedPreferences p=db.pref;JSONArray rows=new JSONArray();
  Set<String> ids=new TreeSet<>(db.installed);ids.addAll(db.wanted());
  for(String id:ids)rows.put(new JSONObject().put("id",id).put("title",p.getString("title:"+id,db.label(id))).put("max",p.getInt("max:"+id,0)).put("feeds",p.getString(id,"")));
  JSONObject all=new JSONObject().put("format",1).put("lang",p.getString("lang","")).put("period",p.getInt("period",0)).put("empty",p.getBoolean("empty",false)).put("rows",rows);
  File f=file(),tmp=new File(f.getPath()+".tmp");
  try(OutputStream out=new FileOutputStream(tmp)){out.write(all.toString(1).getBytes("UTF-8"));}
  if(!tmp.renameTo(f))throw new IOException("Rename failed");
  return rows.length();
 }
 /** The file is public, so nothing from it is used before all of it has been checked. */
 static JSONObject parse(String text)throws JSONException{
  JSONObject all=new JSONObject(text);JSONArray rows=all.getJSONArray("rows");
  boolean ok=all.getInt("format")==1&&Arrays.asList("","ru","en").contains(all.getString("lang"))&&Feeds.periods().contains(all.getInt("period"))&&rows.length()<=50;
  all.getBoolean("empty");
  for(int i=0;ok&&i<rows.length();i++){
   JSONObject r=rows.getJSONObject(i);String title=r.getString("title");
   ok=Generator.valid(r.getString("id"))&&!title.trim().isEmpty()&&title.length()<=60&&r.getInt("max")>=0&&r.getInt("max")<=50&&Feeds.valid(r.getString("feeds"));
  }
  if(!ok)throw new JSONException("Unexpected content");
  return all;
 }
 static int restore(Feeds db)throws Exception{
  JSONObject all;try(InputStream in=new FileInputStream(file())){all=parse(new String(Posters.read(in,1<<20),"UTF-8"));}
  JSONArray rows=all.getJSONArray("rows");Set<String> want=new TreeSet<>(db.wanted());
  SharedPreferences.Editor e=db.pref.edit().putString("lang",all.getString("lang")).putInt("period",all.getInt("period")).putBoolean("empty",all.getBoolean("empty"));
  for(int i=0;i<rows.length();i++){
   JSONObject r=rows.getJSONObject(i);String id=r.getString("id");boolean here=db.installed.contains(id);
   // The heading of an installed module is part of its APK and cannot come from the file.
   if(!here){e.putString("title:"+id,r.getString("title"));want.add(id);}
   e.putString(id,r.getString("feeds")).putInt("max:"+id,r.getInt("max")).remove("hash:"+id);
  }
  e.putStringSet("want",want).commit();
  return rows.length();
 }
}
