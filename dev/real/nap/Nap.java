package t;
import org.bukkit.*;import org.bukkit.command.*;import org.bukkit.entity.*;import org.bukkit.plugin.*;import org.bukkit.plugin.java.*;import java.lang.reflect.*;import java.util.*;
public class Nap extends JavaPlugin{
 static Field ff(Class<?> c,String n){for(;c!=null;c=c.getSuperclass())try{Field f=c.getDeclaredField(n);f.setAccessible(true);return f;}catch(NoSuchFieldException e){}throw new Error("field "+n);}
 static Object f(Object o,String n)throws Exception{return ff(o.getClass(),n).get(o);}
 static Object m(Object o,String n,Object...a)throws Exception{for(Class<?> c=o.getClass();c!=null;c=c.getSuperclass())for(Method x:c.getDeclaredMethods())if(x.getName().equals(n)&&x.getParameterCount()==a.length){x.setAccessible(true);try{return x.invoke(o,a);}catch(IllegalArgumentException e){}}throw new Error("method "+n);}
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
