package me.qian2.caravan;

import me.qian2.shared.Sky;
import me.qian2.shared.AutoUpdate;
import me.qian2.shared.Chest;
import me.qian2.shared.Updates;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.TranslatableComponent;
import net.md_5.bungee.api.chat.hover.content.Text;
import org.bukkit.Bukkit;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.regex.Pattern;

public final class CaravanPlugin extends JavaPlugin {
    final Random rng = new Random();
    final Demand demand = new Demand();
    final Updates updates = new Updates(this, Defaults::fill, Defaults.SHIPPED, Defaults.LINES);
    final Home home = new Home(this);
    final BossBars bars = new BossBars(this);
    final Grudges grudges = new Grudges(this);
    final AutoUpdate updater = new AutoUpdate(this, getFile(), this::getConfig, "caravan.admin", (to, k, a) -> Lang.chat(to, k.replaceFirst("-", ".").replace('-', '_'), a));
    final Gossip gossip = new Gossip(this, rng);
    ItemFactory items;
    Extras extras;
    Oddities oddities;
    SpecialItems special;
    long trips;
    /** 現在所有的商團，包含長期駐點的那支。 */
    final List<Caravan> camps = new ArrayList<>();
    final Visits visits = new Visits(this);
    Folders folders;
    final Horns horns = new Horns(this);
    final Compasses compasses = new Compasses(this);
    final Roads roads = new Roads(this);
    boolean spawning;
    private long seconds;

    /** 目前這個 jar。 */

    @Override
    public void onEnable() {
        items = new ItemFactory(this, rng);
        extras = new Extras(this, rng);
        oddities = new Oddities(this, rng);
        special = new SpecialItems(this, rng);
        load();
        YamlConfiguration data = YamlConfiguration.loadConfiguration(dataFile());
        trips = data.getLong("trips", 0);
        for (String k : data.getKeys(false)) if (!k.equals("trips")) demand.set(k, data.getDouble(k, 1));
        sweep();
        grudges.load();
        home.load();
        roads.load();
        getServer().getPluginManager().registerEvents(new CaravanListener(this), this);
        getServer().getPluginManager().registerEvents(horns, this);
        horns.load();
        getServer().getPluginManager().registerEvents(compasses, this);
        getServer().getPluginManager().registerEvents(new Sacks(this), this);
        getServer().getPluginManager().registerEvents(new Chest.Guard(), this);
        Server.IT.listen(this);
        getServer().getPluginManager().registerEvents(bars, this);
        bars.find();
        getServer().getScheduler().runTaskTimer(this, this::everySecond, 20L, 20L);
        getServer().getScheduler().runTaskTimer(this, () -> {
            for (Caravan c : new ArrayList<>(camps)) c.step();
            roads.step();
        }, 1L, 1L);
        getServer().getScheduler().runTaskTimer(this, bars::tick, 5L, 5L);
        // 開機半分鐘後看一次新版，之後每天一次
        getServer().getScheduler().runTaskTimer(this, updater::check, 600L, 1728000L);
        getLogger().info("Ready. " + items.poolSize() + " items in the pool. Made by qian2");
    }

    @Override
    public void onDisable() {
        Chest.closeAll();
        home.save();
        bars.clear();
        camps.forEach(Caravan::remove);
        camps.clear();
        saveDemand();
    }

    private void load() {
        Chest.closeAll();
        readSettings();
        items.reload(getConfig());
        special.load();
        gossip.load();
        updates.report();
        demand.configure(getConfig().getDouble("price.demand.buy-raise", 0.1), getConfig().getDouble("price.demand.unsold-drop", 0.03),
                getConfig().getDouble("price.demand.recover-per-hour", 0.08), getConfig().getDouble("price.demand.min", 0.6),
                getConfig().getDouble("price.demand.max", 3));
        int[] checked = special.validate();
        getLogger().info("Special items: " + checked[0] + " loaded, " + checked[1] + " skipped.");
        visits.reset();
    }

    // ==================== 設定檔 ====================

    /** 這幾區若使用者有寫，就整段以他的為準，刪掉的項目不會從預設值跑回來。 */
    private static final String[] WHOLE = {Folders.TYPES, Folders.THEMES, "oddities.weights", "affix.values", "affix.base-enchants", "affix.always", "affix.materials", "price.enchant-worth"};
    private YamlConfiguration settings;

    /** 程式各處讀到的都是「預設值 + advanced.yml + config.yml」合併後的結果。 */
    @Override
    public FileConfiguration getConfig() {
        if (settings == null) readSettings();
        return settings;
    }

    private YamlConfiguration builtIn(String name) {
        try (InputStream in = getResource(name)) {
            return YamlConfiguration.loadConfiguration(new java.io.StringReader(Defaults.fill(new String(in.readAllBytes(), StandardCharsets.UTF_8))));
        } catch (IOException e) {
            throw new IllegalStateException(name + ": " + e.getMessage(), e);
        }
    }

    private void readSettings() {
        if (folders == null) folders = new Folders(this);
        YamlConfiguration merged = new YamlConfiguration();
        // 其他設定檔的內容會寫成這個語言，所以要最先知道
        File basic = new File(getDataFolder(), "config.yml");
        if (basic.exists()) retireOld(basic);
        updates.sync("config.yml");
        String language = null;
        try {
            language = read(basic).getString("language");
        } catch (IOException | InvalidConfigurationException e) {
            // 下面會再讀一次並說明哪裡錯
        }
        try {
            Lang.load(this, language == null ? "zh_tw" : language);
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("lang: " + e.getMessage(), e);
        }
        for (String name : new String[]{"advanced.yml", "config.yml"}) {
            YamlConfiguration builtIn = builtIn(name);
            File f = new File(getDataFolder(), name);
            folders.move(name);
            updates.sync(name);
            // config.yml 最後套，他寫在那裡的優先
            if (name.equals("config.yml")) for (String[] p : Folders.PARTS) part(merged, p[0], p[1]);
            overlay(merged, builtIn);
            try {
                overlay(merged, read(f));
            } catch (IOException | InvalidConfigurationException e) {
                getLogger().warning(name + " 格式有錯，先用預設值。常見原因：少了空格、少了引號、用了全形冒號。");
                getLogger().warning(name + " is not valid, using defaults. Check spaces, quotes, and colons. " + e.getMessage());
            }
        }
        folders.load(merged, language);
        settings = merged;
    }

    /** 獨立成一個檔案的那幾段，放回原本的位置。 */
    private void part(YamlConfiguration into, String file, String at) {
        updates.sync(file);
        List<YamlConfiguration> all = new ArrayList<>(List.of(builtIn(file)));
        try {
            all.add(read(new File(getDataFolder(), file)));
        } catch (IOException | InvalidConfigurationException e) {
            getLogger().warning(file + " 格式有錯，先用預設值。常見原因：少了空格、少了引號、用了全形冒號。");
            getLogger().warning(file + " is not valid, using defaults. Check spaces, quotes, and colons. " + e.getMessage());
        }
        for (YamlConfiguration y : all) {
            YamlConfiguration under = new YamlConfiguration();
            for (String k : y.getKeys(true)) if (!y.isConfigurationSection(k)) under.set(at + "." + k, y.get(k));
            overlay(into, under);
        }
    }

    private static YamlConfiguration read(File f) throws IOException, InvalidConfigurationException {
        YamlConfiguration y = new YamlConfiguration();
        y.load(f);
        return y;
    }

    private static void overlay(YamlConfiguration into, YamlConfiguration from) {
        for (String w : WHOLE) if (from.isConfigurationSection(w)) into.set(w, null);
        for (String k : from.getKeys(true)) if (!from.isConfigurationSection(k)) into.set(k, from.get(k));
    }

    /** 1.8 以前的長版 config.yml：改名保留，換成新的簡單版。 */
    private void retireOld(File f) {
        try {
            if (!read(f).isConfigurationSection("spawn")) return;
            File old = new File(getDataFolder(), "config-old.yml");
            Files.move(f.toPath(), old.toPath(), StandardCopyOption.REPLACE_EXISTING);
            getLogger().warning("設定檔改成簡單版了，舊的存成 config-old.yml｜Config was simplified. The old one is now config-old.yml");
        } catch (IOException | InvalidConfigurationException ignored) {
            // 讀不了就留著，後面會提示格式錯誤
        }
    }

    /** 給 CaravanApi 用。沒有或關掉了就回傳 null。 */
    public ItemStack make(String what) {
        String[] p = what.trim().toLowerCase(Locale.ROOT).split("\\s+");
        try {
            if (p[0].equals("lucky-bag")) return sells("lucky-bags") ? extras.luckyBag().item() : null;
            if (p[0].equals("gear")) return sells("affix-gear") ? items.affixed(p.length > 1 ? Affix.Tier.valueOf(p[1].toUpperCase(Locale.ROOT)) : items.randomTier()).item() : null;
            SpecialItems.Entry e = sells("odd-items") ? p.length > 1 ? special.one(p[0], p[1]) : special.pick(p[0]) : null;
            ItemFactory.Goods g = e == null ? null : p[0].equals("pet") ? extras.pet(e) : special.build(e);
            return g == null ? null : g.item();
        } catch (RuntimeException | LinkageError e) {
            getLogger().log(java.util.logging.Level.WARNING, "做不出來｜Could not make: " + what, e);
            return null;
        }
    }

    boolean sells(String what) { return getConfig().getBoolean("sell." + what, true); }

    /** 限制在合理範圍，填錯也不會壞。 */
    double level(String path, double max) { return Math.max(0, Math.min(max, getConfig().getDouble(path, 1))); }

    double visitsFactor() {
        return switch (String.valueOf(getConfig().get("visits")).toLowerCase(Locale.ROOT)) {
            case "few" -> 3;
            case "many" -> 1 / 3.0;
            case "off", "false" -> 0;
            default -> 1;
        };
    }

    private File dataFile() { return new File(getDataFolder(), "demand.yml"); }

    void saveDemand() {
        YamlConfiguration data = new YamlConfiguration();
        for (Map.Entry<String, Double> e : demand.all().entrySet()) data.set(e.getKey(), e.getValue());
        data.set("trips", trips);
        try {
            data.save(dataFile());
        } catch (IOException e) {
            getLogger().warning("Could not save demand data: " + e.getMessage());
        }
    }

    double[] range(String path, double a, double b) {
        List<Double> l = getConfig().getDoubleList(path);
        return l.size() < 2 ? new double[]{a, b} : new double[]{l.get(0), l.get(1)};
    }

    /** 固定底價 × 供需 × 隨機波動。 */
    int priced(String key, double base) {
        double[] noise = range("price.random", 0.8, 1.3);
        return PriceModel.clamp(base * Math.max(0.1, level("price-level", 100)) * demand.get(key) * (noise[0] + rng.nextDouble() * (noise[1] - noise[0])));
    }

    int[] intRange(String path, int a, int b) {
        double[] r = range(path, a, b);
        return new int[]{(int) r[0], (int) r[1]};
    }

    // ==================== 排程 ====================

    private void everySecond() {
        if (++seconds % 600 == 0) {
            demand.recover(1 / 6.0);
            saveDemand();
            home.save();
        }
        if (home.set()) home.everySecond();
        for (Caravan c : new ArrayList<>(camps)) if (c != home.here && !roads.has(c) && c.tick()) leave(c, "§7", "depart");
        roads.everySecond();
        visits.everySecond();
        if (seconds % 3 == 0) compasses.tick();
    }

    /** 隨機來的有幾支，不算駐點。趕路的不管看不看得到都算。 */
    int wandering() { return (int) camps.stream().filter(c -> c != home.here && !roads.has(c)).count() + roads.count(); }

    /** 趕路的商團在附近找地方紮營，只用中營和小營。old 是自己，等一下就會收掉，不用避開。 */
    Site roadside(Location at, double far, Caravan old) {
        int i = camps.indexOf(old);
        if (i >= 0) camps.remove(i);
        try {
            return findCamp(at, 0, far, List.of(CampSize.MEDIUM, CampSize.SMALL), null, true);
        } finally {
            if (i >= 0) camps.add(i, old);
        }
    }

    /** 給 CaravanApi 用。 */
    public List<me.qian2.caravan.api.Traveler> travelers() { return roads.list(); }

    /** 這個距離內最近的商團，沒有就是 null。 */
    Caravan near(Location at, double far) {
        Caravan best = null;
        double min = far;
        for (Caravan c : camps) if (Visits.within(c.center, at, min)) {
            best = c;
            min = Math.hypot(c.center.getX() - at.getX(), c.center.getZ() - at.getZ());
        }
        return best;
    }

    /** 這個實體是哪一支的；都不是就 null。 */
    Caravan of(Entity e) {
        if (e != null) for (Caravan c : camps) if (c.role(e.getUniqueId()) != null) return c;
        return null;
    }

    /** 對這個人來說最近的一支；同世界的優先，都沒有就回傳任何一支。 */
    private Caravan closest(CommandSender s) {
        Caravan c = s instanceof Player p ? near(p.getLocation(), Double.MAX_VALUE) : null;
        return c != null || camps.isEmpty() ? c : camps.get(0);
    }

    /** 廣播只給聽得到的人，不然地圖另一頭也會一直跳訊息。 */
    boolean hears(Player p, Location at) {
        double far = getConfig().getDouble("announce.distance", 500);
        return p.getWorld().equals(at.getWorld()) && (far <= 0 || Visits.within(p.getLocation(), at, far));
    }

    /** 一塊放得下營地的地方，和擺在那裡的樣子。 */
    record Site(Location at, Layout layout) {}

    /** 怎麼挑地方：野外的天然地面、鋪過的廣場、玩家指定的地方。 */
    enum Pick { NATURAL, PAVED, CHOSEN }

    /** 會試哪幾種大小，由大到小。 */
    private List<CampSize> sizes() { return getConfig().getBoolean("small-camps", true) ? List.of(CampSize.values()) : List.of(CampSize.LARGE); }

    /** 這個大小隨機挑一種樣子。want 是指定的樣式，這個大小沒有就回傳 null。 */
    private Layout dress(CampSize size, Layout.Style want) { return new Layout(size, want, rng.nextLong()); }

    /** 自己來的：跟別支離遠一點。先找放得下大營的，沒有才縮小；天然地面優先，再來是廣場。 */
    Site findCamp(Location near, double min, double max) { return findCamp(near, min, max, sizes(), null, false); }

    /** close：用指令叫的，只要不跟別支疊在一起就好。 */
    private Site findCamp(Location near, double min, double max, List<CampSize> sizes, Layout.Style want, boolean close) {
        boolean paved = getConfig().getBoolean("camp-on-paving", true);
        List<String> ground = getConfig().getStringList("spawn.ground");
        for (CampSize size : sizes) for (Pick pick : paved ? new Pick[]{Pick.NATURAL, Pick.PAVED} : new Pick[]{Pick.NATURAL}) {
            // 只看營火那一小塊很便宜；整座營地都規劃一遍的次數要有上限
            int[] tries = {24};
            for (int i = 0; i < 150 && tries[0] > 0; i++) {
                double a = rng.nextDouble() * Math.PI * 2, d = min + rng.nextDouble() * (max - min);
                int x = (int) Math.floor(near.getX() + Math.cos(a) * d), z = (int) Math.floor(near.getZ() + Math.sin(a) * d);
                Location about = new Location(near.getWorld(), x, near.getY(), z);
                if (close ? overlaps(about, size) : near(about, 64) != null) continue;
                // 就在建築旁邊的先跳過，不要浪費規劃的次數
                if (pick == Pick.NATURAL && built(near.getWorld(), x, near.getY(), z, new double[]{-3, 3, -3, 4}, ground)) continue;
                Planner.Plan p = Planner.at(this, near.getWorld(), x, z, near.getY(), dress(size, want), pick, ground, tries);
                if (p == null || villagersNear(p.at()) || pick == Pick.NATURAL && built(p, ground)) continue;
                return new Site(p.at(), p.layout());
            }
        }
        return null;
    }

    /** 會不會跟已經在的商團疊到，中間留兩格走道。 */
    private boolean overlaps(Location at, CampSize size) {
        for (Caravan c : camps) if (c.center.getWorld().equals(at.getWorld()) && Math.abs(c.center.getX() - at.getX()) <= c.size.w + size.w + 2 && Math.abs(c.center.getZ() - at.getZ()) <= c.size.d + size.d + 2) return true;
        return false;
    }

    /** 玩家指定的地方：腳下放不下，最多往旁邊挪 6 格。apart：不能跟別支疊到。 */
    private Site roomAround(Location at, List<CampSize> sizes, Layout.Style want, boolean apart) {
        for (CampSize size : sizes) {
            int[] tries = {40};
            for (int r = 0; r <= 6; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != r || tries[0] <= 0) continue;
                if (apart && overlaps(at.clone().add(dx, 0, dz), size)) continue;
                Planner.Plan p = Planner.at(this, at.getWorld(), at.getBlockX() + dx, at.getBlockZ() + dz, at.getY(), dress(size, want), Pick.CHOSEN, getConfig().getStringList("spawn.ground"), tries);
                if (p != null && Math.abs(p.at().getY() - at.getY()) <= 3) return new Site(p.at(), p.layout());
            }
        }
        return null;
    }

    private boolean villagersNear(Location at) {
        double r = getConfig().getDouble("spawn.avoid-villagers", 24);
        if (r > 0) for (Entity e : at.getWorld().getNearbyEntities(at, r, 16, r)) if (e instanceof Villager) return true;
        return false;
    }

    /** 不高過半格、擋得到腳的東西：地毯、下半磚。 */
    static boolean low(Block b) { return !b.isPassable() && !b.isLiquid() && b.getBoundingBox().getMaxY() - b.getY() <= 0.5; }

    /** 踩在這格，腳底實際多高；這格站不了就是 NaN。 */
    static double level(World w, int x, int y, int z) {
        Block feet = w.getBlockAt(x, y, z), below = w.getBlockAt(x, y - 1, z);
        if (low(feet)) return feet.getBoundingBox().getMaxY();
        if (!feet.isPassable() || feet.isLiquid() || !below.getType().isSolid()) return Double.NaN;
        // 小徑和靈魂砂比整格矮一點；柵欄之類高過一格的照一格算
        double top = below.getBoundingBox().getMaxY();
        return top > y - 1 && top < y ? top : y;
    }

    /** 不能把攤子擺上去的：作物、鐵軌、紅石、壓力板，踩了會壞或會觸發。 */
    private static final Pattern FRAGILE = Pattern.compile(".*RAIL|REDSTONE.*|REPEATER|COMPARATOR|TRIPWIRE|.*_PLATE|WHEAT|CARROTS|POTATOES|BEETROOTS|.*_STEM|NETHER_WART|SWEET_BERRY.*|.*TORCH|.*FIRE|LADDER|SCULK.*");

    /** 這格踩得上去，而且上面有三格高的空間。 */
    static boolean stands(World w, int x, int y, int z, List<String> ground, Pick pick) {
        Material floor = w.getBlockAt(x, y, z).getType();
        int from = 1;
        if (pick == Pick.NATURAL) {
            if (!ground.contains(floor.name())) return false;
        } else {
            // 要整塊的方塊；耕地、玻璃、箱子都不行
            if (!ground.contains(floor.name()) && !floor.isOccluding() || floor.name().equals("MAGMA_BLOCK") || wild(floor)) return false;
            if (low(w.getBlockAt(x, y + 1, z))) from = 2;
            else if (FRAGILE.matcher(w.getBlockAt(x, y + 1, z).getType().name()).matches()) return false;
        }
        for (int up = from; up < from + 3; up++) {
            Block b = w.getBlockAt(x, y + up, z);
            if (!b.isPassable() || b.isLiquid()) return false;
        }
        return true;
    }

    /** 附近有沒有高出地面三格以上、人蓋的東西。 */
    boolean towers(World w, int x, int y, int z, CampSize size, List<String> ground) {
        int margin = getConfig().getInt("spawn.avoid-buildings", 8);
        for (int dx = -size.w - margin; dx <= size.w + margin; dx += 2) for (int dz = -size.d - margin; dz <= size.d + margin; dz += 2) {
            if (!w.isChunkLoaded((x + dx) >> 4, (z + dz) >> 4)) continue;
            int top = Sky.top(w, x + dx, z + dz, y, false);
            if (top < y + 3) continue;
            Material m = w.getBlockAt(x + dx, top, z + dz).getType();
            if (!earthy(m, ground) && !wild(m)) return true;
        }
        return false;
    }

    /** 四周大多低了一大截：這裡是屋頂或高台，不是廣場。 */
    static boolean raised(World w, int x, int y, int z, CampSize size) {
        int low = 0, all = 0;
        for (int i = 0; i < 16; i++) {
            double a = Math.PI * i / 8;
            int px = x + (int) Math.round(Math.cos(a) * (size.w + 2)), pz = z + (int) Math.round(Math.sin(a) * (size.d + 2));
            if (!w.isChunkLoaded(px >> 4, pz >> 4)) continue;
            all++;
            if (w.getHighestBlockYAt(px, pz, HeightMap.MOTION_BLOCKING_NO_LEAVES) < y - 4) low++;
        }
        return low * 2 > all;
    }

    static boolean wild(Material m) { return m.isAir() || WILD.matcher(m.name()).matches() && !m.name().contains("WATER") && !m.name().contains("LAVA"); }

    /** 有放東西的範圍，再往外幾格，有沒有人蓋的東西。 */
    private boolean built(Planner.Plan p, List<String> ground) {
        double[] box = {-3, 3, -3, 4};
        List<double[]> used = new ArrayList<>(p.layout().nooks);
        used.addAll(p.layout().posts);
        for (int[] r : p.layout().rounds) used.add(new double[]{r[0], r[1]});
        for (double[] n : used) {
            box[0] = Math.min(box[0], n[0] - 2);
            box[1] = Math.max(box[1], n[0] + 2);
            box[2] = Math.min(box[2], n[1] - 2);
            box[3] = Math.max(box[3], n[1] + 2);
        }
        return built(p.at().getWorld(), p.at().getBlockX(), p.at().getY(), p.at().getBlockZ(), box, ground);
    }

    private boolean built(World w, int x, double near, int z, double[] box, List<String> ground) {
        int margin = getConfig().getInt("spawn.avoid-buildings", 8);
        if (margin > 0) for (int dx = (int) box[0] - margin; dx <= box[1] + margin; dx += 2) for (int dz = (int) box[2] - margin; dz <= box[3] + margin; dz += 2) {
            if (!w.isChunkLoaded((x + dx) >> 4, (z + dz) >> 4)) continue;
            Material top = w.getBlockAt(x + dx, Sky.top(w, x + dx, z + dz, near, false), z + dz).getType();
            if (!earthy(top, ground) && !WILD.matcher(top.name()).matches()) return true;
        }
        return false;
    }

    /** 野外地表會出現、但不是地面的東西。 */
    private static final Pattern WILD = Pattern.compile("WATER|LAVA|.*_LEAVES|.*_LOG|.*_WOOD|.*ICE|SNOW|.*MUSHROOM.*|CACTUS|BAMBOO.*|MANGROVE_ROOTS|MUDDY_MANGROVE_ROOTS|VINE|BEE_NEST|PUMPKIN|MELON|LILY_PAD|.*LEAF.*|SUGAR_CANE");
    private static final Pattern EARTH = Pattern.compile(".*(DIRT|STONE|DEEPSLATE|TUFF|CLAY|MUD|SAND|GRAVEL|TERRACOTTA|GRANITE|DIORITE|ANDESITE|CALCITE|BASALT|_ORE|ROOTS)");

    private static boolean earthy(Material m, List<String> ground) {
        String n = m.name();
        return ground.contains(n) || EARTH.matcher(n).matches() && !n.startsWith("POLISHED") && !n.startsWith("SMOOTH") && !n.startsWith("CUT_")
                && !n.startsWith("CHISELED") && !n.contains("COBBLE") && !n.contains("GLAZED") && !n.contains("GLOWSTONE") && !n.contains("REDSTONE_LAMP");
    }

    // ==================== 殘留清理 ====================

    boolean stray(Entity e) {
        return e.getScoreboardTags().contains(Camp.TAG) && !spawning && camps.stream().noneMatch(c -> c.owns(e));
    }

    private int sweep() {
        int n = 0;
        for (World w : Bukkit.getWorlds()) for (Entity e : w.getEntities()) if (stray(e)) {
            e.remove();
            n++;
        }
        return n;
    }

    /** 找指定高度附近的可站立位置（室內手動召喚也適用）。 */
    static Location surface(World w, double x, double z, double y) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z), by = (int) Math.floor(y);
        for (int off : new int[]{0, 1, -1, 2, -2, 3, -3, 4, -4}) {
            double y1 = level(w, bx, by + off, bz);
            if (!Double.isNaN(y1) && w.getBlockAt(bx, by + off + 1, bz).isPassable()) return new Location(w, bx + 0.5, y1, bz + 0.5);
        }
        return null;
    }

    void arrive(Site site) { arrive(site, null); }

    /** from 是從哪個生態域來，null 就隨機。 */
    private void arrive(Site site, String from) {
        Location at = site.at;
        int minutes = Math.max(1, getConfig().getInt("stay-minutes", 12) - 2 + rng.nextInt(5));
        Caravan c = new Caravan(this, at, site.layout, minutes, from, rng);
        camps.add(c);
        c.whenReady(() -> arrived(c, minutes));
    }

    /** themes 資料夾裡可以來的地方。 */
    private List<String> places() {
        ConfigurationSection all = getConfig().getConfigurationSection(Folders.THEMES);
        return all == null || !sells("specialties") ? List.of() : List.copyOf(all.getKeys(false));
    }

    /** 打代號或名字都可以，沒有就是 null。 */
    private String place(String word) {
        for (String id : places()) if (id.equalsIgnoreCase(word) || word.equalsIgnoreCase(getConfig().getString(Folders.THEMES + "." + id + ".name"))) return id;
        return null;
    }

    private void arrived(Caravan c, int minutes) {
        Location at = c.center;
        trips++;
        saveDemand();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!getConfig().getBoolean("show-message", true) || !hears(p, at)) continue;
            announce(p, "§e" + Lang.chat(p, "arrive", "@house." + c.house, where(p, at), minutes), c);
            String sound = getConfig().getString("announce.sound");
            if (sound != null && !sound.isBlank()) p.playSound(p.getLocation(), sound, 1f, 1f);
        }
    }

    /** 通知同一個世界的人；換貨和駐點用。 */
    void tell(Caravan c, String key, Object... args) {
        if (c == null || !getConfig().getBoolean("show-message", true)) return;
        for (Player p : Bukkit.getOnlinePlayers()) if (hears(p, c.center)) announce(p, "§e" + Lang.chat(p, key, args), c);
    }

    /** 給綠寶石，背包滿了就掉在腳邊。 */
    static void pay(Player p, int emeralds) {
        for (int left = emeralds; left > 0; left -= 64)
            for (ItemStack rest : p.getInventory().addItem(new ItemStack(Material.EMERALD, Math.min(64, left))).values()) p.getWorld().dropItem(p.getLocation(), rest);
    }

    /** 贖金：告訴他多少，或直接收。身上的綠寶石和綠寶石磚都算，磚會找零。 */
    void ransom(Player p, boolean now) {
        int debt = grudges.debt(p.getUniqueId());
        if (debt <= 0) { say(p, "ransom_none"); return; }
        if (camps.isEmpty()) { say(p, "ransom_away", debt); return; }
        if (camps.stream().anyMatch(c -> c.isHostile(p.getUniqueId()))) { say(p, "ransom_fight"); return; }
        if (!now) { say(p, "ransom_ask", debt); return; }
        int have = 0, blocks = 0;
        ItemStack one = new ItemStack(Material.EMERALD, 1), nine = new ItemStack(Material.EMERALD_BLOCK, 1);
        for (ItemStack i : p.getInventory().getStorageContents()) {
            if (i == null) continue;
            if (i.isSimilar(one)) have += i.getAmount();
            else if (i.isSimilar(nine)) blocks += i.getAmount();
        }
        if (have + blocks * 9 < debt) { say(p, "ransom_short", debt, have + blocks * 9); return; }
        int loose = Math.min(have, debt), crack = (debt - loose + 8) / 9;
        if (loose > 0) p.getInventory().removeItem(new ItemStack(Material.EMERALD, loose));
        if (crack > 0) p.getInventory().removeItem(new ItemStack(Material.EMERALD_BLOCK, crack));
        pay(p, loose + crack * 9 - debt);
        grudges.clear(p.getUniqueId());
        camps.forEach(c -> c.forgive(p));
        say(p, "ransom_paid", debt);
    }

    /** 聊天欄只說一行，其他的滑鼠停在上面才看得到。c 可以是 null。 */
    void announce(Player p, String line, Caravan c) {
        List<BaseComponent> more = c == null || !c.ready() ? List.of() : details(p, c);
        if (more.isEmpty()) {
            p.sendMessage(line);
            return;
        }
        BaseComponent tip = new TextComponent("");
        for (int i = 0; i < more.size(); i++) {
            if (i > 0) tip.addExtra(new TextComponent("\n"));
            tip.addExtra(more.get(i));
        }
        BaseComponent out = new TextComponent(line + " §7" + Lang.chat(p, "more"));
        out.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new Text(tip)));
        CommandSender to = p;
        to.spigot().sendMessage(out);
    }

    /** 這支商團值得知道的事，一件一行。 */
    private List<BaseComponent> details(Player p, Caravan c) {
        List<BaseComponent> out = new ArrayList<>();
        if (c.revenge > 0) out.add(new TextComponent("§c" + Lang.chat(p, "revenge", String.join(Lang.chat(p, "and"), grudges.owing(c.center).stream().map(Player::getName).toList()))));
        for (Player x : Bukkit.getOnlinePlayers()) if (hears(x, c.center) && grudges.wanted(x.getUniqueId())) out.add(new TextComponent("§e" + Lang.chat(p, "poster", x.getName(), grudges.debt(x.getUniqueId()))));
        if (c.wanted != null) {
            // 物品名稱依玩家自己的語言顯示
            String[] w = Lang.chat(p, "wanted", "\u0001", c.wanted.getAmount(), c.reward).split("\u0001", 2);
            BaseComponent buy = new TextComponent("");
            buy.addExtra(new TextComponent("§f" + w[0]));
            buy.addExtra(new TranslatableComponent(Server.IT.nameKey(c.wanted.getType())));
            if (w.length > 1) buy.addExtra(new TextComponent("§f" + w[1]));
            out.add(buy);
        }
        if (c.size != CampSize.LARGE && c.road == null) out.add(new TextComponent("§7" + Lang.chat(p, "camp_" + c.size.id())));
        if (!getConfig().getBoolean("announce.hints", true)) return out;
        if (c.region != null) out.add(new TextComponent("§7" + Lang.chat(p, "specialty", c.region.title())));
        if (c.hasPet) out.add(new TextComponent("§7" + Lang.chat(p, "pet")));
        if (c.bestAffix == Affix.Tier.JUNK) out.add(new TextComponent("§7" + Lang.chat(p, "junk")));
        else if (c.bestAffix != null) out.add(new TextComponent("§7" + Lang.chat(p, "gear", "@tier." + c.bestAffix.name().toLowerCase(Locale.ROOT))));
        if (c.dragonEgg) out.add(new TextComponent("§7" + Lang.chat(p, "egg")));
        return out;
    }

    /** 到一半出了沒料到的錯：收乾淨，當作沒來過。 */
    void failed(Caravan c, Throwable e) {
        getLogger().log(java.util.logging.Level.WARNING, "商團擺到一半出錯，先收起來，請把這段貼給作者｜A caravan failed while setting up and was removed", e);
        camps.remove(c);
        c.remove();
        roads.gone(c);
        if (c == home.here) home.lost();
    }

    void leave(Caravan c, String color, String key) {
        if (!camps.remove(c)) return;
        c.settleDemand();
        if (key.equals("beaten")) c.robbed();
        c.remove();
        roads.gone(c);
        visits.left(c.center, visitsFactor());
        saveDemand();
        for (Player p : Bukkit.getOnlinePlayers()) if (hears(p, c.center)) p.sendMessage(color + Lang.chat(p, key, "@house." + c.house));
        if (c != home.here) return;
        // 只有護衛全滅會走到這裡；用指令叫走時，駐點已經先取消了
        home.fled();
        for (Player p : Bukkit.getOnlinePlayers()) if (hears(p, c.center)) p.sendMessage("§7" + Lang.chat(p, "home_back", home.minutesLeft()));
    }

    /** 同一支、同一個地方，貨全部換新。 */
    private boolean refresh(Caravan c) {
        if (c == home.here) return home.refresh();
        if (roads.has(c)) return roads.refresh(c);
        camps.remove(c);
        c.settleDemand();
        c.remove();
        try {
            camps.add(new Caravan(this, c, rng));
            return true;
        } catch (IllegalStateException e) {
            return false;
        }
    }

    static String where(Player p, Location at) {
        double dx = at.getX() - p.getLocation().getX(), dz = at.getZ() - p.getLocation().getZ();
        if (Math.hypot(dx, dz) < 6) return Lang.chat(p, "where_near", at.getBlockX() + ", " + at.getBlockY() + ", " + at.getBlockZ());
        int i = (int) Math.round(Math.toDegrees(Math.atan2(-dx, dz)) / 45) & 7;
        return Lang.chat(p, "where", "@dir." + i, Math.round(Math.hypot(dx, dz)), at.getBlockX() + ", " + at.getBlockY() + ", " + at.getBlockZ());
    }

    /** 參數可以放 Material，會依玩家的遊戲語言顯示成物品名稱。 */
    static void say(CommandSender to, String key, Object... args) {
        List<Material> items = new ArrayList<>();
        Object[] a = args.clone();
        for (int i = 0; i < a.length; i++) if (a[i] instanceof Material m) {
            a[i] = "\u0001" + items.size() + "\u0001";
            items.add(m);
        }
        String text = Lang.chat(to, key, a);
        if (items.isEmpty()) {
            to.sendMessage(Lang.spoken("§7", text));
            return;
        }
        String[] parts = text.split("\u0001", -1);
        for (int i = 1; i < parts.length; i += 2) parts[i] = Server.IT.nameKey(items.get(Integer.parseInt(parts[i])));
        Server.IT.send(to, parts);
    }

    private static long minutes(long seconds) { return Math.max(1, (seconds + 59) / 60); }

    /** 打錯字時猜最接近的；差太多就回傳 null。 */
    static String nearest(String typed, java.util.Collection<String> all) {
        String best = null;
        int min = Math.max(1, Math.min(3, typed.length() / 2)) + 1;
        for (String s : all) {
            int d = typed.length() >= 3 && (s.contains(typed) || typed.contains(s) && s.length() >= 3) ? 0 : distance(typed, s);
            if (d < min) { min = d; best = s; }
        }
        return best;
    }

    private static int distance(String a, String b) {
        int[] row = new int[b.length() + 1];
        for (int j = 0; j < row.length; j++) row[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            int corner = row[0];
            row[0] = i;
            for (int j = 1; j < row.length; j++) {
                int old = row[j];
                row[j] = Math.min(Math.min(row[j], row[j - 1]) + 1, corner + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1));
                corner = old;
            }
        }
        return row[b.length()];
    }

    /** 基礎設定能填的範圍。 */
    private static final Map<String, double[]> LIMITS = Map.of("on-the-road", new double[]{0, 100}, "max-caravans", new double[]{1, 8}, "stay-minutes", new double[]{1, 1440}, "restock-days", new double[]{0.1, 1000},
            "merchant-count", new double[]{1, 5}, "price-level", new double[]{0.1, 100}, "guard-strength", new double[]{0, 10});

    private static void unknown(CommandSender s, String typed, boolean admin) {
        List<String> all = new ArrayList<>();
        for (String[][] list : admin ? new String[][][]{HELP, MORE} : new String[][][]{{HELP[0], HELP[1]}}) for (String[] h : list) all.add(h[0]);
        if (admin) all.addAll(List.of("spawn", "leave"));
        String guess = nearest(typed, all);
        if (guess == null) say(s, "unknown", typed);
        else say(s, "unknown_near", typed, guess.equals("spawn") ? "come" : guess.equals("leave") ? "go" : guess);
    }

    // ==================== 指令 ====================

    /** 同一個指令的不同說法。 */
    private static final Map<String, String> SAME = Map.ofEntries(Map.entry("where", "info"), Map.entry("items", "menu"), Map.entry("箱子", "menu"), Map.entry("付", "pay"), Map.entry("更新", "update"), Map.entry("贖金", "pay"), Map.entry("come", "spawn"), Map.entry("go", "leave"),
            Map.entry("home", "stay"), Map.entry("駐點", "stay"), Map.entry("get", "set"), Map.entry("settings", "set"), Map.entry("在哪", "info"), Map.entry("來", "spawn"), Map.entry("走", "leave"), Map.entry("clear", "leave"), Map.entry("收", "leave"),
            Map.entry("給", "give"), Map.entry("價格", "price"), Map.entry("加", "add"), Map.entry("移除", "remove"), Map.entry("設定", "set"), Map.entry("重載", "reload"), Map.entry("離開", "leave"), Map.entry("站點", "stop"), Map.entry("stops", "stop"), Map.entry("換貨", "refresh"), Map.entry("刷新", "refresh"), Map.entry("restock", "refresh"), Map.entry("叫", "spawn"), Map.entry("召喚", "spawn"), Map.entry("拿", "give"), Map.entry("幫助", "help"), Map.entry("說明", "help"), Map.entry("?", "help"));

    /** come 後面可以打中文。 */
    private static final Map<String, String> LOOKS = Map.of("大", "large", "中", "medium", "小", "small", "帳篷", "tents", "篷車", "wagons", "斜棚", "leanto", "推車", "cart", "趕路", "road", "路過", "road");

    /** 可以填的大小和樣式；給了大小就只列它有的樣式。 */
    private static String looks(CampSize size) {
        List<String> out = new ArrayList<>();
        for (CampSize x : CampSize.values()) if (size == null || size == x) out.add(x.id());
        for (Layout.Style x : Layout.Style.values()) out.add(x.id());
        if (size == null) out.add("road");
        return String.join("  ", out);
    }

    private static final java.util.Set<String> KNOWN = java.util.Set.of("menu", "stop", "refresh", "spawn", "stay", "leave", "price", "affix", "bag", "pet", "odd", "cleanup", "set", "add", "remove", "weight", "reload", "update");

    /** 只能選這幾個字的設定。 */
    private static final Map<String, List<String>> CHOICES = Map.of("visits", List.of("off", "few", "normal", "many"), "updates", List.of("off", "notify", "auto"));

    /** 兩格綠寶石磚是交易介面的上限。 */
    private static final double[] PRICE = {0.1, 1152};

    private static boolean between(Object v, double[] ends) { return v instanceof Number n && n.doubleValue() >= ends[0] && n.doubleValue() <= ends[1]; }

    private static String range(double[] ends) { return number(ends[0]) + " ~ " + number(ends[1]); }

    private static boolean isOff(String text) { return List.of("false", "off", "no", "關").contains(text.toLowerCase(Locale.ROOT)); }

    private static Object show(CommandSender s, Object value) { return value instanceof Boolean b ? Lang.chat(s, b ? "on" : "off") : value; }

    private List<String> things() {
        List<String> out = new ArrayList<>(List.of("bag", "gear", "pet"));
        out.addAll(oddities.kinds());
        return out;
    }

    /** config.yml 裡的基礎設定，照檔案順序。 */
    private List<String> basics() {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(new InputStreamReader(getResource("config.yml"), StandardCharsets.UTF_8));
        return y.getKeys(true).stream().filter(k -> !y.isConfigurationSection(k)).toList();
    }

    private static void cost(CommandSender s, ItemFactory.Goods g) {
        if (g.barter() == null) say(s, "cost", g.price());
        else say(s, "cost_barter", g.price(), g.barter().getType(), g.barter().getAmount());
    }

    private void setWeight(CommandSender s, Material m, double weight) {
        List<String> old = getConfig().getStringList("weights"), lines = new ArrayList<>(old);
        lines.removeIf(l -> l.startsWith(m.name() + " ="));
        lines.add(0, m.name() + " = " + Math.round(weight * 100) / 100.0);
        change(s, "weights", lines, old);
    }

    private void showPrice(CommandSender s, Material m) {
        double w = items.prices.weight(m.name());
        if (w <= 0) say(s, "not_sold", m);
        else say(s, "price", m, String.format(Locale.ROOT, "%.1f", items.prices.unitPrice(m.name()) * Math.max(0.1, level("price-level", 100))),
                "@chat.often." + PriceModel.tier(w));
        // 供需另外講，才不會讓人以為改價沒生效
        double d = demand.get(m.name());
        if (w > 0 && Math.abs(d - 1) >= 0.05) say(s, "demand", String.format(Locale.ROOT, "%.1f", d));
    }

    /** 指令與參數；說明文字在語言檔的 chat.help.*。前兩個所有人都能用。 */
    private static final String[][] HELP = {{"where", ""}, {"help", ""}, {"pay", ""}, {"come", "+"}, {"refresh", ""}, {"stay", "+"}, {"stop", "+"}, {"go", "+"}, {"menu", "+"}, {"give", "+"}, {"price", "+"},
            {"add", "+"}, {"set", "+"}, {"update", ""}, {"reload", ""}};
    private static final String[][] MORE = {{"remove", ""}, {"weight", "+"}, {"cleanup", ""}};

    private static void help(CommandSender s, boolean more) {
        boolean admin = s.hasPermission("caravan.admin");
        String[][] list = more && admin ? MORE : HELP;
        s.sendMessage("§e" + Lang.chat(s, "help.title"));
        for (int i = 0; i < (admin ? list.length : 3); i++) {
            s.sendMessage("§f/caravan " + list[i][0] + (list[i][1].isEmpty() ? "" : " " + Lang.chat(s, "args." + list[i][0])) + " §7- " + Lang.chat(s, "help." + list[i][0]));
        }
        if (admin && !more) s.sendMessage("§8" + Lang.chat(s, "help.more"));
        s.sendMessage("§8" + Lang.chat(s, "made_by", "qian2"));
        if (s instanceof Player) {
            // 點了打開 GitHub 頁面
            var page = new net.md_5.bungee.api.chat.TextComponent("§b§nGitHub§r §7" + Lang.chat(s, "help.github"));
            page.setClickEvent(new net.md_5.bungee.api.chat.ClickEvent(net.md_5.bungee.api.chat.ClickEvent.Action.OPEN_URL, PAGE));
            s.spigot().sendMessage(page);
        } else s.sendMessage(PAGE);
    }

    private static final String PAGE = "https://github.com/laqian2/RandomCaravan";

    /** 依照原本的型別解讀輸入；看不懂回傳 null。清單用逗號分隔。 */
    static Object parse(Object now, String text) {
        try {
            if (now instanceof Boolean) return List.of("true", "on", "yes", "開").contains(text.toLowerCase(Locale.ROOT)) ? Boolean.TRUE : isOff(text) ? Boolean.FALSE : null;
            if (now instanceof Number) return number(text);
            if (now instanceof List<?> l) {
                // 帶等號的規則清單請改檔案，避免逗號把正則切壞
                if (!l.isEmpty() && String.valueOf(l.get(0)).contains("=")) return null;
                boolean numbers = !l.isEmpty() && l.get(0) instanceof Number;
                List<Object> out = new ArrayList<>();
                for (String p : text.replaceAll("[\\[\\]]", "").split(",")) if (!p.isBlank()) out.add(numbers ? number(p.trim()) : p.trim());
                return numbers && out.size() != l.size() ? null : out;
            }
            return text;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Number number(double d) { return d == Math.rint(d) ? (Number) (long) d : (Number) d; }

    private static Number number(String text) {
        double d = Double.parseDouble(text);
        if (!(d >= 0 && d <= 1_000_000)) throw new NumberFormatException(text);
        return d == Math.rint(d) && !text.contains(".") ? (Number) (int) d : (Number) d;
    }

    /** 只改使用者檔案裡的那一項並存檔；新設定若載入失敗就還原。 */
    private boolean change(CommandSender s, String path, Object value, Object old) {
        try {
            boolean basic = YamlConfiguration.loadConfiguration(new InputStreamReader(getResource("config.yml"), StandardCharsets.UTF_8)).contains(path);
            String name = basic ? "config.yml" : "advanced.yml";
            if (!basic) for (String[] p : Folders.PARTS) if (path.startsWith(p[1] + ".")) {
                name = p[0];
                path = path.substring(p[1].length() + 1);
            }
            File f = new File(getDataFolder(), name);
            YamlConfiguration y = read(f);
            y.set(path, value);
            y.save(f);
            try {
                load();
                return true;
            } catch (RuntimeException e) {
                y.set(path, old);
                y.save(f);
                load();
                say(s, "bad_config", e.getMessage());
            }
        } catch (IOException | InvalidConfigurationException e) {
            say(s, "bad_config", e.getMessage());
        }
        return false;
    }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
        String typed = args.length == 0 ? "where" : args[0].toLowerCase(Locale.ROOT), sub = SAME.getOrDefault(typed, typed);
        // give <東西> 是統一入口：give bag、give gear mythic helmet、give hat
        if (sub.equals("give")) {
            if (args.length < 2 && s instanceof Player p && s.hasPermission("caravan.admin")) {
                new Menu(this).open(p);
                return true;
            }
            if (args.length < 2) {
                say(s, "give_list", String.join(" ", things()));
                return true;
            }
            String thing = args[1].toLowerCase(Locale.ROOT);
            sub = switch (thing) {
                case "bag", "pet" -> thing;
                case "gear" -> "affix";
                default -> "odd";
            };
            args = sub.equals("odd") ? new String[]{"odd", thing} : java.util.Arrays.copyOfRange(args, 1, args.length);
        }
        if (sub.equals("info")) {
            if (home.set() && home.here == null) say(s, "home_away", home.minutesLeft());
            else if (camps.isEmpty() && roads.count() == 0) say(s, "none");
            Caravan close = closest(s);
            List<Caravan> all = new ArrayList<>(camps);
            // 最近的排第一
            all.sort(java.util.Comparator.comparingDouble(c -> s instanceof Player p && p.getWorld().equals(c.center.getWorld()) ? p.getLocation().distanceSquared(c.center) : 1e18));
            for (Caravan c : all) {
                if (roads.has(c)) continue;
                boolean same = s instanceof Player p && p.getWorld().equals(c.center.getWorld());
                String at = same ? where((Player) s, c.center) : c.center.getWorld().getName();
                if (c == home.here) say(s, "home_info", "@house." + c.house, at, home.minutesLeft());
                else say(s, same ? "info" : "info_far", "@house." + c.house, at, minutes(c.secondsLeft));
            }
            roads.info(s);
            if (close != null && close.wanted != null) say(s, "wanted", close.wanted.getType(), close.wanted.getAmount(), close.reward);
            if (close != null && close.region != null) say(s, "specialty", close.region.title());
            if (args.length == 0) say(s, "hint");
            return true;
        }
        if (sub.equals("help")) {
            help(s, args.length > 1);
            return true;
        }
        if (sub.equals("pay")) {
            if (s instanceof Player p) ransom(p, true);
            else say(s, "player_only");
            return true;
        }
        if (!KNOWN.contains(sub)) {
            unknown(s, typed, s.hasPermission("caravan.admin"));
            return true;
        }
        if (!s.hasPermission("caravan.admin")) {
            say(s, "no_permission");
            return true;
        }
        switch (sub) {
            case "spawn" -> {
                // 每打一次多來一支，到上限為止。後面可以指定大小和樣式，順序不拘
                if (!(s instanceof Player p)) { say(s, "player_only"); return true; }
                CampSize size = null;
                Layout.Style style = null;
                boolean road = false;
                String from = null;
                for (int i = 1; i < args.length; i++) {
                    String word = LOOKS.getOrDefault(args[i].toLowerCase(Locale.ROOT), args[i].toLowerCase(Locale.ROOT));
                    Layout.Style like = Layout.Style.of(word);
                    if (like != null) style = like;
                    else if (word.equals("road")) road = true;
                    else if (CampSize.of(word).id().equals(word)) size = CampSize.of(word);
                    else if ((from = place(args[i])) == null) { say(s, "bad_value", looks(null) + "  " + String.join("  ", places())); return true; }
                }
                if (visits.full()) { say(s, "full", wandering()); return true; }
                if (road) {
                    if (!roads.start(p, true, from)) say(s, "only_overworld");
                    return true;
                }
                List<CampSize> want = size != null ? List.of(size) : style != null ? List.of(CampSize.values()) : sizes();
                Location me = p.getLocation();
                // 先試腳邊，放不下或已經有一支了，再往外找
                Site here = roomAround(me, want, style, true);
                for (int far = 24; here == null && far <= 64; far += 20) here = findCamp(me, 6, far, want, style, true);
                if (here == null) { say(s, p.getWorld().getEnvironment() != World.Environment.NORMAL ? "only_overworld" : size == null && style == null ? "no_ground" : "no_ground_size"); return true; }
                try {
                    arrive(here, from);
                } catch (IllegalStateException e) {
                    say(s, "no_ground");
                }
            }
            case "refresh" -> {
                Caravan c = closest(s);
                if (c == null) say(s, "none");
                else if (c.fighting()) say(s, "refresh_fight");
                else {
                    int who = c.house;
                    if (refresh(c)) say(s, "refreshed", "@house." + who);
                    else say(s, "no_ground");
                }
            }
            case "stay" -> {
                if (!(s instanceof Player p)) { say(s, "player_only"); return true; }
                double[] days = LIMITS.get("restock-days");
                Object v = args.length > 1 ? parse(1.0, args[1]) : null;
                if (args.length > 1 && !between(v, days)) { say(s, "bad_value", range(days)); return true; }
                // 先確定放得下才改天數
                Site spot = home.near(p.getLocation()) ? null : roomAround(p.getLocation(), sizes(), null, false);
                if (spot == null && !home.near(p.getLocation())) { say(s, p.getWorld().getEnvironment() == World.Environment.NORMAL ? "home_no_room" : "only_overworld"); return true; }
                if (v != null && !change(s, "restock-days", v, getConfig().get("restock-days"))) return true;
                // 已經住在這裡：只是改天數，貨不動
                if (home.near(p.getLocation())) { say(s, "home_same", number(home.days())); return true; }
                Location here = spot.at;
                home.pack();
                // 住下來的位置旁邊如果有隨機來的，就換成駐點這支
                for (Caravan c; (c = near(here, 64)) != null; ) {
                    roads.gone(c);
                    camps.remove(c);
                    c.settleDemand();
                    c.remove();
                }
                if (!home.settle(here, spot.layout)) { say(s, "home_no_room"); return true; }
                tell(home.here, "home_open", "@house." + home.here.house, here.getBlockX() + ", " + here.getBlockY() + ", " + here.getBlockZ(), number(home.days()));
                say(s, "home_how");
            }
            case "leave" -> {
                boolean every = args.length > 1 && List.of("all", "全部").contains(args[1].toLowerCase(Locale.ROOT));
                Caravan c = closest(s);
                // 還在遠處趕路、看不到的也算
                int far = every || c == null ? roads.dismiss(every, s instanceof Player p ? p : null) : 0;
                if (far > 0) say(s, "road_gone", far);
                if (far > 0 && c == null && !every) return true;
                if (c == null && !home.set()) { if (far == 0) say(s, "none"); return true; }
                // 有好幾支時只請最近的走
                for (Caravan x : every ? new ArrayList<>(camps) : c == null ? List.<Caravan>of() : List.of(c)) {
                    if (x == home.here) {
                        home.clear();
                        say(s, "home_end");
                    }
                    leave(x, "§7", "depart_early");
                    if (s instanceof Player p && !hears(p, x.center) || !(s instanceof Player)) say(s, "depart_early", "@house." + x.house);
                }
                // 駐點的商人逃走時，這支不在清單裡
                if (home.set() && home.here == null && (every || c == null)) {
                    home.clear();
                    say(s, "home_end");
                }
                int left = wandering() + (home.here == null ? 0 : 1);
                if (left > 0) say(s, "still_here", left);
            }
            case "menu" -> {
                if (!(s instanceof Player p)) { say(s, "player_only"); return true; }
                if (args.length > 1) new Menu(this).search(p, String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)));
                else new Menu(this).open(p);
            }
            case "stop" -> roads.stop(s, args);
            case "price" -> {
                Material m = args.length > 1 ? Material.matchMaterial(args[1]) : s instanceof Player p ? p.getInventory().getItemInMainHand().getType() : null;
                if (m == null || m.isAir()) { say(s, "no_item", args.length > 1 ? args[1] : "?"); return true; }
                if (args.length > 2) {
                    // 直接輸入想要的價格，換算回權重：越貴自然越少見
                    boolean never = isOff(args[2]);
                    Object v = never ? (Object) 0 : parse(1.0, args[2]);
                    if (!never && !between(v, PRICE)) { say(s, "bad_value", range(PRICE) + ", off"); return true; }
                    setWeight(s, m, never ? 0 : items.prices.weightFor(((Number) v).doubleValue() / Math.max(0.1, level("price-level", 100))));
                }
                showPrice(s, m);
            }
            case "affix" -> {
                if (!(s instanceof Player p)) { say(s, "player_only"); return true; }
                Affix.Tier tier = items.randomTier();
                if (args.length > 1) {
                    try {
                        tier = Affix.Tier.valueOf(args[1].toUpperCase(Locale.ROOT));
                    } catch (IllegalArgumentException e) {
                        say(s, "bad_tier", "junk fine rare epic legendary mythic");
                        return true;
                    }
                }
                int gear = args.length > 2 ? ItemFactory.gearNames().indexOf(args[2].toLowerCase(Locale.ROOT)) : -1;
                if (args.length > 2 && gear < 0) { say(s, "bad_gear", String.join(" ", new java.util.LinkedHashSet<>(ItemFactory.gearNames()))); return true; }
                ItemFactory.Goods g = gear < 0 ? items.affixed(tier) : items.affixed(tier, gear);
                for (ItemStack left : p.getInventory().addItem(g.item()).values()) p.getWorld().dropItem(p.getLocation(), left);
                cost(s, g);
            }
            case "bag", "pet" -> {
                if (!(s instanceof Player p)) { say(s, "player_only"); return true; }
                ItemFactory.Goods g = sub.equals("bag") ? extras.luckyBag() : extras.pet();
                for (ItemStack left : p.getInventory().addItem(g.item()).values()) p.getWorld().dropItem(p.getLocation(), left);
                say(s, "cost", g.price());
            }
            case "odd" -> {
                if (!(s instanceof Player p)) { say(s, "player_only"); return true; }
                List<String> want = args.length > 1 ? List.of(args[1].toLowerCase(Locale.ROOT)) : oddities.kinds();
                for (String kind : want) {
                    ItemFactory.Goods g = oddities.make(kind);
                    if (g == null) { say(s, "give_list", String.join(" ", things())); continue; }
                    if (want.size() == 1) cost(s, g);
                    for (ItemStack left : p.getInventory().addItem(g.item()).values()) p.getWorld().dropItem(p.getLocation(), left);
                }
            }
            case "cleanup" -> say(s, "cleaned", sweep());
            case "set" -> {
                if (args.length < 2) {
                    say(s, "set_list");
                    for (String k : basics()) s.sendMessage("§f" + k.replace("sell.", "") + " §e" + show(s, getConfig().get(k)) + " §7" + Lang.chat(s, "set." + k.replace("sell.", "")));
                    return true;
                }
                // sell.pets 可以只打 pets
                String path = getConfig().get("sell." + args[1]) != null ? "sell." + args[1] : args[1];
                Object now = getConfig().get(path);
                // 手動寫 off 沒加引號會被讀成 false，這兩個設定其實是文字
                if (CHOICES.containsKey(path) && now instanceof Boolean b) now = b ? CHOICES.get(path).get(2) : "off";
                if (now == null || now instanceof ConfigurationSection) {
                    String guess = nearest(args[1], basics().stream().map(k -> k.replace("sell.", "")).toList());
                    if (guess == null) say(s, "bad_path", args[1]);
                    else say(s, "bad_path_near", args[1], guess);
                }
                else if (args.length < 3) say(s, "setting", args[1], show(s, now));
                else {
                    Object v = parse(now, String.join(" ", List.of(args).subList(2, args.length)));
                    if (path.equals("language")) v = Lang.find(String.valueOf(v));
                    if (path.equals("language") && v == null) say(s, "bad_value", Lang.all());
                    else if (CHOICES.containsKey(path) && !CHOICES.get(path).contains(String.valueOf(v))) say(s, "bad_value", String.join(" ", CHOICES.get(path)));
                    else if (v == null && now instanceof List<?> l && !l.isEmpty() && String.valueOf(l.get(0)).contains("=")) say(s, "file_only", path);
                    else if (LIMITS.containsKey(path) && !between(v, LIMITS.get(path))) say(s, "bad_value", range(LIMITS.get(path)));
                    else if (v == null && now instanceof Boolean) say(s, "bad_value", "on off");
                    // 本來不是負的就不該填負的
                    else if (v == null || v instanceof Number n && n.doubleValue() < 0 && ((Number) now).doubleValue() >= 0) {
                        say(s, "bad_number", String.valueOf(now).replaceAll("[\\[\\] ]", ""));
                    } else if (change(s, path, v, now)) {
                        say(s, "changed", args[1], show(s, v));
                        if (!camps.isEmpty() && (path.startsWith("sell.") || List.of("merchant-count", "price-level", "show-camp", "small-camps", "camp-on-paving", "stay-minutes", "buying", "guests").contains(path))) say(s, "next_time");
                    }
                }
            }
            case "add", "remove" -> {
                if (!(s instanceof Player p)) { say(s, "player_only"); return true; }
                ItemStack hand = p.getInventory().getItemInMainHand();
                if (hand.getType().isAir()) { say(s, "hold"); return true; }
                try {
                    if (sub.equals("remove")) {
                        boolean gone = special.remove(hand);
                        if (gone) load();
                        say(s, gone ? "removed" : "not_added");
                        return true;
                    }
                    Object v = args.length > 1 ? parse(1.0, args[1]) : null;
                    if (v == null) { say(s, "add_how"); return true; }
                    if (!between(v, PRICE)) { say(s, "bad_value", range(PRICE)); return true; }
                    special.add(hand, ((Number) v).doubleValue());
                    load();
                    say(s, "added", v);
                } catch (IOException | RuntimeException e) {
                    say(s, "bad_config", e.getMessage());
                }
            }
            case "weight" -> {
                if (args.length < 2) { say(s, "weight_how"); return true; }
                Material m = Material.matchMaterial(args[1]);
                if (m == null) { say(s, "no_item", args[1]); return true; }
                if (args.length > 2) {
                    Object v = parse(1.0, args[2]);
                    if (!between(v, new double[]{0, 10000})) { say(s, "bad_value", "0 ~ 10000"); return true; }
                    setWeight(s, m, ((Number) v).doubleValue());
                }
                showPrice(s, m);
            }
            case "update" -> updater.all(s, args);
            case "reload" -> {
                try {
                    load();
                    say(s, "reloaded", items.poolSize());
                } catch (RuntimeException e) {
                    say(s, "bad_config", e.getMessage());
                }
            }
            default -> help(s, false);
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String alias, String[] args) {
        boolean admin = s.hasPermission("caravan.admin");
        String sub = SAME.getOrDefault(args[0].toLowerCase(Locale.ROOT), args[0].toLowerCase(Locale.ROOT));
        List<String> all = List.of();
        if (args.length == 1) all = admin ? List.of("where", "pay", "come", "refresh", "stay", "stop", "go", "menu", "give", "price", "add", "set", "update", "reload", "help") : List.of("where", "pay", "help");
        else if (admin && sub.equals("give")) {
            if (args.length == 2) all = things();
            else if (args[1].equalsIgnoreCase("gear")) all = args.length == 3 ? List.of("junk", "fine", "rare", "epic", "legendary", "mythic") : ItemFactory.gearNames();
        } else if (admin && sub.equals("leave") && args.length == 2) {
            all = List.of("all");
        } else if (admin && sub.equals("spawn") && args.length == 2) {
            all = java.util.stream.Stream.concat(java.util.stream.Stream.of("large", "medium", "small", "road"), places().stream()).toList();
        } else if (admin && sub.equals("spawn") && args.length == 3) {
            all = java.util.stream.Stream.concat(Arrays.stream(Layout.Style.values()).map(Layout.Style::id), places().stream()).toList();
        } else if (admin && sub.equals("stop") && args.length == 2) {
            all = List.of("add", "remove");
        } else if (admin && sub.equals("stop") && args.length == 3 && args[1].equalsIgnoreCase("remove")) {
            all = new ArrayList<>(roads.stops());
        } else if (admin && sub.equals("stay") && args.length == 2) {
            all = List.of("1", "3", "7");
        } else if (admin && sub.equals("set")) {
            if (args.length == 2) all = args[1].contains(".") ? getConfig().getKeys(true).stream().filter(k -> !getConfig().isConfigurationSection(k)).toList()
                    : basics().stream().map(k -> k.replace("sell.", "")).toList();
            else if (CHOICES.containsKey(args[1])) all = CHOICES.get(args[1]);
            else if (args[1].equals("language")) all = List.of("zh_tw", "zh_cn", "en_us", "ja_jp");
            else {
                Object now = getConfig().get("sell." + args[1], getConfig().get(args[1]));
                if (now instanceof Boolean) all = List.of("on", "off");
                else if (now != null && !(now instanceof ConfigurationSection)) all = List.of(String.valueOf(now).replaceAll("[\\[\\] ]", ""));
            }
        } else if (admin && (sub.equals("price") || sub.equals("weight")) && args.length == 2 && args[1].length() > 1) {
            all = java.util.Arrays.stream(Material.values()).filter(m -> !m.isLegacy() && m.isItem()).map(m -> m.name().toLowerCase(Locale.ROOT)).toList();
        }
        List<String> out = new ArrayList<>();
        for (String a : all) if (a.startsWith(args[args.length - 1].toLowerCase(Locale.ROOT))) out.add(a);
        return out;
    }
}
