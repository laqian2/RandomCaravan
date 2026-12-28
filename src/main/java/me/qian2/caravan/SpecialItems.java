package me.qian2.caravan;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BundleMeta;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

/** 讀取 items 資料夾：每個檔案是一類商品，每個項目是一件商品。可以放在子資料夾裡。 */
final class SpecialItems {
    private static final String[] DEFAULTS = {"example", "hat", "food", "fake", "weapon", "charm", "horn", "compass", "sack", "decor", "sound", "baby", "banner", "head", "headset", "kit", "horse", "outfit", "box", "cocktail", "brew", "toss", "snack", "dive", "challenge", "pet", "potion"};

    static final String ADDED = "added";

    record Entry(String file, String id, ConfigurationSection s, double weight) {}

    /** 效果：開頭加 - 代表負面。 */
    record Fx(String id, int level, int seconds, boolean bad) {
        static Fx parse(String line, boolean bad) {
            String[] p = line.trim().split("\\s+");
            boolean minus = p[0].startsWith("-");
            return new Fx(minus ? p[0].substring(1) : p[0], p.length > 1 ? Integer.parseInt(p[1]) : 1,
                    p.length > 2 ? Integer.parseInt(p[2]) : 30, bad || minus);
        }

        String nbt() {
            return "{id:\"minecraft:" + id + "\",amplifier:" + (level - 1) + ",duration:" + seconds * 20 + "}";
        }

        /** 和原版藥水說明相同的寫法。 */
        String line() {
            String n = Lang.vanilla("effect.minecraft." + id);
            // 原版只翻譯到 6 級，再高就直接寫數字
            if (level > 1) n = Lang.vanilla("potion.withAmplifier", n, level > 6 ? Lang.plain(level) : Lang.vanilla("potion.potency." + (level - 1)));
            if (id.startsWith("instant_") || id.equals("saturation")) return Lang.style(n, bad ? "red" : "blue");
            return Lang.style(Lang.vanilla("potion.withDuration", n, Lang.plain(String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60))),
                    bad ? "red" : "blue");
        }

        static String list(List<Fx> fx) { return "[" + String.join(",", fx.stream().map(Fx::nbt).toList()) + "]"; }
    }

    private final CaravanPlugin plugin;
    private final Random rng;
    private final Map<String, List<Entry>> files = new LinkedHashMap<>();
    private final Map<String, YamlConfiguration> raw = new HashMap<>();
    private final Map<String, String> titles = new HashMap<>();

    SpecialItems(CaravanPlugin plugin, Random rng) {
        this.plugin = plugin;
        this.rng = rng;
    }

    void load() {
        files.clear();
        raw.clear();
        titles.clear();
        for (String n : plugin.folders.items(DEFAULTS)) {
            File f = new File(plugin.getDataFolder(), n);
            String name = f.getName().substring(0, f.getName().length() - 4).toLowerCase(Locale.ROOT);
            YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
            YamlConfiguration same = raw.putIfAbsent(name, y);
            if (same != null) for (String id : y.getKeys(false)) same.set(id, y.get(id));
            titles.put(name, title(f, name));
            if (name.equals("potion")) continue;
            List<Entry> list = new ArrayList<>();
            for (String id : y.getKeys(false)) {
                ConfigurationSection s = y.getConfigurationSection(id);
                if (s != null && s.getBoolean("enabled", true)) list.add(new Entry(name, id, s, s.getDouble("weight", 1)));
            }
            // 子資料夾裡同名的檔案算同一類
            if (!list.isEmpty()) files.computeIfAbsent(name, k -> new ArrayList<>()).addAll(list);
        }
    }

    static boolean shipped(String file) { return List.of(DEFAULTS).contains(file); }

    /** 這一類多常出現，寫在檔案最上面的 chance。 */
    double chance(String file) { return raw.containsKey(file) ? Math.max(0, raw.get(file).getDouble("chance", 10)) : 10; }

    /** 檔案寫了 sold-by 就只有那幾種商人賣；商隊長是 leader。 */
    boolean sells(String file, String who) {
        List<String> only = raw.containsKey(file) ? raw.get(file).getStringList("sold-by") : List.of();
        return only.isEmpty() || only.contains(who);
    }

    /** 每件都實際做一次，把做不出來的移除並說明原因。 */
    int[] validate() {
        int good = 0, bad = 0;
        for (List<Entry> list : files.values()) {
            for (Entry e : new ArrayList<>(list)) {
                // 別的插件的東西比我們晚載入，現在還做不出來；要賣的時候才問
                if (e.s.contains("from")) continue;
                try {
                    if (e.file.equals("pet")) plugin.extras.pet(e);
                    else build(e);
                    good++;
                } catch (RuntimeException | LinkageError x) {
                    bad++;
                    list.remove(e);
                    plugin.getLogger().warning("items/" + e.file + ".yml > " + e.id + ": " + x.getMessage());
                }
            }
        }
        files.values().removeIf(List::isEmpty);
        return new int[]{good, bad};
    }

    List<String> categories() { return files.keySet().stream().filter(f -> !f.equals("pet")).toList(); }

    /** 這一類叫什麼：檔案第一行註解冒號前的字，「中文｜English」照語言挑。沒有註解就用檔名。 */
    private String title(File f, String name) {
        try (java.io.BufferedReader r = java.nio.file.Files.newBufferedReader(f.toPath())) {
            String s = r.readLine();
            if (s == null || !s.startsWith("#")) return name;
            String[] both = s.replaceFirst("^#+\\s*", "").split("[｜|]");
            String t = both[plugin.getConfig().getString("language", "").startsWith("zh") || both.length < 2 ? 0 : 1].split("[：:。，,.]")[0].trim();
            return t.isEmpty() || t.startsWith("=") || t.length() > 30 ? name : t;
        } catch (IOException | RuntimeException e) {
            return name;
        }
    }

    String title(String file) { return titles.getOrDefault(file, file); }

    /** 測試箱子的分類，怪寵物也算。 */
    List<String> menu() { return List.copyOf(files.keySet()); }

    List<Entry> entries(String file) { return usable(file); }

    /** 別的插件的東西，那個插件沒裝或太舊就當作沒有。 */
    private List<Entry> usable(String file) {
        List<Entry> all = files.getOrDefault(file, List.of());
        if (all.stream().noneMatch(e -> e.s.contains("from"))) return List.copyOf(all);
        return all.stream().filter(e -> !e.s.contains("from") || guest(e.s) != null).toList();
    }

    /** 「RandomEncounters compass」：跟那個插件的 API 要一件。 */
    private static ItemStack guest(ConfigurationSection s) {
        String[] w = s.getString("from", "").trim().split("\\s+", 2);
        org.bukkit.plugin.Plugin p = org.bukkit.Bukkit.getPluginManager().getPlugin(w[0]);
        if (p == null || !p.isEnabled() || w.length < 2) return null;
        try {
            Class<?> api = Class.forName(p.getClass().getPackageName() + ".api." + w[0].replaceFirst("^Random", "") + "Api", true, p.getClass().getClassLoader());
            return api.getMethod("item", String.class).invoke(null, w[1]) instanceof ItemStack i && !i.getType().isAir() ? i.clone() : null;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return null;
        }
    }

    /** 指定哪一件，沒有就是 null。 */
    Entry one(String file, String id) { return usable(file).stream().filter(e -> e.id.equalsIgnoreCase(id)).findFirst().orElse(null); }

    /** 代號或名字裡有這幾個字的。 */
    List<Entry> find(String what) {
        String w = what.toLowerCase(Locale.ROOT);
        List<Entry> out = new ArrayList<>();
        for (String f : files.keySet()) for (Entry e : usable(f)) if (e.id.toLowerCase(Locale.ROOT).contains(w) || Lang.read(name(e)).toLowerCase(Locale.ROOT).contains(w)) out.add(e);
        return out;
    }

    boolean has(String file) { return files.containsKey(file); }

    Entry pick(String file) {
        List<Entry> list = usable(file);
        if (list.isEmpty()) return null;
        return list.get(PriceModel.pick(list.stream().mapToDouble(Entry::weight).toArray(), rng));
    }

    /** 同一類一次抽好幾件不同的。 */
    List<Entry> pickSeveral(String file, int count) {
        List<Entry> left = new ArrayList<>(usable(file)), out = new ArrayList<>();
        while (out.size() < count && !left.isEmpty()) {
            out.add(left.remove(PriceModel.pick(left.stream().mapToDouble(Entry::weight).toArray(), rng)));
        }
        return out;
    }

    ConfigurationSection settings(String file) { return raw.get(file); }

    List<Fx> pool(String key, boolean bad) {
        List<Fx> out = new ArrayList<>();
        YamlConfiguration y = raw.get("potion");
        if (y != null) for (String l : y.getStringList(key)) out.add(Fx.parse(l, bad));
        return out;
    }

    // ==================== 產生 ====================

    ItemFactory.Goods build(Entry e) {
        ConfigurationSection s = e.s;
        int amount = range(s, "amount", 1);
        ItemStack item = s.contains("from") ? guest(s) : s.contains("data") ? Server.unpack(s.getString("data")) : s.contains("mobs") ? sack(e) : s.contains("heads") ? headSet(e) : s.contains("box") ? box(e) : s.contains("crate") ? crate(e) : s.contains("squad") ? squad(e) : single(e);
        if (amount > 1) item.setAmount(amount);
        String key = "ODD_" + e.file.toUpperCase(Locale.ROOT);
        int price = plugin.priced(key, (s.contains("crate") && !s.contains("price") ? crateValue(s) : s.getDouble("price", 10)) + s.getDouble("price-each", 0) * amount);
        String needs = s.getString("needs");
        if (needs != null) {
            // 指定交換物：「物品 數量」
            String[] n = needs.trim().split("\\s+");
            org.bukkit.Material m = org.bukkit.Material.matchMaterial(n[0]);
            if (m == null) throw new IllegalArgumentException("'needs' unknown item: " + n[0]);
            int count = n.length > 1 ? Integer.parseInt(n[1]) : 1;
            return new ItemFactory.Goods(item, price, new ItemStack(m, Math.max(1, Math.min(count, m.getMaxStackSize()))), Math.max(1, s.getInt("stock", 1)), key, null);
        }
        return plugin.items.goods(item, price, Math.max(1, s.getInt("stock", 1)), key, null, s.getBoolean("barter", false));
    }

    private int range(ConfigurationSection s, String path, int def) {
        List<Double> r = s.getDoubleList(path);
        if (r.size() < 2) return s.getInt(path, def);
        int a = r.get(0).intValue(), b = r.get(1).intValue();
        return a + rng.nextInt(Math.max(1, b - a + 1));
    }

    private ItemStack single(Entry e) {
        ConfigurationSection s = e.s;
        List<String> c = new ArrayList<>(), lore = new ArrayList<>(), saved = new ArrayList<>();
        List<Fx> fx = new ArrayList<>();
        for (String l : s.getStringList("effects")) fx.add(Fx.parse(l, false));

        if (s.contains("model")) c.add("item_model=\"" + id(s.getString("model")) + "\"");
        if (s.getBoolean("calls", false)) c.add(Horns.MARK);
        if (s.getBoolean("finds", false)) c.add(Compasses.MARK);
        if (s.contains("max-stack")) c.add("max_stack_size=" + s.getInt("max-stack", 64));
        if (s.contains("glint")) c.add("enchantment_glint_override=" + s.getBoolean("glint", false));
        if (s.contains("wear")) c.add("equippable={slot:\"" + s.getString("wear") + "\"}");
        if (s.contains("food")) {
            if (s.getBoolean("food.label", true)) lore.add(Lang.gray("edible"));
            c.add(String.format(Locale.ROOT, "food={nutrition:%d,saturation:%.1ff,can_always_eat:true}", s.getInt("food.nutrition", 1), s.getDouble("food.saturation", 1)));
            List<String> on = new ArrayList<>();
            if (!fx.isEmpty()) on.add("{type:\"minecraft:apply_effects\",effects:" + Fx.list(fx) + "}");
            if (s.contains("teleport")) on.add(String.format(Locale.ROOT, "{type:\"minecraft:teleport_randomly\",diameter:%.1ff}", s.getDouble("teleport", 16)));
            c.add(String.format(Locale.ROOT, "consumable={consume_seconds:%.1ff", s.getDouble("food.seconds", 1.6))
                    + (on.isEmpty() ? "" : ",on_consume_effects:[" + String.join(",", on) + "]") + "}");
        }
        if (s.contains("attack")) {
            // 空手原本是 1 攻擊、4 攻速，所以要扣掉
            List<String> m = new ArrayList<>(List.of(modifier("attack_damage", "minecraft:base_attack_damage", s.getDouble("attack.damage", 1) - 1),
                    modifier("attack_speed", "minecraft:base_attack_speed", s.getDouble("attack.speed", 4) - 4)));
            double reach = s.getDouble("attack.reach", 0);
            if (reach != 0) m.add(modifier("entity_interaction_range", "caravan:reach", reach));
            c.add("attribute_modifiers=[" + String.join(",", m) + "]");
        }
        ConfigurationSection off = s.getConfigurationSection("offhand");
        if (off != null) {
            // 拿在副手才有的能力，原版會自己把數值寫在說明裡
            List<String> m = new ArrayList<>();
            for (String k : off.getKeys(false)) {
                String v = off.getString(k).trim();
                boolean part = v.endsWith("%");
                double x = Double.parseDouble(part ? v.substring(0, v.length() - 1) : v) / (part ? 100 : 1);
                m.add(String.format(Locale.ROOT, "{type:\"%s\",id:\"caravan:offhand_%s\",amount:%.3fd,operation:\"%s\",slot:\"offhand\"}", id(k), k, x, part ? "add_multiplied_base" : "add_value"));
            }
            c.add("attribute_modifiers=[" + String.join(",", m) + "]");
        }
        ConfigurationSection en = s.getConfigurationSection("enchants");
        if (en != null) {
            List<String> l = new ArrayList<>();
            for (String k : en.getKeys(false)) l.add("\"" + id(k) + "\":" + en.getInt(k, 1));
            c.add("enchantments={" + String.join(",", l) + "}");
        }
        if (s.getBoolean("death-protection", false)) {
            // 沒寫 effects 就跟不死圖騰一樣
            List<Fx> save = !fx.isEmpty() && !s.contains("food") ? fx : List.of(new Fx("regeneration", 2, 45, false), new Fx("absorption", 2, 5, false), new Fx("fire_resistance", 1, 40, false));
            c.add("death_protection={death_effects:[{type:\"minecraft:clear_all_effects\"},{type:\"minecraft:apply_effects\",effects:" + Fx.list(save) + "}"
                    + (s.contains("teleport") ? String.format(Locale.ROOT, ",{type:\"minecraft:teleport_randomly\",diameter:%.1ff}", s.getDouble("teleport", 16)) : "") + "]}");
            saved.add(Lang.gray("how.save"));
            if (save == fx) for (Fx f : fx) saved.add(f.line());
        }
        List<Fx> brew = s.getStringList("brew").stream().map(l -> Fx.parse(l, false)).toList();
        if (!brew.isEmpty()) {
            // 高等級的原版說明會變成亂碼，所以藏起來自己寫
            String tint = s.getString("tint");
            c.add("potion_contents={" + (tint == null ? "" : "custom_color:" + Integer.parseInt(tint.replace("#", ""), 16) + ",") + "custom_effects:" + Fx.list(brew) + "}");
            c.add("tooltip_display={hidden_components:[\"minecraft:potion_contents\"]}");
        }
        c.addAll(s.getStringList("components"));

        lore.addAll(lore(e));
        lore.addAll(saved);
        if (s.contains("food")) {
            if (s.contains("teleport")) lore.add(Lang.gray("how.teleport"));
            for (Fx f : fx) lore.add(f.line());
        }
        for (Fx f : brew) lore.add(f.line());
        String head = s.getString("head");
        if (head != null) c.add("profile={properties:[{name:\"textures\",value:\"" + texture(head) + "\"}]}");
        String base = head != null ? "player_head" : s.getString("item");
        if (base == null) throw new IllegalArgumentException("missing 'item'");
        return Oddities.give(id(base).replace("minecraft:", ""), Lang.style(name(e), null), s.getString("rarity"), lore, c.toArray(new String[0]));
    }

    /** 裝飾頭顱：可以貼 Value（很長的那串）、材質網址，或只貼網址最後的代碼。 */
    private static String texture(String v) {
        v = v.trim();
        if (v.startsWith("ey")) return v;
        String hash = v.substring(v.lastIndexOf('/') + 1);
        if (!hash.matches("[0-9a-fA-F]{30,64}")) throw new IllegalArgumentException("'head' is not a head texture");
        return Base64.getEncoder().encodeToString(("{\"textures\":{\"SKIN\":{\"url\":\"http://textures.minecraft.net/texture/" + hash + "\"}}}").getBytes(StandardCharsets.UTF_8));
    }

    // ==================== 遊戲內新增 ====================

    private File addedFile() { return new File(new File(plugin.getDataFolder(), "items"), ADDED + ".yml"); }

    /** 把整個物品原樣存下來，任何東西都能賣。 */
    void add(ItemStack item, double price) throws IOException {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(addedFile());
        // 已經加過就只改價格，不會變成兩份
        for (String old : y.getKeys(false)) if (same(y.getString(old + ".data"), item)) {
            y.set(old + ".price", price);
            y.save(addedFile());
            return;
        }
        String base = item.getType().name().toLowerCase(Locale.ROOT), id = base;
        for (int i = 2; y.contains(id); i++) id = base + "_" + i;
        y.set(id + ".price", price);
        String data = Server.IT.pack(item);
        if (data == null) throw new IOException("this item cannot be saved");
        y.set(id + ".data", data);
        y.save(addedFile());
    }

    private static boolean same(String data, ItemStack item) {
        try {
            return data != null && Server.unpack(data).isSimilar(item);
        } catch (RuntimeException e) {
            return false;
        }
    }

    boolean remove(ItemStack item) throws IOException {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(addedFile());
        boolean any = false;
        for (String id : new ArrayList<>(y.getKeys(false))) {
            if (same(y.getString(id + ".data"), item)) {
                y.set(id, null);
                any = true;
            }
        }
        if (any) y.save(addedFile());
        return any;
    }

    /** 束口袋裡裝一批生怪蛋。右鍵打開由 Sacks 處理。 */
    private ItemStack sack(Entry e) {
        ConfigurationSection s = e.s;
        List<String> mobs = s.getStringList("mobs");
        if (mobs.isEmpty()) throw new IllegalArgumentException("'mobs' is empty");
        int n = Math.max(1, range(s, "count", 5));
        Map<String, Integer> count = new TreeMap<>();
        for (int i = 0; i < n; i++) count.merge(id(mobs.get(rng.nextInt(mobs.size()))).replace("minecraft:", ""), 1, Integer::sum);
        String nbt = s.getString("nbt"), title = s.getString("title");
        java.util.Set<org.bukkit.Material> prizes = new java.util.LinkedHashSet<>();
        if (!s.getStringList("drops").isEmpty() || !s.getStringList("chests").isEmpty()) nbt = carry(nbt == null ? "" : nbt, lootCrate(s, title, prizes));
        // 有 title 的是頭目：有名字也有血條
        if (title != null) nbt = mark(nbt, e);
        List<ItemStack> eggs = new ArrayList<>();
        for (Map.Entry<String, Integer> m : count.entrySet()) {
            ItemStack egg = Bukkit.getItemFactory().createItemStack("minecraft:" + m.getKey() + "_spawn_egg"
                    + (nbt == null ? "" : "[" + (title == null ? "" : "custom_name=" + Lang.style(text(title), null) + ",") + "entity_data={id:\"minecraft:" + m.getKey() + "\"," + nbt + "}]"));
            egg.setAmount(m.getValue());
            eggs.add(egg);
        }
        List<String> lore = new ArrayList<>(List.of(Lang.gray("sack.count", Lang.plain(n))));
        lore.addAll(prizeLines(prizes));
        lore.addAll(lore(e));
        lore.add(Lang.gray("sack.how"));
        return bundle(e, eggs, lore, true);
    }

    /** 束口袋裡裝一整套裝飾頭顱。 */
    private ItemStack headSet(Entry e) {
        List<ItemStack> heads = new ArrayList<>();
        int total = 0;
        for (String line : e.s.getStringList("heads")) {
            String[] p = line.trim().split("\\s+");
            int n = p.length > 1 ? Integer.parseInt(p[1]) : 1;
            YamlConfiguration all = raw.get("head");
            ConfigurationSection s = all == null ? null : all.getConfigurationSection(p[0]);
            if (s == null) throw new IllegalArgumentException("'" + p[0] + "' is not in head.yml");
            ItemStack head = single(new Entry("head", p[0], s, 1));
            head.setAmount(n);
            heads.add(head);
            total += n;
        }
        if (total < 1 || total > 64) throw new IllegalArgumentException("a set holds 1 to 64 heads, this one has " + total);
        List<String> lore = new ArrayList<>(List.of(Lang.gray("headset.count", Lang.plain(total))));
        lore.addAll(lore(e));
        return bundle(e, heads, lore, false);
    }

    /** 「物品 數量」拆成 ID 和數量。 */
    private static Map<String, Integer> line(String text) {
        String[] p = text.trim().split("\\s+");
        org.bukkit.Material m = org.bukkit.Material.matchMaterial(p[0]);
        if (m == null) throw new IllegalArgumentException("'crate' unknown item: " + p[0]);
        return Map.of(m.name(), Math.max(1, Math.min(p.length > 1 ? Integer.parseInt(p[1]) : 1, m.getMaxStackSize())));
    }

    /** 建材箱：放下就能打開的木桶，用的是原版容器物品的資料。 */
    private ItemStack crate(Entry e) {
        List<String> lines = e.s.getStringList("crate"), slots = new ArrayList<>();
        if (lines.isEmpty() || lines.size() > 27) throw new IllegalArgumentException("a crate holds 1 to 27 stacks, this one has " + lines.size());
        for (String l : lines) line(l).forEach((id, n) -> slots.add("{slot:" + slots.size() + ",item:{id:\"minecraft:" + id.toLowerCase(Locale.ROOT) + "\",count:" + n + "}}"));
        List<String> lore = new ArrayList<>(List.of(Lang.gray("kit.count", Lang.plain(slots.size()))));
        lore.addAll(lore(e));
        String box = e.s.getString("item");
        return Oddities.give(box == null ? "barrel" : box.toLowerCase(Locale.ROOT), Lang.style(name(e), null), e.s.getString("rarity"), lore,
                "max_stack_size=1", "container=[" + String.join(",", slots) + "]");
    }

    /** 照內容物算錢，量大打折，但不會低於村民收購價。 */
    private double crateValue(ConfigurationSection s) {
        double sum = 0, off = s.getDouble("discount", 0.6);
        for (String l : s.getStringList("crate")) for (Map.Entry<String, Integer> x : line(l).entrySet()) {
            sum += Math.max(plugin.items.prices.unitPrice(x.getKey()) * off, plugin.items.prices.floor(x.getKey())) * x.getValue();
        }
        return sum;
    }

    /** 挑戰怪物包：一群小兵加一名頭目，每組各有自己的裝備。 */
    private ItemStack squad(Entry e) {
        ConfigurationSection all = e.s.getConfigurationSection("squad");
        List<ItemStack> eggs = new ArrayList<>();
        int men = 0;
        java.util.Set<org.bukkit.Material> prizes = new java.util.LinkedHashSet<>();
        for (String k : all.getKeys(false)) {
            ConfigurationSection q = all.getConfigurationSection(k);
            String mob = id(q.getString("mob")).replace("minecraft:", ""), title = q.getString("title"), nbt = q.getString("nbt");
            if (!q.getStringList("drops").isEmpty() || !q.getStringList("chests").isEmpty()) {
                nbt = carry(nbt == null ? "" : nbt, lootCrate(q, title, prizes));
            }
            if (title != null) nbt = mark(nbt, e);
            // 生怪蛋的自訂名稱會變成怪物的名字
            ItemStack egg = Bukkit.getItemFactory().createItemStack("minecraft:" + mob + "_spawn_egg[" + (title == null ? "" : "custom_name=" + Lang.style(text(title), null) + ",")
                    + "entity_data={id:\"minecraft:" + mob + "\"" + (nbt == null ? "" : "," + nbt) + "}]");
            int n = Math.max(1, Math.min(64, q.getInt("count", 1)));
            egg.setAmount(n);
            eggs.add(egg);
            if (title == null) men += n;
        }
        List<String> lore = new ArrayList<>();
        String tier = e.s.getString("tier");
        if (tier != null) lore.add(Lang.style(Lang.tr("tier." + tier), Affix.Tier.valueOf(tier.toUpperCase(Locale.ROOT)).color));
        lore.add(Lang.gray("challenge.count", Lang.plain(men)));
        lore.addAll(prizeLines(prizes));
        lore.addAll(lore(e));
        lore.add(Lang.gray("sack.how"));
        return bundle(e, eggs, lore, true);
    }

    /** 買之前就看得到划不划算。 */
    private static List<String> prizeLines(java.util.Set<org.bukkit.Material> prizes) {
        if (prizes.isEmpty()) return List.of();
        List<String> out = new ArrayList<>(List.of(Lang.gray("challenge.prize")));
        prizes.stream().limit(4).forEach(m -> out.add(Lang.style("{text:\"  \",extra:[" + Lang.vanilla(Server.IT.nameKey(m)) + "]}", "gold")));
        return out;
    }

    /** 貼上標籤，血條靠它認出頭目。 */
    private static String mark(String nbt, Entry e) {
        String tag = "\"" + BossBars.TAG + e.file + "." + e.id + "\"";
        if (nbt == null) return "Tags:[" + tag + "]";
        return nbt.contains("Tags:[") ? nbt.replace("Tags:[", "Tags:[" + tag + ",") : nbt + ",Tags:[" + tag + "]";
    }

    private ConfigurationSection entry(String file, String id) {
        YamlConfiguration y = raw.get(file);
        return y == null ? null : y.getConfigurationSection(id);
    }

    String tier(String file, String id) {
        ConfigurationSection s = entry(file, id);
        return s == null ? null : s.getString("tier");
    }

    /** 血條上的名字，用設定檔的語言。 */
    String bossName(String file, String id) {
        ConfigurationSection s = entry(file, id);
        String title = s == null ? null : s.getString("title");
        ConfigurationSection squad = s == null ? null : s.getConfigurationSection("squad");
        if (squad != null) for (String k : squad.getKeys(false)) if (squad.getString(k + ".title") != null) title = squad.getString(k + ".title");
        return title == null ? id : title.startsWith("lang:") ? Lang.text(title.substring(5)) : title;
    }

    /** 頭目身上帶的戰利品箱，寫成原版物品資料。內容在這裡就抽好。 */
    private String lootCrate(ConfigurationSection q, String title, java.util.Set<org.bukkit.Material> prizes) {
        List<String> slots = new ArrayList<>();
        for (String line : q.getStringList("drops")) {
            String[] p = line.trim().split("\\s+");
            boolean book = p[0].startsWith("book:");
            org.bukkit.Material m = org.bukkit.Material.matchMaterial(book ? "ENCHANTED_BOOK" : p[0]);
            if (m == null) throw new IllegalArgumentException("'drops' unknown item: " + p[0]);
            int low = 1, high = 1;
            double chance = 100;
            for (int i = 1; i < p.length; i++) {
                if (p[i].endsWith("%")) chance = Double.parseDouble(p[i].substring(0, p[i].length() - 1));
                else {
                    String[] n = p[i].split("-");
                    low = Integer.parseInt(n[0]);
                    high = Integer.parseInt(n[n.length - 1]);
                }
            }
            prizes.add(m);
            if (rng.nextDouble() * 100 >= chance) continue;
            int n = low + rng.nextInt(Math.max(1, high - low + 1));
            if (book) {
                slot(slots, "minecraft:enchanted_book", 1, "\"minecraft:stored_enchantments\":{\"" + id(p[0].substring(5)) + "\":" + n + "}");
                continue;
            }
            for (; n > 0; n -= m.getMaxStackSize()) slot(slots, "minecraft:" + m.name().toLowerCase(Locale.ROOT), Math.min(n, m.getMaxStackSize()), null);
        }
        for (String line : q.getStringList("chests")) {
            String[] p = line.trim().split("\\s+");
            String table = p[0].contains(":") ? p[0] : "minecraft:chests/" + p[0];
            slot(slots, "minecraft:chest", p.length > 1 ? Integer.parseInt(p[1]) : 1, "\"minecraft:container_loot\":{loot_table:\"" + table + "\"},\"minecraft:custom_name\":" + Lang.style(Lang.tr("challenge.chest"), "gold"));
        }
        if (slots.size() > 27) throw new IllegalArgumentException("a loot crate holds 27 stacks, this one has " + slots.size());
        String name = title == null ? Lang.tr("challenge.loot") : Lang.tr("challenge.loot_of", text(title));
        return "{id:\"minecraft:barrel\",count:1,components:{\"minecraft:custom_name\":" + Lang.style(name, "gold") + ",\"minecraft:lore\":[" + Lang.gray("challenge.open") + "],\"minecraft:container\":[" + String.join(",", slots) + "]}}";
    }

    private static void slot(List<String> slots, String id, int count, String components) {
        slots.add("{slot:" + slots.size() + ",item:{id:\"" + id + "\",count:" + count + (components == null ? "" : ",components:{" + components + "}") + "}}");
    }

    /** 放在怪物身上看不到的裝備格，死掉一定會掉（機率大於 1 代表必掉）。 */
    private static String carry(String nbt, String item) {
        String out = nbt.contains("equipment:{") ? nbt.replace("equipment:{", "equipment:{body:" + item + ",") : nbt + (nbt.isEmpty() ? "" : ",") + "equipment:{body:" + item + "}";
        return out.contains("drop_chances:{") ? out.replace("drop_chances:{", "drop_chances:{body:2.0f,") : out + ",drop_chances:{body:2.0f}";
    }

    /** 盲盒：依權重抽一樣，藏在束口袋裡。 */
    private ItemStack box(Entry e) {
        List<String> lines = e.s.getStringList("box");
        double[] w = lines.stream().mapToDouble(l -> l.trim().contains(" ") ? Double.parseDouble(l.trim().split("\\s+")[1]) : 1).toArray();
        String[] got = lines.get(PriceModel.pick(w, rng)).trim().split("\\s+");
        String id = got[0];
        org.bukkit.Material m = org.bukkit.Material.matchMaterial(id);
        if (m == null) throw new IllegalArgumentException("'box' unknown item: " + id);
        List<String> lore = new ArrayList<>(lore(e));
        lore.add(Lang.gray("how.box"));
        return bundle(e, List.of(new ItemStack(m, got.length > 2 ? Math.max(1, Math.min(m.getMaxStackSize(), Integer.parseInt(got[2]))) : 1)), lore, true);
    }

    private static ItemStack bundle(Entry e, List<ItemStack> content, List<String> lore, boolean secret) {
        ConfigurationSection s = e.s;
        String color = s.getString("color");
        ItemStack bag = Oddities.give(color == null ? "bundle" : color.toLowerCase(Locale.ROOT) + "_bundle", Lang.style(name(e), s.contains("tier") ? Affix.Tier.valueOf(s.getString("tier").toUpperCase(Locale.ROOT)).color : null), s.getString("rarity"), lore,
                secret ? new String[]{Sacks.MARK} : new String[0]);
        BundleMeta meta = (BundleMeta) bag.getItemMeta();
        meta.setItems(content);
        bag.setItemMeta(meta);
        if (secret) Server.IT.conceal(bag);
        return bag;
    }

    private static String modifier(String type, String id, double amount) {
        return String.format(Locale.ROOT, "{type:\"minecraft:%s\",id:\"%s\",amount:%.2fd,operation:\"add_value\",slot:\"mainhand\"}", type, id, amount);
    }

    private static String id(String s) { return s.contains(":") ? s : "minecraft:" + s.toLowerCase(Locale.ROOT); }

    // ==================== 文字 ====================

    /** lang:代號 用語言檔；vanilla:代號 用原版翻譯；其他就是直接顯示的文字。 */
    private static String text(String v, String... args) {
        if (v.startsWith("lang:")) return Lang.tr(v.substring(5), args);
        if (v.startsWith("vanilla:")) return Lang.vanilla(v.substring(8), args);
        return Lang.plain(v);
    }

    private static String name(Entry e) {
        ConfigurationSection per = e.s.getConfigurationSection("name");
        if (per != null) {
            String key = "item." + e.file + "." + e.id;
            for (String l : per.getKeys(false)) Lang.put(l, key, per.getString(l));
            return Lang.tr(key);
        }
        String v = e.s.getString("name");
        return text(v == null ? e.id : v, e.s.getStringList("name-args").stream().map(a -> text(a)).toArray(String[]::new));
    }

    private static List<String> lore(Entry e) {
        List<String> out = new ArrayList<>();
        ConfigurationSection per = e.s.getConfigurationSection("lore");
        if (per == null) {
            for (String l : e.s.getStringList("lore")) out.add(Lang.style(text(l), "gray"));
            return out;
        }
        int lines = 0;
        for (String l : per.getKeys(false)) {
            List<String> t = per.getStringList(l);
            for (int i = 0; i < t.size(); i++) Lang.put(l, "item." + e.file + "." + e.id + ".lore" + i, t.get(i));
            lines = Math.max(lines, t.size());
        }
        for (int i = 0; i < lines; i++) out.add(Lang.gray("item." + e.file + "." + e.id + ".lore" + i));
        return out;
    }
}
