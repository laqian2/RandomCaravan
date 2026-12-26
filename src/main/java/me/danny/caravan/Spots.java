package me.danny.caravan;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 最近的結構大概在哪。照原版的擺放規則用種子算，生態域只問地形雜訊，不載入也不生成區塊。
 * 伺服器自己找，或只確認一個位置，都要當場拼出整座建築，會卡幾十到幾百毫秒，所以不問它。
 */
final class Spots {
    /** 數字和原版資料包的 structure_set 一樣。around：四周這麼多格也要是同樣的生態域。生態域前面有 ! 表示不能是。 */
    private record Rule(int spacing, int separation, int salt, String spigot, boolean triangular, int y, int around, List<String> biomes) {}

    private static final Map<String, Rule> RULES = Map.of(
            "ancient_city", new Rule(24, 8, 20083232, null, false, -27, 24, List.of("deep_dark")),
            "trial_chambers", new Rule(34, 12, 94251327, null, false, -30, 24, List.of("!deep_dark")),
            "mansion", new Rule(80, 20, 10387319, "seed-mansion", true, 72, 32, List.of("dark_forest", "pale_garden")),
            "monument", new Rule(32, 5, 10387313, "seed-monument", true, 60, 32, List.of("deep_ocean", "deep_cold_ocean", "deep_frozen_ocean", "deep_lukewarm_ocean")));

    /** 最多問幾個位置的生態域，免得很稀有的結構越找越遠。 */
    private static final int MOST = 250;

    private Spots() {}

    /** 會不會算這一種。資料包加的結構不會。 */
    static boolean knows(NamespacedKey id) { return id.toString().startsWith("minecraft:") && RULES.containsKey(id.getKey()); }

    /** 最近一座沒人去過的，沒有就是 null。 */
    static Location fresh(NamespacedKey id, Location from) {
        for (Location l : near(id, from, 4)) if (!l.getWorld().isChunkGenerated(l.getBlockX() >> 4, l.getBlockZ() >> 4)) return l;
        return null;
    }

    /** 由近到遠，最多 count 個。 */
    static List<Location> near(NamespacedKey id, Location from, int count) {
        Rule r = RULES.get(id.getKey());
        World w = from.getWorld();
        List<Location> out = new ArrayList<>(), all = new ArrayList<>();
        if (!w.canGenerateStructures()) return out;
        List<Biome> land = new ArrayList<>();
        boolean not = r.biomes.get(0).startsWith("!");
        for (String b : r.biomes) if (Registry.BIOME.get(NamespacedKey.minecraft(not ? b.substring(1) : b)) instanceof Biome x) land.add(x);
        if (land.isEmpty()) return out;
        Biome[] biomes = land.toArray(new Biome[0]);
        int salt = r.salt;
        if (r.spigot != null) {
            YamlConfiguration y = Bukkit.spigot().getConfig();
            salt = y.getInt("world-settings." + w.getName() + "." + r.spigot, y.getInt("world-settings.default." + r.spigot, salt));
        }
        int rx = Math.floorDiv(from.getBlockX() >> 4, r.spacing), rz = Math.floorDiv(from.getBlockZ() >> 4, r.spacing), k = r.spacing - r.separation;
        for (int x = rx - 8; x <= rx + 8; x++) for (int z = rz - 8; z <= rz + 8; z++) {
            Random g = new Random(x * 341873128712L + z * 132897987541L + w.getSeed() + salt);
            int dx = r.triangular ? (g.nextInt(k) + g.nextInt(k)) / 2 : g.nextInt(k), dz = r.triangular ? (g.nextInt(k) + g.nextInt(k)) / 2 : g.nextInt(k);
            all.add(new Location(w, (x * r.spacing + dx) * 16 + 8, r.y, (z * r.spacing + dz) * 16 + 8));
        }
        all.sort(Comparator.comparingDouble(l -> Roads.flat(l, from)));
        for (Location l : all.subList(0, Math.min(MOST, all.size()))) {
            if (out.size() >= count) break;
            if (fits(l, r.around, biomes, not)) out.add(l);
        }
        return out;
    }

    private static boolean fits(Location l, int around, Biome[] biomes, boolean not) {
        if ((l.getWorld().locateNearestBiome(l, 1, 1, 1024, biomes) == null) != not) return false;
        // 半路和邊上各看八個方向
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 4, far = i < 8 ? around : around / 2.0;
            if ((l.getWorld().locateNearestBiome(l.clone().add(Math.cos(a) * far, 0, Math.sin(a) * far), 1, 1, 1024, biomes) == null) != not) return false;
        }
        return true;
    }
}
