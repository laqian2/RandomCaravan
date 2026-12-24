package me.danny.caravan;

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
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

final class CaravanListener implements Listener {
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
            e.setDamage(plugin.getConfig().getDouble(key, 38) * plugin.level("guard-strength", 10) * (1 + plugin.getConfig().getDouble("raid.revenge-damage", 0.1) * plugin.active.revenge));
            return;
        }
        Player player = attacker instanceof Player p ? p
                : attacker instanceof Tameable t && t.getOwner() instanceof Player o ? o : null;
        if (player != null) plugin.active.provoke(player);
        boolean guard = victim != Caravan.Role.MERCHANT && victim != Caravan.Role.PACK && victim != Caravan.Role.SHOW;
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
        if (e.getEntity() instanceof Mob m && role(m) != Caravan.Role.MERCHANT && role(m) != Caravan.Role.PACK && role(m) != Caravan.Role.SHOW
                && plugin.active.guardDied(m)) {
            // 護衛身上的裝備不掉，只掉商團的福袋當戰利品
            int bags = plugin.getConfig().getInt("guards.reward-bags", 1) + plugin.active.revenge;
            for (int i = 0; i < bags; i++) m.getWorld().dropItem(m.getLocation(), plugin.extras.luckyBag().item());
            Caravan beaten = plugin.active;
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (plugin.active == beaten) plugin.leave("§c", "beaten");
            });
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) { plugin.updater.greet(e.getPlayer()); }

    /** 別的玩家打倒通緝犯，領走懸賞。 */
    @EventHandler
    public void onBounty(PlayerDeathEvent e) {
        Player dead = e.getEntity(), hunter = dead.getKiller();
        if (hunter == null || hunter.equals(dead) || !plugin.grudges.wanted(dead.getUniqueId())) return;
        int pay = (int) Math.round(plugin.grudges.debt(dead.getUniqueId()) * plugin.getConfig().getDouble("raid.bounty", 50) / 100);
        plugin.grudges.clear(dead.getUniqueId());
        if (plugin.active != null) plugin.active.forgive(dead);
        CaravanPlugin.pay(hunter, pay);
        for (Player p : org.bukkit.Bukkit.getOnlinePlayers()) p.sendMessage("§e" + Lang.chat(p, "hunted", hunter.getName(), dead.getName(), pay));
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
            // 對隊長右鍵問贖金，蹲下右鍵就付
            if (r == Caravan.Role.CAPTAIN && e.getHand() == org.bukkit.inventory.EquipmentSlot.HAND && plugin.grudges.debt(id) > 0) plugin.ransom(e.getPlayer(), e.getPlayer().isSneaking());
        } else if (plugin.active.isBanned(id)) {
            e.setCancelled(true);
            e.getPlayer().sendMessage("§c" + Lang.chat(e.getPlayer(), "banned"));
        } else if (e.getHand() == org.bukkit.inventory.EquipmentSlot.HAND) {
            plugin.active.charge(e.getPlayer(), e.getRightClicked());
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
}
