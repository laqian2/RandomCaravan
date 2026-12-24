package me.danny.caravan;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Mob;
import org.bukkit.generator.structure.Structure;
import org.bukkit.inventory.ItemStack;
import org.bukkit.map.MapCursor;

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

    /** 標出結構位置的地圖，附近沒有就回傳 null。name 和 lore 可以寫 lang:代號。 */
    abstract ItemStack map(Location from, Structure place, MapCursor.Type icon, String iconId, int radius, String name, String lore);

    abstract void listen(CaravanPlugin plugin);

    abstract byte[] bytes(ItemStack i);

    /** 存進 home.yml。Spigot 存的前面多一個 b:，換伺服器軟體時還讀得回來。 */
    String pack(ItemStack i) { return (PAPER ? "" : "b:") + Base64.getEncoder().encodeToString(bytes(i)); }

    static ItemStack unpack(String s) {
        if (s.startsWith("b:")) return SpigotServer.read(Base64.getDecoder().decode(s.substring(2)));
        if (!PAPER) throw new IllegalArgumentException("saved by a Paper server");
        return PaperServer.read(Base64.getDecoder().decode(s));
    }
}
