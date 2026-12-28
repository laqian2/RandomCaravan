package me.qian2.caravan;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.generator.structure.Structure;
import org.bukkit.block.Container;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.map.MapCursor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.logging.Level;

/** 奇怪的商品。全部用 /give 的組件語法產生，是純原版物品。 */
final class Oddities {
    /** 內容會隨機組合的種類；其餘種類來自 items 資料夾。 */
    static final List<String> BUILT_IN = List.of("song", "potion", "firework", "diary", "friend", "map");

    private final CaravanPlugin plugin;
    private final Random rng;

    Oddities(CaravanPlugin plugin, Random rng) {
        this.plugin = plugin;
        this.rng = rng;
    }

    List<String> kinds() {
        List<String> all = new ArrayList<>(BUILT_IN);
        for (String c : plugin.special.categories()) if (!all.contains(c)) all.add(c);
        return all;
    }

    /** 依權重抽一種；同一個商人不重複。 */
    ItemFactory.Goods random(Set<String> used) { return random(used, null, List.of()); }

    /** allowed 為空代表所有種類都可以。who 是哪種商人，隊長是 null。自己加的檔案放進去就會賣，不用再去別的地方登記。 */
    ItemFactory.Goods random(Set<String> used, String who, List<String> allowed) {
        ConfigurationSection c = plugin.getConfig();
        List<String> kinds = kinds();
        if (!plugin.sells("odd-items")) return null;
        kinds.removeAll(used);
        if (!plugin.sells("fakes")) kinds.remove("fake");
        if (!plugin.sells("monster-sacks")) kinds.removeAll(List.of("sack", "challenge"));
        if (!plugin.sells("pets")) kinds.remove("baby");
        if (!plugin.sells("player-heads")) kinds.remove("friend");
        if (!plugin.sells("treasure-maps") || mapFrom == null || mapMade) kinds.remove("map");
        if (!plugin.sells("cocktail")) kinds.remove("cocktail");
        if (!plugin.sells("heads")) kinds.removeAll(List.of("head", "headset"));
        kinds.removeIf(k -> !allowed.isEmpty() && !allowed.contains(k) && !open(k) || !plugin.special.sells(k, who == null ? "leader" : who));
        if (kinds.isEmpty()) return null;
        double[] w = kinds.stream().mapToDouble(k -> c.contains("oddities.weights." + k) ? c.getDouble("oddities.weights." + k) : plugin.special.chance(k)).toArray();
        double sum = 0;
        for (double x : w) sum += x;
        if (sum <= 0) return null;
        String kind = kinds.get(PriceModel.pick(w, rng));
        used.add(kind);
        return make(kind);
    }

    /** 使用者自己的檔案，而且沒有任何商人指名要賣：每位商人都可以賣。 */
    private boolean open(String kind) {
        if (BUILT_IN.contains(kind) || SpecialItems.shipped(kind)) return false;
        ConfigurationSection all = plugin.getConfig().getConfigurationSection(Folders.TYPES);
        if (all != null) for (String t : all.getKeys(false)) if (all.getStringList(t + ".oddities").contains(kind)) return false;
        return true;
    }

    /** 組件格式若因遊戲改版失效，只略過這一件，不影響商團。 */
    ItemFactory.Goods make(String kind) {
        try {
            return switch (kind) {
                case "song" -> song();
                case "potion" -> potion();
                case "firework" -> firework();
                case "diary" -> diary();
                case "friend" -> friend();
                case "map" -> map();
                default -> {
                    SpecialItems.Entry e = plugin.special.pick(kind);
                    yield e == null ? null : plugin.special.build(e);
                }
            };
        } catch (RuntimeException | LinkageError e) {
            plugin.getLogger().log(Level.WARNING, "Skipped an oddity that could not be created: " + kind, e);
            return null;
        }
    }

    private double price(String kind) { return plugin.getConfig().getDouble("oddities.price." + kind, 10); }

    private ItemFactory.Goods goods(String kind, ItemStack item, double price, int stock) {
        String key = "ODD_" + kind.toUpperCase(Locale.ROOT);
        return new ItemFactory.Goods(item, plugin.priced(key, price), null, stock, key, null);
    }

    // ==================== 組件小工具 ====================

    /** 這些放下去會變成生物或實體，用 custom_name 的話商品名稱會跟著變成牠的名字。 */
    private static final java.util.regex.Pattern PLACED = java.util.regex.Pattern.compile(".*_spawn_egg|armor_stand|.*item_frame|painting");

    /** 裝了東西的木桶，放下就能打開。用方塊資料存，附魔和自訂屬性都會留著。 */
    static ItemStack crate(String name, List<String> lore, List<ItemStack> content) {
        ItemStack box = give("barrel", name, null, lore, "max_stack_size=1");
        BlockStateMeta meta = (BlockStateMeta) box.getItemMeta();
        Container barrel = (Container) meta.getBlockState();
        barrel.getInventory().addItem(content.toArray(new ItemStack[0]));
        meta.setBlockState(barrel);
        box.setItemMeta(meta);
        return box;
    }

    /** name 與 lore 都是組件語法。 */
    static ItemStack give(String id, String name, String rarity, List<String> lore, String... components) {
        StringBuilder s = new StringBuilder("minecraft:").append(id).append(PLACED.matcher(id).matches() ? "[item_name=" : "[custom_name=").append(name);
        if (rarity != null) s.append(",rarity=").append(rarity);
        if (!lore.isEmpty()) s.append(",lore=[").append(String.join(",", lore)).append("]");
        for (String c : components) s.append(',').append(c);
        return Bukkit.getItemFactory().createItemStack(s.append("]").toString());
    }

    private static String name(String key, String... args) { return Lang.style(Lang.tr(key, args), null); }

    private <T> T one(List<T> l) { return l.get(rng.nextInt(l.size())); }

    // ==================== 會唱歌的馬鈴薯 ====================

    private ItemFactory.Goods song() {
        return goods("song", give("poisonous_potato", name("song"), null, List.of(Lang.gray("song.lore")),
                "max_stack_size=1", "jukebox_playable=\"minecraft:" + one(plugin.getConfig().getStringList("oddities.songs")) + "\""), price("song"), 1);
    }

    // ==================== 朋友的頭顱 ====================

    /** 線上某位玩家的頭，擺飾用。只有一個人在線時不賣，免得買到自己的頭。 */
    private ItemFactory.Goods friend() {
        List<String> names = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) if (p.getName().matches("[A-Za-z0-9_]{1,16}")) names.add(p.getName());
        if (names.size() < 2) return null;
        String who = one(names);
        return goods("friend", give("player_head", Lang.style(Lang.vanilla("block.minecraft.player_head.named", Lang.plain(who)), null), null, List.of(Lang.gray("friend.lore")),
                "profile=\"" + who + "\""), price("friend"), 1);
    }

    // ==================== 藏寶圖 ====================

    /** 找結構很花時間，每批貨最多做一張。 */
    boolean mapMade;
    Location mapFrom;

    /** 原版的探險家地圖，標出附近沒人去過的結構。附近沒有就不賣。 */
    private ItemFactory.Goods map() {
        Location from = mapFrom != null ? mapFrom : Bukkit.getOnlinePlayers().stream().findFirst().map(Player::getLocation).orElse(null);
        if (from == null || from.getWorld().getEnvironment() != World.Environment.NORMAL) return null;
        mapMade = true;
        List<String> all = plugin.getConfig().getStringList("treasure-map.list");
        if (all.isEmpty()) return null;
        // 「結構 | 圖示 | 價格 | 名稱」
        String[] p = one(all).split("\\|", 4);
        Structure place = Registry.STRUCTURE.get(key(p[0]));
        MapCursor.Type icon = Registry.MAP_DECORATION_TYPE.get(key(p[1]));
        if (place == null || icon == null) throw new IllegalArgumentException("treasure-map.list: unknown structure or icon: " + p[0].trim() + ", " + p[1].trim());
        long start = System.currentTimeMillis();
        Location at;
        if (Spots.knows(key(p[0]))) at = Spots.fresh(key(p[0]), from);
        else {
            var found = from.getWorld().locateNearestStructure(from, place, Math.max(1, plugin.getConfig().getInt("treasure-map.radius", 100)), true);
            at = found == null ? null : found.getLocation();
        }
        ItemStack item = at == null ? null : Server.IT.map(at, p[1].trim().toLowerCase(Locale.ROOT), p[3].trim(), "lang:map.lore");
        long took = System.currentTimeMillis() - start;
        if (took > 1000) plugin.getLogger().info("藏寶圖找了 " + took + " 毫秒。覺得卡就把 treasure-maps 關掉｜Finding a structure took " + took + " ms. Turn treasure-maps off if this bothers you");
        if (item == null) return null;
        return goods("map", item, Double.parseDouble(p[2].trim()), 1);
    }

    private static NamespacedKey key(String id) { return NamespacedKey.fromString(id.trim().toLowerCase(Locale.ROOT)); }

    // ==================== 怪味藥水 ====================

    private String potionName(ConfigurationSection c) {
        List<String> names = c == null ? List.of() : c.getStringList("names");
        String n = names.isEmpty() ? "lang:potion." + rng.nextInt(8) : one(names);
        return n.startsWith("lang:") ? Lang.tr(n.substring(5)) : Lang.plain(n);
    }

    private static final Set<String> SCALES = Set.of("speed", "strength", "haste", "jump_boost", "regeneration", "resistance", "luck");

    private ItemFactory.Goods potion() {
        ConfigurationSection c = plugin.special.settings("potion");
        List<SpecialItems.Fx> nice = plugin.special.pool("good", false), nasty = plugin.special.pool("bad", true), fx = new ArrayList<>();
        List<String> combos = c == null ? List.of() : c.getStringList("combos");
        String combo = null;
        if (!combos.isEmpty() && rng.nextInt(100) < c.getInt("combo-chance", 30)) {
            String[] p = one(combos).split("=", 2);
            combo = p[0].trim();
            for (String l : p[1].split(",")) fx.add(SpecialItems.Fx.parse(l, false));
        } else {
            Collections.shuffle(nice, rng);
            Collections.shuffle(nasty, rng);
            int n = Math.min(nice.size(), 1 + rng.nextInt(2));
            fx.addAll(nice.subList(0, n));
            for (String l : combos) {
                Set<String> ids = new java.util.HashSet<>();
                for (String e : l.split("=", 2)[1].split(",")) ids.add(SpecialItems.Fx.parse(e, false).id());
                if (fx.size() == ids.size() && fx.stream().allMatch(e -> ids.contains(e.id()))) combo = l.split("=", 2)[0].trim();
            }
            fx.addAll(nasty.subList(0, Math.min(nasty.size(), 1 + rng.nextInt(3 - n))));
        }
        boolean over = false;
        if (c != null && rng.nextInt(100) < c.getInt("over-chance", 20)) {
            List<Double> r = c.getDoubleList("over-levels");
            int lo = r.size() < 2 ? 2 : r.get(0).intValue(), hi = r.size() < 2 ? 6 : r.get(1).intValue();
            for (int i = 0; i < fx.size() && !over; i++) {
                SpecialItems.Fx e = fx.get(i);
                if (e.bad() || !SCALES.contains(e.id())) continue;
                // 抗性 5 級就是無敵，所以最多 4 級
                int level = Math.min(e.id().equals("resistance") ? 4 : 100, e.level() + lo + rng.nextInt(Math.max(1, hi - lo + 1)));
                fx.set(i, new SpecialItems.Fx(e.id(), level, Math.max(5, e.seconds() / 2), false));
                over = true;
            }
        }
        String id = rng.nextInt(4) == 0 ? "splash_potion" : "potion";
        String title = combo == null ? potionName(c) : combo.startsWith("lang:") ? Lang.tr(combo.substring(5)) : Lang.has("potion.combo." + combo) ? Lang.tr("potion.combo." + combo) : Lang.plain(combo);
        if (over) title = Lang.tr("potion.over", title);
        if (id.equals("splash_potion")) title = Lang.tr("potion.splash", title);
        List<String> lore = new ArrayList<>();
        // 高等級的原版說明會變成亂碼，所以一律自己寫
        for (SpecialItems.Fx e : fx) lore.add(e.line());
        double worth = price("potion") * (combo == null ? 1 : 1.5) * (over ? 1.5 : 1);
        return goods("potion", give(id, Lang.style(title, null), over || combo != null ? "uncommon" : null, lore,
                "potion_contents={custom_color:" + rng.nextInt(0x1000000) + ",custom_effects:" + SpecialItems.Fx.list(fx) + "}",
                "tooltip_display={hidden_components:[\"minecraft:potion_contents\"]}"), worth, 2);
    }

    // ==================== 煙火 ====================

    private static final int[] COLORS = {0xF9801D, 0xC74EBD, 0x3AB3DA, 0xFED83D, 0x80C71F, 0xF38BAA, 0x169C9C, 0x8932B8, 0x3C44AA, 0x5E7C16, 0xB02E26, 0xF9FFFE};
    private static final List<String> SHAPES = List.of("large_ball", "large_ball", "star", "burst", "creeper", "small_ball");

    private String colors(int n) {
        List<String> l = new ArrayList<>();
        for (int i = 0; i < n; i++) l.add(String.valueOf(COLORS[rng.nextInt(COLORS.length)]));
        return "[" + String.join(",", l) + "]";
    }

    private ItemFactory.Goods firework() {
        List<String> boom = new ArrayList<>();
        int n = 4 + rng.nextInt(4);
        for (int i = 0; i < n; i++) {
            boom.add("{shape:\"" + one(SHAPES) + "\",colors:" + colors(1 + rng.nextInt(3)) + ",fade_colors:" + colors(1 + rng.nextInt(2))
                    + ",has_trail:" + rng.nextBoolean() + ",has_twinkle:" + rng.nextBoolean() + "}");
        }
        ItemStack item = give("firework_rocket", name("firework"), null, List.of(Lang.gray("firework.lore")),
                "fireworks={flight_duration:" + (2 + rng.nextInt(2)) + "b,explosions:[" + String.join(",", boom) + "]}");
        item.setAmount(8);
        return goods("firework", item, price("firework"), 4);
    }

    // ==================== 旅人日記 ====================

    private static final String[] ROMAN = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII"};

    private ItemFactory.Goods diary() {
        int v = 1 + rng.nextInt(ROMAN.length);
        List<String> pages = new ArrayList<>();
        for (int i = 1; Lang.has("diary." + v + "." + i); i++) pages.add("{raw:" + Lang.tr("diary." + v + "." + i) + "}");
        // 書本內建的書名與作者不能翻譯，所以書名改用自訂名稱顯示
        return goods("diary", give("written_book", name("diary", Lang.plain(ROMAN[v - 1]), Lang.tr("diary." + v)), null, List.of(),
                "written_book_content={title:{raw:\"Diary " + v + "\"},author:\"RandomCaravan\",pages:[" + String.join(",", pages) + "]}",
                "tooltip_display={hidden_components:[\"minecraft:written_book_content\"]}"), price("diary"), 2);
    }

    // ==================== 紀念品 ====================

    ItemFactory.Goods souvenir(int house, long trip) {
        try {
            List<String> all = plugin.getConfig().getStringList("oddities.souvenirs");
            if (all.isEmpty()) return null;
            String[] p = one(all).split("=", 2);
            String id = p[0].trim().toLowerCase(Locale.ROOT), called = p[1].trim(), guild = Lang.tr("house." + house);
            return goods("souvenir", give(id, called.startsWith("lang:") ? name(called.substring(5), guild) : Lang.style(Lang.plain(called.replace("%s", Lang.text("house." + house))), null), "uncommon",
                    List.of(Lang.gray("souvenir.trip", Lang.plain(trip)), Lang.style(Lang.plain(LocalDate.now()), "gray")),
                    "max_stack_size=1", "enchantment_glint_override=true"), price("souvenir"), 1);
        } catch (RuntimeException | LinkageError e) {
            plugin.getLogger().log(Level.WARNING, "Skipped a souvenir", e);
            return null;
        }
    }
}
