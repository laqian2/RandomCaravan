package me.danny.caravan;
import mock.M;import org.bukkit.*;import org.bukkit.entity.*;import org.bukkit.inventory.*;import java.util.*;import java.nio.file.*;
public class H{static void ok(boolean b,String s){System.out.println((b?"PASS ":"FAIL ")+s);}static CaravanPlugin p;static Player a;
static String cmd(String... c){M.log.clear();p.onCommand(a,null,"",c);return String.join(" / ",M.log).replaceAll("§.","");}
static List<Entity> live(Class<?> c){return M.ents.values().stream().filter(e->c.isInstance(e)&&e.isValid()).toList();}
static List<String> goods(){List<String> o=new ArrayList<>();for(var s:AC.a(p).shelves()){o.add(String.valueOf(s.name()));for(var r:s.trades())o.add(r.getResult()+" "+r.getUses()+"/"+r.getMaxUses()+r.getIngredients());}return o;}
static void sec(int n)throws Exception{var m=CaravanPlugin.class.getDeclaredMethod("everySecond");m.setAccessible(true);for(int i=0;i<n;i++)m.invoke(p);}
public static void main(String[] z)throws Exception{U.clean();p=new CaravanPlugin();p.onEnable();a=M.ent(Player.class,new Location(M.world,100,64,100));M.players.add(a);
 System.out.println(cmd("stay","2"));ok(p.home.set()&&AC.a(p)!=null&&p.home.days()==2,"home: stay 2 settles here");
 ok(Math.hypot(AC.a(p).center.getX()-100,AC.a(p).center.getZ()-100)<2,"home: exactly where the player stands");
 var g=goods();sec(1500);ok(AC.a(p)!=null&&goods().equals(g),"home: still there after 25 min, same goods");System.out.println(cmd("where"));
 var r=AC.a(p).shelves().get(0).trades().get(0);r.setUses(1);g=goods();int before=live(WanderingTrader.class).size();
 p.onDisable();ok(live(WanderingTrader.class).isEmpty()&&live(BlockDisplay.class).isEmpty()&&M.tickets==0,"home: server stop leaves nothing in the world");
 p=new CaravanPlugin();p.onEnable();M.log.clear();sec(5);if(AC.a(p)==null||!goods().equals(g)){System.out.println("DIFF "+(AC.a(p)==null?"closed":""));if(AC.a(p)!=null){var n=goods();for(int i=0;i<Math.max(n.size(),g.size());i++)if(i>=n.size()||i>=g.size()||!n.get(i).equals(g.get(i))){System.out.println(" old "+(i<g.size()?g.get(i):"-")+" new "+(i<n.size()?n.get(i):"-"));break;}}}ok(AC.a(p)!=null&&live(WanderingTrader.class).size()==before&&goods().equals(g),"home: same shelves and sold counts after restart");ok(M.log.isEmpty(),"home: restart is quiet");
 var old=AC.a(p);M.log.clear();sec(880);ok(AC.a(p)==old,"home: not yet restocked");M.state.get(live(WanderingTrader.class).get(0).getUniqueId()).put("trading",true);sec(60);ok(AC.a(p)==old,"home: waits while someone is trading");
 for(Entity e:live(WanderingTrader.class))M.state.get(e.getUniqueId()).put("trading",false);sec(1);ok(AC.a(p)!=old&&!goods().equals(g)&&live(WanderingTrader.class).size()==before,"home: new goods after 2 days: "+M.log);
 System.out.println(cmd("stay","5"));ok(p.home.days()==5&&AC.a(p)!=null,"home: stay again only changes days");
 for(Mob m:new ArrayList<>(live(Mob.class).stream().map(e->(Mob)e).toList()))if(AC.a(p).role(m.getUniqueId())!=null&&AC.a(p).role(m.getUniqueId()).name().equals("CAPTAIN")){}
 M.log.clear();p.leave(AC.a(p),"§c","beaten");System.out.println(M.log);sec(600);ok(AC.a(p)==null&&p.home.set(),"home: beaten merchants stay away: "+cmd("where"));
 p.onDisable();p=new CaravanPlugin();p.onEnable();sec(120);ok(AC.a(p)==null,"home: still away after a restart");sec(3000);ok(AC.a(p)!=null,"home: back with new stock");
 M.hm=(x,y)->Math.floorMod(x,4)==0?66:63;M.state.get(a.getUniqueId()).put("loc",new Location(M.world,400,64,400));old=AC.a(p);System.out.println(cmd("stay"));ok(AC.a(p)==old,"home: refuses a spot with no room, old home kept");M.hm=(x,y)->63;
 System.out.println(cmd("stay"));ok(AC.a(p).center.getX()>390&&live(WanderingTrader.class).size()==before,"home: moving to a new spot");
 System.out.println(cmd("go"));ok(!p.home.set()&&AC.a(p)==null&&!Files.exists(Path.of("/tmp/x/home.yml"))&&M.tickets==0,"home: go ends it");
 cmd("come");sec(17*60);ok(AC.a(p)==null,"home: random visits leave on time again");boolean came=false;for(int i=0;i<200000&&!came;i++){sec(1);came=AC.a(p)!=null;}ok(came,"home: random visits are back");cmd("go");
 String h=cmd("help");System.out.println(h);ok(h.contains("qian2"),"author shown");U.clean();
}}
