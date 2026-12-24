package me.danny.caravan;

import io.papermc.paper.event.player.PlayerTradeEvent;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Tameable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.AreaEffectCloudApplyEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HexFormat;
import java.util.UUID;

final class CaravanListener implements Listener {
    private static final UUID PACK_ID = UUID.fromString("6f0c1a52-7e0b-4a3e-9d55-2c4b8f1e7a90");

    private final CaravanPlugin plugin;

    CaravanListener(CaravanPlugin plugin) { this.plugin = plugin; }

    private Caravan.Role role(Entity e) {
        return plugin.active == null || e == null ? null : plugin.active.role(e.getUniqueId());
    }

    /** 找出真正動手的實體：箭的射手、TNT 的點火者。 */
    private static Entity source(Entity e) {
        if (e instanceof Projectile p && p.getShooter() instanceof Entity s) return s;
        if (e instanceof TNTPrimed t && t.getSource() != null) return t.getSource();
        return e;
    }

    /** 領地插件若擋掉生怪，放行商團自己的成員。 */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSpawn(CreatureSpawnEvent e) {
        if (plugin.spawning) e.setCancelled(false);
    }

    /** 選用：把翻譯資源包送給玩家。 */
    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        String url = plugin.getConfig().getString("resource-pack.url"), sha1 = plugin.getConfig().getString("resource-pack.sha1");
        if (url == null || url.isBlank()) return;
        byte[] hash = sha1 != null && sha1.matches("[0-9a-fA-F]{40}") ? HexFormat.of().parseHex(sha1) : null;
        e.getPlayer().addResourcePack(PACK_ID, url, hash, Lang.chat(e.getPlayer(), "pack"), false);
    }

    /** 保險：若有貼著商團標記、卻不屬於目前商團的實體被載入，直接清掉。 */
    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent e) {
        for (Entity x : e.getEntities()) if (plugin.stray(x)) x.remove();
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (plugin.active == null) return;
        Entity attacker = e instanceof EntityDamageByEntityEvent by ? source(by.getDamager()) : null;
        Caravan.Role victim = role(e.getEntity()), hitter = role(attacker);
        if (victim == null) {
            if (hitter == null) return;
            // 護衛只傷害仇恨名單上的玩家
            if (!(e.getEntity() instanceof Player p) || !plugin.active.isHostile(p.getUniqueId())) {
                e.setCancelled(true);
                return;
            }
            // 沿用原版 0.5 秒受傷無敵，避免多名護衛同時命中直接秒殺
            if (!plugin.active.landHit(p.getUniqueId())) {
                e.setCancelled(true);
                return;
            }
            String key = switch (hitter) {
                case CAPTAIN -> "guards.captain-damage";
                case ARCHER -> "guards.archer-damage";
                default -> "guards.melee-damage";
            };
            e.setDamage(plugin.getConfig().getDouble(key, 38) * plugin.level("guard-strength", 10));
            return;
        }
        Player player = attacker instanceof Player p ? p
                : attacker instanceof Tameable t && t.getOwner() instanceof Player o ? o : null;
        if (player != null) plugin.active.provoke(player);
        boolean guard = victim != Caravan.Role.MERCHANT && victim != Caravan.Role.PACK;
        // 商人與羊駝打不死；護衛只會被玩家打傷。/kill 與虛空照常
        EntityDamageEvent.DamageCause cause = e.getCause();
        if (cause == EntityDamageEvent.DamageCause.KILL || cause == EntityDamageEvent.DamageCause.VOID) return;
        if (!guard || player == null) e.setCancelled(true);
    }

    /** 對商團丟藥水等於動手，而且沒有效果，免得把護衛送上天。 */
    @EventHandler(ignoreCancelled = true)
    public void onSplash(PotionSplashEvent e) {
        boolean hit = false;
        for (LivingEntity x : e.getAffectedEntities()) if (role(x) != null) {
            e.setIntensity(x, 0);
            hit = true;
        }
        if (hit && e.getEntity().getShooter() instanceof Player p) plugin.active.provoke(p);
    }

    @EventHandler(ignoreCancelled = true)
    public void onCloud(AreaEffectCloudApplyEvent e) {
        e.getAffectedEntities().removeIf(x -> role(x) != null);
    }

    @EventHandler(ignoreCancelled = true)
    public void onTarget(EntityTargetEvent e) {
        if (plugin.active == null || e.getTarget() == null) return;
        if (role(e.getTarget()) != null) e.setCancelled(true);
        else if (role(e.getEntity()) != null && !plugin.active.isHostile(e.getTarget().getUniqueId())) e.setCancelled(true);
    }

    @EventHandler
    public void onDeath(EntityDeathEvent e) {
        if (role(e.getEntity()) == null) return;
        e.getDrops().clear();
        e.setDroppedExp(0);
        if (e.getEntity() instanceof Mob m && role(m) != Caravan.Role.MERCHANT && role(m) != Caravan.Role.PACK
                && plugin.active.guardDied(m)) {
            // 護衛身上的裝備不掉，只掉商團的福袋當戰利品
            int bags = plugin.getConfig().getInt("guards.reward-bags", 1);
            for (int i = 0; i < bags; i++) m.getWorld().dropItem(m.getLocation(), plugin.extras.luckyBag().item());
            Caravan beaten = plugin.active;
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (plugin.active == beaten) plugin.leave("§c", "beaten");
            });
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEntityEvent e) {
        Caravan.Role r = role(e.getRightClicked());
        if (r == null) return;
        UUID id = e.getPlayer().getUniqueId();
        ItemStack hand = e.getPlayer().getInventory().getItem(e.getHand());
        String held = hand == null ? "" : hand.getType().name();
        if (r != Caravan.Role.MERCHANT || held.equals("NAME_TAG") || held.equals("LEAD")) {
            e.setCancelled(true);
        } else if (plugin.active.isBanned(id)) {
            e.setCancelled(true);
            e.getPlayer().sendMessage("§c" + Lang.chat(e.getPlayer(), "banned"));
        } else if (e.getHand() == org.bukkit.inventory.EquipmentSlot.HAND) {
            plugin.gossip.maybe(e.getPlayer(), plugin.active.merchantName(e.getRightClicked().getUniqueId()), plugin.active.house);
        }
    }

    /** 生怪蛋不能拿來改生怪磚，避免破壞平衡或誤觸。 */
    @EventHandler(ignoreCancelled = true)
    public void onSpawner(PlayerInteractEvent e) {
        if (!plugin.getConfig().getBoolean("protect-spawners", true) || e.getClickedBlock() == null || e.getItem() == null || !Caravan.fightable(e.getPlayer())) return;
        if (e.getItem().getType().name().endsWith("_SPAWN_EGG") && e.getClickedBlock().getType().name().endsWith("SPAWNER")) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTrade(PlayerTradeEvent e) {
        if (role(e.getVillager()) == null) return;
        String key = plugin.active.keyOf(e.getTrade().getResult());
        if (key.equals("WANTED")) return;
        plugin.active.sold(key);
        plugin.demand.bought(key);
    }
}
