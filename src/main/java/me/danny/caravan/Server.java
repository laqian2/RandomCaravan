package me.danny.caravan;

import java.util.Locale;
import org.bukkit.map.MapView;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Mob;
import org.bukkit.inventory.ItemStack;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

/**
 * Paper 和 Spigot 做法不同的地方都集中在這裡。
 * 只有 Paper 才有的類別不能出現在其他檔案，否則 Spigot 會連插件都載入不了。
 */
abstract class Server {
    static final boolean PAPER = has("io.papermc.paper.event.player.PlayerTradeEvent");
    static final Server IT = PAPER ? new PaperServer() : new SpigotServer();

    private static boolean has(String type) {
        try {
            Class.forName(type, false, Server.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    /** 生物的名牌。arg 可以是 null。 */
    abstract void label(Mob e, String key, String arg);

    /** 一句話裡夾著物品名稱：奇數段是物品的翻譯代號，會依玩家語言顯示。 */
    abstract void send(CommandSender to, String[] parts);

    abstract String nameKey(Material m);

    /** 藏住束口袋的內容，買之前看不到。 */
    abstract void conceal(ItemStack bag);

    /** 標出這個位置的地圖。name 和 lore 可以寫 lang:代號。 */
    ItemStack map(Location at, String iconId, String name, String lore) {
        MapView view = Bukkit.createMap(at.getWorld());
        view.setScale(MapView.Scale.NORMAL);
        view.setCenterX(at.getBlockX());
        view.setCenterZ(at.getBlockZ());
        view.setTrackingPosition(true);
        view.setUnlimitedTracking(true);
        String id = iconId.contains(":") ? iconId : "minecraft:" + iconId;
        return Oddities.give("filled_map", Lang.style(words(name), null), null, List.of(Lang.style(words(lore), "gray")), "map_id=" + view.getId(),
                String.format(Locale.ROOT, "map_decorations={\"+\":{type:\"%s\",x:%.1fd,z:%.1fd,rotation:180.0f}}", id, at.getX(), at.getZ()));
    }

    private static String words(String key) { return key.startsWith("lang:") ? Lang.tr(key.substring(5)) : Lang.plain(key); }

    abstract void listen(CaravanPlugin plugin);

    abstract byte[] bytes(ItemStack i);

    /**
     * 把物品存成一行沒有空格的文字，存不了就回傳 null，不會丟例外。Paper 直接存。
     * Spigot 有兩種存法，b: 是伺服器自己的，c: 是 /give 那種寫法。伺服器的存法遇到某些效果會壞掉
     * （例如隨機傳送），所以每件都讀回來比對，不一樣就換另一種。
     */
    String pack(ItemStack i) {
        if (PAPER) return Base64.getEncoder().encodeToString(bytes(i));
        String readable = null;
        for (int way = 0; way < 2; way++) {
            try {
                String s = way == 0 ? "c:" + code((i.getAmount() + " minecraft:" + i.getType().name().toLowerCase(java.util.Locale.ROOT) + (i.hasItemMeta() ? i.getItemMeta().getAsComponentString() : "")).getBytes(StandardCharsets.UTF_8)) : "b:" + code(bytes(i));
                ItemStack back = unpack(s);
                if (readable == null) readable = s;
                if (back.getAmount() == i.getAmount() && back.isSimilar(i)) return s;
            } catch (RuntimeException | LinkageError e) {
                // 試下一種
            }
        }
        // 都讀得回來但比對不出一樣，總比整件不見好
        return readable;
    }

    private static String code(byte[] b) { return Base64.getEncoder().encodeToString(b); }

    static ItemStack unpack(String s) {
        if (s.startsWith("c:")) {
            String[] p = new String(Base64.getDecoder().decode(s.substring(2)), StandardCharsets.UTF_8).split(" ", 2);
            ItemStack i = Bukkit.getItemFactory().createItemStack(p[1]);
            i.setAmount(Integer.parseInt(p[0]));
            return i;
        }
        if (s.startsWith("b:")) return SpigotServer.read(Base64.getDecoder().decode(s.substring(2)));
        if (!PAPER) throw new IllegalArgumentException("saved by a Paper server");
        return PaperServer.read(Base64.getDecoder().decode(s));
    }
}
