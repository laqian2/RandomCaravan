package me.danny.caravan;
import mock.M;import org.bukkit.*;import org.bukkit.entity.*;import org.bukkit.event.entity.*;import java.util.*;
/** 護衛砍怪物。 */
public class WT{static void ok(boolean b,String s){System.out.println((b?"PASS ":"FAIL ")+s);}
static Caravan c;static CaravanPlugin p;static Player a;
static Monster mob(double x,double z,String... kv){Monster m=M.ent(Monster.class,new Location(M.world,c.center.getX()+x,64,c.center.getZ()+z));for(int i=0;i<kv.length;i+=2)M.state.get(m.getUniqueId()).put(kv[i],kv[i+1]);return m;}
static List<Mob> guards()throws Exception{var f=Caravan.class.getDeclaredField("guards");f.setAccessible(true);return (List<Mob>)f.get(c);}
static long on(Entity e)throws Exception{return guards().stream().filter(g->c.chasing(g.getUniqueId())&&e.equals(g.getTarget())).count();}
static void sec(int n){for(int i=0;i<n;i++){for(int k=0;k<20;k++)c.step();c.tick();}}
static void set(Entity e,String k,Object v){M.state.get(e.getUniqueId()).put(k,v);}
static void near(Entity... e){M.near=List.of(e);}
static boolean idle()throws Exception{return !c.chasing()&&guards().stream().allMatch(g->g.getTarget()==null);}
public static void main(String[] z)throws Exception{U.clean();p=new CaravanPlugin();p.onEnable();a=M.ent(Player.class,new Location(M.world,100,64,100));M.players.clear();M.players.add(a);
p.onCommand(a,null,"",new String[]{"come","large"});c=AC.a(p);sec(2);
Monster m=mob(18,0);near(m);sec(1);ok(on(m)==2,"watch: two guards go for a monster near the camp "+on(m));
ok(guards().stream().filter(g->c.chasing(g.getUniqueId())).allMatch(g->Boolean.TRUE.equals(M.state.get(g.getUniqueId()).get("setAware"))),"watch: they may move");
Mob one=guards().stream().filter(g->c.chasing(g.getUniqueId())).findFirst().get(),other=guards().stream().filter(g->!c.chasing(g.getUniqueId())).findFirst().get();
var l=new CaravanListener(p);
var t=new EntityTargetEvent(one,m);l.onTarget(t);ok(!t.isCancelled(),"watch: targeting the monster is allowed");
t=new EntityTargetEvent(one,a);l.onTarget(t);ok(t.isCancelled(),"watch: a chasing guard cannot turn on a peaceful player");
t=new EntityTargetEvent(m,one);l.onTarget(t);ok(t.isCancelled(),"watch: monsters still ignore guards");
// 追的時候 CampLife 不拉回來
Location out=c.center.clone().add(20,0,3);one.teleport(out);sec(1);ok(Math.sqrt(one.getLocation().distanceSquared(out))<0.01,"watch: nobody drags a chasing guard back");
set(m,"valid",false);near();double max=0;c.tick();ok(idle(),"watch: monster gone, targets cleared");Location was=one.getLocation();
for(int i=0;i<400;i++){c.step();Location n=one.getLocation();max=Math.max(max,Math.hypot(n.getX()-was.getX(),n.getZ()-was.getZ()));was=n;}
ok(max<0.25&&Math.abs(was.getX()-c.center.getX())<=c.size.w+.01&&Math.abs(was.getZ()-c.center.getZ())<=c.size.d+.01,"watch: walks back into camp, longest step "+max);
Object[][] no={{"setCustomName","Bob"},{"tags",Set.of("random_encounters")},{"isInsideVehicle",true},{"isLeashed",true},{"far",false},{"type",EntityType.valueOf("WARDEN")},{"type",EntityType.valueOf("ENDERMAN")}};
for(Object[] k:no){Monster n=mob(5,9);set(n,(String)k[0],k[1]);near(n);sec(2);ok(idle(),"watch: left alone when "+k[0]+" "+k[1]);
 if(k[1] instanceof EntityType&&k[1].toString().equals("ENDERMAN")||k[0].equals("far")){set(n,"setTarget",a);sec(1);ok(on(n)==2,"watch: but not once it is after a player");set(n,"valid",false);sec(1);}else if(k[0].equals("setCustomName")||k[0].equals("tags")){set(n,"setTarget",a);sec(1);ok(idle(),"watch: not even when it is after a player");}}
M.sight=false;Monster hid=mob(6,9);near(hid);sec(2);ok(idle(),"watch: behind a wall, left alone");M.sight=true;
sec(1);ok(on(hid)==2,"watch: seen");sec(5);ok(idle(),"watch: gives up when it gets nowhere");sec(3);ok(idle(),"watch: and does not start again at once");sec(5);ok(on(hid)==2,"watch: tries again later");
c.provoke(a);ok(!c.chasing()&&guards().stream().allMatch(g->a.equals(g.getTarget())),"watch: a fight with a player comes first");sec(3);ok(guards().stream().allMatch(g->a.equals(g.getTarget())),"watch: and stays first");c.forgive(a);set(hid,"valid",false);near();sec(2);ok(idle(),"watch: calm again");
Monster[] lot=new Monster[9];for(int i=0;i<9;i++)lot[i]=mob(i,9);near(lot);sec(1);ok(guards().stream().filter(g->c.chasing(g.getUniqueId())).count()>=4,"watch: many monsters keep most guards busy");
M.players.clear();sec(1);ok(idle(),"watch: nobody around, nobody fights");M.players.add(a);sec(1);
p.getConfig().set("guard-monsters",false);sec(1);ok(idle(),"watch: switch off");p.getConfig().set("guard-monsters",true);sec(1);ok(c.chasing(),"watch: switch on");near();
p.leave(c,"§7","depart");ok(M.ents.values().stream().noneMatch(e->e.isValid()&&e.getScoreboardTags().contains(Camp.TAG)),"watch: nothing left behind");
}}
