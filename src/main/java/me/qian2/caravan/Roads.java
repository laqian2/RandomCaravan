package me.qian2.caravan;

import me.qian2.caravan.api.Traveler;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import me.qian2.shared.Sky;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;

/**
 * 趕路的商團。附近沒人時只是一個會移動的座標，沒有實體也不載入區塊；有人靠近才真的走在路上，
 * 走遠了就收起來，貨架記著。晚上紮營，到了目的地做一陣子生意，再往下一個地方走。
 */
final class Roads {
    /** 目的地。name 是站點的名字，或 @ 開頭的語言代號。 */
    record Goal(String name, Location at) {}

    private enum Doing { WALK, NIGHT, STUCK, THERE }

    private final class Trip {
        /** 提過可以問路的人。 */
        final java.util.Set<java.util.UUID> told = new java.util.HashSet<>();
        final World world;
        final Layout look;
        double x, z;
        Goal goal;
        Doing doing = Doing.WALK;
        /** 在場的那支；附近沒人就是 null。last 是上次在場的樣子。 */
        Caravan here, last;
        Route seek;
        List<Home.Shelf> shelves;
        String theme;
        int house, legs, age, lonely, wait, shy, tries;
        /** 還要待幾秒。 */
        int stay;
        /** 找不到地方過夜，今晚就一直走。 */
        boolean awake;
        /** 這一趟已經算過了，換貨不會再算一次。 */
        boolean counted;

        Trip(World world, double x, double z, Goal goal) {
            this.world = world;
            this.x = x;
            this.z = z;
            this.goal = goal;
            house = plugin.rng.nextInt(8);
            look = Layout.of(CampSize.MEDIUM);
        }

        Location at() { return here != null ? here.center.clone() : new Location(world, x, 64, z); }

        double left() { return Math.hypot(goal.at.getX() - x, goal.at.getZ() - z); }
    }

    /** 離目的地幾格就算到了。村莊不走進去，護衛會嚇到村民。 */
    private static final int CLOSE = 48;
    /** 隊伍大約多長，路要比這個長才擺得下。 */
    private static final int ROOM = 19;
    /** 一支最多在外面走多久（秒）。 */
    private static final int OLD = 5400;

    private final CaravanPlugin plugin;
    private final List<Trip> trips = new ArrayList<>();
    private final Map<String, Location> stops = new TreeMap<>();
    /** 世界還沒載入的站點，存檔時照樣寫回去。 */
    private final Map<String, Map<String, Object>> away = new TreeMap<>();

    Roads(CaravanPlugin plugin) { this.plugin = plugin; }

    int count() { return trips.size(); }

    boolean has(Caravan c) { return trip(c) != null; }

    private Trip trip(Caravan c) {
        if (c != null) for (Trip t : trips) if (t.here == c) return t;
        return null;
    }

    private int sight() { return Math.max(24, (int) Math.min(200, plugin.getConfig().getDouble("road.appear-distance", 88))); }

    // ==================== 出發 ====================

    /** 從這位玩家附近經過。now：指令叫的，近一點，馬上看得到。 */
    boolean start(Player p, boolean now) { return start(p, now, null); }

    /** from 是從哪個生態域來，null 就隨機。 */
    boolean start(Player p, boolean now, String from) {
        Location me = p.getLocation();
        if (me.getWorld().getEnvironment() != World.Environment.NORMAL) return false;
        double far = Math.max(200, Math.min(3000, plugin.getConfig().getDouble("road.farthest", 1400)));
        // 就在站點或村莊裡等的人，有一半機會等到他們來
        Goal goal = !now && plugin.rng.nextBoolean() ? here(me) : null;
        boolean coming = goal != null;
        if (!coming) goal = pick(me, 150, far, null);
        double dx = goal.at.getX() - me.getX(), dz = goal.at.getZ() - me.getZ(), len = Math.max(1, Math.hypot(dx, dz));
        double back = now ? 46 : 150 + plugin.rng.nextInt(80), aside = plugin.rng.nextInt(17) - 8;
        if (coming) {
            // 目的地就是這裡：從隨便一個方向走過來
            double a = plugin.rng.nextDouble() * Math.PI * 2;
            dx = -Math.cos(a);
            dz = -Math.sin(a);
            len = 1;
        }
        // 從目的地的反方向來，這樣會走過玩家身邊
        Trip t = new Trip(me.getWorld(), me.getX() - dx / len * back - dz / len * aside, me.getZ() - dz / len * back + dx / len * aside, goal);
        t.awake = now;
        t.theme = from;
        // 已經是晚上：先在遠處過夜
        if (!t.awake && night(t.world)) t.doing = Doing.NIGHT;
        trips.add(t);
        for (Player x : Bukkit.getOnlinePlayers()) {
            if (!plugin.getConfig().getBoolean("show-message", true) || !plugin.hears(x, t.at())) continue;
            x.sendMessage("§e" + Lang.chat(x, "road_start", "@house." + t.house, goal.name, CaravanPlugin.where(x, ground(t, x))));
            String sound = plugin.getConfig().getString("announce.sound");
            if (sound != null && !sound.isBlank()) x.playSound(x.getLocation(), sound, 1f, 0.8f);
        }
        return true;
    }

    /** 商隊走在地上，不走空島。 */
    private static int low(World w, int x, int z) { return Sky.top(w, x, z, w.getMinHeight(), false); }

    /** 沒有實體時的高度：區塊有載入就用地面，沒有就用玩家的高度。 */
    private Location ground(Trip t, Player p) {
        Location l = t.at();
        if (t.here != null) return l;
        int bx = l.getBlockX(), bz = l.getBlockZ();
        l.setY(t.world.isChunkLoaded(bx >> 4, bz >> 4) ? low(t.world, bx, bz) + 1 : p == null ? 64 : p.getLocation().getY());
        return l;
    }

    /** 挑下一個目的地：站點、駐點、附近的村莊；都沒有就往遠方走。 */
    private Goal pick(Location from, double min, double max, Goal not) {
        List<Goal> all = new ArrayList<>();
        for (Map.Entry<String, Location> e : stops.entrySet()) for (int i = 0; i < 3; i++) all.add(new Goal(e.getKey(), e.getValue()));
        Location home = plugin.home.at();
        if (home != null) for (int i = 0; i < 2; i++) all.add(new Goal("@chat.goal.home", home));
        if (plugin.getConfig().getBoolean("road.villages", true)) for (Location v : villages(from, min, max)) all.add(new Goal("@chat.goal.village", v));
        all.removeIf(g -> !g.at.getWorld().equals(from.getWorld()) || flat(g.at, from) < min || flat(g.at, from) > max || not != null && flat(g.at, not.at) < 32);
        if (!all.isEmpty()) return all.get(plugin.rng.nextInt(all.size()));
        Goal g = null;
        for (int i = 0; i < 8; i++) {
            double a = plugin.rng.nextDouble() * Math.PI * 2, far = Math.max(min, 500 + plugin.rng.nextInt(300));
            g = new Goal("@chat.goal.far", from.clone().add(Math.cos(a) * far, 0, Math.sin(a) * far));
            // 市集不會開在海上
            if (!sea(g.at)) break;
        }
        return g;
    }

    /** 那裡是不是海。只問地形雜訊，不載入區塊。 */
    private boolean sea(Location to) {
        Biome[] sea = biomes("ocean", "deep_ocean", "cold_ocean", "deep_cold_ocean", "lukewarm_ocean", "deep_lukewarm_ocean", "warm_ocean", "frozen_ocean", "deep_frozen_ocean");
        try {
            Location l = to.clone();
            l.setY(62);
            return sea.length > 0 && l.getWorld().locateNearestBiome(l, 1, 1, 1024, sea) != null;
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    private static Biome[] biomes(String... names) {
        Set<Biome> set = new java.util.LinkedHashSet<>();
        for (String s : names) {
            Biome b = Registry.BIOME.get(NamespacedKey.minecraft(s));
            if (b != null) set.add(b);
        }
        return set.toArray(new Biome[0]);
    }

    /** 玩家腳邊的目的地。 */
    private Goal here(Location me) {
        for (Map.Entry<String, Location> e : stops.entrySet()) if (e.getValue().getWorld().equals(me.getWorld()) && flat(e.getValue(), me) < 100) return new Goal(e.getKey(), e.getValue());
        Location home = plugin.home.at();
        if (home != null && home.getWorld().equals(me.getWorld()) && flat(home, me) < 100) return new Goal("@chat.goal.home", home);
        List<Location> near = plugin.getConfig().getBoolean("road.villages", true) ? villages(me, 0, 100) : List.of();
        return near.isEmpty() ? null : new Goal("@chat.goal.village", near.get(0));
    }

    static double flat(Location a, Location b) { return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ()); }

    private static final String[] VILLAGE_LAND = {"plains", "meadow", "desert", "savanna", "snowy_plains", "taiga"};

    /** 最近的三個村莊。照原版的擺放規則用種子算，生態域只問地形雜訊，不載入也不生成區塊。 */
    private List<Location> villages(Location from, double min, double max) {
        List<Location> out = new ArrayList<>();
        World w = from.getWorld();
        if (!w.canGenerateStructures()) return out;
        try {
            Biome[] land = biomes(VILLAGE_LAND);
            if (land.length == 0) return out;
            YamlConfiguration y = Bukkit.spigot().getConfig();
            int salt = y.getInt("world-settings." + w.getName() + ".seed-village", y.getInt("world-settings.default.seed-village", 10387312));
            int rx = Math.floorDiv(from.getBlockX() >> 4, 34), rz = Math.floorDiv(from.getBlockZ() >> 4, 34), reach = (int) Math.max(1, Math.min(4, Math.ceil(max / 544)));
            List<Location> found = new ArrayList<>();
            for (int i = rx - reach; i <= rx + reach; i++) for (int j = rz - reach; j <= rz + reach; j++) {
                Random r = new Random(i * 341873128712L + j * 132897987541L + w.getSeed() + salt);
                Location l = new Location(w, (i * 34 + r.nextInt(26)) * 16 + 8, 72, (j * 34 + r.nextInt(26)) * 16 + 8);
                if (flat(l, from) >= min && flat(l, from) <= max) found.add(l);
            }
            found.sort(Comparator.comparingDouble(l -> flat(l, from)));
            for (Location l : found) {
                if (out.size() == 3) break;
                if (w.locateNearestBiome(l, 1, 1, 1024, land) != null) out.add(l);
            }
        } catch (RuntimeException | LinkageError e) {
            // 自訂世界產生器可能不給查；沒有村莊就往別的地方走
            if (!told) plugin.getLogger().warning("查不到村莊的位置，商團會往別的地方走｜Could not work out where villages are: " + e);
            told = true;
        }
        return out;
    }

    private boolean told;

    // ==================== 每刻、每秒 ====================

    void step() {
        if (trips.isEmpty()) return;
        for (Trip t : trips) if (t.seek != null && t.seek.run(100)) found(t);
    }

    void everySecond() {
        if (trips.isEmpty()) return;
        Route.boats = plugin.getConfig().getBoolean("road.boats", true);
        for (Trip t : new ArrayList<>(trips)) {
            try {
                second(t);
            } catch (RuntimeException | LinkageError e) {
                plugin.getLogger().log(java.util.logging.Level.WARNING, "一支趕路的商團出錯，先請他們離開，請把這段貼給作者｜A caravan on the road failed and was sent away", e);
                drop(t);
            }
        }
    }

    private void second(Trip t) {
        t.age++;
        if (t.wait > 0) t.wait--;
        if (t.here != null) {
            present(t);
            return;
        }
        double near = nearest(t);
        // 很久沒人在附近，或在外面太久了：悄悄結束，把名額讓出來
        t.lonely = near > 700 ? t.lonely + 1 : 0;
        if (t.lonely > 300 || t.age > OLD) {
            drop(t);
            return;
        }
        clock(t);
        if (t.doing == Doing.WALK && t.seek == null) {
            double d = t.left(), go = Math.min(d, 20 * Math.max(0.03, Math.min(0.3, plugin.getConfig().getDouble("road.speed", 0.11))));
            if (d > 0.01) {
                t.x += (t.goal.at.getX() - t.x) / d * go;
                t.z += (t.goal.at.getZ() - t.z) / d * go;
            }
            if (t.left() <= CLOSE) there(t);
        }
        if (t.doing == Doing.THERE && t.stay-- <= 0) {
            next(t);
            return;
        }
        // 剛剛還在眼前的，回來時不用躲；離遠了才算重新遇到
        if (near > sight() + 40) t.shy = 0;
        if (near > sight() || t.wait > 0 || t.seek != null) return;
        if (t.doing == Doing.WALK) {
            if (!seen(t)) seek(t);
        } else if (pitch(t)) {
            t.tries = 0;
        } else if (++t.tries >= 2 && t.doing == Doing.THERE) {
            // 到了卻沒地方紮營：整隊停在路邊做生意
            seek(t);
        } else if (t.tries >= 2) {
            t.tries = 0;
            t.awake = true;
            t.doing = Doing.WALK;
        } else t.wait = 3;
    }

    /** 正在玩家看得到的地方。 */
    /** 走到趕路的商隊旁邊，提一次商隊長可以問路。一趟一次，寫在快捷欄上面。 */
    private void hint(Trip t, Caravan c) {
        for (Player p : t.world.getPlayers()) {
            if (t.told.contains(p.getUniqueId()) || p.getLocation().distanceSquared(c.center) > 9 * 9 || c.isBanned(p.getUniqueId())) continue;
            t.told.add(p.getUniqueId());
            p.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR, new net.md_5.bungee.api.chat.TextComponent("§7" + Lang.chat(p, "road_hint")));
        }
    }

    private void present(Trip t) {
        Caravan c = t.here;
        t.x = c.center.getX();
        t.z = c.center.getZ();
        if (c.tick()) {
            // 被指令清掉的就算走了；只是區塊卸載的話先收起來
            if (c.killed()) plugin.leave(c, "§7", "depart_early");
            else fold(t);
            return;
        }
        if (c.busy()) return;
        hint(t, c);
        double near = nearest(t);
        if (near > sight() + 40 || c.road != null && c.road.lost || c.peaceful != Caravan.peaceful(t.world)) {
            fold(t);
            // 原地過不去的，沒人看的時候會自己想辦法過去
            if (t.doing == Doing.STUCK) t.doing = Doing.WALK;
            return;
        }
        if (t.age > OLD) {
            plugin.leave(c, "§7", "depart");
            return;
        }
        clock(t);
        if (c.road == null) {
            if (t.doing == Doing.THERE && t.stay-- <= 0) next(t);
            else if (t.doing == Doing.STUCK && t.stay-- <= 0) turn(t);
            else if (t.doing == Doing.WALK && t.seek == null && t.wait == 0) seek(t);
            return;
        }
        if (t.doing == Doing.THERE && t.stay-- <= 0) {
            next(t);
            return;
        }
        if (t.doing == Doing.WALK && t.left() <= CLOSE) there(t);
        if (t.doing == Doing.WALK && c.road.stuck) {
            t.doing = Doing.STUCK;
            t.stay = 180;
        }
        if (t.doing == Doing.STUCK && t.stay-- <= 0) { turn(t); return; }
        if (t.doing == Doing.WALK) {
            // 換了目的地，或剛從停下來的地方要出發
            if (t.seek == null && t.wait == 0 && (c.road.hold || c.road.goalX != t.goal.at.getX() || c.road.goalZ != t.goal.at.getZ())) seek(t);
            return;
        }
        if (t.wait > 0) return;
        // 邊走邊找紮營的地方。到了目的地還是找不到，就停在路邊做生意
        if (pitch(t)) return;
        t.wait = 10;
        // 村莊停在村外，玩家設的站點才走到旁邊
        if (t.doing == Doing.THERE && (!stops.containsKey(t.goal.name) || t.left() < 12) || c.road.stuck) c.road.hold = true;
        if (t.doing == Doing.NIGHT && ++t.tries >= 6) {
            t.tries = 0;
            t.awake = true;
            t.doing = Doing.WALK;
        }
    }

    private static boolean night(World w) { return w.getTime() >= 12800 && w.getTime() < 23200; }

    /** 天黑紮營，天亮出發。 */
    private void clock(Trip t) {
        boolean night = night(t.world);
        if (!night) t.awake = false;
        if (night && t.doing == Doing.WALK && !t.awake && plugin.getConfig().getBoolean("road.camp-at-night", true)) {
            t.doing = Doing.NIGHT;
            t.stay = 900;
            t.wait = 0;
            t.tries = 0;
        } else if (t.doing == Doing.NIGHT && (!night || t.stay-- <= 0)) {
            // 時間停在晚上的世界，過一陣子也要走
            t.awake = night;
            t.doing = Doing.WALK;
            t.wait = 0;
        }
    }

    private void there(Trip t) {
        t.doing = Doing.THERE;
        t.seek = null;
        int minutes = Math.max(1, plugin.getConfig().getInt("stay-minutes", 12) - 2 + plugin.rng.nextInt(5));
        t.stay = minutes * 60;
        t.wait = 0;
        t.tries = 0;
        if (!plugin.getConfig().getBoolean("show-message", true) || t.goal.name.equals("@chat.goal.far")) return;
        for (Player p : Bukkit.getOnlinePlayers()) if (plugin.hears(p, t.at()))
            plugin.announce(p, "§e" + Lang.chat(p, "road_there", "@house." + t.house, t.goal.name, CaravanPlugin.where(p, ground(t, p)), minutes), t.here);
    }

    /** 這一站做完生意了。走過幾站就真的回去。 */
    private void next(Trip t) {
        if (++t.legs >= Math.max(1, plugin.getConfig().getInt("road.legs", 3))) {
            if (t.here != null) plugin.leave(t.here, "§7", "depart");
            else drop(t);
            return;
        }
        t.goal = pick(t.at(), 150, Math.max(200, Math.min(3000, plugin.getConfig().getDouble("road.farthest", 1400))), t.goal);
        t.doing = Doing.WALK;
        t.wait = 0;
        if (t.here != null) plugin.tell(t.here, "road_next", "@house." + t.house, t.goal.name);
    }

    /** 前面過不去：歇一陣子就改道，去別的地方。 */
    private void turn(Trip t) {
        t.goal = pick(t.at(), 150, 1400, t.goal);
        t.doing = Doing.WALK;
        t.wait = 0;
        plugin.tell(t.here, "road_turn", "@house." + t.house, t.goal.name);
    }

    // ==================== 出現和收起來 ====================

    private double nearest(Trip t) {
        double best = Double.MAX_VALUE;
        for (Player p : t.world.getPlayers()) best = Math.min(best, Math.hypot(p.getLocation().getX() - t.x, p.getLocation().getZ() - t.z));
        return best;
    }

    /** 有人在很近的地方盯著看，先不要憑空冒出來。最多等 15 秒。 */
    private boolean seen(Trip t) {
        if (t.shy >= 15) return false;
        for (Player p : t.world.getPlayers()) {
            Location l = p.getLocation();
            double dx = t.x - l.getX(), dz = t.z - l.getZ(), len = Math.hypot(dx, dz), yaw = Math.toRadians(l.getYaw());
            if (len < 36 && (len < 6 || (-Math.sin(yaw) * dx + Math.cos(yaw) * dz) / len > 0.5)) {
                t.shy++;
                return true;
            }
        }
        return false;
    }

    /** 找一段走得通的路，找到了隊伍才會上路。 */
    private void seek(Trip t) {
        t.wait = 5;
        Location from = t.here != null ? t.here.center : null;
        if (from == null) {
            int bx = (int) Math.floor(t.x), bz = (int) Math.floor(t.z);
            // 剛好在水裡或樹幹上：旁邊找一格
            for (int r = 0; r <= 12 && from == null; r += 3) for (int i = 0; i < (r == 0 ? 1 : 8) && from == null; i++) {
                int x = bx + (int) Math.round(Math.cos(i * Math.PI / 4) * r), z = bz + (int) Math.round(Math.sin(i * Math.PI / 4) * r);
                if (!t.world.isChunkLoaded(x >> 4, z >> 4)) continue;
                int top = low(t.world, x, z);
                double y = Route.foot(t.world, x, top + 1, z);
                if (!Double.isNaN(y)) from = new Location(t.world, x + 0.5, y, z + 0.5);
            }
        }
        if (from == null) return;
        double gx = t.goal.at.getX(), gz = t.goal.at.getZ();
        if (t.doing == Doing.THERE) {
            // 只是要找一段路排隊，往外找才不會走進村子
            double dx = from.getX() - gx, dz = from.getZ() - gz, len = Math.hypot(dx, dz);
            gx = from.getX() + (len < 1 ? 60 : dx / len * 60);
            gz = from.getZ() + (len < 1 ? 0 : dz / len * 60);
        }
        t.seek = new Route(t.world, from.getX(), from.getY(), from.getZ(), gx, gz);
    }

    private void found(Trip t) {
        List<double[]> path = t.seek.path();
        t.seek = null;
        boolean park = t.doing == Doing.THERE && t.here == null;
        if (t.doing != Doing.WALK && !park || t.here != null && t.here.busy()) return;
        if (March.length(path) < ROOM) {
            t.wait = 10;
            // 停在這裡出不去：換一個方向試試
            if (t.here != null && ++t.tries % 4 == 0) t.goal = pick(t.at(), 150, 1400, t.goal);
            return;
        }
        try {
            March road = new March(plugin, t.world, path, t.goal.at.getX(), t.goal.at.getZ());
            road.hold = park;
            show(t, road, null);
        } catch (RuntimeException | LinkageError e) {
            plugin.getLogger().log(java.util.logging.Level.WARNING, "商團上不了路，請把這段貼給作者｜A caravan could not take to the road", e);
            drop(t);
        }
    }

    /** 就地紮營。附近沒地方就回傳 false。 */
    private boolean pitch(Trip t) {
        Location at = ground(t, null);
        if (!t.world.isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4)) return false;
        CaravanPlugin.Site site = plugin.roadside(at, t.doing == Doing.THERE ? 36 : 24, t.here);
        if (site == null) return false;
        try {
            show(t, null, site);
            return true;
        } catch (IllegalStateException e) {
            return false;
        }
    }

    /** 換一種樣子出現：走在路上，或紮營。貨架接著用。 */
    private void show(Trip t, March road, CaravanPlugin.Site site) {
        fold(t);
        boolean first = t.shelves == null;
        Caravan c = road != null ? new Caravan(plugin, road, t.look, t.house, t.theme, t.shelves, !t.counted, plugin.rng)
                : new Caravan(plugin, site.at(), site.layout(), t.house, t.theme, t.shelves, !t.counted, plugin.rng);
        if (t.last != null) c.resume(t.last, !first);
        t.here = c;
        t.last = null;
        t.shy = 0;
        t.theme = c.region == null ? null : c.region.id();
        plugin.camps.add(c);
        // 第一次出現要等貨進好，才知道架上有什麼
        if (first) c.whenReady(() -> open(t, c));
    }

    private void open(Trip t, Caravan c) {
        t.shelves = c.shelves();
        if (t.counted) return;
        t.counted = true;
        plugin.trips++;
        plugin.saveDemand();
    }

    /** 收起來，只留位置和貨架。 */
    private void fold(Trip t) {
        Caravan c = t.here;
        if (c == null) return;
        List<Home.Shelf> now = c.shelves();
        // 小營放不下的客座商人這次沒出場，貨架先幫他留著
        if (t.shelves != null && now != null) for (Home.Shelf s : t.shelves) if (s.name() != null && s.name().startsWith("guest:") && now.stream().noneMatch(n -> s.name().equals(n.name()))) now.add(s);
        t.shelves = now;
        t.x = c.center.getX();
        t.z = c.center.getZ();
        t.last = c;
        t.here = null;
        t.shy = 15;
        plugin.camps.remove(c);
        c.remove();
    }

    private void drop(Trip t) {
        Caravan c = t.here;
        trips.remove(t);
        if (c != null) {
            plugin.camps.remove(c);
            c.remove();
        }
    }

    /** 這支已經由別的地方收掉了：被搶、被請走。 */
    void gone(Caravan c) { trips.removeIf(t -> t.here == c); }

    /** 換一批貨，人和位置不變。 */
    boolean refresh(Caravan c) {
        Trip t = trip(c);
        c.settleDemand();
        fold(t);
        t.shelves = null;
        t.theme = null;
        t.wait = 0;
        t.shy = 15;
        return true;
    }

    /** 沒有實體的也一起請走。回傳走了幾支。 */
    int dismiss(boolean all, Player p) {
        List<Trip> far = new ArrayList<>(trips.stream().filter(t -> t.here == null).toList());
        if (p != null) far.sort(Comparator.comparingDouble(t -> t.world.equals(p.getWorld()) ? flat(t.at(), p.getLocation()) : 1e9));
        int n = 0;
        for (Trip t : far) {
            trips.remove(t);
            n++;
            if (!all) break;
        }
        return n;
    }

    // ==================== 問路 ====================

    /** 右鍵商人：在路上的會停下來；問商隊長會說要去哪。 */
    void ask(Player p, Caravan c, java.util.UUID who) {
        Trip t = trip(c);
        if (t == null) return;
        if (c.road != null) c.road.stop();
        if (!c.isLeader(who)) return;
        String key = switch (t.doing) {
            case WALK -> "road_ask";
            case NIGHT -> "road_ask_night";
            case STUCK -> "road_ask_stuck";
            case THERE -> "road_ask_there";
        };
        p.sendMessage(Lang.spoken("§7", Lang.chat(p, key, "@house." + t.house, t.goal.name, dir(t), Math.max(10, Math.round(t.left() / 10) * 10))));
    }

    private static String dir(Trip t) {
        int i = (int) Math.round(Math.toDegrees(Math.atan2(-(t.goal.at.getX() - t.x), t.goal.at.getZ() - t.z)) / 45) & 7;
        return "@dir." + i;
    }

    void info(CommandSender s) {
        for (Trip t : trips) {
            boolean same = s instanceof Player p && p.getWorld().equals(t.world);
            CaravanPlugin.say(s, t.doing == Doing.WALK ? "road_info" : "road_info_camp", "@house." + t.house, t.goal.name, same ? CaravanPlugin.where((Player) s, ground(t, (Player) s)) : t.world.getName(), Math.max(10, Math.round(t.left() / 10) * 10));
        }
    }

    /** 隨機來訪要離趕路的遠一點。 */
    boolean near(Location at, double far) { return trips.stream().anyMatch(t -> t.world.equals(at.getWorld()) && flat(t.at(), at) < far); }

    /** 給行商羅盤看的：哪一家、現在在哪。 */
    record Seen(Location at, int house) {}

    List<Seen> seen(World w) {
        List<Seen> out = new ArrayList<>();
        for (Trip t : trips) {
            Location at = ground(t, null);
            if (at.getWorld().equals(w)) out.add(new Seen(at, t.house));
        }
        return out;
    }

    List<Traveler> list() {
        List<Traveler> out = new ArrayList<>();
        for (Trip t : trips) out.add(new Traveler(ground(t, null), t.goal.at.clone(), Lang.chat(null, "road_name", t.goal.name), t.doing != Doing.WALK));
        return out;
    }

    // ==================== 站點 ====================

    Set<String> stops() {
        Set<String> all = new java.util.TreeSet<>(stops.keySet());
        all.addAll(away.keySet());
        return all;
    }

    void stop(CommandSender s, String[] args) {
        String what = args.length > 1 ? args[1].toLowerCase(java.util.Locale.ROOT) : "";
        what = Map.of("加", "add", "新增", "add", "移除", "remove", "刪除", "remove", "刪", "remove").getOrDefault(what, what);
        // @ 開頭會被當成語言代號
        String name = args.length > 2 ? String.join(" ", List.of(args).subList(2, args.length)).replace("§", "").replaceFirst("^@+", "").trim() : "";
        if (what.equals("add") && !name.isEmpty()) {
            if (!(s instanceof Player p)) { CaravanPlugin.say(s, "player_only"); return; }
            if (p.getWorld().getEnvironment() != World.Environment.NORMAL) { CaravanPlugin.say(s, "only_overworld"); return; }
            if (name.length() > 24) name = name.substring(0, 24).trim();
            if (stops().size() >= 50 && !stops().contains(name)) { CaravanPlugin.say(s, "stop_many"); return; }
            away.remove(name);
            stops.put(name, p.getLocation());
            save();
            CaravanPlugin.say(s, "stop_added", name);
        } else if (what.equals("remove") && !name.isEmpty()) {
            boolean had = stops.remove(name) != null | away.remove(name) != null;
            if (had) save();
            CaravanPlugin.say(s, had ? "stop_removed" : "stop_unknown", name);
        } else {
            CaravanPlugin.say(s, stops().isEmpty() ? "stop_none" : "stop_list", stops().size());
            for (Map.Entry<String, Location> e : stops.entrySet()) s.sendMessage("§f" + e.getKey() + " §7" + e.getValue().getWorld().getName() + " " + e.getValue().getBlockX() + ", " + e.getValue().getBlockY() + ", " + e.getValue().getBlockZ());
            CaravanPlugin.say(s, "stop_how");
        }
    }

    private File file() { return new File(plugin.getDataFolder(), "stops.yml"); }

    void load() {
        stops.clear();
        away.clear();
        if (!file().exists()) return;
        YamlConfiguration y = new YamlConfiguration();
        try {
            y.load(file());
        } catch (IOException | InvalidConfigurationException e) {
            plugin.getLogger().warning("stops.yml 讀不了，先當作沒有站點｜Could not read stops.yml: " + e.getMessage());
            // 留一份，免得下次存檔把原本寫的蓋掉
            if (!file().renameTo(new File(plugin.getDataFolder(), "stops-broken.yml"))) plugin.getLogger().warning("stops-broken.yml?");
            return;
        }
        for (Map<?, ?> m : y.getMapList("stops")) {
            try {
                String name = String.valueOf(m.get("name")).replaceFirst("^@+", "");
                World w = Bukkit.getWorld(String.valueOf(m.get("world")));
                double x = ((Number) m.get("x")).doubleValue(), h = ((Number) m.get("y")).doubleValue(), z = ((Number) m.get("z")).doubleValue();
                if (w != null) stops.put(name, new Location(w, x, h, z));
                else away.put(name, Map.of("name", name, "world", String.valueOf(m.get("world")), "x", x, "y", h, "z", z));
            } catch (RuntimeException e) {
                plugin.getLogger().warning("stops.yml 有一筆看不懂，先略過｜One stop was skipped: " + m);
            }
        }
    }

    private void save() {
        List<Map<String, Object>> all = new ArrayList<>(away.values());
        for (Map.Entry<String, Location> e : stops.entrySet()) {
            Location l = e.getValue();
            all.add(new java.util.LinkedHashMap<>(Map.of("name", e.getKey(), "world", l.getWorld().getName(), "x", l.getBlockX(), "y", l.getBlockY(), "z", l.getBlockZ())));
        }
        YamlConfiguration y = new YamlConfiguration();
        y.set("stops", all);
        try {
            y.save(file());
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save stops.yml: " + e.getMessage());
        }
    }
}
