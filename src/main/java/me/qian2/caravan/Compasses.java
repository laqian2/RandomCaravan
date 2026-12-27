package me.qian2.caravan;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.CompassMeta;
import org.bukkit.persistence.PersistentDataType;

/**
 * 行商羅盤：拿在手上，指針會指向最近的商團，紮營或趕路的都算。
 * 本體是原版指南針，方向用磁石的組件，拔掉插件還是指南針。
 */
final class Compasses implements Listener {
    /** 物品上的標記，寫在 custom_data 裡。空的磁石會讓指針一直轉。 */
    static final String MARK = "custom_data={PublicBukkitValues:{\"randomcaravan:finds\":1b}},lodestone_tracker={tracked:false}";
    private static final NamespacedKey KEY = NamespacedKey.fromString("randomcaravan:finds");

    private final CaravanPlugin plugin;

    Compasses(CaravanPlugin plugin) { this.plugin = plugin; }

    static boolean finds(ItemStack i) {
        return i != null && i.getType() == Material.COMPASS && i.hasItemMeta() && i.getItemMeta().getPersistentDataContainer().has(KEY, PersistentDataType.BYTE);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onHold(PlayerItemHeldEvent e) { if (finds(e.getPlayer().getInventory().getItem(e.getNewSlot()))) soon(e.getPlayer()); }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onSwap(PlayerSwapHandItemsEvent e) { if (finds(e.getMainHandItem()) || finds(e.getOffHandItem())) soon(e.getPlayer()); }

    private void soon(Player p) { Bukkit.getScheduler().runTask(plugin, () -> { if (p.isOnline()) look(p, true); }); }

    /** 每三秒一次。沒有人拿著指南針就只是看一眼手上的東西。 */
    void tick() { for (Player p : Bukkit.getOnlinePlayers()) look(p, false); }

    void look(Player p, boolean tell) {
        PlayerInventory v = p.getInventory();
        if (finds(v.getItemInMainHand())) {
            ItemStack now = point(p, v.getItemInMainHand(), tell);
            if (now != null) v.setItemInMainHand(now);
        } else if (finds(v.getItemInOffHand())) {
            ItemStack now = point(p, v.getItemInOffHand(), tell);
            if (now != null) v.setItemInOffHand(now);
        }
    }

    /** 回傳換過的羅盤，沒變就是 null。物品一換手上會晃一下，所以方向差不多就不動它。 */
    private ItemStack point(Player p, ItemStack old, boolean tell) {
        Location me = p.getLocation(), to = null;
        String house = null;
        double min = Double.MAX_VALUE;
        for (Caravan c : plugin.camps) if (c.center.getWorld().equals(me.getWorld()) && flat(c.center, me) < min) {
            min = flat(c.center, me);
            to = c.center;
            house = "@house." + c.house;
        }
        for (Roads.Seen t : plugin.roads.seen(me.getWorld())) if (flat(t.at(), me) < min) {
            min = flat(t.at(), me);
            to = t.at();
            house = "@house." + t.house();
        }
        if (tell) p.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent("§7" + (to == null ? Lang.chat(p, "compass.none") : Lang.chat(p, "compass.far", house, Math.max(1, Math.round(min / 10)) * 10))));
        ItemStack item = old.clone();
        CompassMeta m = (CompassMeta) item.getItemMeta();
        Location was = m.hasLodestone() ? m.getLodestone() : null;
        if (to == null) {
            // 沒有商團就讓指針亂轉
            if (was == null) return null;
            return plain(old);
        }
        if (was != null && was.getWorld() != null && was.getWorld().equals(to.getWorld()) && flat(was, to) <= Math.max(3, min / 14)) return null;
        m.setLodestone(new Location(to.getWorld(), to.getBlockX(), to.getBlockY(), to.getBlockZ()));
        m.setLodestoneTracked(false);
        item.setItemMeta(m);
        return item;
    }

    private static double flat(Location a, Location b) { return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ()); }

    /** 拿掉方向。API 做不出「有磁石組件但沒有目標」，所以重做一個。 */
    private ItemStack plain(ItemStack old) {
        ItemStack fresh = plugin.make("compass caravan");
        if (!finds(fresh)) return null;
        CompassMeta m = (CompassMeta) fresh.getItemMeta(), was = (CompassMeta) old.getItemMeta();
        if (was.hasDisplayName()) m.setDisplayName(was.getDisplayName());
        fresh.setItemMeta(m);
        return finds(fresh) ? fresh : null;
    }
}
