package me.danny.caravan;
import mock.M;import org.bukkit.*;import org.bukkit.enchantments.Enchantment;import org.bukkit.entity.Player;import java.util.*;
/** 超附魔開關。 */
public class OE{static void ok(boolean b,String s){System.out.println((b?"PASS ":"FAIL ")+s);}
static int over,ench;
static void see(Object meta){String m=String.valueOf(meta);for(var e:M.E.entrySet()){var x=java.util.regex.Pattern.compile("(?<![a-z_])"+e.getKey()+" (\\d+)").matcher(m);while(x.find()){ench++;if(Integer.parseInt(x.group(1))>e.getValue())over++;}}}
static int[] count(CaravanPlugin p){over=ench=0;long price=0;for(var t:Affix.Tier.values())for(int i=0;i<1500;i++){var g=p.items.affixed(t);price+=g.price();see(g.item().m);}
for(Material m:new Material[]{Material.DIAMOND_SWORD,Material.DIAMOND_PICKAXE,Material.IRON_BOOTS})for(int i=0;i<1500;i++)see(p.items.build(m,1).item().m);return new int[]{over,ench,(int)(price/9000)};}
public static void main(String[] z)throws Exception{U.clean();var p=new CaravanPlugin();p.onEnable();Player a=M.ent(Player.class,new Location(M.world,0,64,0));M.players.add(a);
int[] off=count(p);ok(off[0]==0&&off[1]>1000,"over: off by default, "+off[0]+" of "+off[1]);p.onCommand(a,null,"",new String[]{"set","over-enchants","on"});int[] on=count(p);ok(on[0]>1000,"over: switched on, "+on[0]+" of "+on[1]);ok(off[2]<on[2],"over: cheaper when off "+off[2]+" < "+on[2]);p.onCommand(a,null,"",new String[]{"set","over-enchants","off"});ok(count(p)[0]==0,"over: off again");p.onDisable();}}
