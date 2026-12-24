package me.danny.caravan;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Statistic;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.ToIntFunction;

/** 商人的八卦：全部來自原版統計資料，說的都是真的。 */
final class Gossip {
    private record Rumor(String text, int min, ToIntFunction<Player> count) {}

    private final List<Rumor> rumors = new ArrayList<>();

    /** 讀 advanced.yml 的 gossip-talk.lines：「統計項目 | 最小值 | 除以 | 內容」。 */
    void load() {
        rumors.clear();
        for (String line : plugin.getConfig().getStringList("gossip-talk.lines")) {
            try {
                String[] p = line.split("\\|", 4);
                String[] what = p[0].trim().toUpperCase(Locale.ROOT).split(":", 2);
                Statistic stat = Statistic.valueOf(what[0]);
                int min = Integer.parseInt(p[1].trim()), divide = Math.max(1, Integer.parseInt(p[2].trim()));
                ToIntFunction<Player> count;
                if (what.length == 1) count = x -> x.getStatistic(stat) / divide;
                else if (what[0].contains("ENTITY")) {
                    List<EntityType> mobs = java.util.Arrays.stream(what[1].split("\\+")).map(EntityType::valueOf).toList();
                    count = x -> mobs.stream().mapToInt(m -> x.getStatistic(stat, m)).sum() / divide;
                } else {
                    List<Material> things = java.util.Arrays.stream(what[1].split("\\+")).map(Material::valueOf).toList();
                    count = x -> things.stream().mapToInt(m -> x.getStatistic(stat, m)).sum() / divide;
                }
                rumors.add(new Rumor(p[3].trim(), min, count));
            } catch (RuntimeException e) {
                plugin.getLogger().warning("Skipped a gossip line: " + line + " (" + e.getMessage() + ")");
            }
        }
    }

    private final CaravanPlugin plugin;
    private final Random rng;
    private final Map<String, Boolean> told = new java.util.HashMap<>();
    private long quietUntil;

    Gossip(CaravanPlugin plugin, Random rng) {
        this.plugin = plugin;
        this.rng = rng;
    }

    /** 打開交易時偶爾聊兩句。附近的人都聽得到，這樣才好笑。 */
    void maybe(Player listener, String merchant, int house) {
        long now = System.currentTimeMillis();
        if (now < quietUntil || !plugin.getConfig().getBoolean("gossip", true) || rng.nextInt(100) >= plugin.getConfig().getInt("gossip-talk.chance", 60)) return;
        quietUntil = now + plugin.getConfig().getInt("gossip-talk.quiet-seconds", 45) * 1000L;
        tell(listener, merchant, house);
    }

    void tell(Player listener, String merchant, int house) {
        List<Player> about = new ArrayList<>(Bukkit.getOnlinePlayers());
        // 有別人在線就講別人的，只有自己在線才講自己的
        if (about.size() > 1) about.removeIf(p -> p.getUniqueId().equals(listener.getUniqueId()));
        Player who = about.get(rng.nextInt(about.size()));
        List<Rumor> ready = new ArrayList<>();
        for (Rumor r : rumors) if (r.count.applyAsInt(who) >= r.min) ready.add(r);
        // 同一件事不連續講，講過一輪才重來
        List<Rumor> fresh = ready.stream().filter(r -> !told.containsKey(who.getUniqueId() + r.text)).toList();
        if (fresh.isEmpty()) {
            for (Rumor r : ready) told.remove(who.getUniqueId() + r.text);
            fresh = ready;
        }
        Rumor r = fresh.isEmpty() ? null : fresh.get(rng.nextInt(fresh.size()));
        if (r != null) told.put(who.getUniqueId() + r.text, true);
        for (Player p : listener.getWorld().getPlayers()) {
            if (p.getLocation().distanceSquared(listener.getLocation()) > 16 * 16) continue;
            String speaker = merchant == null ? Lang.chat(p, "leader_name", "@house." + house) : merchant.startsWith("lang:") ? Lang.chat(p, "speaker", "@" + merchant.substring(5)) : merchant;
            p.sendMessage("§7<" + speaker + "> " + (r == null ? Lang.chat(p, "gossip.nothing", who.getName()) : r.text.startsWith("lang:") ? Lang.chat(p, r.text.substring(5), who.getName(), r.count.applyAsInt(who)) : String.format(Locale.ROOT, r.text, who.getName(), r.count.applyAsInt(who))));
        }
    }
}
