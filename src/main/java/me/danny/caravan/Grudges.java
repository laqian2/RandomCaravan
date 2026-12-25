package me.danny.caravan;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 誰搶過商團。grudge 決定復仇隊多強（0 就不會來），wanted 是還要被漲價幾趟，debt 是贖金，raids 是總共搶過幾次，八卦會一直記得。 */
final class Grudges {
    static final int WORST = 3;

    static final class Raider {
        String name;
        int raids, grudge, wanted, debt;
        /** 被復仇隊教訓過幾次。 */
        int beaten;
    }

    private final CaravanPlugin plugin;
    private final Map<UUID, Raider> all = new HashMap<>();

    Grudges(CaravanPlugin plugin) { this.plugin = plugin; }

    private File file() { return new File(plugin.getDataFolder(), "raiders.yml"); }

    void load() {
        all.clear();
        if (!file().exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file());
        for (String id : y.getKeys(false)) {
            ConfigurationSection s = y.getConfigurationSection(id);
            if (s == null) continue;
            try {
                Raider r = new Raider();
                r.name = String.valueOf(s.getString("name"));
                r.raids = s.getInt("raids", 0);
                r.grudge = s.getInt("grudge", 0);
                r.beaten = s.getInt("beaten", 0);
                r.wanted = s.getInt("wanted", 0);
                r.debt = s.getInt("debt", 0);
                all.put(UUID.fromString(id), r);
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("raiders.yml: skipped " + id);
            }
        }
    }

    private void save() {
        YamlConfiguration y = new YamlConfiguration();
        all.forEach((id, r) -> {
            y.set(id + ".name", r.name);
            y.set(id + ".raids", r.raids);
            y.set(id + ".grudge", r.grudge);
            y.set(id + ".beaten", r.beaten);
            y.set(id + ".wanted", r.wanted);
            y.set(id + ".debt", r.debt);
        });
        try {
            y.save(file());
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save raiders.yml: " + e.getMessage());
        }
    }

    /** 搶劫得手，worth 是他分到的那份贓物值多少。 */
    void robbed(Player p, double worth) {
        Raider r = all.computeIfAbsent(p.getUniqueId(), k -> new Raider());
        r.name = p.getName();
        r.raids++;
        r.grudge = Math.min(WORST, r.grudge + 1);
        // 下一趟來的時候會先扣一次
        r.wanted = Math.max(0, plugin.getConfig().getInt("raid.wanted-visits", 3)) + 1;
        r.debt += Math.max(1, (int) Math.round(worth * plugin.getConfig().getDouble("raid.ransom", 60) / 100));
        save();
    }

    /** 被復仇隊打倒：復仇隊不再追，通緝還在。 */
    void settle(Player p) {
        Raider r = all.get(p.getUniqueId());
        if (r == null || r.grudge == 0) return;
        r.grudge = 0;
        r.beaten++;
        save();
    }

    /** 來了新的一趟，在線的通緝犯少算一趟；期滿就撤銷。 */
    void visit(org.bukkit.Location camp) {
        boolean any = false;
        for (Player p : around(camp)) {
            Raider r = all.get(p.getUniqueId());
            if (r == null || r.wanted == 0) continue;
            any = true;
            if (--r.wanted == 0 && r.grudge == 0) r.debt = 0;
        }
        if (any) save();
    }

    /** 贖金；0 代表沒有欠。 */
    int debt(UUID id) {
        Raider r = all.get(id);
        return r != null && (grudge(id) > 0 || wanted(id)) ? r.debt : 0;
    }

    boolean wanted(UUID id) {
        Raider r = all.get(id);
        return r != null && r.wanted > 0 && plugin.getConfig().getBoolean("bounty", true);
    }

    /** 付了贖金，或懸賞被人領走：全部一筆勾銷。 */
    void clear(UUID id) {
        Raider r = all.get(id);
        if (r == null) return;
        r.grudge = r.wanted = r.debt = 0;
        save();
    }

    int grudge(UUID id) {
        Raider r = all.get(id);
        return r == null || !plugin.getConfig().getBoolean("revenge", true) ? 0 : r.grudge;
    }

    /** 在線的人裡面欠最多的，決定這趟復仇隊多強；沒有就是 0。 */
    int worst(org.bukkit.Location camp) {
        int most = 0;
        for (Player p : around(camp)) most = Math.max(most, grudge(p.getUniqueId()));
        return most;
    }

    /** 在線而且還欠著的人。 */
    List<Player> owing(org.bukkit.Location camp) {
        List<Player> out = new ArrayList<>();
        for (Player p : around(camp)) if (grudge(p.getUniqueId()) > 0) out.add(p);
        return out;
    }

    /** 這支商團碰得到的人。別的地方來的商團跟他沒關係。 */
    private List<Player> around(org.bukkit.Location camp) {
        List<Player> out = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) if (Visits.within(p.getLocation(), camp, 250)) out.add(p);
        return out;
    }

    List<Raider> known() { return new ArrayList<>(all.values()); }
}
