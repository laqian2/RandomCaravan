package me.qian2.caravan;
import mock.M;import org.bukkit.*;import org.bukkit.entity.*;import java.util.*;
/** 多久來一次。FQ 小時數 人數 走不走動。 */
public class FQ{static void ok(boolean b,String s){System.out.println((b?"PASS ":"FAIL ")+s);}
static double[] run(int people,boolean roam,int hours,String visits)throws Exception{U.clean();var p=new CaravanPlugin();p.onEnable();p.getConfig().set("visits",visits);M.players.clear();List<Player> all=new ArrayList<>();for(int i=0;i<people;i++){Player a=M.ent(Player.class,new Location(M.world,100+i*5,64,100));M.players.add(a);all.add(a);}
 Set<Object> seen=Collections.newSetFromMap(new IdentityHashMap<>());List<Integer> at=new ArrayList<>();int road=0;var f=Roads.class.getDeclaredField("trips");f.setAccessible(true);
 for(int s=0;s<hours*3600;s++){if(roam&&s%600==0){int k=s/600;for(int i=0;i<people;i++)M.state.get(all.get(i).getUniqueId()).put("loc",new Location(M.world,100+i*5+k*250,64,100));}
  p.visits.everySecond();for(var c:new ArrayList<>(p.camps))if(c.road==null&&--c.secondsLeft<=0)p.leave(c,"","depart");
  for(Object t:new ArrayList<>((List<?>)f.get(p.roads))){if(seen.add(t)){at.add(s);road++;ends.put(t,s+1500);}else if(ends.get(t)<=s){((List<?>)f.get(p.roads)).remove(t);}}
  for(var c:p.camps)if(seen.add(c))at.add(s);}
 int min=99999;for(int i=1;i<at.size();i++)min=Math.min(min,at.get(i)-at.get(i-1));return new double[]{hours*60.0/Math.max(1,at.size()),min/60.0,road,at.size()};}
static Map<Object,Integer> ends=new IdentityHashMap<>();
public static void main(String[] z)throws Exception{String[] n={"1 人待在家","1 人到處走","3 人一起待著"};int[] who={1,1,3};boolean[] go={false,true,false};
 for(int i=0;i<3;i++){double[] r=run(who[i],go[i],300,"normal");System.out.printf("INFO %s：平均 %.0f 分鐘一支，最短隔 %.0f 分鐘，趕路 %.0f／%.0f%n",n[i],r[0],r[1],r[2],r[3]);ok(r[1]>=60,"often: at least an hour apart, "+n[i]+" "+Math.round(r[1]));ok(r[0]<240,"often: they still come "+Math.round(r[0]));}
 double[] m=run(1,false,100,"many"),f=run(1,false,300,"few");System.out.printf("INFO many 平均 %.0f，few 平均 %.0f%n",m[0],f[0]);ok(m[0]<f[0]/2,"often: many and few differ");}
}
