package me.qian2.caravan;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 什麼時候、去哪裡。把靠在一起的玩家當成一區，每一區各自擲骰子，所以不同地方可以同時有商團。
 * 人多，或有人在那裡待很久，機會就比較大。
 */
final class Visits {
    /** 一位玩家從什麼時候開始待在這附近。 */
    private static final class Stay {
        Location from;
        long seconds;
    }

    private record Rest(Location at, long until) {}

    private final CaravanPlugin plugin;
    private final Map<UUID, Stay> stays = new HashMap<>();
    /** 剛有商團離開的地方，要休息一陣子。 */
    private final List<Rest> resting = new ArrayList<>();
    /** 剛遇過商團的人，走到別的地方也要休息。趕路的商團會在很遠的地方才散，只記地點不夠。 */
    private final Map<UUID, Long> met = new HashMap<>();
    private long now, nextCheck;

    Visits(CaravanPlugin plugin) { this.plugin = plugin; }

    void reset() { nextCheck = period(); }

    private long period() { return Math.max(1, plugin.getConfig().getLong("spawn.check-minutes", 10)) * 60; }

    /** 兩支商團至少隔多遠。 */
    double spacing() { return Math.max(64, plugin.getConfig().getDouble("spawn.spacing", 400)); }

    static boolean within(Location a, Location b, double far) {
        return a.getWorld().equals(b.getWorld()) && Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ()) < far;
    }

    void left(Location at, double factor) { resting.add(new Rest(at, now + rest(factor))); }

    private long rest(double factor) { return (long) (plugin.getConfig().getLong("spawn.cooldown-minutes", 60) * 60 * factor); }

    /** 這一區的人遇到一支了：停留的時間加上休息的時間之內，不再為他們擲骰子。 */
    private void met(List<Player> group) {
        long until = now + Math.max(1, plugin.getConfig().getLong("stay-minutes", 12)) * 60 + rest(plugin.visitsFactor());
        for (Player p : group) met.put(p.getUniqueId(), until);
    }

    void everySecond() {
        now++;
        double home = plugin.getConfig().getDouble("spawn.settled.distance", 96);
        stays.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);
        for (Player p : Bukkit.getOnlinePlayers()) {
            Stay s = stays.computeIfAbsent(p.getUniqueId(), k -> new Stay());
            if (s.from == null || !within(s.from, p.getLocation(), home)) {
                s.from = p.getLocation();
                s.seconds = 0;
            } else s.seconds++;
        }
        resting.removeIf(r -> r.until <= now);
        met.values().removeIf(until -> until <= now);
        if (plugin.visitsFactor() == 0 || --nextCheck > 0) return;
        nextCheck = period();
        roll();
    }

    /** 這一區的機率 (%)。 */
    double chance(List<Player> group) {
        double c = plugin.getConfig().getDouble("spawn.chance", 20);
        c *= 1 + Math.min(4, group.size() - 1) * plugin.getConfig().getDouble("spawn.crowd-bonus", 0.4);
        long longest = 0;
        for (Player p : group) if (stays.containsKey(p.getUniqueId())) longest = Math.max(longest, stays.get(p.getUniqueId()).seconds);
        if (longest >= plugin.getConfig().getDouble("spawn.settled.minutes", 20) * 60) c *= plugin.getConfig().getDouble("spawn.settled.bonus", 1.5);
        return c;
    }

    /** 靠在一起的玩家分成一組一組。 */
    List<List<Player>> groups() {
        List<String> worlds = plugin.getConfig().getStringList("spawn.worlds");
        List<Player> rest = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) if (worlds.isEmpty() ? p.getWorld().getEnvironment() == World.Environment.NORMAL : worlds.contains(p.getWorld().getName())) rest.add(p);
        double near = plugin.getConfig().getDouble("spawn.crowd-distance", 128);
        List<List<Player>> out = new ArrayList<>();
        while (!rest.isEmpty()) {
            Player first = rest.remove(0);
            List<Player> group = new ArrayList<>(List.of(first));
            for (Player p : new ArrayList<>(rest)) if (within(first.getLocation(), p.getLocation(), near)) {
                group.add(p);
                rest.remove(p);
            }
            out.add(group);
        }
        return out;
    }

    boolean full() { return plugin.wandering() >= Math.max(1, Math.min(8, plugin.getConfig().getInt("max-caravans", 3))); }

    private void roll() {
        List<List<Player>> all = groups();
        Collections.shuffle(all, plugin.rng);
        for (List<Player> group : all) {
            if (full()) return;
            // 剛遇過的人不算；同一群裡還沒遇過的照樣有機會
            group.removeIf(p -> met.containsKey(p.getUniqueId()));
            if (group.isEmpty()) continue;
            Location at = group.get(plugin.rng.nextInt(group.size())).getLocation();
            if (plugin.near(at, spacing()) != null || plugin.roads.near(at, spacing()) || resting.stream().anyMatch(r -> within(r.at, at, spacing()))) continue;
            if (plugin.rng.nextDouble() * 100 >= chance(group)) continue;
            // 一部分是趕路經過的，不是直接來紮營
            if (plugin.rng.nextDouble() * 100 < plugin.getConfig().getDouble("on-the-road", 50) && plugin.roads.start(group.get(plugin.rng.nextInt(group.size())), false)) {
                met(group);
                continue;
            }
            int[] far = plugin.intRange("spawn.distance", 24, 56);
            CaravanPlugin.Site camp = plugin.findCamp(at, far[0], far[1]);
            if (camp == null) continue;
            try {
                plugin.arrive(camp);
                met(group);
            } catch (IllegalStateException e) {
                plugin.getLogger().info("No suitable camp site this time.");
            } catch (RuntimeException | LinkageError e) {
                plugin.getLogger().log(java.util.logging.Level.WARNING, "這趟商團來不了，請把這段貼給作者｜A caravan could not arrive this time", e);
            }
        }
    }
}
