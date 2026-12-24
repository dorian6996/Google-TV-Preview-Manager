package local.gtvpm.manager;
import java.util.*;
/** Plain-JVM check of logic that needs no device: ./check.sh */
class Check {
 static void is(boolean ok,String what){if(!ok)throw new AssertionError(what);}
 public static void main(String[] a){
  is(Updates.newer("0.10","0.9"),"numeric, not text");is(Updates.newer("v1.0","0.9.9"),"v prefix");
  is(!Updates.newer("0.4","0.4.0"),"equal");is(!Updates.newer("0.3","0.4"),"older");is(!Updates.newer("","0.4"),"empty");is(!Updates.newer("0.5-beta","0.4"),"non-numeric");
  String[] keys={null,"app.kinowatch.probe","com.google.android.youtube.tv","ru.mts.mtstv","watch.kino",null};
  for(int i=1;i<keys.length;i++){
   String id=Generator.between(keys[i-1],keys[i]);is(id!=null,"slot "+i);
   is(keys[i-1]==null||id.compareTo(keys[i-1])>0,"after "+keys[i-1]);is(keys[i]==null||id.compareTo(keys[i])<0,"before "+keys[i]);
  }
  is(L.cards(1).equals("1 карточка")&&L.cards(3).endsWith("карточки")&&L.cards(11).endsWith("карточек")&&L.cards(21).endsWith("карточка"),"plural");
  is(L.period(30).equals("30 минут")&&L.period(60).equals("1 час")&&L.period(1440).equals("24 часа")&&L.period(2880).equals("2 дня")&&L.period(43200).equals("30 дней"),"periods");
  is(L.ago(-5).equals("только что")&&L.ago(61000).equals("1 минуту назад")&&L.ago(7200000).equals("2 часа назад"),"ago");
  is(!L.english("","uk")&&!L.english("","kk")&&L.english("","de")&&L.english("en","ru")&&!L.english("ru","de"),"language choice");
  is(Feeds.mix(Arrays.asList(Arrays.asList(1,2,3),Arrays.asList(7)),50).equals(Arrays.asList(1,7,2,3)),"mix keeps all");
  is(Feeds.mix(Arrays.asList(Arrays.asList(1,2,3),Arrays.asList(7,8)),3).equals(Arrays.asList(1,7,2)),"mix limit");
  is(Feeds.valid("")&&Feeds.valid("watch.kino|5|A|b")&&Feeds.valid("a.b|5|x\na.c|-1|y")&&!Feeds.valid("a.b|x|y")&&!Feeds.valid("a.b|5|x\n"),"feed list");
  is(Generator.valid("a.gtvpm.r2995141a54d3")&&!Generator.valid("../a.gtvpm.r2995141a54d3")&&!Generator.valid("com.evil"),"module name");
  is(Feeds.periods().get(0)==0&&Feeds.periods().get(1)==30&&Feeds.periods().get(Feeds.periods().size()-1)==43200,"interval order");
  is(Updates.newer("v1.0.0","0.5")&&!Updates.newer("1.1.0-beta","1.0.0")&&!Updates.newer("1.1.","1.0.0"),"stable versions");
  System.out.println("OK");
 }
}
