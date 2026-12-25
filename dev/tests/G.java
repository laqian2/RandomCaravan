package me.danny.caravan;
import mock.M;import org.bukkit.*;import org.bukkit.entity.*;import org.bukkit.inventory.*;import java.util.*;
public class G{public static void main(String[] z)throws Exception{CaravanPlugin p=new CaravanPlugin();p.onEnable();Player a=M.ent(Player.class,new Location(M.world,0,64,0));M.players.add(a);
 M.biome=z[0];p.rng.setSeed(Long.parseLong(z[1]));p.trips=26;p.onCommand(a,null,"",new String[]{"come"});M.log.forEach(System.out::println);
 for(Entity e:M.ents.values())if(e.isValid()&&e instanceof WanderingTrader){System.out.println("== "+M.state.get(e.getUniqueId()).get("customName"));for(var q:(List<MerchantRecipe>)M.state.get(e.getUniqueId()).get("setRecipes")){String m=String.valueOf(q.getResult().m).replaceAll("translate:\"[^\"]*\",fallback:","").replaceAll(",?italic:false|,?color:\"[^\"]*\"","");System.out.println("  "+q.getResult()+" <- "+q.in+(m.equals("null")?"":"   "+m.substring(0,Math.min(520,m.length()))));}}}}
