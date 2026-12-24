package local.gtvpm.manager;
import android.app.job.*;
import android.content.*;
import android.content.pm.*;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.media.tv.TvContract;
import android.net.Uri;
import android.os.*;
import android.util.Log;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

final class Feeds {
 static final ExecutorService queue=Executors.newSingleThreadExecutor();
 static final String read="android.permission.READ_TV_LISTINGS";
 final Context c; final SharedPreferences pref;
 final TreeMap<String,String> slots=new TreeMap<>();
 final List<Feed> channels=new ArrayList<>();
 final Set<String> installed=new TreeSet<>(),fresh=new HashSet<>();
 static final class Feed {
  String pkg,name,app;long id;int count;
  String key(){return pkg+"|"+id+"|"+name;}
 }
 Feeds(Context ctx){
  c=ctx.getApplicationContext();pref=c.getSharedPreferences("rows",0);
  L.init(c);
  // Installed modules are the source of truth, so rows survive a reinstall of the manager.
  for(ResolveInfo i:c.getPackageManager().queryIntentActivities(new Intent("local.gtvpm.MODULE"),0)){
   String id=i.activityInfo.packageName;
   if(owns(id)){slots.put(id,label(id));installed.add(id);}
  }
 }
 /** Restored from a file but not installed yet. */
 Set<String> wanted(){
  Set<String> w=new TreeSet<>(pref.getStringSet("want",Collections.emptySet()));w.removeAll(installed);return w;
 }
 void adopt(){
  for(String id:installed)if(!pref.contains(id))try{
   Bundle b=c.getContentResolver().call(Uri.parse("content://"+id+".rows"),"info",null,null);
   String[] parts=(b==null?"":b.getString("config","")).split("\n",2);
   if(parts.length==2&&parts[0].matches("[0-9]{1,2}")&&valid(parts[1]))pref.edit().putInt("max:"+id,Integer.parseInt(parts[0])).putString(id,parts[1]).apply();
  }catch(Exception e){Log.w("GTVPM","Adopt "+id+" "+e.getClass().getSimpleName());}
 }
 static boolean valid(String feeds){
  if(!feeds.isEmpty())for(String k:feeds.split("\n",-1))if(!k.matches("[a-zA-Z0-9_.]+[|]-?[0-9]+[|].*"))return false;
  return feeds.length()<4000;
 }
 static List<Integer> periods(){
  List<Integer> l=new ArrayList<>(Arrays.asList(0,30,60,120,180,240,300,360,720));
  for(int d=1;d<=30;d++)l.add(d*1440);return l;
 }
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("rows",0);}
 boolean owns(String id){return Generator.owned(c,id);}
 String label(String p){
  try{PackageManager pm=c.getPackageManager();return pm.getApplicationLabel(pm.getApplicationInfo(p,0)).toString();}
  catch(Exception e){return p;}
 }
 Drawable icon(String p){try{return c.getPackageManager().getApplicationIcon(p);}catch(Exception e){return c.getApplicationInfo().loadIcon(c.getPackageManager());}}
 static Uri programs(Feed f){return TvContract.buildPreviewProgramsUriForChannel(f.id).buildUpon().appendQueryParameter("package",f.pkg).build();}
 void load(){
  if(c.checkSelfPermission(read)!=0)return;
  ContentResolver r=c.getContentResolver();
  try(Cursor cur=r.query(TvContract.Channels.CONTENT_URI,new String[]{"package_name","_id","display_name","type"},null,null,null)){
   while(cur!=null&&cur.moveToNext()){
    String p=cur.getString(0);
    if(!"TYPE_PREVIEW".equals(cur.getString(3))||p==null||slots.containsKey(p))continue;
    Feed f=new Feed();f.pkg=p;f.app=label(p);f.id=cur.getLong(1);f.name=cur.isNull(2)?f.app:cur.getString(2).replace('\n',' ');
    try(Cursor d=r.query(programs(f),new String[]{"_id"},null,null,null)){if(d!=null)f.count=d.getCount();}
    channels.add(f);
   }
  }
  channels.sort(Comparator.comparing((Feed f)->f.pkg).thenComparingLong(f->f.id));
 }
 List<String[]> cards(Feed f,int max){
  List<String[]> out=new ArrayList<>();
  try(Cursor d=c.getContentResolver().query(programs(f),new String[]{"title","poster_art_uri","browsable"},null,null,"weight DESC, _id ASC")){
   while(d!=null&&d.moveToNext()&&out.size()<max)if(!d.isNull(0)&&!d.isNull(1)&&d.getInt(2)!=0)out.add(new String[]{d.getString(0),d.getString(1)});
  }
  return out;
 }
 /** All feeds of a row. A feed that is gone for now stays in the list with no cards. */
 List<Feed> assignment(String slot){
  List<Feed> out=new ArrayList<>();
  for(String key:pref.getString(slot,"").split("\n")){
   String[] parts=key.split("[|]",3);if(parts.length<3)continue;
   Feed hit=null;
   for(Feed f:channels)if(key.equals(f.key()))hit=f;
   if(hit==null)for(Feed f:channels)if(f.pkg.equals(parts[0])&&f.name.equals(parts[2])){hit=f;break;}
   if(hit==null){hit=new Feed();hit.pkg=parts[0];hit.app=label(parts[0]);hit.id=Long.parseLong(parts[1]);hit.name=parts[2];}
   out.add(hit);
  }
  return out;
 }
 static String join(List<Feed> feeds){
  StringBuilder b=new StringBuilder();for(Feed f:feeds)b.append(b.length()==0?"":"\n").append(f.key());return b.toString();
 }
 static int total(List<Feed> feeds,int max){
  int n=0;for(Feed f:feeds)n+=f.count;return Math.min(n,max>0?max:50);
 }
 /** One item from each list in turn, so that every feed is visible at the start of the row. */
 static <T> List<T> mix(List<List<T>> lists,int max){
  List<T> out=new ArrayList<>();boolean more=true;
  for(int i=0;more&&out.size()<max;i++){more=false;for(List<T> l:lists)if(i<l.size()&&out.size()<max){out.add(l.get(i));more=true;}}
  return out;
 }
 List<ContentValues> items(Feed f){
  List<ContentValues> items=new ArrayList<>();
  try(Cursor d=c.getContentResolver().query(programs(f),new String[]{"_id","package_name","title","poster_art_uri","poster_art_aspect_ratio","intent_uri","type","browsable"},null,null,"weight DESC, _id ASC")){
   while(d!=null&&d.moveToNext()&&items.size()<50){
    if(!f.pkg.equals(d.getString(1))||d.isNull(2)||d.isNull(3)||d.isNull(5)||d.getInt(7)==0)continue;
    String uri=d.getString(5),art=d.getString(3),title=d.getString(2);
    if(uri.length()+art.length()+title.length()>5200)continue;
    ContentValues v=new ContentValues();
    v.put("content_id","p"+d.getLong(0));v.put("title",title);v.put("poster_art_uri",art);v.put("poster_art_aspect_ratio",d.getInt(4));
    v.put("intent_uri",uri);v.put("type",d.getInt(6));items.add(v);
   }
  }
  return items;
 }
 int publish(String slot,boolean force){
  if(!owns(slot))return 0;
  try{
   int max=pref.getInt("max:"+slot,0);
   List<List<Object[]>> lists=new ArrayList<>();
   for(Feed f:assignment(slot))if(f.count>0){
    List<Object[]> l=new ArrayList<>();for(ContentValues v:items(f))l.add(new Object[]{f.pkg,v});lists.add(l);
   }
   ArrayList<ContentValues> items=new ArrayList<>();ArrayList<String> owners=new ArrayList<>();
   for(Object[] o:mix(lists,max>0?max:50)){ContentValues v=(ContentValues)o[1];v.put("weight",100-items.size());items.add(v);owners.add((String)o[0]);}
   if(items.isEmpty())return 0;
   String config=max+"\n"+pref.getString(slot,"");
   int hash=(config+owners+items).hashCode();
   if(!force&&hash==pref.getInt("hash:"+slot,0))return items.size();
   Drawable logo=icon(owners.get(0));
   Bitmap bm=Bitmap.createBitmap(120,120,Bitmap.Config.ARGB_8888);logo.setBounds(0,0,120,120);logo.draw(new Canvas(bm));
   ByteArrayOutputStream out=new ByteArrayOutputStream();bm.compress(Bitmap.CompressFormat.PNG,100,out);
   Bundle b=new Bundle();b.putParcelableArrayList("items",items);b.putStringArrayList("owners",owners);b.putString("source",owners.get(0));b.putString("config",config);b.putByteArray("logo",out.toByteArray());
   Bundle answer=c.getContentResolver().call(Uri.parse("content://"+slot+".rows"),"sync",null,b);
   int n=answer==null?0:answer.getInt("count");
   if(n>0)pref.edit().putInt("hash:"+slot,hash).apply();
   Log.i("GTVPM",slot+" cards="+n);return n;
  }catch(Exception e){Log.w("GTVPM","Sync "+slot+" "+e.getClass().getSimpleName());return 0;}
 }
 void refresh(boolean force){
  adopt();
  for(String id:installed)if(publish(id,force)>0){
   fresh.add(id);pref.edit().putBoolean("ok:"+id,true).putLong("at:"+id,System.currentTimeMillis()).apply();
  }
 }
 static JobInfo.Builder job(Context c,int id){return new JobInfo.Builder(id,new ComponentName(c,Jobs.class));}
 static void schedule(Context c){
  JobScheduler js=c.getSystemService(JobScheduler.class);
  long period=prefs(c).getInt("period",0)*60000L;
  JobInfo old=js.getPendingJob(1);
  if(period==0)js.cancel(1);
  else if(old==null||old.getIntervalMillis()!=period)js.schedule(job(c,1).setPeriodic(period).setPersisted(true).build());
  if(!Updates.on())js.cancel(3);
  else if(js.getPendingJob(3)==null)js.schedule(job(c,3).setPeriodic(86400000).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true).build());
  // Changes are followed at once only with the 30-minute period, longer ones mean "do not bother".
  if(period!=1800000){js.cancel(2);js.cancel(4);}
  else if(js.getPendingJob(2)==null)
   js.schedule(job(c,2).addTriggerContentUri(new JobInfo.TriggerContentUri(TvContract.PreviewPrograms.CONTENT_URI,1)).setTriggerContentUpdateDelay(15000).setTriggerContentMaxDelay(60000).build());
 }
 /** 1: by period. 2: a feed has changed, wait for the app to finish writing. 3: update check. 4: copy after that wait. */
 public static class Jobs extends JobService{
  public boolean onStartJob(JobParameters p){
   int id=p.getJobId();
   if(id==2){getSystemService(JobScheduler.class).schedule(job(this,4).setMinimumLatency(20000).setOverrideDeadline(40000).build());return false;}
   if(id==3){
    Posters.pool.execute(()->{try{Updates.check(this);}catch(Exception e){Log.w("GTVPM","Update check "+e.getClass().getSimpleName());}finally{jobFinished(p,false);}});
    return true;
   }
   queue.execute(()->{try{Feeds db=new Feeds(this);if(!db.installed.isEmpty()){db.load();db.refresh(false);}}
    finally{new Handler(getMainLooper()).post(()->{jobFinished(p,false);if(id==4)schedule(this);});}});
   return true;
  }
  public boolean onStopJob(JobParameters p){return true;}
 }
 public static class Boot extends BroadcastReceiver{
  public void onReceive(Context c,Intent i){schedule(c);}
 }
}
