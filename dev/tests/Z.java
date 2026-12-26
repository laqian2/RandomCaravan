package me.qian2.caravan;
import java.nio.file.*;import java.util.*;
public class Z{public static void main(String[] z)throws Exception{U.clean();Path o=Path.of("/root/RandomCaravan/src/main/resources");new CaravanPlugin().onEnable();U.clean();
for(String n:List.of("advanced.yml","config.yml")){String t=Defaults.fill(Files.readString(o.resolve(n)));U.w(U.D.resolve(".defaults/"+n),t);if(n.equals("config.yml"))t=t.replace("stay-minutes: 12","stay-minutes: 33");U.w(U.D.resolve(n),t);}
var p=new CaravanPlugin();p.onEnable();var c=p.getConfig();System.out.println("ROLL "+c.get("stay-minutes")+" max "+c.get("max-caravans")+" horn "+c.get("oddities.weights.horn")+" sale "+c.getStringList("gossip-talk.shout").size()+" "+c.get("spawn.settled.bonus")+" "+c.getStringList("merchants.types.curio.oddities")+" file "+Files.exists(U.D.resolve("items/horn.yml"))+" "+Files.readString(U.D.resolve("config.yml")).contains("max-caravans"));U.clean();}}
