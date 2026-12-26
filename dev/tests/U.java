package me.qian2.caravan;import me.qian2.shared.Updates;
import java.io.*;import java.nio.file.*;import java.util.*;import org.bukkit.configuration.file.*;
public class U{static boolean lang;static Path D=Path.of("/tmp/x"),R=Path.of("/root/caravan/src/main/resources");static void ok(boolean b,String s){System.out.println((b?"PASS ":"FAIL ")+s);}
static String r(Path p)throws Exception{String t=Files.readString(p);if(p.startsWith(R)){if(!lang){lang=true;clean();new CaravanPlugin().onEnable();}return Defaults.fill(t);}return t;}static void w(Path p,String s)throws Exception{Files.createDirectories(p.getParent());Files.writeString(p,s);}
static YamlConfiguration y(Path p)throws Exception{var y=new YamlConfiguration();y.load(p.toFile());return y;}
static void clean()throws Exception{if(Files.exists(D))try(var s=Files.walk(D)){for(Path p:s.sorted(Comparator.reverseOrder()).toList())Files.delete(p);}Files.createDirectories(D);}
static CaravanPlugin go(){var p=new CaravanPlugin();p.onEnable();return p;}
public static void main(String[] z)throws Exception{String now=r(R.resolve("advanced.yml")),old=now.replace("[kit 3, headset 2, head 4]","[head 5]").replace("    headset: 0 ","    oldthing: 0 "),fish=r(R.resolve("items/fake.yml"));
 Path A=D.resolve("advanced.yml"),B=D.resolve(".defaults/advanced.yml");
 clean();go();ok(r(A).equals(now)&&r(B).equals(now),"update: fresh install writes files");
 w(A,old.replace("\n","\r\n"));w(B,old);go();ok(r(A).equals(now)&&!Files.exists(D.resolve("backup")),"update: untouched file (even saved by Notepad) is replaced");
 String edited=old.replace("  per-merchant: 2 ","  per-merchant: 3 ");int a=edited.indexOf("    spice:"),b=edited.indexOf("    builder:");edited=edited.substring(0,a)+edited.substring(b);
 w(A,edited);w(B,old);var p=go();var m=y(A);ok(m.getInt("oddities.per-merchant",0)==3&&m.getStringList("merchants.types.builder.specialty").size()==3&&m.contains("oddities.weights.headset")&&!m.contains("oddities.weights.oldthing"),"update: edits kept, new parts added");
 ok(!m.contains("merchants.types.spice")&&p.getConfig().getConfigurationSection("merchants.types").getKeys(false).size()==8,"update: a merchant the owner deleted stays deleted");
 ok(r(D.resolve("backup/advanced.yml")).equals(edited),"update: old file backed up");
 String t=r(A);go();ok(r(A).equals(t),"update: second start changes nothing");
 ok(Updates.lines(List.of("A = 1","B = 2","C = 3","D = 4"),List.of("mine = 9","A = 1","B = 7","D = 4"),List.of("new = 5","A = 1","B = 2","C = 3","D = 4","E = 6")).equals(List.of("mine = 9","new = 5","A = 1","B = 7","D = 4","E = 6")),"update: rule lists keep the owner's lines and still get new ones");
 if(Files.exists(Path.of("/tmp/bak/src/main/resources/advanced.yml"))){clean();w(A,r(Path.of("/tmp/bak/src/main/resources/advanced.yml")));go();ok(r(A).equals(now),"update: 2.2.0 file upgrades by itself");}
 clean();w(A,edited);go();ok(r(A).equals(edited),"update: unknown old file is left alone");
 clean();go();w(B,old);w(A,"a: [oops\n b");go();ok(r(A).equals("a: [oops\n b"),"update: broken file is left alone");
 Path I=D.resolve("items/sack.yml"),J=D.resolve(".defaults/items/sack.yml");String s=r(R.resolve("items/sack.yml"));clean();go();String so=s.replace("price: 10","price: 9").replace("  mobs: [creeper]\n","  mobs: [zombie]\n");String extra="\nmine:\n  mobs: [pig]\n  price: 5\n";
 w(J,so);w(I,so.replace("  price: 18","  price: 99")+extra);p=go();m=y(I);ok(m.getInt("novice.price",0)==10&&m.getInt("undead.price",0)==99&&m.getInt("mine.price",0)==5&&m.getStringList("creeper.mobs").equals(List.of("creeper")),"update: item files merge the same way");
 w(D.resolve("items/added.yml"),"x:\n  item: stone\n  price: 3\n");go();ok(r(D.resolve("items/added.yml")).startsWith("x:"),"update: added items untouched");clean();
}}
