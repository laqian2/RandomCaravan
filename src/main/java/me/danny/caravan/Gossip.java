package me.danny.caravan;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Statistic;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.ToIntFunction;

/** 商人的八卦：全部來自原版統計資料，說的都是真的。 */
final class Gossip {
    /** key 對應 lang 的 chat.gossip.*；數字小於 min 就沒什麼好講的。 */
    private record Rumor(String key, int min, ToIntFunction<Player> count) {}

    private static final List<Rumor> RUMORS = List.of(
            new Rumor("deaths", 3, p -> p.getStatistic(Statistic.DEATHS)),
            new Rumor("creeper", 1, p -> p.getStatistic(Statistic.ENTITY_KILLED_BY, EntityType.CREEPER)),
            new Rumor("chicken", 10, p -> p.getStatistic(Statistic.KILL_ENTITY, EntityType.CHICKEN)),
            new Rumor("villager", 1, p -> p.getStatistic(Statistic.KILL_ENTITY, EntityType.VILLAGER)),
            new Rumor("players", 1, p -> p.getStatistic(Statistic.PLAYER_KILLS)),
            new Rumor("jump", 1000, p -> p.getStatistic(Statistic.JUMP)),
            new Rumor("fish", 5, p -> p.getStatistic(Statistic.FISH_CAUGHT)),
            new Rumor("cake", 2, p -> p.getStatistic(Statistic.CAKE_SLICES_EATEN)),
            new Rumor("drop", 200, p -> p.getStatistic(Statistic.DROP_COUNT)),
            new Rumor("sleep", 5, p -> p.getStatistic(Statistic.SLEEP_IN_BED)),
            // 統計以刻或公分計算，換算成人看得懂的單位
            new Rumor("hours", 5, p -> p.getStatistic(Statistic.PLAY_ONE_MINUTE) / 72_000),
            new Rumor("awake", 3, p -> p.getStatistic(Statistic.TIME_SINCE_REST) / 24_000),
            new Rumor("sneak", 10, p -> p.getStatistic(Statistic.SNEAK_TIME) / 1_200),
            new Rumor("fall", 300, p -> p.getStatistic(Statistic.FALL_ONE_CM) / 100),
            new Rumor("walk", 5, p -> p.getStatistic(Statistic.WALK_ONE_CM) / 100_000),
            new Rumor("pig", 20, p -> p.getStatistic(Statistic.PIG_ONE_CM) / 100),
            new Rumor("quit", 5, p -> p.getStatistic(Statistic.LEAVE_GAME)),
            new Rumor("chest", 100, p -> p.getStatistic(Statistic.CHEST_OPENED)),
            new Rumor("trade", 50, p -> p.getStatistic(Statistic.TRADED_WITH_VILLAGER)),
            new Rumor("bell", 5, p -> p.getStatistic(Statistic.BELL_RING)),
            new Rumor("diamond", 10, p -> p.getStatistic(Statistic.MINE_BLOCK, Material.DIAMOND_ORE) + p.getStatistic(Statistic.MINE_BLOCK, Material.DEEPSLATE_DIAMOND_ORE)));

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
        if (now < quietUntil || !plugin.getConfig().getBoolean("gossip", true) || rng.nextInt(100) >= 60) return;
        quietUntil = now + 45_000;
        tell(listener, merchant, house);
    }

    void tell(Player listener, String merchant, int house) {
        List<Player> about = new ArrayList<>(Bukkit.getOnlinePlayers());
        // 有別人在線就講別人的，只有自己在線才講自己的
        if (about.size() > 1) about.removeIf(p -> p.getUniqueId().equals(listener.getUniqueId()));
        Player who = about.get(rng.nextInt(about.size()));
        List<Rumor> ready = new ArrayList<>();
        for (Rumor r : RUMORS) if (r.count.applyAsInt(who) >= r.min) ready.add(r);
        // 同一件事不連續講，講過一輪才重來
        List<Rumor> fresh = ready.stream().filter(r -> !told.containsKey(who.getUniqueId() + r.key)).toList();
        if (fresh.isEmpty()) {
            for (Rumor r : ready) told.remove(who.getUniqueId() + r.key);
            fresh = ready;
        }
        Rumor r = fresh.isEmpty() ? null : fresh.get(rng.nextInt(fresh.size()));
        if (r != null) told.put(who.getUniqueId() + r.key, true);
        for (Player p : listener.getWorld().getPlayers()) {
            if (p.getLocation().distanceSquared(listener.getLocation()) > 16 * 16) continue;
            String speaker = merchant == null ? Lang.chat(p, "leader_name", "@house." + house) : merchant.startsWith("lang:") ? Lang.chat(p, "speaker", "@" + merchant.substring(5)) : merchant;
            p.sendMessage("§7<" + speaker + "> " + (r == null ? Lang.chat(p, "gossip.nothing", who.getName()) : Lang.chat(p, "gossip." + r.key, who.getName(), r.count.applyAsInt(who))));
        }
    }
}
