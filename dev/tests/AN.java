package me.danny.caravan;
import mock.M;import org.bukkit.*;import org.bukkit.entity.*;import java.util.*;
/** 抵達時聊天欄只說一行。 */
public class AN{static void ok(boolean b,String s){System.out.println((b?"PASS ":"FAIL ")+s);}
public static void main(String[] z)throws Exception{U.clean();var p=new CaravanPlugin();p.onEnable();Player a=M.ent(Player.class,new Location(M.world,100,64,100));M.players.clear();M.players.add(a);
int most=0,rich=0,n=0;String eg="";for(String size:new String[]{"large","medium","small"})for(int i=0;i<15;i++){M.log.clear();p.onCommand(a,null,"",new String[]{"come",size});var c=AC.a(p);var l=new ArrayList<>(M.log);most=Math.max(most,l.size());n++;String s=String.join("",l);if(s.contains("[詳情]")&&s.contains("{")&&s.split("\n").length>=2)rich++;if(size.equals("small"))eg=s;p.leave(c,"§7","depart");}
System.out.println("INFO "+eg.replace("\n"," / "));ok(most==1,"notice: one line per arrival, most "+most);ok(rich==n,"notice: the rest is in the hover "+rich+"/"+n);ok(eg.contains("小隊"),"notice: small party is mentioned in the hover");
p.onCommand(a,null,"",new String[]{"come","large"});M.log.clear();p.tell(AC.a(p),"restocked","@house.1");ok(M.log.size()==1&&M.log.get(0).contains("{"),"notice: restocking is one line too");
p.leave(AC.a(p),"§7","depart");M.log.clear();p.onCommand(a,null,"",new String[]{"come","road"});for(int i=0;i<30;i++)p.roads.everySecond();ok(M.log.size()<=1,"notice: a travelling caravan says one line "+M.log);
}}
