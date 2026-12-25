package me.danny.caravan;
import mock.M;import org.bukkit.*;import org.bukkit.entity.*;import org.bukkit.event.entity.*;import org.bukkit.event.player.*;import org.bukkit.inventory.*;import java.util.*;import java.nio.file.*;
public class T{
 static void ok(boolean b,String s){System.out.println((b?"PASS ":"FAIL ")+s);}
 @SuppressWarnings("unchecked") public static void main(String[] x)throws Exception{
  CaravanPlugin p=new CaravanPlugin();
  p.onEnable();Set<String> seen=new TreeSet<>();for(String n:List.of("BREAD","OAK_LOG","COPPER_BLOCK","IRON_INGOT","DIAMOND","TRIDENT","ELYTRA","MUSIC_DISC_PIGSTEP","CHERRY_LOG"))System.out.printf("%s w=%s unit=%.2f%n",n,p.items.prices.weight(n),p.items.prices.unitPrice(n));
  int[] cnt=new int[4];Map<Integer,List<String>> ex=new TreeMap<>();for(Material m:Material.values()){double w=p.items.prices.weight(m.name());if(w>0){int t=PriceModel.tier(w);cnt[t]++;ex.computeIfAbsent((int)w,k->new ArrayList<>()).add(m.name());}}
  System.out.println("tiers "+Arrays.toString(cnt));ex.forEach((k,v)->{Collections.shuffle(v,new Random(3));System.out.println(k+" ("+v.size()+") "+v.subList(0,Math.min(k==65?60:14,v.size())));});
  for(int i=1;i<=1152;i++){int[] q=PriceModel.payment(i);int paid=q[1]*(q[0]==1?9:1)+q[3]*(q[2]==1?9:1);if(paid<i||paid-i>8||q[1]<1||q[1]>64||q[3]>64||q[3]<0)throw new Error("pay "+i);}
  ok(true,"payment 1..1152");
  int n=0,low=0,epic=0,bart=0,over=0;List<String> exs=new ArrayList<>();int[] hist=new int[6];for(int i=0;i<60000;i++){var g=p.items.random(new HashSet<>(),null);n++;double f=p.items.prices.floor(g.key())*g.item().n;if(g.barter()==null&&g.price()+1e-9<f)low++;boolean ep=PriceModel.tier(p.items.prices.weight(g.key()))==3;if(ep){epic++;if(g.barter()!=null)bart++;if(g.barter()!=null&&exs.size()<14)exs.add(g.key()+" <- "+g.barter().getType()+"x"+g.barter().n+"+"+g.price());}String ms=String.valueOf(g.item().m);if(ms.matches(".*unbreaking [45].*"))over++;if(ms.matches(".*(unbreaking [6-9]).*"))throw new Error(ms);hist[g.price()<=5?0:g.price()<=20?1:g.price()<=64?2:g.price()<=200?3:g.price()<=600?4:5]++;}
  ok(low==0,"60000 goods never below floor");System.out.println("epic "+epic+" barter "+bart+" over "+over+" "+exs);for(int i=0;i<4;i++){var g=p.items.treasure(Material.DRAGON_EGG);System.out.println("EGG "+g.barter().getType()+"x"+g.barter().n+" + "+g.price());}System.out.println("price hist <=5,20,64,200,600,more "+Arrays.toString(hist));
  for(Affix.Tier t:Affix.Tier.values()){int mn=9999,mx=0,nb=0,fl=0;for(int i=0;i<3000;i++){var g=p.items.affixed(t);mn=Math.min(mn,g.price());mx=Math.max(mx,g.price());if(g.barter()==null)nb++;}System.out.println(t+" emerald part "+mn+"-"+mx+" nobarter "+nb+" flaws "+fl);}
  for(int i=0;i<4;i++)System.out.println(p.items.affixed(i<2?Affix.Tier.MYTHIC:Affix.Tier.EPIC).item().getItemMeta());
  int hb0=0;for(int i=0;i<2000;i++){var g=p.items.affixed(Affix.Tier.MYTHIC,8);if(g.item().t!=Material.NETHERITE_HELMET)throw new Error();String q=g.item().m.toString();if(q.contains("block_interaction_range")){if(hb0++==0)System.out.println(q);}}System.out.println("mythic helmets with build reach "+hb0+"/2000");Player a=M.ent(Player.class,new Location(M.world,0,64,0)),b=M.ent(Player.class,new Location(M.world,3,64,3));M.players.add(a);M.players.add(b);M.loc.put(b.getUniqueId(),"ja_jp");
  int arrivals=0;for(int i=0;i<86400;i++){boolean was=AC.a(p)!=null;M.timers.get(0).run();if(!was&&AC.a(p)!=null)arrivals++;}
  System.out.println("arrivals/24h "+arrivals);if(AC.a(p)!=null)p.leave(AC.a(p),"§7","depart");ok(M.tickets==0,"tickets released "+M.tickets);
  ok(M.ents.values().stream().filter(e->!(e instanceof Player)).noneMatch(Entity::isValid),"no entities left");
  CaravanListener L=new CaravanListener(p);M.log.clear();p.onCommand(a,null,"",new String[]{"spawn"});M.log.forEach(System.out::println);
  List<Entity> mem=M.ents.values().stream().filter(e->AC.a(p).role(e.getUniqueId())!=null).toList();System.out.println(mem);
  ok(mem.stream().allMatch(e->Boolean.FALSE.equals(M.state.get(e.getUniqueId()).get("setPersistent"))),"never saved to world");
  Entity mer=mem.get(0);for(int i=0;i<4;i++){for(MerchantRecipe q:(List<MerchantRecipe>)M.state.get(mem.get(i).getUniqueId()).get("setRecipes"))System.out.println("  M"+i+" "+q.r+" for "+q.in+" key "+AC.a(p).keyOf(q.r));}
  var te=new io.papermc.paper.event.player.PlayerTradeEvent();te.v=(AbstractVillager)mem.get(2);te.r=((List<MerchantRecipe>)M.state.get(mem.get(2).getUniqueId()).get("setRecipes")).stream().filter(q->q.r.t.name().endsWith("_BUNDLE")&&AC.a(p).keyOf(q.r).equals("LUCKY_BAG")).findFirst().get();double before=p.demand.get("LUCKY_BAG");new PaperServer.Trades(p).onTrade(te);ok(p.demand.get("LUCKY_BAG")>before,"bag demand rises");List<Entity> gs=mem.stream().filter(e->e instanceof Raider).toList();
  var t0=new EntityTargetEvent(gs.get(0),a);L.onTarget(t0);ok(t0.isCancelled(),"peaceful guard ignores player");
  var e1=new EntityDamageByEntityEvent(a,mer);L.onDamage(e1);ok(e1.isCancelled(),"merchant takes no damage");
  ok(gs.stream().allMatch(g->((Mob)g).getTarget()==a&&Boolean.TRUE.equals(M.state.get(g.getUniqueId()).get("setAware"))),"all "+gs.size()+" guards target attacker");
  var h=new EntityDamageByEntityEvent(gs.get(0),a);L.onDamage(h);ok(!h.isCancelled()&&h.d==40,"captain 40");
  var h2=new EntityDamageByEntityEvent(gs.get(1),a);L.onDamage(h2);ok(h2.isCancelled(),"iframe");Thread.sleep(650);h2=new EntityDamageByEntityEvent(gs.get(1),a);L.onDamage(h2);ok(h2.d==26&&!h2.isCancelled(),"melee 26");
  var hb=new EntityDamageByEntityEvent(gs.get(0),b);L.onDamage(hb);ok(hb.isCancelled(),"bystander safe");
  var it=new PlayerInteractEntityEvent(a,mer);L.onInteract(it);ok(it.isCancelled(),"attacker banned from trade");it=new PlayerInteractEntityEvent(b,mer);L.onInteract(it);ok(!it.isCancelled(),"bystander trades");
  M.state.get(a.getUniqueId()).put("dead",true);M.timers.get(0).run();ok(gs.stream().allMatch(g->((Mob)g).getTarget()==null),"calm after death");M.state.get(a.getUniqueId()).put("dead",false);
  L.onDamage(new EntityDamageByEntityEvent(b,gs.get(1)));for(Entity g:gs)L.onDeath(new EntityDeathEvent((LivingEntity)g));ok(AC.a(p)==null&&M.tickets==0,"guards dead -> flee");
  for(String[] c:new String[][]{{"info"},{"price"},{"price","DIAMOND"},{"affix","mythic"},{"affix","zz"},{"affix","epic","helmet"},{"leave"},{"reload"}})p.onCommand(a,null,"",c);M.log.subList(3,M.log.size()).forEach(System.out::println);p.onDisable();System.out.println("saved "+M.saved.size());
 }}
