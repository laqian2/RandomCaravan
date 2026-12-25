package me.danny.caravan;
import mock.M;import org.bukkit.*;import org.bukkit.entity.*;import org.bukkit.inventory.*;import org.bukkit.event.player.*;import java.util.*;
public class MC{static void ok(boolean b,String s){System.out.println((b?"PASS ":"FAIL ")+s);}static CaravanPlugin p;
static Player who(double x,double z){Player a=M.ent(Player.class,new Location(M.world,x,64,z));M.players.add(a);return a;}
static void at(Player a,double x,double z){M.state.get(a.getUniqueId()).put("loc",new Location(M.world,x,64,z));}
static String c(Player a,String l){M.log.clear();p.onCommand(a,null,"",l.split(" "));return String.join(" / ",M.log.stream().map(String::valueOf).toList()).replaceAll("§.","");}
static void sec(int n){for(int i=0;i<n;i++)M.timers.get(M.timers.size()-SLOT).run();}static int SLOT;
static void fresh()throws Exception{U.clean();M.timers.clear();p=new CaravanPlugin();p.onEnable();p.getConfig().set("on-the-road",0);SLOT=M.timers.size();}
@SuppressWarnings("unchecked") static <T> List<T> f(Caravan c,String n)throws Exception{var f=Caravan.class.getDeclaredField(n);f.setAccessible(true);return (List<T>)f.get(c);}
public static void main(String[] z)throws Exception{M.players.clear();fresh();
Player a=who(0,0),b=who(5000,0),d=who(5020,10);
ok(p.visits.groups().size()==2,"groups: players far apart are separate");double solo=p.visits.chance(List.of(a)),two=p.visits.chance(List.of(b,d));ok(two>solo,"groups: a crowd raises the chance "+solo+" "+two);
sec(1300);ok(p.visits.chance(List.of(a))>solo,"groups: staying long raises the chance "+p.visits.chance(List.of(a)));at(a,300,0);sec(2);ok(p.visits.chance(List.of(a))==solo,"groups: walking away starts over");
fresh();p.getConfig().set("spawn.chance",100);int most=0;boolean apart=true;for(int i=0;i<700;i++){sec(1);most=Math.max(most,p.camps.size());for(var x:p.camps)for(var y:p.camps)if(x!=y&&Visits.within(x.center,y.center,400))apart=false;}
ok(most==2&&apart,"visits: both places get their own caravan "+most);Player e=who(10000,0),g=who(15000,0),h=who(20000,0);for(int i=0;i<700;i++){sec(1);most=Math.max(most,p.camps.size());}ok(most==3,"visits: never more than the limit "+most);
Player n=who(5000,300);M.players.remove(b);M.players.remove(d);sec(2);
String w=c(a,"where");System.out.println("SAY "+w);ok(w.split("還會停留|駐點中").length-1==p.camps.size(),"where: lists every caravan");
c(a,"come");int before=p.camps.size();var near=p.near(a.getLocation(),1e9);String s=c(a,"go");ok(p.camps.size()==before-1&&!p.camps.contains(near)&&s.contains("go all"),"go: only the nearest leaves "+s);c(a,"go all");ok(p.camps.isEmpty(),"go all: everyone leaves");
// 駐點 + 隨機
M.players.clear();M.players.add(a);M.players.add(e);at(a,0,0);fresh();c(a,"stay 3");c(e,"come");ok(p.camps.size()==2&&p.home.here!=null&&p.wandering()==1,"stay: another one can visit elsewhere");var home=p.home.here;var other=p.camps.stream().filter(x->x!=home).findFirst().get();
c(e,"go");ok(p.camps.size()==1&&p.home.set()&&p.home.here==home,"stay: sending the visitor away keeps the home");c(a,"refresh");ok(p.home.here!=home&&p.camps.size()==1,"stay: refresh restocks it");c(e,"come");other=p.camps.stream().filter(x->x!=p.home.here).findFirst().get();
// 打架只惹到那一支
other.provoke(e);ok(other.isHostile(e.getUniqueId())&&!p.home.here.isHostile(e.getUniqueId()),"fight: only that caravan gets angry");p.leave(other,"","beaten");ok(p.home.here!=null&&p.camps.size()==1&&p.grudges.grudge(e.getUniqueId())==1&&p.grudges.grudge(a.getUniqueId())==0,"fight: the settled one is not affected");
p.home.restock();ok(p.home.here.revenge==0,"avengers: stay calm when the raider is far away");c(e,"come");other=p.camps.stream().filter(x->x!=p.home.here).findFirst().get();ok(other.revenge==1,"avengers: come where the raider is");p.home.save();
var q=new CaravanPlugin();M.timers.clear();q.onEnable();for(int i=0;i<8;i++)M.timers.get(0).run();ok(q.home.here!=null&&q.camps.size()==1,"restart: the settled caravan comes back once");
// 特價
M.players.clear();M.players.add(a);fresh();boolean good=true;int sales=0,shouts=0;String why="";double low=1,high=0;for(int v=0;v<25;v++){c(a,"come");var k=AC.a(p);for(var t:Caravan0.merchants(k))M.state.get(t.getUniqueId()).put("loc",a.getLocation());M.log.clear();for(int i=0;i<60*17&&p.camps.contains(k);i++)k.tick();for(String l:M.log)if(l.contains("綠寶石"))shouts++;int here=0;
 for(var t:Caravan0.merchants(k)){k.charge(a,t);for(var r:t.getRecipes()){int sp=r.getSpecialPrice();if(sp<0){here++;var one=r.getIngredients().get(0);int unit=one.getType()==Material.EMERALD_BLOCK?9:1;int full=0;for(var i:r.getIngredients())full+=i.getAmount()*(i.getType()==Material.EMERALD_BLOCK?9:1);double off=-sp*unit/(double)full;low=Math.min(low,off);high=Math.max(high,off);if(one.getAmount()+sp<1){good=false;why="free";}}}}
 if(here<1||here>3){good=false;why="on sale "+here;}sales+=here;c(a,"go");sec(3);p.visits.reset();}
ok(good&&shouts>20&&low>.05&&high<.6,"sale: 1 to 3 unsold goods get cheaper each visit. total "+sales+" shouts "+shouts+" off "+low+"-"+high+" "+why);
c(a,"come");var k=AC.a(p);for(int i=0;i<300;i++)k.tick();p.grudges.robbed(a,100);p.grudges.visit(a.getLocation());for(var t:Caravan0.merchants(k)){k.charge(a,t);for(var r:t.getRecipes())if(r.getSpecialPrice()<0)good=false;}ok(good,"sale: not for outlaws");p.grudges.clear(a.getUniqueId());
for(String kk:List.of("players","compare","now","sky","goods","trip","tales","raid"))p.getConfig().set("gossip-talk.kinds."+kk,0);M.log.clear();for(int i=0;i<40;i++)p.gossip.tell(a,"lang:merchant.0",k);Set<String> said=new LinkedHashSet<>(M.log);for(String l:said)System.out.println("SAY "+l);ok(said.size()>=8&&said.stream().noneMatch(l->l.contains("%")||l.contains("gossip.")||l.contains("lang:")),"gossip: unsold and sale lines "+said.size());
// 號角
fresh();var horn=p.oddities.make("horn");System.out.println("HORN "+horn.item().getType()+" "+horn.item().m+" "+horn.price()+" "+horn.barter());ok(Horns.calls(horn.item())&&!Horns.calls(p.oddities.make("sound").item())&&!Horns.calls(new ItemStack(Material.GOAT_HORN,1)),"horn: only the special one counts");
M.log.clear();p.horns.onUse(new PlayerInteractEvent(a,null,horn.item()));ok(p.camps.size()==1&&M.log.toString().contains("回應"),"horn: calls a caravan "+M.log.get(0));M.log.clear();Thread.sleep(1050);p.horns.onUse(new PlayerInteractEvent(a,null,horn.item()));ok(p.camps.size()==1&&M.log.toString().contains("不用再叫"),"horn: points the way when one is near, no restock "+M.log);
c(a,"go");M.log.clear();p.horns.blow(a);Thread.sleep(1050);M.log.clear();p.horns.blow(a);ok(p.camps.isEmpty()&&M.log.toString().contains("分鐘"),"horn: cooldown "+M.log);var q2=new CaravanPlugin();M.timers.clear();q2.onEnable();M.log.clear();q2.horns.blow(a);ok(q2.camps.isEmpty()&&M.log.toString().contains("分鐘"),"horn: cooldown survives a restart");M.log.clear();M.players.add(e);q2.horns.blow(e);ok(q2.camps.size()==1,"horn: cooldown is per player");
int seen=0;for(int v=0;v<800;v++){AC.drop(p);c(a,"come");for(var x:AC.a(p).shelves())if(x.keys().contains("ODD_HORN"))seen++;c(a,"go");}System.out.println("HORN seen in "+seen/8.+"% of visits");ok(seen>30&&seen<240,"horn: sold now and then");
U.clean();}}
class Caravan0{@SuppressWarnings("unchecked") static List<WanderingTrader> merchants(Caravan c)throws Exception{var f=Caravan.class.getDeclaredField("merchants");f.setAccessible(true);return (List<WanderingTrader>)f.get(c);}}
