package me.danny.caravan;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.world.EntitiesLoadEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** 怪物包頭目的血條。靠生怪蛋裡的標籤認人，所以重開伺服器也認得；沒有插件時只是少了血條。 */
final class BossBars implements Listener {
    /** 完整標籤是 caravan_boss.檔名.商品代號。 */
    static final String TAG = "caravan_boss.";

    private record Boss(LivingEntity mob, BossBar bar) {}

    private final CaravanPlugin plugin;
    private final Map<UUID, Boss> bosses = new HashMap<>();

    BossBars(CaravanPlugin plugin) { this.plugin = plugin; }

    /** 插件啟動時，把已經在場上的頭目找回來。 */
    void find() { for (World w : Bukkit.getWorlds()) for (Entity e : w.getEntities()) track(e); }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent e) { track(e.getEntity()); }

    @EventHandler
    public void onLoad(EntitiesLoadEvent e) { e.getEntities().forEach(this::track); }

    private void track(Entity e) {
        if (!(e instanceof LivingEntity mob)) return;
        for (String tag : e.getScoreboardTags()) {
            if (!tag.startsWith(TAG)) continue;
            String[] who = tag.substring(TAG.length()).split("\\.", 2);
            if (who.length < 2) return;
            Boss old = bosses.remove(e.getUniqueId());
            if (old != null) old.bar.removeAll();
            BarColor color = switch (String.valueOf(plugin.special.tier(who[0], who[1]))) {
                case "fine" -> BarColor.GREEN;
                case "rare" -> BarColor.BLUE;
                case "legendary" -> BarColor.YELLOW;
                case "mythic" -> BarColor.RED;
                default -> BarColor.PURPLE;
            };
            bosses.put(e.getUniqueId(), new Boss(mob, Bukkit.createBossBar(plugin.special.bossName(who[0], who[1]), color, BarStyle.SEGMENTED_10)));
            return;
        }
    }

    /** 復仇隊的隊長用，不靠標籤。 */
    void add(LivingEntity mob, String name, BarColor color) { bosses.put(mob.getUniqueId(), new Boss(mob, Bukkit.createBossBar(name, color, BarStyle.SEGMENTED_10))); }

    /** 每 5 刻更新一次。 */
    void tick() {
        double see = plugin.getConfig().getDouble("boss-bar-distance", 48);
        for (Iterator<Boss> it = bosses.values().iterator(); it.hasNext(); ) {
            Boss b = it.next();
            // 死了，或是區塊卸載；再載入時會重新登記
            if (!b.mob.isValid() || b.mob.isDead() || see <= 0) {
                b.bar.removeAll();
                it.remove();
                continue;
            }
            Attribute max = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("max_health"));
            AttributeInstance full = max == null ? null : b.mob.getAttribute(max);
            b.bar.setProgress(Math.max(0, Math.min(1, b.mob.getHealth() / Math.max(1, full == null ? 20 : full.getValue()))));
            for (Player p : Bukkit.getOnlinePlayers()) {
                boolean near = p.getWorld().equals(b.mob.getWorld()) && p.getLocation().distanceSquared(b.mob.getLocation()) < see * see;
                // 已經看到的人稍微走遠也留著，才不會一直閃
                boolean on = b.bar.getPlayers().contains(p);
                if (near && !on) b.bar.addPlayer(p);
                else if (on && (!p.getWorld().equals(b.mob.getWorld()) || p.getLocation().distanceSquared(b.mob.getLocation()) > see * see * 1.5)) b.bar.removePlayer(p);
            }
        }
    }

    void clear() {
        for (Boss b : bosses.values()) b.bar.removeAll();
        bosses.clear();
    }
}
