package me.danny.caravan;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 召團號角：吹了就有商團過來。本體是普通山羊角，只多一個原版會忽略的標記，拔掉插件還是能吹。
 * 冷卻跟著人走，買兩支也不會比較快；存在 horns.yml，重開伺服器照算。
 */
final class Horns implements Listener {
    /** 物品上的標記，寫在 custom_data 裡。 */
    static final String MARK = "custom_data={PublicBukkitValues:{\"randomcaravan:calls\":1b}}";
    private static final NamespacedKey KEY = NamespacedKey.fromString("randomcaravan:calls");

    private final CaravanPlugin plugin;
    /** 下次可以吹的時間，毫秒。 */
    private final Map<UUID, Long> ready = new HashMap<>();
    private final Map<UUID, Long> last = new HashMap<>();
    /** 已經吹了，商團正在路上。 */
    private final Set<UUID> coming = new HashSet<>();

    Horns(CaravanPlugin plugin) { this.plugin = plugin; }

    private File file() { return new File(plugin.getDataFolder(), "horns.yml"); }

    void load() {
        ready.clear();
        if (!file().exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file());
        for (String id : y.getKeys(false)) {
            try {
                if (y.getLong(id, 0) > System.currentTimeMillis()) ready.put(UUID.fromString(id), y.getLong(id, 0));
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("horns.yml: skipped " + id);
            }
        }
    }

    private void save() {
        YamlConfiguration y = new YamlConfiguration();
        ready.values().removeIf(t -> t <= System.currentTimeMillis());
        ready.forEach((id, t) -> y.set(id.toString(), t));
        try {
            y.save(file());
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save horns.yml: " + e.getMessage());
        }
    }

    static boolean calls(ItemStack i) {
        return i != null && i.hasItemMeta() && i.getItemMeta().getPersistentDataContainer().has(KEY, PersistentDataType.BYTE);
    }

    @EventHandler
    public void onUse(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK || !calls(e.getItem()) || e.useItemInHand() == Event.Result.DENY) return;
        Player p = e.getPlayer();
        // 開箱子、按按鈕不算吹號角
        if (e.getClickedBlock() != null && e.getClickedBlock().getType().isInteractable() && !p.isSneaking()) return;
        // 原版號角自己的幾秒冷卻，這時候根本沒吹出聲
        if (p.hasCooldown(Material.GOAT_HORN)) return;
        blow(p);
    }

    /** 只有真的會來才算冷卻；叫不來都會說為什麼。 */
    void blow(Player p) {
        UUID id = p.getUniqueId();
        // 點到方塊時同一下可能通知兩次，只算一次
        Long before = last.put(id, System.currentTimeMillis());
        if (before != null && System.currentTimeMillis() - before < 1000) return;
        if (coming.contains(id)) { CaravanPlugin.say(p, "horn.coming"); return; }
        if (p.getWorld().getEnvironment() != World.Environment.NORMAL) { CaravanPlugin.say(p, "only_overworld"); return; }
        // 已經有商團在附近就指路。不拿來換貨，不然「換一批貨」就沒人買了
        Caravan here = plugin.near(p.getLocation(), plugin.visits.spacing());
        if (here != null) { CaravanPlugin.say(p, "horn.here", "@house." + here.house, CaravanPlugin.where(p, here.center)); return; }
        long wait = ready.getOrDefault(id, 0L) - System.currentTimeMillis();
        if (wait > 0) { CaravanPlugin.say(p, "horn.wait", (wait + 59999) / 60000); return; }
        if (plugin.visits.full()) { CaravanPlugin.say(p, "horn.busy"); return; }
        if (site(p) == null) { CaravanPlugin.say(p, "no_ground"); return; }
        coming.add(id);
        CaravanPlugin.say(p, "horn.answer");
        Bukkit.getScheduler().runTaskLater(plugin, () -> arrive(p), Math.max(1, plugin.getConfig().getInt("horn.arrive-seconds", 8)) * 20L);
    }

    private CaravanPlugin.Site site(Player p) {
        CaravanPlugin.Site at = plugin.findCamp(p.getLocation(), 12, 40);
        return at != null ? at : plugin.findCamp(p.getLocation(), 24, 72);
    }

    private void arrive(Player p) {
        coming.remove(p.getUniqueId());
        if (!p.isOnline()) return;
        CaravanPlugin.Site at = p.getWorld().getEnvironment() != World.Environment.NORMAL || plugin.near(p.getLocation(), plugin.visits.spacing()) != null ? null : site(p);
        try {
            if (at == null) throw new IllegalStateException();
            plugin.arrive(at);
        } catch (IllegalStateException e) {
            CaravanPlugin.say(p, "horn.lost");
            return;
        }
        ready.put(p.getUniqueId(), System.currentTimeMillis() + (long) (Math.max(0, plugin.getConfig().getDouble("horn.cooldown-minutes", 120)) * 60000));
        save();
    }
}
