package me.danny.caravan;
import mock.M;import org.bukkit.*;import org.bukkit.command.*;import org.bukkit.entity.*;import org.bukkit.inventory.*;import java.util.*;
public class CM{static void ok(boolean b,String s){System.out.println((b?"PASS ":"FAIL ")+s);}static CaravanPlugin p;static Player a;
static String run(CommandSender s,String l){M.log.clear();p.onCommand(s,null,"",l.isEmpty()?new String[0]:l.split(" "));return String.join(" / ",M.log.stream().map(String::valueOf).toList()).replaceAll("§.","");}
static String c(String l){return run(a,l);}
public static void main(String[] z)throws Exception{U.clean();p=new CaravanPlugin();p.onEnable();a=M.ent(Player.class,new Location(M.world,100,64,100));M.players.clear();M.players.add(a);AutoUpdate.source="http://127.0.0.1:1/";
c("stay 3");var one=AC.a(p);int hs=one.house;String m=c("refresh");ok(p.home.here!=null&&p.home.here!=one&&p.home.here.house==hs&&p.home.here.layout.equals(one.layout)&&p.home.set()&&m.contains("全部換新"),"command: refresh restocks a staying caravan "+m);ok(p.getConfig().getInt("restock-days",0)==3,"command: stay keeps the days");
c("stay 99999");ok(p.getConfig().getInt("restock-days",0)==3,"command: impossible days refused");c("go");ok(AC.a(p)==null&&!p.home.set(),"command: go ends the stay");
ok(c("come").contains("你旁邊")&&!c("come").contains("上限")&&p.camps.size()==2&&!c("come").contains("上限")&&c("come").contains("上限")&&p.camps.size()==3,"command: come brings one more until the limit");boolean lap=false;for(var x:p.camps)for(var y:p.camps)if(x!=y&&Math.abs(x.center.getX()-y.center.getX())<x.size.w+y.size.w&&Math.abs(x.center.getZ()-y.center.getZ())<x.size.d+y.size.d)lap=true;ok(!lap,"command: camps never overlap");c("go all");
ok(c("give gear mythic banana").contains("helmet"),"command: wrong gear lists the choices "+c("give gear mythic banana"));
ok(c("price diamond 99999").contains("1152")&&c("weight diamond abc").contains("10000")&&c("weight").contains("diamond"),"command: silly numbers explained");
ok(c("set language klingon").contains("zh_tw")&&c("set language zh_tw").contains("zh_tw")&&c("set raid.loot -5").contains("20")&&c("set raid.loot abc").contains("20"),"command: silly settings explained");
var f=U.D.resolve("config.yml");java.nio.file.Files.writeString(f,java.nio.file.Files.readString(f).replaceAll("(?m)^visits: .*","visits: off").replaceAll("(?m)^updates: .*","updates: off"));c("reload");ok(c("set visits many").contains("many 了")&&c("set updates auto").contains("auto 了"),"command: a hand-written off can be changed back");c("set visits normal");c("set updates off");
if(!Server.PAPER){M.hand=p.oddities.make("charm").item();c("add 20");c("add 30");var y=U.y(U.D.resolve("items/added.yml"));ok(y.getKeys(false).size()==1&&y.getDouble(y.getKeys(false).iterator().next()+".price",0)==30,"command: adding the same thing again only changes its price "+y.getKeys(false));ok(c("remove").contains("不賣"),"command: remove works");}
ok(c("add 99999").contains("1152"),"command: add checks the price");
// 亂打
String[] w={"","where","help","more","pay","come","go","stay","give","price","add","remove","weight","cleanup","set","reload","update","bag","gear","pet","box","diamond","mythic","-1","0","5","NaN","1e999","off","on","language","visits","pets","sell","sell.pets","raid","raid.loot","banana","%s","%","\"","'","$1","{","設定","來"};Random r=new Random(7);int bad=0,quiet=0;String why="";
for(int i=0;i<6000;i++){StringJoiner l=new StringJoiner(" ");for(int k=r.nextInt(5);k>=0;k--)l.add(w[r.nextInt(w.length)]);String t=l.toString().trim().replaceAll(" +"," ");if(t.contains("reload")&&i%20>0)continue;try{String o=c(t);if(o.isEmpty()){quiet++;why="no answer: "+t;}if(o.contains("chat.")||o.contains("null")||o.contains("%1$")){bad++;why=t+" -> "+o;}p.onTabComplete(a,null,"",(t+" ").split(" ",-1));}catch(RuntimeException e){bad++;why=t+" -> "+e+" "+e.getStackTrace()[0];}}
ok(bad==0&&quiet==0,"command: 6000 random lines, always a sensible answer. bad "+bad+" silent "+quiet+" "+why);
U.clean();p=new CaravanPlugin();p.onEnable();
String shown=c("help")+c("help more");ok(!shown.contains("<item>")&&shown.contains("<東西>"),"command: help is in the server language");U.clean();}}
