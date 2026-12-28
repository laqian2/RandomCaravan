package me.qian2.caravan;
import mock.M;import org.bukkit.*;import org.bukkit.entity.*;import org.bukkit.inventory.*;import java.util.*;
public class G2{public static void main(String[] z)throws Exception{CaravanPlugin p=new CaravanPlugin();p.onEnable();Player a=M.ent(Player.class,new Location(M.world,0,64,0));M.players.add(a);p.rng.setSeed(5);var t=p.getConfig().getConfigurationSection("merchants.types.builder");Set<String> u=new HashSet<>();
 for(int i=0;i<16;i++){var g=p.items.random(u,t.getString("goods"));System.out.println(g.item()+" "+g.price()+(g.barter()==null?"":" + "+g.barter()));}
 for(int i=0;i<8;i++){var g=p.oddities.random(new HashSet<>(),null,t.getStringList("oddities"));System.out.println(g.key()+" "+g.item()+" "+g.price()+" "+String.valueOf(g.item().m).replaceAll(".*?fallback:\"([^\"]*)\".*","$1"));}}}
