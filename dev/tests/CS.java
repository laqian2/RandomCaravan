package me.danny.caravan;
import mock.M;import org.bukkit.*;import org.bukkit.entity.*;import java.util.*;
/** 三種大小的營地，和平難度。 */
public class CS{static void ok(boolean b,String s){System.out.println((b?"PASS ":"FAIL ")+s);}
static int live(Class<?> c){int n=0;for(Entity e:M.ents.values())if(c.isInstance(e)&&e.isValid())n++;return n;}
static void cmd(CaravanPlugin p,Player a,String... s){p.onCommand(a,null,"",s);}
public static void main(String[] z)throws Exception{U.clean();var p=new CaravanPlugin();p.onEnable();Player a=M.ent(Player.class,new Location(M.world,100,64,100));M.players.add(a);
cmd(p,a,"come");ok(AC.a(p).size==CampSize.LARGE&&live(WanderingTrader.class)>=4&&live(Raider.class)==6,"size: open land gets the full camp");cmd(p,a,"go");
// 每 14 格一道 6 格高的牆，中營放得下，大營不行
var flat=M.hm;M.hm=(x,y)->Math.floorMod(x,16)==0?70:63;cmd(p,a,"come");ok(AC.a(p)!=null&&AC.a(p).size==CampSize.MEDIUM&&live(Raider.class)==4,"size: a narrow strip gets a medium camp");cmd(p,a,"go");
M.hm=(x,y)->Math.floorMod(x,11)==0||Math.floorMod(y,11)==0?70:63;cmd(p,a,"come");ok(AC.a(p)!=null&&AC.a(p).size==CampSize.SMALL&&live(WanderingTrader.class)==2&&live(Raider.class)==2,"size: a small gap gets a small camp, traders "+live(WanderingTrader.class)+" guards "+live(Raider.class));
for(int i=0;i<4000;i++)AC.a(p).step();boolean in=true;var c=AC.a(p).center;for(Entity e:M.ents.values())if(e.isValid()&&e instanceof Mob&&(Math.abs(e.getLocation().getX()-c.getX())>5.6||Math.abs(e.getLocation().getZ()-c.getZ())>5.6))in=false;ok(in,"size: nobody wanders out of a small camp");cmd(p,a,"go");
cmd(p,a,"stay","3");ok(p.home.here!=null&&p.home.here.size==CampSize.SMALL,"size: settling in a small gap");p.home.save();var p2=new CaravanPlugin();AC.a(p).remove();p2.onEnable();for(int i=0;i<6;i++)p2.home.everySecond();ok(p2.home.here!=null&&p2.home.here.size==CampSize.SMALL,"size: kept after a restart");cmd(p2,a,"go");p.home.clear();AC.drop(p);
cmd(p,a,"set","small-camps","off");M.log.clear();cmd(p,a,"come");ok(AC.a(p)==null&&M.log.toString().contains("放不下"),"size: switched off, only full camps");cmd(p,a,"set","small-camps","on");M.hm=flat;
M.hard=Difficulty.PEACEFUL;cmd(p,a,"come");ok(AC.a(p)!=null&&live(Raider.class)==0&&live(WanderingTrader.class)>=4,"peaceful: the caravan comes without guards");cmd(p,a,"go");
cmd(p,a,"stay");ok(p.home.here!=null&&live(Raider.class)==0,"peaceful: can settle");var before=p.home.here.shelves().toString().length();M.hard=Difficulty.EASY;for(int i=0;i<4;i++)p.home.everySecond();ok(p.home.here!=null&&live(Raider.class)==6&&p.home.here.shelves().size()>=4,"peaceful: guards join once the difficulty changes, same goods");
M.hard=Difficulty.PEACEFUL;for(int i=0;i<4;i++)p.home.everySecond();ok(p.home.here!=null&&live(Raider.class)==0,"peaceful: guards leave again");cmd(p,a,"go");ok(live(Mob.class)==0,"size: nothing left behind "+live(Mob.class));M.hard=Difficulty.EASY;
// 招牌貨
var tr=Caravan.class.getDeclaredMethod("trophy");tr.setAccessible(true);var va=Caravan.class.getDeclaredMethod("value",org.bukkit.inventory.MerchantRecipe.class);va.setAccessible(true);var lo=Caravan.class.getDeclaredField("loot");lo.setAccessible(true);
for(CampSize size:CampSize.values()){int gear=0,got=0,bad=0,sold=0;double worth=0;int cap=size==CampSize.LARGE?Affix.Tier.EPIC.ordinal():size==CampSize.MEDIUM?Affix.Tier.RARE.ordinal():-1;
 for(int i=0;i<250;i++){p.demand.all().clear();var x=new Caravan(p,new Location(M.world,100,64,100),size,12,p.rng);for(int k=0;k<4;k++){lo.set(x,0d);var it=(org.bukkit.inventory.ItemStack)tr.invoke(x);if(it==null)continue;got++;worth+=(double)lo.get(x);String key=null;for(var s:x.shelves())for(int j=0;j<s.keys().size();j++)if(s.trades().get(j).getResult().toString().equals(it.toString())&&s.trades().get(j).getResult().isSimilar(it))key=s.keys().get(j);
  if(key==null||key.matches("LUCKY_BAG|REROLL|WANTED|BUY|GUEST|DRAGON_EGG|ODD_SOUVENIR")){bad++;continue;}if(key.startsWith("AFFIX_")){gear++;if(Affix.Tier.valueOf(key.substring(6)).ordinal()>cap)bad++;}}x.remove();}
 System.out.println("NEW trophy "+size+" got "+got+"/1000 gear "+gear+" worth avg "+Math.round(worth/got));ok(got>950&&bad==0&&(size!=CampSize.SMALL||gear==0),"trophy: "+size+" from the shelves and within its tier, bad "+bad);}
{var x=new Caravan(p,new Location(M.world,100,64,100),CampSize.LARGE,12,p.rng);for(var s:x.shelves())for(var r:s.trades())r.setUses(r.getMaxUses());ok(tr.invoke(x)==null,"trophy: sold out shelves drop nothing");x.remove();}
cmd(p,a,"set","raid.trophy.large","off");{var x=new Caravan(p,new Location(M.world,100,64,100),CampSize.LARGE,12,p.rng);ok(tr.invoke(x)==null,"trophy: can be switched off");x.remove();}
// 福袋
{Map<String,Integer> ins=new TreeMap<>();double pay=0;boolean junk=false;var tl=p.getConfig().getStringList("lucky-bag.trash-items");for(int i=0;i<4000;i++){p.demand.all().clear();var g=p.extras.luckyBag();pay+=g.price();var l=((org.bukkit.inventory.meta.BundleMeta)g.item().getItemMeta()).getItems();for(var o:l){if(l.size()==1&&o.m==null&&tl.contains(o.getType().name()))junk=true;ins.merge(o.getType().name(),1,Integer::sum);}}System.out.println("NEW bag avg price "+Math.round(pay/4000)+", "+ins.size()+" kinds");ok(pay/4000>20&&pay/4000<29&&ins.size()>100&&ins.getOrDefault("DIRT",0)==0&&ins.getOrDefault("ROTTEN_FLESH",0)<40,"bag: no trash, "+ins.size()+" kinds inside");}
}}
