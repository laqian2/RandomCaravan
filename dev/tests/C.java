package me.qian2.caravan;
import mock.M;import org.bukkit.*;import org.bukkit.entity.*;import java.util.*;import java.nio.file.*;
public class C{static void ok(boolean b,String s){System.out.println((b?"PASS ":"FAIL ")+s);}
public static void main(String[] z)throws Exception{U.clean();var p=new CaravanPlugin();p.onEnable();Player a=M.ent(Player.class,new Location(M.world,100,64,100));M.players.add(a);Path A=Path.of("/tmp/x/advanced.yml"),PT=Path.of("/tmp/x/items/potion.yml"),EX=Path.of("/tmp/x/items/example.yml");
String s=Files.readString(A);
{Path GE=Path.of("/tmp/x/gear.yml");Files.writeString(GE,Files.readString(GE).replace("\nmaterial: mixed\n","\nmaterial: diamond\n").replace("  helmet: {protection: 4, respiration: 3, aqua_affinity: 1}","  helmet: {thorns: 3}").replace("\nalways: {} ","\nalways: {unbreaking: 1, thorns: 2} ").replace("  all: {unbreaking: 3, mending: 1}\n",""));}
s=s.replace("trash-items: [DIRT, ROTTEN_FLESH, DEAD_BUSH, POISONOUS_POTATO, COBBLESTONE, GRAVEL, STICK, BOWL, SPIDER_EYE, PUFFERFISH]","trash-items: [CAKE]");
{Path GO=Path.of("/tmp/x/gossip.yml");String g=Files.readString(GO);Files.writeString(GO,g.substring(0,g.indexOf("lines:\n"))+"kinds: {players: 1, compare: 0, now: 0, sky: 0, goods: 0, trip: 0, tales: 0}\nlines:\n  - 'jump | 0 | 1 | %1$s has springs: %2$s'\n  - 'oops | 1 | 1 | bad'\n");}
 int j,i=s.indexOf("  list:\n    - 'ancient");j=s.indexOf("\n# 收購員：");s=s.substring(0,i)+"  list:\n    - 'mansion | mansion | 5 | Spooky House'\n"+s.substring(j);
i=s.indexOf("  souvenirs:\n");j=s.indexOf("  songs: [");s=s.substring(0,i)+"  souvenirs:\n    - 'cookie = %s Cookie'\n"+s.substring(j);Files.writeString(A,s);
Files.writeString(PT,Files.readString(PT).replaceAll("(?m)^names: .*$","names: [\"Mystery Juice\"]").replaceAll("combo-chance: 30","combo-chance: 0"));Files.writeString(EX,Files.readString(EX).replace("enabled: false","enabled: true").replace("貼在這裡｜paste here","7c57f9192e81eb6897c24ecd4935cfb5a731a6f9a57abb51f2b35e8b4be7ebc"));
Files.createDirectories(Path.of("/tmp/x/lang"));Files.writeString(Path.of("/tmp/x/lang/zh_tw.json"),"{\"caravan.merchant.7\":\"木匠\"}");
p=new CaravanPlugin();p.onEnable();
String why="";for(int k=0;k<200;k++){var g=p.items.affixed(Affix.Tier.FINE,8).item();String h=g+" "+g.m;if(!h.contains("DIAMOND_HELMET")||!h.contains("thorns ")||!h.contains("unbreaking")||h.contains("mending"))why=h;}ok(why.isEmpty(),"custom: gear material and enchants "+why);
p.onCommand(a,null,"",new String[]{"come"});M.log.clear();p.gossip.tell(a,"Bob",AC.a(p));ok(M.log.toString().contains("has springs: 0"),"custom: gossip line, bad line skipped "+M.log);
ok(p.oddities.make("map")!=null,"custom: map list");ok(p.oddities.souvenir(1,5).item().m.toString().contains(" Cookie"),"custom: souvenirs");
boolean mj=false;for(int k=0;k<200;k++)mj|=p.oddities.make("potion").item().m.toString().contains("Mystery Juice");ok(mj,"custom: potion names");ok(Lang.text("merchant.7").equals("木匠")&&Lang.text("merchant.0").equals("雜貨郎"),"custom: one renamed text, others kept");
Set<String> e=new TreeSet<>();for(int k=0;k<900;k++)e.add(String.valueOf(p.oddities.make("example").item().m).replaceAll(".*?fallback:\"([^\"]*)\".*","$1"));System.out.println("examples "+e);ok(e.size()==9,"custom: all nine examples work");
{Path GE=Path.of("/tmp/x/gear.yml");Files.writeString(GE,Files.readString(GE).replace("\nmaterial: diamond\n","\nmaterial: dimond\n"));}p=new CaravanPlugin();p.onEnable();ok(p.items.affixed(Affix.Tier.FINE,8).item().getType()==Material.NETHERITE_HELMET,"custom: a typo falls back safely");U.clean();}}
