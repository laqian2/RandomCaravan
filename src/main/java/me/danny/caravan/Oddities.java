package me.danny.caravan;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.generator.structure.Structure;
import org.bukkit.inventory.ItemStack;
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
    private static final List<String> BUILT_IN = List.of("song", "potion", "firework", "diary", "friend", "map");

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
    ItemFactory.Goods random(Set<String> used) { return random(used, List.of()); }

    /** allowed 為空代表所有種類都可以。 */
    ItemFactory.Goods random(Set<String> used, List<String> allowed) {
        ConfigurationSection c = plugin.getConfig();
        List<String> kinds = kinds();
        if (!plugin.sells("odd-items")) return null;
        kinds.removeAll(used);
        if (!plugin.sells("fakes")) kinds.remove("fake");
        if (!plugin.sells("monster-sacks")) kinds.remove("sack");
        if (!plugin.sells("pets")) kinds.remove("baby");
        if (!plugin.sells("player-heads")) kinds.remove("friend");
        if (!plugin.sells("treasure-maps") || mapFrom == null || mapMade) kinds.remove("map");
        if (!plugin.sells("cocktail")) kinds.remove("cocktail");
        if (!plugin.sells("heads")) kinds.removeAll(List.of("head", "headset"));
        if (!allowed.isEmpty()) kinds.retainAll(allowed);
        if (kinds.isEmpty()) return null;
        double[] w = kinds.stream().mapToDouble(k -> c.contains("oddities.weights." + k) ? c.getDouble("oddities.weights." + k) : 10).toArray();
        double sum = 0;
        for (double x : w) sum += x;
        if (sum <= 0) return null;
        String kind = kinds.get(PriceModel.pick(w, rng));
        used.add(kind);
        return make(kind);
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

    /** name 與 lore 都是組件語法。 */
    static ItemStack give(String id, String name, String rarity, List<String> lore, String... components) {
        StringBuilder s = new StringBuilder("minecraft:").append(id).append("[custom_name=").append(name);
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
        int which = rng.nextInt(4);
        Structure[] all = {Structure.ANCIENT_CITY, Structure.TRIAL_CHAMBERS, Structure.MANSION, Structure.MONUMENT};
        MapCursor.Type[] icon = {MapCursor.Type.RED_X, MapCursor.Type.TRIAL_CHAMBERS, MapCursor.Type.MANSION, MapCursor.Type.MONUMENT};
        String[] id = {"ancient_city", "trial_chambers", "mansion", "monument"};
        int[] worth = {44, 26, 48, 26};
        long start = System.currentTimeMillis();
        ItemStack item = Bukkit.createExplorerMap(from.getWorld(), from, all[which], icon[which], 100, true);
        long took = System.currentTimeMillis() - start;
        if (took > 1000) plugin.getLogger().info("藏寶圖找了 " + took + " 毫秒。覺得卡就把 treasure-maps 關掉｜Finding a structure took " + took + " ms. Turn treasure-maps off if this bothers you");
        if (item == null) return null;
        ItemMeta meta = item.getItemMeta();
        meta.displayName(text("map." + id[which], null));
        meta.lore(List.of(text("map.lore", NamedTextColor.GRAY)));
        item.setItemMeta(meta);
        return goods("map", item, worth[which], 1);
    }

    private static Component text(String key, NamedTextColor color) {
        Component c = Component.translatable("caravan." + key, Lang.text(key)).decoration(TextDecoration.ITALIC, false);
        return color == null ? c : c.color(color);
    }

    // ==================== 怪味藥水 ====================

    private ItemFactory.Goods potion() {
        List<SpecialItems.Fx> nice = plugin.special.pool("good", false), nasty = plugin.special.pool("bad", true), fx = new ArrayList<>();
        Collections.shuffle(nice, rng);
        Collections.shuffle(nasty, rng);
        int n = Math.min(nice.size(), 1 + rng.nextInt(2));
        fx.addAll(nice.subList(0, n));
        fx.addAll(nasty.subList(0, Math.min(nasty.size(), 1 + rng.nextInt(3 - n))));
        String id = rng.nextInt(4) == 0 ? "splash_potion" : "potion";
        String taste = "potion." + rng.nextInt(8);
        // 效果由遊戲自己顯示，不用另外寫說明
        return goods("potion", give(id, Lang.style(id.equals("splash_potion") ? Lang.tr("potion.splash", Lang.tr(taste)) : Lang.tr(taste), null), null, List.of(),
                "potion_contents={custom_color:" + rng.nextInt(0x1000000) + ",custom_effects:" + SpecialItems.Fx.list(fx) + "}"), price("potion"), 2);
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

    private static final List<String> SOUVENIRS = List.of("bowl", "gold_nugget", "feather", "brick", "amethyst_shard", "leather");

    ItemFactory.Goods souvenir(int house, long trip) {
        try {
            String id = one(SOUVENIRS);
            return goods("souvenir", give(id, name("souvenir." + id, Lang.tr("house." + house)), "uncommon",
                    List.of(Lang.gray("souvenir.trip", Lang.plain(trip)), Lang.style(Lang.plain(LocalDate.now()), "gray")),
                    "max_stack_size=1", "enchantment_glint_override=true"), price("souvenir"), 1);
        } catch (RuntimeException | LinkageError e) {
            plugin.getLogger().log(Level.WARNING, "Skipped a souvenir", e);
            return null;
        }
    }
}
