package me.qian2.caravan;
import mock.M;import org.bukkit.*;import org.bukkit.entity.*;import java.util.*;
/** 玩家待在營地裡看很久，大家會不會越擠越密。 */
public class CR{static void ok(boolean b,String s){System.out.println((b?"PASS ":"FAIL ")+s);}
static int crowd(List<Mob> all){int most=0;for(Mob e:all){int n=0;for(Mob o:all)if(e.getLocation().distanceSquared(o.getLocation())<4)n++;most=Math.max(most,n);}return most;}
public static void main(String[] z)throws Exception{U.clean();var p=new CaravanPlugin();p.onEnable();Player a=M.ent(Player.class,new Location(M.world,100,64,100));M.players.clear();M.players.add(a);
for(String how:new String[]{"away","fire","gaze"}){double sum=0;int top=0,late=0,n=0;for(int v=0;v<12;v++){p.onCommand(a,null,"",new String[]{"come","large"});var c=AC.a(p);var all=new ArrayList<Mob>();for(Entity e:M.ents.values())if(e.isValid()&&e instanceof Mob m&&!(e instanceof TraderLlama)&&c.role(e.getUniqueId())!=Caravan.Role.SHOW)all.add(m);
 double cx=c.center.getX(),cz=c.center.getZ();Location l=how.equals("away")?new Location(M.world,cx+25,64,cz+25):new Location(M.world,cx,64,cz+5.5);l.setYaw(180);for(int i=0;i<12000;i++){if(how.equals("gaze")&&i%40==0)l.setYaw(180+(float)(Math.sin(i/200.0)*35));M.state.get(a.getUniqueId()).put("loc",l);c.step();if(i%20==0){int k=crowd(all);sum+=k;n++;top=Math.max(top,k);if(k>=5)late++;}}
 p.onCommand(a,null,"",new String[]{"go"});}
 System.out.printf("CROWD %s mean %.2f top %d, five or more within 2 blocks %.1f%%%n",how,sum/n,top,late*100.0/n);ok(late<n/20,"crowd: "+how);}}}
