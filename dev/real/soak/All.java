package t;
import org.bukkit.*;import org.bukkit.command.*;import org.bukkit.entity.*;import org.bukkit.plugin.java.*;import java.lang.reflect.*;import java.util.*;
public class All extends JavaPlugin{
 static Object f(Object o,String n)throws Exception{for(Class<?> c=o.getClass();c!=null;c=c.getSuperclass())try{Field x=c.getDeclaredField(n);x.setAccessible(true);return x.get(o);}catch(NoSuchFieldException e){}throw new Error(n);}
 public boolean onCommand(CommandSender s,Command c,String l,String[] a){try{Player A=Bukkit.getPlayer("A");Object p=Bukkit.getPluginManager().getPlugin("RandomEvents");
  if(a[0].equals("count")){int n=0;for(World w:Bukkit.getWorlds())for(Entity e:w.getEntities())if(e.getScoreboardTags().contains("random_event"))n++;getLogger().info("ALL tagged="+n);return true;}
  World w=Bukkit.getWorlds().get(Integer.parseInt(a[0]));Location q=null;
  if(w.getEnvironment()==World.Environment.NETHER){o:for(int r=0;r<400;r+=7)for(int y=100;y>32;y--)if(w.getType(r,y,r).isSolid()&&w.getType(r,y,r)!=Material.BEDROCK){boolean ok=true;for(int k=1;k<6;k++)ok&=w.getType(r,y+k,r).isAir();if(ok){q=new Location(w,r+.5,y+1,r+.5);break o;}}}
  else if(w.getEnvironment()==World.Environment.THE_END){var r=w.locateNearestBiome(new Location(w,1500,70,0),2000,org.bukkit.block.Biome.END_HIGHLANDS).getLocation();q=new Location(w,r.getX(),w.getHighestBlockYAt(r)+1,r.getZ());}else{var r=w.locateNearestBiome(new Location(w,1500,70,1500),4000,org.bukkit.block.Biome.FOREST).getLocation();q=new Location(w,r.getX()+30,w.getHighestBlockYAt(r.getBlockX()+30,r.getBlockZ()+30,HeightMap.MOTION_BLOCKING_NO_LEAVES)+1,r.getZ()+30);}
  A.teleport(q);List<String> ids=new ArrayList<>();for(var e:((Map<String,?>)f(f(p,"library"),"kinds")).entrySet()){Method m=e.getValue().getClass().getDeclaredMethod("belongs",World.class);m.setAccessible(true);if((boolean)m.invoke(e.getValue(),w))ids.add(e.getKey());}
  int[] i={0,0};List<String> miss=new ArrayList<>();Bukkit.getScheduler().runTaskTimer(this,t->{try{Collection<?> sh=(Collection<?>)f(p,"shows");if(i[0]>=ids.size()){t.cancel();getLogger().info("ALL DONE "+w.getName()+" ok="+i[1]+"/"+ids.size()+" miss="+miss);return;}if(sh.size()>8)A.performCommand("event clear");Object b=sh.toString();int n=sh.size();String id=ids.get(i[0]++);A.performCommand("event come "+id);if(sh.size()>n||n>8&&!sh.isEmpty())i[1]++;else miss.add(id);}catch(Throwable x){getLogger().warning("ALLERR "+x);}},200,Integer.parseInt(a[1]));
 }catch(Throwable x){getLogger().warning("ALLERR "+x);}return true;}
}
