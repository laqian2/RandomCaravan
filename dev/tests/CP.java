package me.qian2.caravan;
import mock.M;import org.bukkit.*;import org.bukkit.entity.*;import java.util.*;
/** 羅盤：哪些會賣、指定哪一件、別的插件沒裝時不出現。 */
public class CP{static void ok(boolean b,String s){System.out.println((b?"PASS ":"FAIL ")+s);}
public static void main(String[] z)throws Exception{U.clean();var p=new CaravanPlugin();p.onEnable();
ok(p.special.has("compass"),"compass: category is loaded");
ok(p.special.entries("compass").size()==1,"compass: the encounter compass is hidden without RandomEncounters");
boolean only=true;for(int i=0;i<200;i++)only&=p.special.pick("compass").id().equals("caravan");ok(only,"compass: never picks what cannot be made");
ok(p.make("compass caravan")!=null,"compass: one exact item");ok(p.make("compass encounter")==null,"compass: missing plugin gives nothing");ok(p.make("compass nothing")==null&&p.make("nothing here")==null,"compass: unknown names give nothing");
var all=p.oddities.kinds();ok(all.contains("compass"),"compass: merchants can carry it");
int n=0;for(int i=0;i<3000;i++){var used=new HashSet<String>();var g=p.oddities.random(used,null,p.getConfig().getStringList("merchants.types.curio.oddities"));if(used.contains("compass"))n++;}
System.out.println("INFO curio picks compass "+n/30.0+"%");ok(n>60&&n<400,"compass: not too common "+n);
}}
