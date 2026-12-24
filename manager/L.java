package local.gtvpm.manager;
import android.content.*;
import java.util.*;

/** Two interface languages, both written next to each other at the place of use. */
final class L {
 static boolean en;
 static void init(Context c){en=english(Feeds.prefs(c).getString("lang",""),Locale.getDefault().getLanguage());}
 static boolean english(String choice,String system){
  return choice.equals("en")||!choice.equals("ru")&&!Arrays.asList("ru","uk","kk").contains(system);
 }
 static String t(String ru,String english){return en?english:ru;}
 static String n(int n,String one,String few,String many,String english){
  int a=n%10,b=n%100;
  return n+" "+(en?english+(n==1?"":"s"):a==1&&b!=11?one:a>=2&&a<=4&&(b<12||b>14)?few:many);
 }
 static String cards(int n){return n(n,"карточка","карточки","карточек","card");}
 /** Minutes; 0 means never. */
 static String period(int m){
  return m==0?t("Не обновлять","Never"):m<60?n(m,"минута","минуты","минут","minute"):m<=1440?n(m/60,"час","часа","часов","hour"):n(m/1440,"день","дня","дней","day");
 }
 static String ago(long ms){
  int m=(int)Math.max(0,ms/60000);if(m==0)return t("только что","just now");
  String s=m<60?n(m,"минуту","минуты","минут","minute"):m<1440?n(m/60,"час","часа","часов","hour"):n(m/1440,"день","дня","дней","day");
  return s+t(" назад"," ago");
 }
}
