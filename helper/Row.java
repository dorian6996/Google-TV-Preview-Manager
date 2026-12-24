package local.gtvpm.slot;
import android.app.Activity;
import android.content.*;
import android.database.Cursor;
import android.media.tv.TvContract;
import android.media.tv.TvContract.*;
import android.net.Uri;
import android.os.*;
import android.widget.Toast;
import java.io.*;
import java.util.*;

public class Row extends ContentProvider {
 static final String MANAGER="local.gtvpm.manager";
 public boolean onCreate(){return true;}
 public Cursor query(Uri u,String[] p,String s,String[] a,String o){throw new UnsupportedOperationException();}
 public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
 public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
 public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
 public String getType(Uri u){return null;}
 public synchronized Bundle call(String method,String arg,Bundle b){
  Context ctx=getContext();
  if(!MANAGER.equals(getCallingPackage()) || ctx.checkCallingPermission("local.gtvpm.PUBLISH")!=0)throw new SecurityException();
  long token=Binder.clearCallingIdentity();
  try{
   if("info".equals(method)){Bundle i=new Bundle();i.putString("config",ctx.getSharedPreferences("row",0).getString("config",""));return i;}
   if(!"sync".equals(method))throw new IllegalArgumentException();
   int n=publish(ctx,b);
   Bundle result=new Bundle();result.putInt("count",n);return result;
  }catch(Exception e){android.util.Log.e("GTVPM","Publish: "+e.getClass().getSimpleName());return Bundle.EMPTY;}
  finally{Binder.restoreCallingIdentity(token);}
 }
 static int publish(Context c,Bundle b)throws Exception{
  ArrayList<ContentValues> data=b.getParcelableArrayList("items");
  if(data==null||data.isEmpty())return 0;
  ArrayList<String> owners=b.getStringArrayList("owners");
  ContentResolver r=c.getContentResolver();
  String me=c.getPackageName(),source=b.getString("source"),base="gtvpm://"+me+"/";
  long id=-1;
  try(Cursor x=r.query(Channels.CONTENT_URI,new String[]{"_id","package_name"},null,null,null)){
   while(x.moveToNext())if(me.equals(x.getString(1))){id=x.getLong(0);break;}
  }
  boolean fresh=id<0;
  if(fresh){
   ContentValues v=new ContentValues();v.put("type",Channels.TYPE_PREVIEW);
   v.put("display_name",c.getApplicationInfo().loadLabel(c.getPackageManager()).toString());v.put("app_link_intent_uri",base+"settings");
   id=ContentUris.parseId(r.insert(Channels.CONTENT_URI,v));
  }
  SharedPreferences pref=c.getSharedPreferences("row",0);
  if(fresh||!source.equals(pref.getString("source",""))){
   try(OutputStream out=r.openOutputStream(TvContract.buildChannelLogoUri(id))){out.write(b.getByteArray("logo"));}
  }
  SharedPreferences.Editor links=pref.edit().clear().putString("source",source).putString("config",b.getString("config"));
  int n=0;
  for(ContentValues v:data){
   String key=v.getAsString("content_id");links.putString(key,v.getAsString("intent_uri")).putString("app:"+key,owners.get(n++));v.put("intent_uri",base+key);
  }
  ArrayList<ContentProviderOperation> ops=new ArrayList<>();
  String[] fields={"_id","title","poster_art_uri","poster_art_aspect_ratio","intent_uri","weight","content_id","type"};
  int i=0;
  try(Cursor x=r.query(TvContract.buildPreviewProgramsUriForChannel(id),fields,null,null,"_id ASC")){
   while(x.moveToNext()){
    Uri u=TvContract.buildPreviewProgramUri(x.getLong(0));
    if(i>=data.size()){ops.add(ContentProviderOperation.newDelete(u).build());continue;}
    ContentValues v=data.get(i++);
    for(int j=1;j<fields.length;j++)if(!Objects.equals(x.getString(j),v.getAsString(fields[j]))){
     ops.add(ContentProviderOperation.newUpdate(u).withValues(v).build());break;
    }
   }
  }
  while(i<data.size()){
   ContentValues v=data.get(i++);v.put("channel_id",id);ops.add(ContentProviderOperation.newInsert(PreviewPrograms.CONTENT_URI).withValues(v).build());
  }
  if(!ops.isEmpty())r.applyBatch("android.media.tv",ops);
  if(!links.commit())return 0;
  if(fresh)TvContract.requestChannelBrowsable(c,id);
  return data.size();
 }
 public static class Open extends Activity {
  public void onCreate(Bundle b){
   super.onCreate(b);
   try{
    Uri u=getIntent().getData();
    if(u==null||!"gtvpm".equals(u.getScheme())||!getPackageName().equals(u.getHost()))return;
    String key=u.getLastPathSegment();
    if("settings".equals(key)){startActivity(new Intent().setClassName(MANAGER,MANAGER+".Main").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));return;}
    if(key==null||!key.matches("p[0-9]+"))return;
    SharedPreferences p=getSharedPreferences("row",0);
    String raw=p.getString(key,null),src=p.getString("app:"+key,null);
    if(raw==null||src==null)throw new IllegalStateException();
    Intent parsed=Intent.parseUri(raw,Intent.URI_INTENT_SCHEME);
    Uri link=parsed.getData();
    if(link==null||"file".equals(link.getScheme())||"content".equals(link.getScheme()))throw new IllegalArgumentException();
    startActivity(new Intent(Intent.ACTION_VIEW,link).setPackage(src).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
   }catch(Exception e){Toast.makeText(this,Arrays.asList("ru","uk","kk").contains(Locale.getDefault().getLanguage())?"Карточка недоступна. Обновите ряд в GTVPM":"This card is unavailable. Refresh the row in GTVPM",Toast.LENGTH_SHORT).show();}
   finally{finish();}
  }
 }
}
