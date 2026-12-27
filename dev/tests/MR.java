package me.qian2.caravan;
import java.nio.file.*;import java.util.*;import java.util.regex.*;import org.bukkit.Material;import org.bukkit.configuration.file.*;
/** 商人搬到 merchants 資料夾：內容要跟 2.28.0 一樣，改過的要留著。 */
public class MR{static Path D=Path.of("/tmp/x");static void ok(boolean b,String s){System.out.println((b?"PASS ":"FAIL ")+s);}
static void w(String p,String s)throws Exception{Files.createDirectories(D.resolve(p).getParent());Files.writeString(D.resolve(p),s);}
static Set<String> set(String re){var p=Pattern.compile(re);var o=new TreeSet<String>();for(var m:Material.values())if(p.matcher(m.name()).matches())o.add(m.name());return o;}
static CaravanPlugin go(){var p=new CaravanPlugin();p.onEnable();return p;}
static Set<String> ids(CaravanPlugin p){return p.getConfig().getConfigurationSection("merchants.types").getKeys(false);}
public static void main(String[] z)throws Exception{U.clean();var p=go();String old=Defaults.fill(Files.readString(Path.of("/tmp/advanced-2.28.yml")));var o=new YamlConfiguration();o.loadFromString(old);
 var a=o.getConfigurationSection("merchants.types");var b=p.getConfig().getConfigurationSection("merchants.types");ok(a.getKeys(false).equals(b.getKeys(false)),"merchants: same nine as before "+b.getKeys(false));
 String bad="";for(String k:a.getKeys(false)){if(!set(a.getString(k+".goods")).equals(set(b.getString(k+".goods"))))bad+=k+" goods ";for(String f:List.of("name","oddities","gear","comes","pieces","specialty"))if(!Objects.equals(a.get(k+"."+f),b.get(k+"."+f)))bad+=k+"."+f+" ";}
 ok(bad.isEmpty(),"merchants: every one sells exactly what it did: "+bad);
 String dead="";for(String f:List.of("potion","antique","armorer","leather","ore","spice","builder","curio")){var y=new YamlConfiguration();y.load(D.resolve("merchants/"+f+".yml").toFile());for(String g:y.getStringList("goods")){var t=new YamlConfiguration();t.set("goods",List.of(g));try{Merchants.goods(t);}catch(IllegalArgumentException e){dead+=f+":"+g+" ";}}}
 ok(dead.isEmpty(),"merchants: no line without an item: "+dead);
 // 沒改過：安靜搬走
 U.clean();w("advanced.yml",old);w(".defaults/advanced.yml",old);p=go();ok(ids(p).size()==9&&!Files.readString(D.resolve("advanced.yml")).contains("  types:")&&Files.readString(D.resolve("merchants/curio.yml")).equals(Files.readString(D.resolve(".defaults/merchants/curio.yml"))),"merchants: untouched file moves over cleanly");
 // 改過：一個改機率、一個刪掉、一個自己加的，別的設定也改了
 String mine=old.replace("comes: 65 ","comes: 30 ").replace("  llamas: 2 ","  llamas: 4 ");int s=mine.indexOf("    spice:"),e=mine.indexOf("    builder:");mine=mine.substring(0,s)+mine.substring(e,mine.indexOf("    curio:"))+"    mats:\n      name: \"建材行\"\n      comes: 75\n      goods: 'STONE|.*_PLANKS'\n      oddities: [kit]\n      gear: false\n"+mine.substring(mine.indexOf("    curio:"));
 U.clean();w("advanced.yml",mine);w(".defaults/advanced.yml",old);p=go();var c=p.getConfig();
 ok(c.getInt("merchants.types.armorer.comes",0)==30&&!ids(p).contains("spice")&&ids(p).contains("mats")&&c.getString("merchants.types.mats.name").equals("建材行")&&set(c.getString("merchants.types.mats.goods")).contains("STONE")&&ids(p).size()==9,"merchants: changed, removed and added ones all carry over "+ids(p));
 ok(c.getInt("merchants.llamas",0)==4&&Files.exists(D.resolve("backup/advanced-merchants.yml")),"merchants: other edits kept, old file backed up");
 String now=Files.readString(D.resolve("merchants/armorer.yml"));p=go();ok(Files.readString(D.resolve("merchants/armorer.yml")).equals(now)&&!ids(p).contains("spice")&&p.getConfig().getInt("merchants.llamas",0)==4,"merchants: second start changes nothing");
 // 沒有原廠檔可以比
 U.clean();w("advanced.yml",mine);p=go();ok(ids(p).equals(Set.of("sundries","potion","antique","armorer","leather","ore","builder","mats","curio"))&&p.getConfig().getInt("merchants.types.armorer.comes",0)==30,"merchants: works without the shipped copy "+ids(p));
 // 自己加檔案、關掉、寫錯
 U.clean();go();w("merchants/tailor.yml","name: {zh_tw: 裁縫, en_us: Tailor}\ngoods: ['*_wool', minecraft:string]\n");w("merchants/ore.yml",Files.readString(D.resolve("merchants/ore.yml"))+"enabled: false\n");w("merchants/bad.yml","goods: [nothing_like_this]\n");w("merchants/worse.yml","a: [b\n c");p=go();
 ok(ids(p).contains("tailor")&&p.getConfig().getString("merchants.types.tailor.name").equals("裁縫")&&set(p.getConfig().getString("merchants.types.tailor.goods")).size()==17&&!ids(p).contains("ore")&&!ids(p).contains("bad")&&!ids(p).contains("worse"),"merchants: own files, off switch, broken files skipped "+ids(p));
 // 全部關掉也不會壞
 for(String k:List.of("sundries","potion","antique","armorer","leather","spice","builder","curio","tailor"))w("merchants/"+k+".yml","enabled: false\n");p=go();ok(p.getConfig().getConfigurationSection("merchants.types")==null,"merchants: all off still starts");U.clean();}}
