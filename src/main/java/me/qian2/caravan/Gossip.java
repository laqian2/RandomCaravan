package me.qian2.caravan;

import me.qian2.shared.Hush;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Statistic;
import org.bukkit.World;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.Function;
import java.util.function.ToIntFunction;

/** 商人的閒聊。跟玩家、貨架、天氣有關的都是真的，只有怪談是編的。 */
final class Gossip {
    private record Rumor(String text, int min, ToIntFunction<Player> count) {}

    private final List<Rumor> rumors = new ArrayList<>();

    /** 讀 advanced.yml 的 gossip-talk.lines：「統計項目 | 最小值 | 除以 | 內容」。 */
    void load() {
        rumors.clear();
        rivals.clear();
        read("gossip-talk.lines", rumors);
        read("gossip-talk.compare", rivals);
    }

    /** 拿兩個人來比的。 */
    private final List<Rumor> rivals = new ArrayList<>();

    private void read(String path, List<Rumor> into) {
        for (String line : plugin.getConfig().getStringList(path)) {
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
                into.add(new Rumor(p[3].trim(), min, count));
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
    void maybe(Player listener, String merchant, Caravan c) {
        long now = System.currentTimeMillis();
        if (now < quietUntil || justSpoke(now) || taken(listener.getLocation()) || !plugin.getConfig().getBoolean("gossip", true) || rng.nextInt(100) >= plugin.getConfig().getInt("gossip-talk.chance", 60)) return;
        quietUntil = now + plugin.getConfig().getInt("gossip-talk.quiet-seconds", 45) * 1000L;
        tell(listener, merchant, c);
    }

    void tell(Player listener, String merchant, Caravan c) {
        List<Player> about = new ArrayList<>(Bukkit.getOnlinePlayers());
        // 有別人在線就講別人的，只有自己在線才講自己的
        if (about.size() > 1) about.removeIf(p -> p.getUniqueId().equals(listener.getUniqueId()));
        speak(listener.getLocation(), about, merchant, c, true);
    }

    private long chatAt;
    /** 上一句是什麼時候，不管是誰講的。閒聊之間要隔開，不要搶話。 */
    private long spoke;
    /** 還沒用過的接話，用完才重來。 */
    private final List<String> unused = new ArrayList<>();

    private boolean justSpoke(long now) { return now < spoke + plugin.getConfig().getInt("gossip-talk.gap-seconds", 15) * 1000L; }

    /** 別的插件的人物剛聊過，就先不要開口。 */
    private boolean taken(Location at) { return Hush.busy(plugin, at, plugin.getConfig().getInt("gossip-talk.gap-seconds", 15)); }

    /** 商人彼此閒聊，附近有人才講。回傳有沒有真的開口。 */
    boolean overheard(Location at, String merchant, Caravan c) {
        long now = System.currentTimeMillis();
        int gap = plugin.getConfig().getInt("gossip-talk.chat-seconds", 40);
        if (gap <= 0 || now < chatAt || justSpoke(now) || taken(at) || !plugin.getConfig().getBoolean("gossip", true)) return false;
        List<Player> about = new ArrayList<>(Bukkit.getOnlinePlayers());
        if (about.isEmpty() || !speak(at, about, merchant, c, false)) return false;
        chatAt = now + gap * 1000L;
        return true;
    }

    /** 接一句話。不是每次都有人接，也不會一直用同一句。 */
    void reply(Location at, String merchant, Caravan c) {
        List<String> all = plugin.getConfig().getStringList("gossip-talk.replies");
        if (all.isEmpty() || rng.nextInt(100) >= plugin.getConfig().getInt("gossip-talk.reply-chance", 60)) return;
        unused.retainAll(all);
        if (unused.isEmpty()) unused.addAll(all);
        String line = unused.remove(rng.nextInt(unused.size()));
        say(at, merchant, c, p -> line.startsWith("lang:") ? Lang.chat(p, line.substring(5)) : line);
    }

    private void say(Location at, String merchant, Caravan c, Function<Player, String> words) {
        spoke = System.currentTimeMillis();
        Hush.spoke(plugin, at);
        for (Player p : at.getWorld().getPlayers()) {
            if (p.getLocation().distanceSquared(at) > 16 * 16) continue;
            String speaker = merchant == null ? Lang.chat(p, "leader_name", "@house." + c.house) : merchant.startsWith("lang:") ? Lang.chat(p, "speaker", "@" + merchant.substring(5)) : merchant;
            String text = Lang.spoken("§7", "<" + speaker + "> " + words.apply(p));
            if (text.indexOf(1) < 0) p.sendMessage(text);
            else Server.IT.send(p, text.split("\u0001", -1));
        }
    }

    // ==================== 聊什麼 ====================

    /** 一句話。id 用來避免一直講同一件事；text 裡用 \\u0001 夾住的是物品翻譯代號。 */
    private record Line(String id, String text) {}

    private boolean speak(Location at, List<Player> about, String merchant, Caravan c, boolean always) {
        Player who = about.get(rng.nextInt(about.size()));
        Map<String, List<Line>> all = new java.util.LinkedHashMap<>();
        for (String kind : List.of("players", "compare", "now", "sky", "goods", "trip", "tales", "raid", "sale")) {
            if (plugin.getConfig().getDouble("gossip-talk.kinds." + kind, 10) <= 0) continue;
            List<Line> ready = switch (kind) {
                case "players" -> players(who);
                case "compare" -> compare();
                case "now" -> now(who);
                case "sky" -> sky(at);
                case "goods" -> goods(merchant, c);
                case "trip" -> trip(c);
                case "sale" -> sale(merchant, c);
                case "raid" -> raid();
                default -> tales();
            };
            if (!ready.isEmpty()) all.put(kind, ready);
        }
        // 先抽種類再抽內容，內容多的種類才不會洗版
        while (!all.isEmpty()) {
            List<String> kinds = new ArrayList<>(all.keySet());
            String kind = kinds.get(PriceModel.pick(kinds.stream().mapToDouble(k -> plugin.getConfig().getDouble("gossip-talk.kinds." + k, 10)).toArray(), rng));
            List<Line> ready = all.get(kind), fresh = ready.stream().filter(l -> !told.containsKey(l.id)).toList();
            if (fresh.isEmpty()) {
                // 這類都講過了，換一類；全部講過才重來
                all.remove(kind);
                if (all.isEmpty()) {
                    ready.forEach(l -> told.remove(l.id));
                    fresh = ready;
                } else continue;
            }
            Line l = fresh.get(rng.nextInt(fresh.size()));
            told.put(l.id, true);
            say(at, merchant, c, p -> l.text);
            return true;
        }
        if (always) say(at, merchant, c, p -> Lang.chat(p, "gossip.nothing", who.getName()));
        return always;
    }

    private static String words(String text, Object... args) {
        if (text.startsWith("lang:")) return Lang.chat(null, text.substring(5), args);
        try {
            return String.format(Locale.ROOT, text, args);
        } catch (java.util.IllegalFormatException e) {
            // 自己寫的句子裡有單獨的 %，照原文講就好
            return text;
        }
    }

    private static String item(Material m) { return "\u0001" + Server.IT.nameKey(m) + "\u0001"; }

    private List<Line> players(Player who) {
        List<Line> out = new ArrayList<>();
        for (Rumor r : rumors) if (r.count.applyAsInt(who) >= r.min) out.add(new Line(who.getUniqueId() + r.text, words(r.text, who.getName(), r.count.applyAsInt(who))));
        return out;
    }

    /** 兩個在線玩家互比，差距夠大才講。 */
    private List<Line> compare() {
        List<Player> two = new ArrayList<>(Bukkit.getOnlinePlayers());
        if (two.size() < 2) return List.of();
        java.util.Collections.shuffle(two, rng);
        List<Line> out = new ArrayList<>();
        for (Rumor r : rivals) {
            Player a = two.get(0), b = two.get(1);
            int gap = r.count.applyAsInt(a) - r.count.applyAsInt(b);
            if (gap < 0) {
                Player t = a;
                a = b;
                b = t;
                gap = -gap;
            }
            if (gap >= r.min) out.add(new Line("vs" + a.getUniqueId() + b.getUniqueId() + r.text, words(r.text, a.getName(), b.getName(), gap)));
        }
        return out;
    }

    /** 玩家此時此刻的樣子。 */
    private List<Line> now(Player p) {
        List<Line> out = new ArrayList<>();
        String n = p.getName();
        ItemStack hand = p.getInventory().getItemInMainHand();
        if (hand != null && !hand.getType().isAir()) live(out, p, "hand", n, item(hand.getType()));
        if (p.getLevel() >= 40) live(out, p, "rich", n, p.getLevel());
        if (p.getLevel() <= 3) live(out, p, "poor", n, p.getLevel());
        if (p.getHealth() <= 8) live(out, p, "hurt", n);
        if (p.getFoodLevel() <= 8) live(out, p, "hungry", n);
        boolean bare = true;
        for (ItemStack a : p.getEquipment().getArmorContents()) if (a != null && !a.getType().isAir()) bare = false;
        if (bare) live(out, p, "naked", n);
        World.Environment place = p.getWorld().getEnvironment();
        int y = p.getLocation().getBlockY();
        if (place == World.Environment.NETHER) live(out, p, "nether", n);
        if (place == World.Environment.THE_END) live(out, p, "end", n);
        if (place == World.Environment.NORMAL && y < 0) live(out, p, "deep", n, y);
        if (place == World.Environment.NORMAL && y > 160) live(out, p, "high", n, y);
        if (p.isSleeping()) live(out, p, "sleeping", n);
        if (p.isInsideVehicle()) live(out, p, "riding", n);
        int online = Bukkit.getOnlinePlayers().size();
        if (online == 1) live(out, p, "alone", n);
        if (online >= 4) live(out, p, "crowd", n, online);
        return out;
    }

    private static void live(List<Line> out, Player p, String key, Object... args) { out.add(new Line("now" + p.getUniqueId() + key, Lang.chat(p, "gossip.now." + key, args))); }

    private List<Line> sky(Location at) {
        World w = at.getWorld();
        List<String> k = new ArrayList<>();
        if (w.isThundering()) k.addAll(List.of("thunder", "thunder2"));
        else if (w.hasStorm()) k.addAll(List.of("rain", "rain2"));
        long time = w.getTime();
        if (time > 13000 && time < 23000) k.addAll(List.of("night", "night2"));
        else if (time > 23000 || time < 2000) k.add("morning");
        else if (time > 5000 && time < 8000 && !w.hasStorm()) k.add("noon");
        return k.stream().map(x -> new Line("sky" + x, Lang.chat(null, "gossip.sky." + x))).toList();
    }

    private static String seller(String name, Caravan c) {
        return name == null ? Lang.chat(null, "leader_name", "@house." + c.house) : name.startsWith("lang:") ? Lang.text(name.substring(5)) : name;
    }

    /** 擺很久沒人買的，還有正在打折的。都是貨架上真的有的東西。 */
    private List<Line> sale(String me, Caravan c) {
        List<Line> out = new ArrayList<>();
        for (boolean cut : new boolean[]{true, false}) {
            Caravan.Offer o = c.stale(cut, me, rng);
            if (o == null) continue;
            for (String t : plugin.getConfig().getStringList(cut ? "gossip-talk.on-sale" : "gossip-talk.unsold"))
                out.add(new Line("sale" + o.item() + t, words(t, item(o.item()), seller(o.merchant(), c), o.price(), o.before())));
        }
        return out;
    }

    /** 商人當場喊特價。 */
    void shout(Location at, Caravan c, Caravan.Offer o) {
        List<String> all = plugin.getConfig().getStringList("gossip-talk.shout");
        if (all.isEmpty() || !plugin.getConfig().getBoolean("gossip", true)) return;
        String t = words(all.get(rng.nextInt(all.size())), item(o.item()), seller(o.merchant(), c), o.price(), o.before());
        say(at, o.merchant(), c, p -> t);
    }

    /** 今天貨架上有什麼、什麼漲價了。 */
    private List<Line> goods(String me, Caravan c) {
        List<Line> out = new ArrayList<>();
        Caravan.Offer o = c.brag(me, rng);
        if (o != null) for (String k : List.of("seller", "seller2")) {
            String seller = seller(o.merchant(), c);
            out.add(new Line(k + o.item(), Lang.chat(null, "gossip.goods." + k, seller, item(o.item()), o.price())));
        }
        if (c.bestAffix != null && c.bestAffix.ordinal() >= Affix.Tier.RARE.ordinal()) out.add(new Line("gear" + c.bestAffix, Lang.chat(null, "gossip.goods.gear", "@tier." + c.bestAffix.name().toLowerCase(Locale.ROOT))));
        if (c.dragonEgg) out.add(new Line("egg", Lang.chat(null, "gossip.goods.egg")));
        if (c.wanted != null) out.add(new Line("buyer" + c.wanted.getType(), Lang.chat(null, "gossip.goods.buyer", item(c.wanted.getType()))));
        for (Map.Entry<String, Double> e : new java.util.HashMap<>(plugin.demand.all()).entrySet()) {
            Material m = Material.matchMaterial(e.getKey());
            int tenths = (int) Math.round(Math.abs(e.getValue() - 1) * 10);
            if (m == null || tenths < 2) continue;
            out.add(new Line("market" + m, Lang.chat(null, "gossip.goods." + (e.getValue() > 1 ? "up" : "down"), item(m), tenths)));
        }
        return out;
    }

    /** 這趟從哪裡來，路上發生了什麼。themes.list 裡每個主題的 talk。 */
    private List<Line> trip(Caravan c) {
        List<Line> out = new ArrayList<>();
        if (c.size == CampSize.SMALL) for (String t : plugin.getConfig().getStringList("gossip-talk.small-camp")) out.add(new Line("small" + t, words(t)));
        if (c.region == null) return out;
        for (String t : plugin.getConfig().getStringList("themes.list." + c.region.id() + ".talk")) out.add(new Line("trip" + t, words(t)));
        return out;
    }

    /** 誰搶過我們，這種事會講一輩子。人不在線上也照講。 */
    private List<Line> raid() {
        List<Line> out = new ArrayList<>();
        for (Grudges.Raider r : plugin.grudges.known()) {
            for (String t : plugin.getConfig().getStringList("gossip-talk.raid")) out.add(new Line("raid" + r.name + t, words(t, r.name, r.raids)));
            if (r.beaten > 0) for (String t : plugin.getConfig().getStringList("gossip-talk.payback")) out.add(new Line("raid" + r.name + t, words(t, r.name, r.beaten)));
        }
        return out;
    }

    private List<Line> tales() { return plugin.getConfig().getStringList("gossip-talk.tales").stream().map(t -> new Line("tale" + t, words(t))).toList(); }
}
