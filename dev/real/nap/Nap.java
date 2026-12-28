package t;
import org.bukkit.*;import org.bukkit.command.*;import org.bukkit.entity.*;import org.bukkit.plugin.*;import org.bukkit.plugin.java.*;import java.lang.reflect.*;import java.util.*;
public class Nap extends JavaPlugin{
 static Field ff(Class<?> c,String n){for(;c!=null;c=c.getSuperclass())try{Field f=c.getDeclaredField(n);f.setAccessible(true);return f;}catch(NoSuchFieldException e){}throw new Error("field "+n);}
 static Object f(Object o,String n)throws Exception{return ff(o.getClass(),n).get(o);}
 static Object m(Object o,String n,Object...a)throws Exception{for(Class<?> c=o.getClass();c!=null;c=c.getSuperclass())for(Method x:c.getDeclaredMethods())if(x.getName().equals(n)&&x.getParameterCount()==a.length){x.setAccessible(true);try{return x.invoke(o,a);}catch(IllegalArgumentException e){}}throw new Error("method "+n);}
  Player fisher;int want;boolean reg;
 void use(){if(fisher==null||!fisher.isOnline())return;var h=((org.bukkit.craftbukkit.entity.CraftPlayer)fisher).getHandle();h.getInventory().setSelectedSlot(0);h.gameMode.useItem(h,h.level(),h.getMainHandItem(),net.minecraft.world.InteractionHand.MAIN_HAND);}
 Location home;String before;
 Object p(){return Bukkit.getPluginManager().getPlugin("RandomCaravan");}
 Object c()throws Exception{List<?> l=(List<?>)f(p(),"camps");return l.isEmpty()?null:l.get(0);}
 String goods(Object c)throws Exception{StringBuilder b=new StringBuilder();for(Object s:(List<?>)m(c,"shelves")){b.append(m(s,"name")).append('[');for(Object r:(List<?>)m(s,"trades")){var x=(org.bukkit.inventory.MerchantRecipe)r;b.append(x.getResult().getType()).append(x.getResult().hashCode()).append(':').append(x.getUses()).append('/').append(x.getMaxUses()).append(',');}b.append(']');}return b.toString();}
 int tag(){int n=0;for(World w:Bukkit.getWorlds())for(Entity e:w.getEntities())for(String s:e.getScoreboardTags())if(s.startsWith("random_caravan")||s.startsWith("caravan")){n++;break;}return n;}
 int tickets(){int n=0;for(World w:Bukkit.getWorlds())for(var e:w.getPluginChunkTickets().entrySet())if(e.getKey().getName().equals("RandomCaravan"))n+=e.getValue().size();return n;}
 public boolean onCommand(CommandSender s,Command k,String l,String[] a){String o="";try{Player A=Bukkit.getPlayer("A");Object c=c();
  switch(a[0]){
   case "mark"->{home=((Location)f(c,"center")).clone();((Merchant0)()->0).x();var t=((List<WanderingTrader>)f(c,"merchants")).get(0);var r=t.getRecipes();r.get(0).setUses(1);t.setRecipes(r);before=goods(c);}
   case "ground"->{var w=home.getWorld();A.teleport(new Location(w,home.getX(),w.getHighestBlockYAt(home)+1,home.getZ()));}
   case "aim"->{Interaction i=null;for(Interaction e:A.getWorld().getEntitiesByClass(Interaction.class))if(e.getScoreboardTags().contains("random_event"))i=e;if(i==null)o=" NONE";else{Location q=i.getLocation().add(a[1].equals("far")?6:2,0.2,0);q.setY(q.getWorld().getHighestBlockYAt(q)+1);Location mid=i.getLocation().add(0,i.getInteractionHeight()/2,0);q.setDirection(mid.toVector().subtract(q.toVector().add(new org.bukkit.util.Vector(0,1.62,0))));if(a[1].equals("away"))q.setYaw(q.getYaw()+90);A.teleport(q);}}
   case "land"->{World w=Bukkit.getWorlds().get(0);var r=w.locateNearestBiome(new Location(w,1500,70,1500),4000,org.bukkit.block.Biome.PLAINS);Location q=r.getLocation();for(int i=0;i<60;i++){int x=q.getBlockX()+(i%8)*9,z=q.getBlockZ()+(i/8)*9,y=w.getHighestBlockYAt(x,z);if(w.getType(x,y,z)==Material.GRASS_BLOCK){q=new Location(w,x+.5,y+1,z+.5);break;}}A.teleport(q);o=" "+q;}
   case "tp"->{Player q=Bukkit.getPlayer(a[1]);q.setAllowFlight(true);q.setFlying(true);q.teleport(new Location(home.getWorld(),home.getX()+Integer.parseInt(a[2]),home.getY()+25,home.getZ()));}
   case "all"->{int i=0;for(Object x:(List<?>)f(p(),"camps"))o+=" #"+i+++(((boolean)f(x,"asleep"))?"sleep":"awake");}
   case "fish"->{Player q=Bukkit.getPlayer(a[1]);World w=q.getWorld();int X=q.getLocation().getBlockX(),Y=q.getLocation().getBlockY(),Z=q.getLocation().getBlockZ();for(int x=-3;x<=3;x++)for(int z=2;z<=9;z++)for(int y=-3;y<=5;y++)w.getBlockAt(X+x,Y+y,Z+z).setType(y<0?Material.WATER:Material.AIR,false);for(int x=-4;x<=4;x++)for(int z=1;z<=10;z++){w.getBlockAt(X+x,Y-4,Z+z).setType(Material.STONE,false);if(Math.abs(x)==4||z==1||z==10)for(int y=-3;y<0;y++)w.getBlockAt(X+x,Y+y,Z+z).setType(Material.STONE,false);}
     q.teleport(new Location(w,X+.5,Y,Z+1.5,0,20));q.setGameMode(GameMode.SURVIVAL);q.setInvulnerable(true);q.getInventory().clear();q.getInventory().setItemInMainHand(new org.bukkit.inventory.ItemStack(Material.FISHING_ROD));fisher=q;want=Integer.parseInt(a[2]);Bukkit.getScheduler().runTaskTimer(this,k9->{if(want<=0){k9.cancel();getLogger().info("NAP FISHED");}else if(((org.bukkit.craftbukkit.entity.CraftPlayer)fisher).getHandle().fishing==null)use();},10,15);if(!reg){reg=true;Bukkit.getPluginManager().registerEvents(new org.bukkit.event.Listener(){@org.bukkit.event.EventHandler(priority=org.bukkit.event.EventPriority.LOWEST)public void on(org.bukkit.event.player.PlayerFishEvent e){if(e.getPlayer()!=fisher)return;String st=e.getState().name();if(st.equals("FISHING")){e.getHook().setMinWaitTime(20);e.getHook().setMaxWaitTime(40);}if(st.equals("BITE"))Bukkit.getScheduler().runTaskLater(Nap.this,Nap.this::use,3);if(st.equals("CAUGHT_FISH")||st.equals("FAILED_ATTEMPT")||st.equals("REEL_IN"))want--;}},this);}}
   case "hand"->{Player q=Bukkit.getPlayer(a[1]);Object items=f(Bukkit.getPluginManager().getPlugin("RandomFishing"),"items");var bt=(org.bukkit.inventory.ItemStack)m(items,"bait",a[2]);bt.setAmount(64);q.getInventory().setItemInOffHand(bt);o=" "+q.getInventory().getItemInOffHand();}
   case "inv"->{Player q=Bukkit.getPlayer(a[1]);Map<String,Integer> n=new TreeMap<>();for(var k2:q.getInventory().getContents())if(k2!=null)n.merge(k2.hasItemMeta()&&k2.getItemMeta().hasDisplayName()?k2.getItemMeta().getDisplayName():k2.getType().name(),k2.getAmount(),Integer::sum);o=" "+n;}
   case "bar"->{Object d=Bukkit.getPluginManager().getPlugin("Driver");Map<?,?> b=(Map<?,?>)f(d,"bars");o=" BAR="+b;b.clear();}
   case "far"->A.teleport(new Location(home.getWorld(),home.getX()+3000,150,home.getZ()));
   case "at"->{int d=Integer.parseInt(a[1]);A.teleport(new Location(home.getWorld(),home.getX()+d,home.getY()+30,home.getZ()));}
   case "same"->o=" SAME="+goods(c).equals(before);
   case "left"->ff(c.getClass(),"secondsLeft").setLong(c,Long.parseLong(a[1]));
   case "flood"->{for(int x=-20;x<=20;x++)for(int z=-20;z<=20;z++)for(int y=-3;y<12;y++)home.getWorld().getBlockAt(home.getBlockX()+x,home.getBlockY()+y,home.getBlockZ()+z).setType(Material.LAVA,false);}
   case "own"->{Object od=f(p(),"oddities");var types=((JavaPlugin)p()).getConfig().getConfigurationSection("merchants.types");for(String id:List.of("spice","ore","sundries","-")){Map<String,Integer> n=new TreeMap<>();for(int i=0;i<4000;i++){Set<String> u=new HashSet<>();m(od,"random",u,id.equals("-")?null:id,id.equals("-")?List.of():types.getStringList(id+".oddities"));for(String q:u)if(q.startsWith("my"))n.merge(q,1,Integer::sum);}o+=" "+id+n;}}
  }
  c=c();getLogger().info("NAP "+String.join(" ",a)+o+" camps="+((List<?>)f(p(),"camps")).size()+" tagged="+tag()+" tickets="+tickets()+(c==null?"":" asleep="+f(c,"asleep")+" left="+f(c,"secondsLeft")+" ready="+m(c,"ready")));
 }catch(Throwable x){getLogger().warning("NAPERR "+x+" "+Arrays.toString(x.getStackTrace()).substring(0,300));}return true;}
 interface Merchant0{int x();}
}
