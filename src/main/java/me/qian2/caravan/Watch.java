package me.qian2.caravan;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Raider;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * 護衛會砍靠近商隊的怪物。追和打都用原版 AI，打完再交回去巡邏或歸隊。
 * 只管走到商隊旁邊、看得到的野生怪；有名字的、有標記的、關起來的都不碰，所以不會動到生怪塔和別的插件的怪。
 */
final class Watch {
    private static final class Hunt {
        final LivingEntity prey;
        int left, stale;
        double near = Double.MAX_VALUE, health = Double.MAX_VALUE;

        Hunt(LivingEntity prey, int left) {
            this.prey = prey;
            this.left = left;
        }

        /** 有沒有越追越近，或是打到牠；連續幾秒都沒有就是過不去。 */
        boolean stuck(Mob g) {
            double far = Math.sqrt(g.getLocation().distanceSquared(prey.getLocation())), hp = prey.getHealth();
            if (far < near - 0.7 || hp < health) stale = 0;
            else stale++;
            near = Math.min(near, far);
            health = Math.min(health, hp);
            return stale >= 4;
        }
    }

    private final CaravanPlugin plugin;
    private final World world;
    /** 哪個護衛在追哪隻。 */
    private final Map<UUID, Hunt> hunts = new HashMap<>();
    /** 追不到的怪，隔幾秒再理牠。 */
    private final Map<UUID, Integer> spared = new HashMap<>();

    Watch(CaravanPlugin plugin, World world) {
        this.plugin = plugin;
        this.world = world;
    }

    boolean busy(UUID guard) { return hunts.containsKey(guard); }

    boolean active() { return !hunts.isEmpty(); }

    /** 這隻是不是護衛正要對付的。 */
    boolean prey(Entity e) {
        for (Hunt h : hunts.values()) if (h.prey.getUniqueId().equals(e.getUniqueId())) return true;
        return false;
    }

    /** 要跟玩家打了，先不管怪物。 */
    void drop() { hunts.clear(); }

    /** 每秒一次。w、d 是商隊佔多大，free 是走得開，在船上就不行；back 是打完要送回去的護衛。 */
    void tick(Location center, double w, double d, boolean free, List<Mob> guards, Consumer<Mob> back) {
        FileConfiguration c = plugin.getConfig();
        double reach = Math.max(0, Math.min(24, c.getDouble("guards.watch.reach", 8)));
        boolean on = free && c.getBoolean("guard-monsters", true) && watched(center);
        for (Iterator<Hunt> it = hunts.values().iterator(); it.hasNext(); ) it.next().left--;
        spared.values().removeIf(n -> n <= 1);
        spared.replaceAll((id, n) -> n - 1);
        for (Mob g : guards) {
            Hunt h = hunts.get(g.getUniqueId());
            if (h == null) continue;
            boolean over = !h.prey.isValid() || h.prey.isDead();
            if (!over && h.stuck(g)) h.left = 0;
            if (!over && h.left <= 0) spared.put(h.prey.getUniqueId(), 8);
            if (on && !over && h.left > 0 && inside(h.prey, center, w + reach + 4, d + reach + 4, 10) && inside(g, center, w + reach + 6, d + reach + 6, 10)) {
                if (!h.prey.equals(g.getTarget())) g.setTarget(h.prey);
                continue;
            }
            hunts.remove(g.getUniqueId());
            stand(g);
            back.accept(g);
        }
        if (!on || guards.size() <= hunts.size()) return;
        List<LivingEntity> near = find(center, w + reach, d + reach);
        for (LivingEntity prey : near) {
            // 一隻怪最多兩個人去，其他人繼續顧營地
            int going = 0;
            for (Hunt h : hunts.values()) if (h.prey.equals(prey)) going++;
            for (; going < 2; going++) {
                Mob best = pick(prey, guards);
                if (best == null) break;
                hunts.put(best.getUniqueId(), new Hunt(prey, Math.max(3, c.getInt("guards.watch.seconds", 12))));
                best.setAware(true);
                best.setTarget(prey);
            }
        }
    }

    /** 自己走一步：先站穩再往前，過不去就往旁邊繞；四面都不通就是 null。 */
    static Location stride(Location at, double dx, double dz, double step) {
        World w = at.getWorld();
        int hx = at.getBlockX(), hz = at.getBlockZ();
        if (!w.isChunkLoaded(hx >> 4, hz >> 4)) return null;
        double y = at.getY(), here = Route.foot(w, hx, y, hz), len = Math.hypot(dx, dz);
        Location out = at.clone();
        // 陷在土裡就先上來
        if (here > y + 0.35) {
            out.setY(y + 0.34);
            return out;
        }
        if (len < 0.001) {
            if (!Double.isNaN(here)) out.setY(here);
            return Double.isNaN(here) ? null : out;
        }
        for (double turn : new double[]{0, 0.7, -0.7, 1.4, -1.4}) {
            double a = Math.atan2(dz, dx) + turn, far = Math.min(len, step), x = at.getX() + Math.cos(a) * far, z = at.getZ() + Math.sin(a) * far;
            int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
            if (!w.isChunkLoaded(bx >> 4, bz >> 4)) continue;
            double floor = Route.foot(w, bx, y, bz);
            if (Double.isNaN(floor)) continue;
            // 下坡先踩到地再往前，正要跨上高處的除外
            if (here < y - 0.35 && floor < here + 0.35) {
                out.setY(Math.max(here, y - 0.34));
                return out;
            }
            // 高一格的先抬腳再跨過去，身體才不會埋進土裡
            if (floor <= y + 0.35) {
                out.setX(x);
                out.setZ(z);
                out.setY(Math.max(floor, y - 0.34));
            } else out.setY(y + 0.34);
            out.setYaw((float) Math.toDegrees(Math.atan2(-Math.cos(a), Math.sin(a))));
            out.setPitch(0);
            return out;
        }
        return null;
    }

    private static void stand(Mob g) {
        g.setTarget(null);
        g.setAware(false);
    }

    /** 附近有人在才出手。 */
    private boolean watched(Location center) {
        for (Player p : world.getPlayers()) if (p.getLocation().distanceSquared(center) < 48 * 48) return true;
        return false;
    }

    /** 最近、有空、看得到牠的護衛，近戰優先；高處和水裡的留給弩手。 */
    private static final double CHASE = 20;

    private Mob pick(LivingEntity prey, List<Mob> guards) {
        Mob best = null;
        double dist = Double.MAX_VALUE;
        for (Mob g : guards) {
            if (!g.isValid() || hunts.containsKey(g.getUniqueId())) continue;
            boolean bow = g instanceof org.bukkit.entity.Pillager;
            Location at = prey.getLocation();
            if (!bow && (Math.abs(at.getY() - g.getLocation().getY()) > 3 || world.getBlockAt(at.getBlockX(), at.getBlockY(), at.getBlockZ()).isLiquid())) continue;
            double far = g.getLocation().distanceSquared(at) + (bow ? 144 : 0);
            // 營地另一頭的就算了，讓比較近的去
            if (far > CHASE * CHASE + (bow ? 144 : 0) || far >= dist || !g.hasLineOfSight(prey)) continue;
            dist = far;
            best = g;
        }
        return best;
    }

    private List<LivingEntity> find(Location center, double w, double d) {
        List<LivingEntity> out = new ArrayList<>();
        Collection<Entity> all = world.getNearbyEntities(center, w, 10, d);
        Set<String> leave = null;
        for (Entity e : all) {
            if (!(e instanceof Enemy) || !(e instanceof Mob m) || !m.isValid() || m.isDead() || spared.containsKey(m.getUniqueId())) continue;
            // 取過名字、有標記（別的插件的、怪物包放出來的）、坐在船或礦車裡、牽著的，都是有人留著的
            if (m.getCustomName() != null || !m.getScoreboardTags().isEmpty() || m.isInsideVehicle() || m.isLeashed() || m.isInvulnerable()) continue;
            if (m instanceof Raider r && r.getRaid() != null) continue;
            if (leave == null) leave = new HashSet<>(plugin.getConfig().getStringList("guards.watch.leave-alone"));
            if (leave.contains(m.getType().name())) continue;
            // 平常不會打人的，和撿過東西不會消失的，要真的盯上玩家才算
            boolean angry = m.getTarget() instanceof Player;
            if (!angry && (calm(m) || !m.getRemoveWhenFarAway())) continue;
            out.add(m);
        }
        // 正在追玩家的先處理，再來是離中間近的
        out.sort(java.util.Comparator.comparingDouble(m -> m.getLocation().distanceSquared(center) - (((Mob) m).getTarget() instanceof Player ? 1e6 : 0)));
        return out;
    }

    /** 沒惹牠就不會打人。 */
    private static boolean calm(Mob m) {
        return switch (m.getType().name()) {
            case "ENDERMAN", "ZOMBIFIED_PIGLIN", "SPIDER", "CAVE_SPIDER", "PIGLIN" -> true;
            default -> false;
        };
    }

    private static boolean inside(Entity e, Location center, double w, double d, double h) {
        Location at = e.getLocation();
        return at.getWorld() != null && at.getWorld().equals(center.getWorld()) && Math.abs(at.getX() - center.getX()) <= w && Math.abs(at.getZ() - center.getZ()) <= d && Math.abs(at.getY() - center.getY()) <= h;
    }
}
