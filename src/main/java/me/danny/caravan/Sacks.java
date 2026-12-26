package me.danny.caravan;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntitySnapshot;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SpawnEggMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 怪物包：拿著按右鍵，裡面的怪直接出來。蹲下按右鍵就跟原版一樣把蛋倒出來。
 * 本體是普通束口袋裝生怪蛋，拔掉插件後右鍵就是原版的丟蛋。
 */
final class Sacks implements Listener {
    /** 物品上的標記，原版會忽略。 */
    static final String MARK = "custom_data={PublicBukkitValues:{\"randomcaravan:sack\":1b}}";
    private static final NamespacedKey KEY = NamespacedKey.fromString("randomcaravan:sack");
    private static final Set<String> SWIMMERS = Set.of("GUARDIAN", "ELDER_GUARDIAN", "NAUTILUS", "ZOMBIE_NAUTILUS", "PUFFERFISH", "SQUID", "GLOW_SQUID", "COD", "SALMON", "TROPICAL_FISH", "DOLPHIN");

    private final CaravanPlugin plugin;
    private final Map<UUID, Long> last = new HashMap<>();

    Sacks(CaravanPlugin plugin) { this.plugin = plugin; }

    /** 是怪物包就回傳裡面的蛋，不是就 null。以前買的沒有標記，靠說明文字、數量和頭目的名字認；福袋裡的寵物蛋不算。 */
    static List<ItemStack> eggs(ItemStack bag) {
        if (bag == null || !bag.getType().name().endsWith("BUNDLE") || !(bag.getItemMeta() instanceof BundleMeta meta)) return null;
        List<ItemStack> in = meta.getItems();
        if (in == null || in.isEmpty()) return null;
        int n = 0;
        boolean boss = false;
        for (ItemStack i : in) {
            if (!i.getType().name().endsWith("_SPAWN_EGG")) return null;
            n += i.getAmount();
            ItemMeta egg = i.getItemMeta();
            boss |= egg != null && egg.hasDisplayName();
        }
        return meta.getPersistentDataContainer().has(KEY, PersistentDataType.BYTE) || meta.hasLore() && (n > 1 || boss) ? in : null;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getItem() == null || !e.getItem().getType().name().endsWith("BUNDLE")) return;
        Player p = e.getPlayer();
        if (p.isSneaking() || e.useItemInHand() == Event.Result.DENY || !plugin.getConfig().getBoolean("open-sacks", true)) return;
        Block on = e.getClickedBlock();
        // 開箱子、按按鈕不算
        if (on != null && on.getType().isInteractable()) return;
        List<ItemStack> eggs = eggs(e.getItem());
        if (eggs == null) return;
        e.setCancelled(true);
        // 同一下會通知兩次，兩手都拿著也只開一包
        Long before = last.put(p.getUniqueId(), System.currentTimeMillis());
        if (before != null && System.currentTimeMillis() - before < 500) return;
        if (Caravan.peaceful(p.getWorld())) { CaravanPlugin.say(p, "sack_peaceful"); return; }
        EquipmentSlot hand = e.getHand();
        ItemStack bag = e.getItem().clone();
        // 先收走再放怪，中途出錯也不會變成兩份
        if (p.getGameMode() != GameMode.CREATIVE) {
            ItemStack left = bag.clone();
            left.setAmount(bag.getAmount() - 1);
            p.getInventory().setItem(hand, left.getAmount() > 0 ? left : null);
        }
        if (release(p, on, eggs) == 0) {
            // 一隻都沒出來，例如領地不准生怪：整包還他
            if (p.getGameMode() != GameMode.CREATIVE) p.getInventory().setItem(hand, bag);
            CaravanPlugin.say(p, "sack_blocked");
        }
    }

    /** 回傳出來幾隻。 */
    private int release(Player p, Block on, List<ItemStack> eggs) {
        World w = p.getWorld();
        Location me = p.getLocation();
        double yaw = Math.toRadians(me.getYaw());
        Location mid = on != null ? new Location(w, on.getX() + 0.5, on.getY() + 1, on.getZ() + 0.5) : new Location(w, me.getX() - Math.sin(yaw) * 4, me.getY(), me.getZ() + Math.cos(yaw) * 4);
        int out = 0, i = 0;
        for (ItemStack egg : eggs) for (int k = 0; k < egg.getAmount(); k++, i++) {
            Location at = room(w, mid, me, i, SWIMMERS.contains(kind(egg)));
            at.setYaw((float) (me.getYaw() + 180));
            try {
                Entity mob = hatch(egg, at);
                if (mob == null || !mob.isValid()) continue;
                // 這是玩家自己要打的，護衛不要搶
                mob.addScoreboardTag("caravan_released");
                out++;
                w.spawnParticle(Particle.CLOUD, at.clone().add(0, 0.6, 0), 6, 0.3, 0.4, 0.3, 0.02);
            } catch (RuntimeException | LinkageError x) {
                plugin.getLogger().log(java.util.logging.Level.WARNING, "有一隻怪放不出來，請把這段貼給作者｜One mob could not be released", x);
            }
        }
        if (out > 0) w.playSound(mid, "minecraft:item.bundle.drop_contents", 1f, 0.7f);
        return out;
    }

    /** 繞著中間一圈一圈擺，都要站得住；真的沒地方就在玩家腳下。 */
    private static Location room(World w, Location mid, Location me, int i, boolean swims) {
        if (swims) for (int r = 0; r <= 6; r++) for (int a = 0; a < 8; a++) for (int y = 1; y >= -3; y--) {
            Block b = w.getBlockAt((int) Math.floor(mid.getX() + Math.cos(a * Math.PI / 4) * r), mid.getBlockY() + y, (int) Math.floor(mid.getZ() + Math.sin(a * Math.PI / 4) * r));
            if (b.isLiquid()) return new Location(w, b.getX() + 0.5, b.getY(), b.getZ() + 0.5);
        }
        for (int tries = 0; tries < 6; tries++) {
            double a = (i + tries) * 2.4, r = i == 0 && tries == 0 ? 0 : 1 + Math.sqrt(i) * 0.7 - tries * 0.2;
            Location at = CaravanPlugin.surface(w, mid.getX() + Math.cos(a) * r, mid.getZ() + Math.sin(a) * r, mid.getY());
            if (at != null) return at;
        }
        return me.clone();
    }

    private static String kind(ItemStack egg) { return egg.getType().name().replace("_SPAWN_EGG", ""); }

    /** 跟原版用生怪蛋一樣：先是正常的怪，再套上蛋裡的資料。 */
    private Entity hatch(ItemStack egg, Location at) {
        SpawnEggMeta meta = egg.getItemMeta() instanceof SpawnEggMeta m ? m : null;
        // 沒有另外寫資料的普通蛋，Spigot 一讀就會出錯
        EntitySnapshot look = meta == null || !meta.getAsComponentString().contains("entity_data=") ? null : Caravan.whole(meta.getSpawnedEntity());
        World w = at.getWorld();
        if (look == null) return w.spawnEntity(at, EntityType.valueOf(kind(egg)));
        Entity mob = look.createEntity(at);
        if (!(mob instanceof LivingEntity body)) return mob;
        for (String tag : mob.getScoreboardTags()) if (tag.startsWith(BossBars.TAG)) {
            String[] who = tag.substring(BossBars.TAG.length()).split("\\.", 2);
            if (who.length == 2) mob.setCustomName(plugin.special.bossName(who[0], who[1]));
        }
        // 只寫了體型、血量的怪會兩手空空，骷髏沒有弓就不會射：借一隻普通的，照牠的裝備穿
        if (!look.getAsString().contains("equipment:")) dress(body, w.spawnEntity(at, mob.getType()));
        return mob;
    }

    private static void dress(LivingEntity body, Entity model) {
        if (model instanceof LivingEntity m && m.getEquipment() != null && body.getEquipment() != null) {
            EntityEquipment from = m.getEquipment(), to = body.getEquipment();
            to.setItemInMainHand(from.getItemInMainHand());
            to.setItemInOffHand(from.getItemInOffHand());
            to.setArmorContents(from.getArmorContents());
        }
        if (model == null) return;
        // 偶爾會騎著雞或蜘蛛出生，一起收走
        if (model.getVehicle() != null) model.getVehicle().remove();
        model.getPassengers().forEach(Entity::remove);
        model.remove();
    }
}
