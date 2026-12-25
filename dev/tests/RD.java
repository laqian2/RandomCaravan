package me.danny.caravan;
import mock.M;import org.bukkit.*;import org.bukkit.entity.*;import java.util.*;
/** 趕路的商團。 */
public class RD{static void ok(boolean b,String s){System.out.println((b?"PASS ":"FAIL ")+s);}
static int live(Class<?> c){int n=0;for(Entity e:M.ents.values())if(c.isInstance(e)&&e.isValid())n++;return n;}
static void cmd(CaravanPlugin p,Player a,String... s){p.onCommand(a,null,"",s);}
static Caravan c(CaravanPlugin p){return p.camps.isEmpty()?null:p.camps.get(0);}
/** 跑幾秒，照伺服器的順序。 */
static void run(CaravanPlugin p,int sec){for(int i=0;i<sec;i++){for(int k=0;k<20;k++){for(Caravan x:new ArrayList<>(p.camps))x.step();p.roads.step();}p.roads.everySecond();}}
static double d(Location a,Location b){return Math.hypot(a.getX()-b.getX(),a.getZ()-b.getZ());}
static void put(Player a,double x,double z){a.teleport(new Location(M.world,x,64,z));}
public static void main(String[] z)throws Exception{U.clean();M.towns=false;var p=new CaravanPlugin();p.onEnable();Player a=M.ent(Player.class,new Location(M.world,100,64,100));M.players.add(a);
M.log.clear();cmd(p,a,"come","road");ok(p.roads.count()==1&&p.wandering()==1&&M.log.toString().contains("趕路"),"road: come road starts one");
run(p,4);Caravan c=c(p);ok(c!=null&&c.road!=null&&live(WanderingTrader.class)>=3&&live(Raider.class)>=3&&live(TraderLlama.class)==1,"road: appears and walks, "+live(WanderingTrader.class)+" traders "+live(Raider.class)+" guards");ok(M.tickets==0,"road: no chunk tickets while walking");ok(live(BlockDisplay.class)>=12,"road: brings a cart "+live(BlockDisplay.class));
{Location was=c.center.clone();Map<Entity,Location> last=new HashMap<>();double jump=0,wide=0;for(int i=0;i<600;i++){c.step();p.roads.step();if(i%20==0)p.roads.everySecond();if(c(p)!=c)break;for(Entity e:M.ents.values())if(e.isValid()&&e instanceof Mob){Location l=e.getLocation(),o=last.put(e,l);if(o!=null)jump=Math.max(jump,d(l,o));wide=Math.max(wide,d(l,c.center));}}
 ok(d(was,c.center)>40,"road: covers ground "+Math.round(d(was,c.center)));ok(jump<0.6,"road: nobody jumps "+jump);ok(wide<20,"road: stays together "+Math.round(wide));}
// 停下來做生意
{c.road.stop();for(int i=0;i<12;i++)c.step();Location was=c.center.clone();for(int i=0;i<100;i++)c.step();ok(d(was,c.center)<0.3,"road: stops when asked");for(int i=0;i<200;i++)c.step();ok(d(was,c.center)>5,"road: walks on after a while");M.log.clear();for(Entity e:M.ents.values())if(e.isValid()&&e instanceof WanderingTrader&&c.isLeader(e.getUniqueId()))p.roads.ask(a,c,e.getUniqueId());ok(M.log.toString().contains("商隊長"),"road: the leader tells where they go "+M.log);}
// 收起來再出現，貨一樣
{String shelf=c.shelves().stream().map(s->String.valueOf(s.name())+s.keys()).toList().toString();var r=c.shelves().get(0).trades().get(0);r.setUses(1);put(a,9000,9000);run(p,3);ok(c(p)==null&&live(Mob.class)==0&&live(BlockDisplay.class)==0&&p.roads.count()==1,"road: folds away when nobody is near "+live(Mob.class));
 Location at=p.roads.list().get(0).at();put(a,at.getX()+50,at.getZ());run(p,20);c=c(p);ok(c!=null&&c.shelves().stream().map(s->String.valueOf(s.name())+s.keys()).toList().toString().equals(shelf)&&c.shelves().get(0).trades().get(0).getUses()==1,"road: comes back with the same shelves");}
// 晚上紮營，天亮出發
{M.time=14000;for(int i=0;i<40&&(c(p)==null||c(p).road!=null);i++){run(p,1);if(c(p)!=null)put(a,c(p).center.getX()+15,c(p).center.getZ());}c=c(p);ok(c!=null&&c.road==null&&c.size!=CampSize.LARGE,"road: camps at night");M.time=1000;run(p,10);c=c(p);ok(c!=null&&c.road!=null,"road: sets off at dawn");ok(M.tickets==0,"road: gives back the chunk tickets "+M.tickets);}
// 換貨
{String was=c.shelves().toString();long trips=p.trips;cmd(p,a,"refresh");run(p,8);c=c(p);ok(c!=null&&!c.shelves().toString().equals(was)&&p.trips==trips,"road: refresh gives new goods, same trip");}
// 搶劫
{c.provoke(a);ok(c.fighting(),"road: guards fight back");Location was=c.center.clone();run(p,3);ok(d(was,c.center)<0.5,"road: they stop while fighting");M.drops.clear();p.leave(c,"","beaten");ok(p.roads.count()==0&&live(Mob.class)==0&&live(BlockDisplay.class)==0&&!M.drops.isEmpty(),"road: beaten, loot on the road, nothing left");}
// 走到站點，做生意，再往下一站
{p.grudges.clear(a.getUniqueId());put(a,400,100);cmd(p,a,"stop","add","港口","市集");ok(p.roads.stops().contains("港口 市集"),"stop: added");put(a,100,100);cmd(p,a,"set","road.farthest","400");M.log.clear();int hit=0;for(int i=0;i<30;i++){cmd(p,a,"come","road");if(p.roads.list().get(0).goalName().contains("港口"))hit++;cmd(p,a,"go","all");}ok(hit==30,"stop: used as the destination "+hit);
 cmd(p,a,"come","road");int i=0;for(;i<400;i++){run(p,1);var t=p.roads.list().get(0);put(a,t.at().getX(),t.at().getZ()+20);if(t.camped()&&c(p)!=null)break;}c=c(p);ok(c!=null&&c.road==null&&d(c.center,new Location(M.world,400,64,100))<90,"stop: they get there and camp, after "+i+" s, "+(c==null?"":""+Math.round(d(c.center,new Location(M.world,400,64,100)))));
 M.log.clear();for(i=0;i<1100&&!(c(p)!=null&&c(p).road!=null);i++)run(p,1);if(c(p)==null||c(p).road==null)System.out.println("DBG2 "+M.log+" "+p.roads.count()+" "+(c(p)==null?null:c(p).center.getX()));ok(c(p)!=null&&c(p).road!=null,"stop: moves on to the next place after "+i+" s");cmd(p,a,"go","all");
 var p2=new CaravanPlugin();p2.onEnable();ok(p2.roads.stops().contains("港口 市集"),"stop: kept after a restart");cmd(p,a,"stop","remove","港口","市集");ok(p.roads.stops().isEmpty(),"stop: removed");M.log.clear();cmd(p,a,"stop");cmd(p,a,"stop","remove","x");cmd(p,a,"stop","add");ok(M.log.size()>=5,"stop: lists and explains");}
// 路上有牆，繞過去；整圈圍住就停下來
{var flat=M.hm;M.hm=(x,y)->Math.floorMod(x,20)==0&&Math.floorMod(y,24)>3||Math.floorMod(y,22)==0&&Math.floorMod(x,20)>3?68:63;put(a,105,105);cmd(p,a,"come","road");int in=0,seen=0;Location from=null;for(int i=0;i<60;i++){run(p,1);if(c(p)==null)continue;if(from==null)from=c(p).center.clone();put(a,c(p).center.getX()+10,c(p).center.getZ());for(Entity e:M.ents.values())if(e.isValid()&&e instanceof Mob){seen++;Location l=e.getLocation();if(M.hm.apply(l.getBlockX(),l.getBlockZ())>=l.getY())in++;}}
 ok(seen>100&&in==0,"route: goes around walls, inside "+in+" of "+seen);ok(from!=null&&c(p)!=null&&d(from,c(p).center)>15,"route: gets somewhere "+(c(p)==null?"gone":Math.round(d(from,c(p).center))));cmd(p,a,"go","all");
 M.hm=(x,y)->Math.max(Math.abs(x-100),Math.abs(y-100))==60?70:63;put(a,100,100);cmd(p,a,"come","road");boolean rest=false;for(int i=0;i<200&&!rest;i++){run(p,1);rest=p.roads.list().get(0).camped();}if(!rest)if(true)System.out.println("DBG "+p.roads.list()+" "+(c(p)==null?null:c(p).center.getX()+","+c(p).center.getZ()+" "+c(p).road.stuck));ok(rest,"route: rests when walled in");put(a,c(p).center.getX()+400,100);run(p,40);ok(p.roads.count()==1&&!p.roads.list().get(0).camped(),"route: finds its own way once nobody looks");cmd(p,a,"go","all");M.hm=flat;}
// 區塊沒載入
{put(a,100,100);cmd(p,a,"come","road");run(p,4);c=c(p);ok(c!=null,"edge: walking");double ex=c.center.getX(),ez=c.center.getZ();M.loaded=(x,y)->Math.hypot(x*16+8-ex,y*16+8-ez)<40;run(p,60);M.loaded=(x,y)->false;run(p,5);ok(c(p)==null&&live(Mob.class)==0&&p.roads.count()==1,"edge: folds when the ground unloads");M.loaded=(x,y)->true;cmd(p,a,"go","all");ok(p.roads.count()==0,"edge: go all clears the ones out of sight");}
// 和平、水、夜裡來、上限、關掉
{M.hard=Difficulty.PEACEFUL;cmd(p,a,"come","road");run(p,4);ok(c(p)!=null&&live(Raider.class)==0,"road: Peaceful has no guards");M.hard=Difficulty.EASY;run(p,8);ok(c(p)!=null&&live(Raider.class)>=3,"road: guards join after Peaceful");cmd(p,a,"go","all");
 var fl=M.hm;M.hm=(x,y)->50;M.sea=true;cmd(p,a,"come","road");run(p,8);c=c(p);ok(c!=null&&live(BlockDisplay.class)>45,"boat: they sail on deep water "+live(BlockDisplay.class));{Location was=c.center.clone();run(p,8);ok(d(was,c.center)>12&&Math.abs(c.center.getY()-62.95)<0.01,"boat: moves along the surface "+c.center.getY());}
 M.sea=false;M.hm=fl;run(p,1);ok(c(p)!=null&&c(p).road==null||live(BlockDisplay.class)<20,"boat: packed away on land "+live(BlockDisplay.class));cmd(p,a,"go","all");ok(live(BlockDisplay.class)==0,"boat: none left behind");
 M.hm=(x,y)->50;M.sea=true;cmd(p,a,"set","road.boats","off");cmd(p,a,"come","road");run(p,30);ok(c(p)==null&&p.roads.count()==1,"boat: switched off, never on water");cmd(p,a,"set","road.boats","on");M.sea=false;M.hm=fl;cmd(p,a,"go","all");
 for(int i=0;i<4;i++)cmd(p,a,"come","road");ok(p.roads.count()==3,"road: counts towards the limit");cmd(p,a,"go","all");
 cmd(p,a,"set","on-the-road","100");p.getConfig().set("spawn.chance",100);p.visits.reset();for(int i=0;i<3000;i++)p.visits.everySecond();ok(p.roads.count()>=1,"road: visits can come by road");cmd(p,a,"go","all");cmd(p,a,"set","on-the-road","0");}
p.onDisable();ok(live(Mob.class)==0&&M.tickets==0,"road: nothing left behind "+live(Mob.class)+" "+M.tickets);
}}
