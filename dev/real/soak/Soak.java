package t;
import org.bukkit.*;import org.bukkit.command.*;import org.bukkit.entity.*;import org.bukkit.plugin.*;import org.bukkit.plugin.java.*;import java.lang.reflect.*;import java.util.*;
public class Soak extends JavaPlugin{
 int t=0,ev=0,en=0,ok=0,no=0;double ang=0,rad=40;long maxNs=0,sum=0;int cnt=0,over=0;List<String> evs=new ArrayList<>(),ens=new ArrayList<>();Set<String> miss=new TreeSet<>();
 static Object f(Object o,String n)throws Exception{for(Class<?> c=o.getClass();c!=null;c=c.getSuperclass())try{Field x=c.getDeclaredField(n);x.setAccessible(true);return x.get(o);}catch(NoSuchFieldException e){}throw new Error(n);}
 Plugin p(String n){return Bukkit.getPluginManager().getPlugin(n);}
 int tagged(){int n=0;for(World w:Bukkit.getWorlds())for(Entity e:w.getEntities())for(String s:e.getScoreboardTags())if(s.startsWith("random")||s.startsWith("caravan")){n++;break;}return n;}
 int all(){int n=0;for(World w:Bukkit.getWorlds())n+=w.getEntities().size();return n;}
 public boolean onCommand(CommandSender s,Command c,String l,String[] a){try{
  if(a[0].equals("count")){{Map<String,Integer> m=new TreeMap<>();for(World w:Bukkit.getWorlds())for(Entity e:w.getEntities())if(!e.getScoreboardTags().isEmpty())m.merge(new TreeSet<>(e.getScoreboardTags()).first(),1,Integer::sum);getLogger().info("BY "+m+" online="+Bukkit.getOnlinePlayers().size()+" chunks="+Bukkit.getWorlds().get(0).getLoadedChunks().length);}getLogger().info("TAGGED "+tagged()+" ALL "+all()+" TASKS "+tasks());return true;}
  evs.addAll(((Map<String,?>)f(f(p("RandomEvents"),"library"),"kinds")).keySet());getLogger().info("KINDS "+evs.size());
  Bukkit.getScheduler().runTaskTimer(this,()->{try{tick();}catch(Throwable x){getLogger().warning("SOAKERR "+x);}},1,1);}catch(Exception x){getLogger().warning("SOAKERR "+x);}return true;}
 String tasks(){Map<String,Integer> m=new TreeMap<>();for(var k:Bukkit.getScheduler().getPendingTasks())m.merge(k.getOwner().getName(),1,Integer::sum);return m.toString();}
 void tick()throws Exception{t++;Player A=Bukkit.getPlayer("A"),B=Bukkit.getPlayer("B");World w=Bukkit.getWorlds().get(0);
  if(t%100==0){long[] n=((org.bukkit.craftbukkit.CraftServer)Bukkit.getServer()).getServer().getTickTimesNanos();for(long x:n){maxNs=Math.max(maxNs,x);sum+=x;cnt++;if(x>50_000_000L)over++;}}
  if(A!=null&&t%4==0){ang+=0.9/rad;if(t%400==0)rad=rad>400?40:rad+12;int x=(int)(Math.cos(ang)*rad),z=(int)(Math.sin(ang)*rad);if(w.isChunkLoaded(x>>4,z>>4)||t%40==0){Location q=new Location(w,x+.5,w.getHighestBlockYAt(x,z,HeightMap.MOTION_BLOCKING_NO_LEAVES)+1,z+.5,(float)(Math.toDegrees(ang)),0);A.teleport(q);}}
  if(B!=null&&t%300==0){String id=evs.get(ev++%evs.size());int a=((Collection<?>)f(p("RandomEvents"),"shows")).size();B.performCommand("event come "+id);if(((Collection<?>)f(p("RandomEvents"),"shows")).size()>a){ok++;miss.remove(id);}else{no++;miss.add(id);}}
  if(A!=null&&t%1500==700)A.performCommand("encounter come");
  if(B!=null&&t%9000==500)B.performCommand("caravan come");if(A!=null&&t%9000==5000)A.performCommand("caravan come road");
  if(t%6000==0){System.gc();Runtime r=Runtime.getRuntime();getLogger().info(String.format("SOAK min=%d heapMB=%d mspt=%.2f max=%.0f over50=%d/%d tagged=%d all=%d chunks=%d shows=%d ok=%d no=%d %s",t/1200,(r.totalMemory()-r.freeMemory())>>20,sum/1e6/cnt,maxNs/1e6,over,cnt,tagged(),all(),w.getLoadedChunks().length,((Collection<?>)f(p("RandomEvents"),"shows")).size(),ok,no,tasks()));maxNs=sum=0;cnt=over=0;}
  if(t%(300*evs.size())==0)getLogger().info("MISS "+miss);}
}
