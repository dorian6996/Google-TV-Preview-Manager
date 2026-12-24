package local.gtvpm.manager;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.util.Log;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.function.*;
import local.gtvpm.manager.Feeds.Feed;
import static local.gtvpm.manager.L.t;

public class Main extends Activity {
 Feeds db; List<Feed> feeds=new ArrayList<>(); int max;
 String page="home",old="",pending="",title="",target="";
 LinearLayout root,list,preview;
 float scale; int serial,look;
 boolean empty,moving,mixing;
 static final int[] limits={0,5,10,15,20,30};
 final int white=0xfff3f6ff, muted=0xffabb8cb,blue=0xff9ed3ff,green=0xff93e1c4;
 int dp(float x){return Math.round(x*scale);}
 LinearLayout box(boolean vertical){
  LinearLayout v=new LinearLayout(this);v.setOrientation(vertical?1:0);
  if(!vertical)v.setGravity(Gravity.CENTER_VERTICAL);
  return v;
 }
 void add(LinearLayout p,View v,int w,int h,int gap){
  LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h));
  if(p.getOrientation()==1)l.topMargin=dp(gap);else l.leftMargin=dp(gap);
  p.addView(v,l);
 }
 GradientDrawable pill(int color,int radius){
  GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
 }
 Glass glass(int top,int bottom,int light,int radius){return new Glass(top,bottom,light,dp(radius),Math.max(1,dp(1)));}
 void plate(View v,boolean on){
  v.setBackground(on?glass(0xfff4f9ff,0xffcfe3fa,0xffffffff,18):glass(0x3d9fc4ea,0x1f7fa3cc,0x59d8ecff,18));
  v.setElevation(on?dp(12):0);
  if(Build.VERSION.SDK_INT>=28){v.setOutlineSpotShadowColor(0xff58b4ff);v.setOutlineAmbientShadowColor(0xff58b4ff);}
 }
 GradientDrawable glow(int color,float x,float y,int radius){
  GradientDrawable d=new GradientDrawable();d.setGradientType(GradientDrawable.RADIAL_GRADIENT);
  d.setGradientCenter(x,y);d.setGradientRadius(dp(radius));d.setColors(new int[]{color,color&0xffffff|(color>>>24)/3<<24,color&0xffffff});return d;
 }
 ImageView glyph(String name,int color){
  ImageView i=new ImageView(this);i.setImageResource(getResources().getIdentifier("ic_"+name,"drawable",getPackageName()));i.setColorFilter(color);return i;
 }
 TextView text(String s,int size,int color){
  TextView v=new TextView(this);v.setText(s);v.setTextSize(TypedValue.COMPLEX_UNIT_PX,dp(size));v.setIncludeFontPadding(false);
  v.setTextColor(color);v.setGravity(Gravity.CENTER_VERTICAL);v.setTypeface(Typeface.create(size>=17?"sans-serif-medium":"sans-serif",0));
  v.setSingleLine();v.setEllipsize(TextUtils.TruncateAt.END);return v;
 }
 ImageView icon(String pkg){
  ImageView i=new ImageView(this);i.setImageDrawable(db.icon(pkg));i.setBackground(pill(0xff172232,80));i.setClipToOutline(true);return i;
 }
 void info(LinearLayout p,String s){
  TextView v=text(s,14,muted);v.setSingleLine(false);v.setLineSpacing(dp(3),1);add(p,v,-1,-2,10);
 }
 void startPage(String name,String heading,String note){
  page=name;look++;root.removeAllViews();
  LinearLayout bar=box(false);
  add(bar,icon(getPackageName()),33,33,0);
  add(bar,text("Google TV Preview Manager",17,white),540,32,12);
  add(root,bar,-1,36,0);
  LinearLayout body=box(false);body.setGravity(Gravity.TOP);body.setClipChildren(false);add(root,body,-1,450,22);
  // 22 on each side is room for the focus glow; rows keep their 450 width.
  LinearLayout left=box(true);add(body,left,494,-1,-22);
  TextView h=text(heading,31,white),n=text(note,14,muted);h.setPadding(dp(22),0,dp(22),0);n.setPadding(dp(22),0,dp(22),0);
  add(left,h,-1,44,0);
  add(left,n,-1,26,0);
  ScrollView scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);scroll.setSmoothScrollingEnabled(true);
  scroll.setVerticalFadingEdgeEnabled(true);scroll.setFadingEdgeLength(dp(16));
  list=box(true);list.setClipToPadding(false);list.setPadding(dp(22),dp(4),dp(22),dp(30));scroll.addView(list);add(left,scroll,-1,380,0);
  preview=box(true);preview.setPadding(dp(21),dp(17),dp(21),dp(16));preview.setBackground(glass(0x2e9cc6ee,0x12789fc8,0x4dd8ecff,24));add(body,preview,-1,430,10);
  order(null);
 }
 void row(String name,String hint,String pkg,String glyph,Runnable click,Runnable focus){row(name,hint,pkg,glyph,click,focus,true);}
 LinearLayout row(String name,String hint,String pkg,String glyph,Runnable click,Runnable focus,boolean leads){
  LinearLayout item=box(false);item.setFocusable(true);item.setClickable(true);item.setPadding(dp(14),0,dp(14),0);
  ImageView badge=pkg!=null?icon(pkg):glyph(glyph,blue);
  if(pkg==null)badge.setPadding(dp(4),dp(4),dp(4),dp(4));add(item,badge,34,34,0);
  LinearLayout line=box(true);line.setGravity(Gravity.CENTER_VERTICAL);
  TextView a=text(name,17,white),b=text(hint,13,muted),end=text("›",25,muted);
  add(line,a,-1,23,0);if(!hint.isEmpty())add(line,b,-1,19,1);
  add(item,line,348,-1,13);if(leads)add(item,end,-1,34,6);
  plate(item,false);
  item.setOnFocusChangeListener((v,on)->{
   plate(v,on);
   a.setTextColor(on?0xff101d2c:white);b.setTextColor(on?0xff3d536b:muted);end.setTextColor(on?0xff101d2c:muted);if(pkg==null)badge.setColorFilter(on?0xff154e78:blue);
   if(on&&focus!=null)focus.run();
  });
  item.setOnClickListener(v->click.run());add(list,item,-1,60,6);
  if(!list.hasFocus())item.requestFocus();
  return item;
 }
 /** Settings use arrows only. Card limits also cycle with OK. */
 void pick(String name,String glyph,String[] values,int at,IntConsumer set){
  int[] now={Math.max(0,at)};
  Function<Integer,String> show=i->(i>0?"‹  ":"")+values[i]+(i<values.length-1?"  ›":"");
  LinearLayout item=row(name,show.apply(now[0]),null,glyph,()->{},null,false);
  TextView hint=(TextView)((ViewGroup)item.getChildAt(1)).getChildAt(1);
  IntConsumer go=i->{if(i<0||i>=values.length)return;now[0]=i;hint.setText(show.apply(i));set.accept(i);};
  boolean arrowsOnly=page.equals("options");
  if(arrowsOnly){item.setOnClickListener(null);item.setClickable(false);}
  else item.setOnClickListener(v->go.accept((now[0]+1)%values.length));
  item.setOnKeyListener((v,code,e)->{
   if(code==KeyEvent.KEYCODE_DPAD_CENTER||code==KeyEvent.KEYCODE_ENTER||code==KeyEvent.KEYCODE_NUMPAD_ENTER)return arrowsOnly;
   int step=code==KeyEvent.KEYCODE_DPAD_LEFT?-1:code==KeyEvent.KEYCODE_DPAD_RIGHT?1:0;
   if(step!=0&&e.getAction()==KeyEvent.ACTION_DOWN)go.accept(now[0]+step);
   return step!=0;
  });
 }
 void action(String name,String hint,String glyph,Runnable click){row(name,hint,null,glyph,click,null);}
 /** Acts in place or goes back, so no "forward" chevron. */
 void plain(String name,String hint,String glyph,Runnable click){row(name,hint,null,glyph,click,null,false);}
 String when(long at){return L.ago(System.currentTimeMillis()-at);}
 static String apps(List<Feed> feeds){
  Set<String> names=new LinkedHashSet<>();for(Feed f:feeds)names.add(f.app);return String.join(", ",names);
 }
 static String names(List<Feed> feeds,String by){
  List<String> names=new ArrayList<>();for(Feed f:feeds)names.add(f.name);return String.join(by,names);
 }
 String gone(Feed f){
  try{if(!getPackageManager().getApplicationInfo(f.pkg,0).enabled)return f.app+t(" отключено, лента не обновляется"," is disabled, the feed is not updated");}
  catch(PackageManager.NameNotFoundException e){return t("Приложение-источник удалено","The source app was removed");}
  return f.app+t(": лента пуста и не обновляется",": the feed is empty and is not updated");
 }
 String status(String id){
  List<Feed> all=db.assignment(id);
  if(all.isEmpty())return t("Источник не выбран","No source selected");
  if(db.fresh.contains(id))return apps(all)+"  ·  "+L.cards(Feeds.total(all,db.pref.getInt("max:"+id,0)))+"  ·  "+when(db.pref.getLong("at:"+id,0));
  for(Feed f:all)if(f.count==0)return gone(f);
  return t("Не удалось обновить ряд","The row could not be updated");
 }
 void state(String id){
  preview.removeAllViews();add(preview,text(t("Состояние","Status"),20,white),-1,32,0);
  info(preview,status(id));
  for(Feed f:db.assignment(id))info(preview,f.count>0?f.name+"  ·  "+L.cards(f.count):f.name+": "+gone(f));
  long at=db.pref.getLong("at:"+id,0);
  info(preview,at==0?t("Ещё не публиковался","Not published yet"):t("Последнее обновление: ","Last update: ")+when(at));
  int p=db.pref.getInt("period",0);
  info(preview,p==0?t("Обновляется только при запуске менеджера.","Updated only when the manager is opened."):p==30?t("Проверяется каждые 30 минут и вскоре после изменения ленты.","Checked every 30 minutes and soon after the feed changes."):t("Период обновления: ","Update period: ")+L.period(p));
 }
 void posters(Feed f){
  int mine=++look;preview.removeAllViews();
  add(preview,text(f.name,19,white),-1,26,0);
  // Short pause so that fast scrolling does not load every feed on the way.
  preview.postDelayed(()->{
   if(mine!=look)return;
   Posters.pool.execute(()->{
    List<String[]> found;try{found=db.cards(f,6);}catch(Exception e){found=new ArrayList<>();}
    List<String[]> items=found;
    runOnUiThread(()->{
     if(isDestroyed()||mine!=look)return;
     if(items.isEmpty()){info(preview,t("В этой ленте пока нет карточек","This feed has no cards yet"));return;}
     LinearLayout line=null;
     for(int i=0;i<items.size();i++){
      if(i%2==0){line=box(false);add(preview,line,-1,112,i==0?8:6);}
      String[] item=items.get(i);LinearLayout card=box(true);
      ImageView art=new ImageView(this);art.setScaleType(ImageView.ScaleType.CENTER_CROP);art.setBackground(pill(0x33a9cbe8,10));art.setClipToOutline(true);
      add(card,art,167,90,0);add(card,text(item[0],12,muted),167,18,3);add(line,card,167,112,i%2==0?0:14);
      Posters.pool.execute(()->{Bitmap b=Posters.load(this,item[1],dp(167));if(b!=null)runOnUiThread(()->{if(mine==look)art.setImageBitmap(b);});});
     }
    });
   });
  },120);
 }
 TreeMap<String,String> layout(){
  TreeMap<String,String> map=new TreeMap<>();
  for(Feed f:db.channels)if(f.count>0)map.put(f.pkg,f.app);
  for(String id:db.installed)map.put(id,db.slots.get(id));return map;
 }
 void order(String candidate){
  boolean carry=page.equals("positions");
  preview.removeAllViews();
  add(preview,text(candidate==null?t("Порядок на главной","Home screen order"):t("После установки","After installation"),19,white),-1,26,0);
  TreeMap<String,String> map=layout();
  if(candidate!=null){if(!old.isEmpty())map.remove(old);map.put(candidate,title);}
  int index=0;
  int start=candidate==null?0:Math.max(0,map.headMap(candidate).size()-5);
  for(Map.Entry<String,String> e:map.entrySet()){
   String key=e.getKey();boolean highlight=key.equals(candidate)||db.installed.contains(key);
   int num=++index;if(num<=start||num>start+8)continue;
   LinearLayout r=box(false);r.setPadding(dp(7),0,dp(8),0);if(highlight)r.setBackground(pill(0xff25495a,12));
   add(r,text(String.valueOf(num),13,highlight?green:muted),20,22,0);
   add(r,icon(key.equals(candidate)&&!feeds.isEmpty()?feeds.get(0).pkg:db.installed.contains(key)?db.pref.getString(key,key).split("[|]")[0]:key),24,24,3);
   if(carry&&key.equals(candidate)){
    // The row being moved is the only bright one and the only one with arrows.
    int ink=0xff101d2c;r.setBackground(glass(0xfff4f9ff,0xffcfe3fa,0xffffffff,12));((TextView)r.getChildAt(0)).setTextColor(ink);
    add(r,text(e.getValue(),14,ink),240,24,11);add(r,glyph("move",0xff154e78),20,20,8);
   }else add(r,text(e.getValue(),14,highlight?green:white),-1,24,11);
   add(preview,r,-1,33,4);
   if(num==1){
    LinearLayout apps=box(false);apps.setPadding(dp(7),0,dp(8),0);apps.setBackground(glass(0x3d9fc4ea,0x1f7fa3cc,0x40d8ecff,11));
    add(apps,glyph("apps",blue),20,20,25);add(apps,text(t("Ваши приложения","Your apps"),14,blue),-1,24,13);add(preview,apps,-1,33,4);
   }
  }
  if(map.isEmpty())info(preview,t("Ленты появятся после загрузки рекомендаций.","Feeds appear once recommendations are loaded."));
  else add(preview,text(t("Прогноз по именам пакетов","Predicted from package names"),12,muted),-1,20,7);
 }
 void home(){
  old="";target="";pending="";feeds=new ArrayList<>();max=0;mixing=false;moving=false;title="";
  startPage("home",t("Мои ряды","My rows"),db.installed.isEmpty()?t("Пока ни одного","None yet"):t("Установлено: ","Installed: ")+db.installed.size());
  action(t("Добавить ряд","Add a row"),t("Выбрать приложение и ленту","Choose an app and a feed"),"add",this::sources);
  for(String id:db.installed){
   List<Feed> f=db.assignment(id);
   String hint=db.owns(db.pref.getString("from:"+id,""))?t("Завершить перенос","Finish the move"):status(id);
   row(db.slots.get(id),hint,f.isEmpty()?id:f.get(0).pkg,"",()->manage(id),null);
  }
  for(String id:db.wanted())action(db.pref.getString("title:"+id,""),t("Из копии, ещё не установлен","From the backup, not installed yet"),"install",()->{
   target=id;title=db.pref.getString("title:"+id,"");feeds=db.assignment(id);max=db.pref.getInt("max:"+id,0);confirm();
  });
  String next=Updates.available(this);
  if(!next.isEmpty())action(t("Доступна версия ","Version available: ")+next,t("Обновить менеджер","Update the manager"),"install",this::updates);
  plain(t("Обновить","Refresh"),t("Проверить источники и синхронизировать","Check the sources and sync"),"refresh",()->load(true));
  action(t("Настройки","Settings"),t("Период, язык, копия настроек","Update period, language, backup"),"settings",this::options);
 }
 void options(){
  startPage("options",t("Настройки","Settings"),t("Версия приложения ","App version ")+Updates.version(this));
  List<Integer> periods=Feeds.periods();String[] names=new String[periods.size()];
  for(int i=0;i<names.length;i++)names[i]=L.period(periods.get(i));
  pick(t("Обновлять ряды","Update rows"),"refresh",names,periods.indexOf(db.pref.getInt("period",0)),i->{db.pref.edit().putInt("period",periods.get(i)).apply();Feeds.schedule(this);});
  List<String> langs=Arrays.asList("","ru","en");
  pick(t("Язык","Language"),"language",new String[]{t("Как в системе","Same as system"),"Русский","English"},langs.indexOf(db.pref.getString("lang","")),i->{
   db.pref.edit().putString("lang",langs.get(i)).apply();L.init(this);options();list.getChildAt(1).requestFocus();
  });
  plain(t("Показывать пустые ленты","Show empty feeds"),empty?t("Включено","On"):t("Выключено","Off"),"feed",()->{empty=!empty;db.pref.edit().putBoolean("empty",empty).apply();options();list.getChildAt(2).requestFocus();});
  action(t("Копия настроек","Settings backup"),t("Сохранить в файл или восстановить","Save to a file or restore"),"backup",this::backup);
  action(t("Установка модулей","Module installation"),getPackageManager().canRequestPackageInstalls()?t("Разрешена","Allowed"):t("Нужно разрешение Android","Needs Android permission"),"install",this::allow);
  action(t("Штатные ряды","Built-in rows"),t("Отключить вместе с приложением","Turn off together with the app"),"off",this::apps);
  String next=Updates.available(this);
  action(t("О приложении","About"),next.isEmpty()?t("Версия, обновления и GitHub","Version, updates and GitHub"):t("Доступна версия ","New version: ")+next,"info",this::updates);
  plain(t("Назад","Back"),"","back",this::home);
  preview.removeAllViews();add(preview,text(t("Как устроены ряды","How rows work"),20,white),-1,32,0);
  info(preview,t("Период и язык меняются стрелками ← и →. При запуске менеджера ряды обновляются даже без расписания.","Use ← and → to change the interval or language. Opening the manager refreshes rows even when scheduled updates are off."));
  info(preview,t("У каждого ряда свой модуль без значка. Установка и удаление требуют подтверждения на телевизоре.","Every row has its own module without an icon. Installing and removing it has to be confirmed on the TV."));
  info(preview,t("Если удалить менеджер, ряды останутся, но перестанут обновляться. После повторной установки он снова их найдёт.","If you remove the manager, the rows stay but stop updating. It finds them again once reinstalled."));
  info(preview,t("После смены заголовка или позиции проверьте новый ряд и завершите удаление прежнего.","After changing the name or place, check the new row and finish removing the old one."));
 }
 void backup(){
  startPage("backup",t("Копия настроек","Settings backup"),"Download/"+Backup.file().getName());
  plain(t("Сохранить","Save"),t("Прежняя копия будет заменена","Replaces the previous backup"),"backup",()->files(()->{
   try{int n=Backup.save(db);toast(t("Копия сохранена, рядов: ","Saved, rows: ")+n);}catch(Exception e){Log.w("GTVPM","Backup",e);toast(t("Не удалось записать файл","The file could not be written"));}
  }));
  plain(t("Восстановить","Restore"),t("Настройки и список рядов из файла","Settings and rows from the file"),"refresh",()->files(()->{
   if(!Backup.file().exists()){toast(t("Копии в папке Download нет","There is no backup in the Download folder"));return;}
   try{int n=Backup.restore(db);L.init(this);empty=db.pref.getBoolean("empty",false);Feeds.schedule(this);home();load(false);toast(t("Восстановлено, рядов: ","Restored, rows: ")+n);}
   catch(Exception e){Log.w("GTVPM","Restore",e);toast(t("Файл повреждён или недоступен","The file is damaged or cannot be read"));}
  }));
  plain(t("Назад","Back"),"","back",this::options);
  preview.removeAllViews();add(preview,text(t("Что в копии","What is saved"),20,white),-1,32,0);
  info(preview,t("Язык, период обновления и все ряды: место, название, ленты и число карточек.","Language, update period and every row: its place, name, feeds and number of cards."));
  info(preview,t("Файл лежит в папке Download и остаётся после удаления менеджера.","The file is kept in the Download folder and stays after the manager is removed."));
  info(preview,t("Недостающие ряды появятся на главном экране менеджера. Установку каждого подтверждаете вы.","Missing rows appear on the manager’s first screen. You confirm the installation of each one."));
 }
 Runnable granted;
 void files(Runnable work){
  String write="android.permission.WRITE_EXTERNAL_STORAGE";
  if(checkSelfPermission(write)==0){work.run();return;}
  granted=work;requestPermissions(new String[]{"android.permission.READ_EXTERNAL_STORAGE",write},10);
 }
 public void onRequestPermissionsResult(int code,String[] names,int[] results){
  if(code!=10||granted==null)return;
  Runnable work=granted;granted=null;
  if(results.length>0&&results[results.length-1]==0)work.run();else toast(t("Без доступа к файлам копия недоступна","Backup needs access to files"));
 }
 void apps(){
  startPage("apps",t("Штатные ряды","Built-in rows"),t("Отключаются вместе с приложением","Turned off together with the app"));
  PackageManager pm=getPackageManager();Set<String> on=new TreeSet<>(),off=new TreeSet<>();
  // Android offers "Disable" only for preinstalled apps, others can only be uninstalled.
  for(Feed f:db.channels)if(f.count>0)try{if((pm.getApplicationInfo(f.pkg,0).flags&ApplicationInfo.FLAG_SYSTEM)!=0)on.add(f.pkg);}catch(PackageManager.NameNotFoundException ignore){}
  // A disabled app loses its channels, so it has to be found through its launcher entry.
  for(ResolveInfo i:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),PackageManager.MATCH_DISABLED_COMPONENTS)){
   String p=i.activityInfo.packageName;
   if(pm.getApplicationEnabledSetting(p)==PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER)off.add(p);
  }
  on.removeAll(off);
  for(String p:on)row(db.label(p),t("Работает","Enabled"),p,"",()->details(p),null);
  for(String p:off)row(db.label(p),t("Отключено","Disabled"),p,"",()->details(p),null);
  plain(t("Назад","Back"),"","back",this::options);
  preview.removeAllViews();add(preview,text(t("Что произойдёт","What will happen"),20,white),-1,32,0);
  info(preview,t("Откроются настройки Android. Выберите там «Отключить» или «Включить».","Android settings will open. Choose “Disable” or “Enable” there."));
  info(preview,t("Отключённое приложение не запускается, его ряд пропадает с главной. Копии его лент перестанут обновляться.","A disabled app does not start and its row leaves the home screen. Copies of its feeds stop updating."));
  info(preview,t("Здесь только предустановленные приложения. Те, что вы ставили сами, Android позволяет только удалить.","Only preinstalled apps are listed. Android lets you remove the ones you installed, not disable them."));
 }
 void browse(String url){
  try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}
  catch(ActivityNotFoundException e){toast(url);}
 }
 void updates(){
  String next=Updates.available(this);
  startPage("updates",t("О приложении","About"),t("Версия приложения ","App version ")+Updates.version(this));
  long at=db.pref.getLong("checked",0);
  String status=at==0?t("Ещё не проверялось","Not checked yet"):t("Проверено ","Checked ")+when(at);
  if(!next.isEmpty())plain(t("Обновить приложение","Update app"),t("Доступна версия ","New version: ")+next,"install",()->{
   if(!getPackageManager().canRequestPackageInstalls()){toast(t("Разрешите установку и повторите","Allow installation and try again"));allow();return;}
   net(t("Скачиваем версию ","Downloading version ")+next+"…",()->Updates.download(this),()->{updates();install("update");});
  });
  plain(t("Проверить обновления","Check for updates"),status,"refresh",()->net(t("Проверяем…","Checking…"),()->Updates.check(this),()->{
   updates();if(Updates.available(this).isEmpty())toast(t("Установлена последняя версия","You have the latest version"));
  }));
  action(t("Проект на GitHub","Project on GitHub"),Updates.REPO,"link",()->browse(Updates.WEB));
  action(t("Автор","Author"),"github.com/dorian6996","link",()->browse("https://github.com/dorian6996"));
  plain(t("Назад","Back"),"","back",()->{options();list.getChildAt(6).requestFocus();});
  preview.removeAllViews();
  add(preview,icon(getPackageName()),64,64,2);
  add(preview,text("Google TV Preview Manager",20,white),-1,32,14);
  info(preview,t("Версия ","Version ")+Updates.version(this)+"    ·    "+t("Коммит ","Commit ")+Updates.commit(this));
  info(preview,t("Раз в сутки приложение проверяет новые версии на GitHub. Для установки потребуется ваше подтверждение.","The app checks GitHub for updates once a day. You confirm each installation."));
  if(!next.isEmpty())info(preview,t("Доступна версия ","New version: ")+next);
 }
 interface Task{void run()throws Exception;}
 void net(String note,Task work,Runnable done){
  startPage("busy",t("Обновление","Update"),note);
  Posters.pool.execute(()->{
   String fail=null;
   try{work.run();}catch(SecurityException e){fail=t("Файл не прошёл проверку подписи или версии","The file failed the signature or version check");}
   catch(FileNotFoundException e){fail=t("Релиз недоступен. Проверьте, открыт ли репозиторий.","Release unavailable. Check whether the repository is public.");}
   catch(Exception e){Log.w("GTVPM","Update failed",e);fail=t("Не получилось. Проверьте интернет","It did not work. Check the internet connection");}
   String msg=fail;
   runOnUiThread(()->{if(isDestroyed())return;if(msg==null)done.run();else{updates();toast(msg);}});
  });
 }
 void install(String name){
  Uri uri=Uri.parse("content://local.gtvpm.manager.apk/"+name+".apk");
  try{startActivityForResult(new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive")
   .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).putExtra(Intent.EXTRA_RETURN_RESULT,true),42);}
  catch(Exception e){toast(t("Установщик Android недоступен","The Android installer is unavailable"));}
 }
 void details(String p){
  try{startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+p)));}
  catch(ActivityNotFoundException e){toast(t("Откройте настройки приложений","Open the app settings"));}
 }
 void sources(){
  startPage("sources",t("Выберите приложение","Choose an app"),t("Доступные каналы Android TV","Available Android TV channels"));
  Set<String> packages=new LinkedHashSet<>();
  for(Feed f:db.channels)if((empty||f.count>0)&&!f.pkg.equals("app.kinowatch.probe"))packages.add(f.pkg);
  ArrayList<String> sorted=new ArrayList<>(packages);sorted.remove("watch.kino");if(packages.contains("watch.kino"))sorted.add(0,"watch.kino");
  for(String p:sorted){
   int n=0;for(Feed f:db.channels)if(f.pkg.equals(p)&&f.count>0)n++;
   row(db.label(p),t("Лент с карточками: ","Feeds with cards: ")+n,p,"",()->channels(p),null);
  }
  if(sorted.isEmpty())action(t("Нет доступных лент","No feeds available"),t("Откройте видеоприложение и обновите список","Open a video app and refresh the list"),"refresh",()->load(true));
 }
 void channels(String p){
  startPage("channels",db.label(p),t("Выберите ленту для главного экрана","Choose a feed for the home screen"));
  Set<String> taken=new HashSet<>();if(mixing)for(Feed f:feeds)taken.add(f.key());
  for(Feed f:db.channels)if(f.pkg.equals(p)&&(empty||f.count>0)&&!taken.contains(f.key())){
   row(f.name,L.cards(f.count),p,"",()->{if(f.count==0){toast(t("В этой ленте пока нет карточек","This feed has no cards yet"));return;}if(mixing){feeds.add(f);mix();}else{feeds=new ArrayList<>(Collections.singletonList(f));names();}},()->posters(f));
  }
  if(list.getChildCount()==0)plain(t("Все ленты уже в ряду","All feeds are already in the row"),"","back",this::sources);
  source=p;
 }
 String source="";
 /** Contents of a row: usually one feed, but any number can share it. */
 void mix(){
  mixing=false;
  startPage("mix",t("Ленты и карточки","Feeds and cards"),title.isEmpty()?t("Новый ряд","New row"):title);
  if(!feeds.isEmpty())plain(t("Готово","Done"),old.isEmpty()?t("К названию ряда","Continue to the name"):t("Сохранить и обновить ряд","Save and update the row"),"done",()->{
   if(old.isEmpty()){names();return;}
   db.pref.edit().putString(old,Feeds.join(feeds)).putInt("max:"+old,max).remove("ok:"+old).apply();load(true);
  });
  action(t("Добавить ленту","Add a feed"),feeds.isEmpty()?t("Из любого приложения","From any app"):t("Карточки будут идти по очереди","Cards will alternate"),"add",()->{mixing=true;sources();});
  String[] names=new String[limits.length];int at=0;
  for(int i=0;i<names.length;i++){names[i]=i==0?t("Все","All"):t("Не больше ","Up to ")+limits[i];if(limits[i]==max)at=i;}
  pick(t("Карточек в ряду","Cards in the row"),"feed",names,at,i->max=limits[i]);
  for(Feed f:feeds)row(f.name,f.app+t("  ·  OK убирает из ряда","  ·  OK removes it"),f.pkg,"",()->{feeds.remove(f);mix();},()->posters(f),false);
 }
 void names(){
  startPage("names",t("Название ряда","Row name"),names(feeds," + "));
  Feed first=feeds.get(0);
  String app=first.app.equalsIgnoreCase("kino.watch")?"Kino.Watch":first.app;
  String[] ready=feeds.size()>1?new String[]{names(feeds," + "),names(feeds,", ")}:new String[]{first.name,first.name+" · "+app};
  for(String s:ready)if(s.length()<=60)row(s,"",first.pkg,"",()->{title=s;positions();},null);
  action(t("Своё название","Custom name"),t("До 60 символов","Up to 60 characters"),"add",()->{
   EditText v=new EditText(this);v.setText(title.isEmpty()?first.name:title);
   v.setSingleLine();v.setSelectAllOnFocus(true);v.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(60)});
   new AlertDialog.Builder(this).setTitle(t("Название ряда","Row name")).setView(v).setNegativeButton(t("Отмена","Cancel"),null)
    .setPositiveButton(t("Далее","Next"),(d,i)->{String s=v.getText().toString().trim();if(!s.isEmpty()){title=s;positions();}}).show();
  });
  if(old.isEmpty())action(t("Ленты и карточки","Feeds and cards"),t("Добавить ещё ленту или ограничить число","Add another feed or limit the number"),"feed",this::mix);
 }
 void positions(){
  startPage("positions",t("Куда поставить?","Where to put it?"),title);
  TreeMap<String,String> map=layout();int start=old.isEmpty()?0:map.headMap(old).size();map.remove(old);
  ArrayList<String> keys=new ArrayList<>(map.keySet()),ids=new ArrayList<>(),places=new ArrayList<>();
  for(int i=0;i<=keys.size();i++){
   String before=i==0?null:keys.get(i-1),after=i==keys.size()?null:keys.get(i);
   String id=Generator.between(before,after);
   if(id==null)continue;
   String place=before==null?t("Над «Вашими приложениями»","Above “Your apps”"):i==1?t("Под «Вашими приложениями»","Below “Your apps”"):t("После «","After “")+map.get(before)+t("»","”");
   ids.add(id);places.add(place+(after==null?t(", в конце списка",", at the end of the list"):""));
  }
  TextView place=text("",19,white);place.setSingleLine(false);add(list,place,-1,-2,14);
  info(list,t("Кнопками вверх и вниз двигайте ряд в списке справа. OK ставит его на это место.","Up and down move the row in the list on the right. OK puts it there."));
  int[] at={Math.min(start,ids.size()-1)};
  Runnable show=()->{place.setText(places.get(at[0]));preview.setContentDescription(title+". "+places.get(at[0]));order(ids.get(at[0]));};
  preview.setFocusable(true);preview.setDefaultFocusHighlightEnabled(false);
  preview.setOnClickListener(v->{target=ids.get(at[0]);confirm();});
  preview.setOnKeyListener((v,code,e)->{
   int step=code==KeyEvent.KEYCODE_DPAD_UP?-1:code==KeyEvent.KEYCODE_DPAD_DOWN?1:0;
   if(step==0)return false;
   int to=at[0]+step;if(e.getAction()==KeyEvent.ACTION_DOWN&&to>=0&&to<ids.size()){at[0]=to;show.run();}
   return true;
  });
  show.run();preview.requestFocus();
 }
 void confirm(){
  startPage("confirm",t("Новый модуль","New module"),title);
  info(list,apps(feeds)+"  ·  "+names(feeds," + ")+"  ·  "+L.cards(Feeds.total(feeds,max)));
  info(list,target);
  boolean ready=Generator.ready();
  info(list,ready?t("Модуль появится в настройках Android. В списке приложений останется только менеджер.","The module appears in Android settings. Only the manager stays in the app list."):t("При первой сборке менеджер создаст на телевизоре ключ для подписи модулей.","The first build creates a key on this TV for signing the modules."));
  plain(ready?t("Собрать и установить","Build and install"):t("Создать ключ и собрать","Create a key and build"),t("Подтверждение в Android","Android will ask to confirm"),"install",()->build(!ready));
  if(db.wanted().contains(target))plain(t("Убрать из списка","Remove from the list"),t("Не устанавливать этот ряд","Do not install this row"),"remove",()->{
   Set<String> left=db.wanted();left.remove(target);db.pref.edit().putStringSet("want",left).apply();home();
  });else plain(t("Изменить позицию","Change place"),"","back",this::positions);
  order(target);
 }
 void build(boolean first){
  if(page.equals("busy"))return;
  if(first&&db.pref.contains("keyCreated")){toast(t("Ключ недоступен. Сборка остановлена","The key is unavailable. The build was stopped"));return;}
  String id=target,label=title,from=old,config=Feeds.join(feeds);int limit=max;
  startPage("busy",t("Сборка модуля","Building the module"),label);info(list,t("Проверяем подпись и имя пакета…","Checking the signature and package name…"));
  Feeds.queue.execute(()->{
   try{
    if(first)Generator.create(this);
    File apk=Generator.build(this,id,label);
    db.pref.edit().putString("title:"+id,label).putString(id,config).putInt("max:"+id,limit).remove("hash:"+id).putString("from:"+id,from).apply();
    runOnUiThread(()->{if(!isDestroyed()){pending=id;installPage();}});
   }catch(Throwable e){
    Log.e("GTVPM","Build failed",e);
    runOnUiThread(()->{if(!isDestroyed()){confirm();toast(t("Ошибка сборки: ","Build failed: ")+e.getClass().getSimpleName());}});
   }
  });
 }
 void installPage(){
  startPage("install",t("Модуль готов","The module is ready"),title);order(pending);
  if(!getPackageManager().canRequestPackageInstalls()){
   info(list,t("В настройках Android разрешите установку для Google TV Preview Manager, затем вернитесь назад.","Allow Google TV Preview Manager to install apps in Android settings, then come back."));
   action(t("Разрешить установку","Allow installation"),t("Открыть настройки Android","Open Android settings"),"settings",this::allow);
  }else{
   plain(t("Установить","Install"),title,"install",()->install(pending));
  }
  plain(t("Отмена","Cancel"),"","back",this::home);
 }
 void allow(){
  try{startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())));}
  catch(ActivityNotFoundException e){try{startActivity(new Intent(Settings.ACTION_SECURITY_SETTINGS));}catch(Exception ignore){toast(t("Откройте настройки безопасности","Open the security settings"));}}
 }
 void manage(String id){
  old=id;feeds=db.assignment(id);max=db.pref.getInt("max:"+id,0);title=db.slots.get(id);mixing=false;
  startPage("manage",title,feeds.isEmpty()?t("Источник не выбран","No source selected"):names(feeds," + "));moving=false;state(id);
  String prev=db.pref.getString("from:"+id,"");
  if(db.owns(prev)&&db.pref.getBoolean("ok:"+id,false))plain(t("Завершить перенос","Finish the move"),t("Удалить прежний модуль «","Remove the old module “")+db.label(prev)+t("»","”"),"done",()->remove(prev));
  if(!feeds.isEmpty()){
   action(t("Переместить","Move"),t("Поставить на другое место","Put it in another place"),"move",()->{moving=true;positions();});
   action(t("Переименовать","Rename"),t("Собрать замену с новым названием","Build a replacement with a new name"),"rename",this::names);
  }
  action(t("Ленты и карточки","Feeds and cards"),t("Сменить источник, добавить ленту, ограничить число","Change source, add a feed, limit the number"),"feed",this::mix);
  plain(t("Удалить ряд","Remove row"),t("Удаляется только этот модуль","Only this module is removed"),"remove",()->remove(id));
 }
 void remove(String id){
  if(!db.owns(id)){toast(t("Подпись модуля не подтверждена","This module is not recognised"));return;}
  try{startActivityForResult(new Intent(Intent.ACTION_DELETE,Uri.parse("package:"+id)).putExtra(Intent.EXTRA_RETURN_RESULT,true),43);}
  catch(Exception e){toast(t("Откройте настройки приложений для удаления","Open the app settings to remove it"));}
 }
 void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
 void load(boolean manual){
  int current=++serial;
  Feeds.queue.execute(()->{
   try{
    Feeds result=new Feeds(this);result.load();result.refresh(true);
    runOnUiThread(()->{
     if(isDestroyed()||current!=serial)return;
     db=result;
     if(page.equals("install")&&!pending.isEmpty()){
      if(db.installed.contains(pending)){String id=pending;pending="";manage(id);toast(db.pref.getBoolean("ok:"+id,false)?t("Ряд опубликован","The row is published"):t("Модуль установлен. Проверьте источник","The module is installed. Check its source"));}
      else installPage();
     }else if(page.equals("options"))options();
     else if(page.equals("backup"))backup();
     else if(page.equals("apps"))apps();
     else if(page.equals("updates"))updates();
     else{home();if(manual)toast(t("Обновление завершено","Update finished"));}
    });
   }catch(Exception e){Log.w("GTVPM","Load failed",e);runOnUiThread(()->{if(!isDestroyed()){home();toast(t("Не удалось прочитать каналы","The channels could not be read"));}});}
  });
 }
 public void onCreate(Bundle b){
  super.onCreate(b);scale=getResources().getDisplayMetrics().widthPixels/960f;
  db=new Feeds(this);empty=db.pref.getBoolean("empty",false);
  root=box(true);root.setPadding(dp(44),dp(22),dp(44),0);
  root.setClipToPadding(false);root.setClipChildren(false);
  root.setBackground(new LayerDrawable(new Drawable[]{
   new GradientDrawable(GradientDrawable.Orientation.TR_BL,new int[]{0xff1d4256,0xff101d31,0xff0a0f1a}),
   glow(0x5c4fc3d9,.92f,-.05f,520),glow(0x3d5b6cf0,.12f,1.05f,480)}));
  setContentView(root);startPage("loading",t("Загрузка лент","Loading feeds"),t("Проверка источников на телевизоре","Checking the sources on this TV"));
 }
 void permission(){
  startPage("permission",t("Доступ к лентам","Access to feeds"),t("Чтение списка телепрограмм","Reading TV listings"));
  info(list,t("Android хранит рекомендации в списке телепрограмм. Данные обрабатываются только на телевизоре.","Android keeps recommendations in the TV listings. The data is processed only on this TV."));
  action(t("Разрешить доступ","Allow access"),t("Открыть запрос Android","Open the Android prompt"),"done",()->requestPermissions(new String[]{Feeds.read},9));
  action(t("Настройки приложения","App settings"),"","settings",()->details(getPackageName()));
 }
 public void onResume(){
  super.onResume();
  if(checkSelfPermission(Feeds.read)!=0){permission();return;}
  if(page.equals("busy"))return;
  Feeds.schedule(this);load(false);
 }
 public void onStop(){
  super.onStop();
  // The process stays cached for background copying; views and posters are rebuilt by onResume.
  if(!page.equals("busy")){look++;root.removeAllViews();Posters.cache.evictAll();}
 }
 public void onBackPressed(){
  switch(page){
   case "busy":return;
   case "options":case "manage":home();break;
   case "updates":options();list.getChildAt(6).requestFocus();break;
   case "apps":case "backup":options();break;
   case "sources":if(mixing)mix();else home();break;
   case "mix":if(old.isEmpty()&&!feeds.isEmpty())names();else if(old.isEmpty())home();else manage(old);break;
   case "channels":sources();break;
   case "names":if(!old.isEmpty())manage(old);else if(source.isEmpty())home();else channels(source);break;
   case "positions":if(moving)manage(old);else names();break;
   case "confirm":if(db.wanted().contains(target))home();else positions();break;
   case "install":home();break;
   default:finish();
  }
 }
}
