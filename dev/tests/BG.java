package me.qian2.caravan;
import mock.M;import org.bukkit.*;import org.bukkit.entity.*;import java.util.*;
/** 大件只停在平地上，輪子底下不墊木樁。 */
public class BG{static void ok(boolean b,String s){System.out.println((b?"PASS ":"FAIL ")+s);}
public static void main(String[] z)throws Exception{U.clean();var p=new CaravanPlugin();p.onEnable();
Map<String,java.util.function.BiFunction<Integer,Integer,Integer>> t=new LinkedHashMap<>();t.put("flat",(a,b)->63);t.put("slope",(a,b)->63+Math.floorDiv(b,4));t.put("terrace",(a,b)->63+Math.floorDiv(a+3,7));t.put("steep",(a,b)->63+Math.floorDiv(b,2));
for(var e:t.entrySet()){M.hm=e.getValue();int big=0,bad=0,wag=0,n=0;for(CampSize s:CampSize.values())for(int k=0;k<60;k++){Layout l=Planner.here(p,new Location(M.world,.5,M.hm.apply(0,0)+1,.5),new Layout(s,null,k*37L));n++;for(var q:l.props)if(q.kind().big()){big++;if(q.kind()==Layout.Kind.WAGON)wag++;int lo=999,hi=-999;for(int x=-20;x<=20;x++)for(int y=-20;y<=20;y++)if(q.covers(x,y)){lo=Math.min(lo,M.hm.apply(x,y));hi=Math.max(hi,M.hm.apply(x,y));}if(hi!=lo)bad++;}}
System.out.println("INFO "+e.getKey()+" big "+big/(double)n+" per camp, wagons "+wag);ok(bad==0,"big: level ground only on "+e.getKey()+" "+bad+"/"+big);}
}}
