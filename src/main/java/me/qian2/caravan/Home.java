package me.qian2.caravan;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** 長期駐點：商團固定待在一個地方，每過幾天換一批貨。貨架存在 home.yml，重開伺服器還是同一批。 */
final class Home {
    /** 一位商人的貨架。name 是設定檔裡的商人名稱，商隊長為 null。 */
    record Shelf(String name, List<MerchantRecipe> trades, List<String> keys) {}

    private static final int DAY = 1200;

    private final CaravanPlugin plugin;
    private String world;
    private double x, y, z;
    private long left;
    private int wait, house;
    private String theme;
    private Layout layout = Layout.of(CampSize.LARGE);
    /** 只換貨：人和擺設都不變。 */
    private boolean same;
    private boolean beaten;
    private List<Shelf> shelves;
    /** 住在這裡的那支；還沒開張或逃走了就是 null。 */
    Caravan here;

    Home(CaravanPlugin plugin) { this.plugin = plugin; }

    boolean set() { return world != null; }

    double days() { return Math.max(0.1, plugin.level("restock-days", 1000)); }

    long minutesLeft() { return Math.max(1, (left + 59) / 60); }

    /** 駐點在哪；沒設，或世界沒載入就是 null。 */
    Location at() {
        World w = set() ? Bukkit.getWorld(world) : null;
        return w == null ? null : new Location(w, x, y, z);
    }

    boolean near(Location at) { return within(at, 10); }

    boolean within(Location at, double far) {
        return set() && at.getWorld().getName().equals(world) && Math.hypot(at.getX() - x, at.getZ() - z) < far;
    }

    /** 把現在的攤子收起來，不影響設定。 */
    void pack() {
        if (here == null) return;
        plugin.camps.remove(here);
        here.settleDemand();
        here.remove();
        here = null;
    }

    /** 在這裡住下來，馬上開張。放不下就回傳 false。 */
    boolean settle(Location at, Layout fits) {
        layout = fits;
        world = at.getWorld().getName();
        x = at.getX();
        y = at.getY();
        z = at.getZ();
        shelves = null;
        left = 0;
        wait = 0;
        beaten = false;
        if (open(false)) return true;
        clear();
        return false;
    }

    /** 上次開張出了沒料到的錯。 */
    private boolean broken;

    /** 不駐點了，恢復隨機出現。 */
    void clear() {
        world = null;
        shelves = null;
        here = null;
        file().delete();
    }

    /** 立刻換貨；護衛被打倒而空著的駐點也會馬上回來。 */
    boolean restock() {
        pack();
        shelves = null;
        left = 0;
        beaten = false;
        return open(true);
    }

    /** 只換貨，換貨倒數照舊。 */
    boolean refresh() {
        pack();
        shelves = null;
        same = true;
        try {
            return open(false);
        } finally {
            same = false;
        }
    }

    /** 擺到一半失敗：一分鐘後再試。 */
    void lost() {
        here = null;
        wait = 60;
    }

    /** 護衛全滅：商人逃走，下次換貨時才回來。 */
    void fled() {
        here = null;
        shelves = null;
        beaten = true;
        save();
    }

    void everySecond() {
        left = Math.min(left, period());
        if (left > 0) left--;
        Caravan c = here;
        if (c != null) {
            if (c.tick()) {
                // 有人用指令清掉了商人：先收起來，等一下原樣擺回去
                shelves = c.shelves();
                c.remove();
                plugin.camps.remove(c);
                here = null;
                wait = 30;
            } else if (c.peaceful != Caravan.peaceful(c.center.getWorld()) && !c.busy()) {
                // 難度換了：同一批貨原樣擺回去，護衛跟著來或跟著走
                shelves = c.shelves();
                pack();
                wait = 1;
            } else if (left <= 0 && !c.busy()) restock();
            return;
        }
        if (beaten && left > 0) return;
        if (wait > 0) { wait--; return; }
        open(true);
    }

    private long period() { return Math.max(60, Math.round(days() * DAY)); }

    private boolean open(boolean tell) {
        World w = Bukkit.getWorld(world);
        if (w == null) { wait = 60; return false; }
        boolean fresh = left <= 0 || shelves == null || shelves.isEmpty();
        try {
            Caravan c = new Caravan(plugin, new Location(w, x, y, z), layout, fresh && !same ? -1 : house, fresh && !same ? null : theme, fresh ? null : shelves, !same, plugin.rng);
            here = c;
            plugin.camps.add(c);
            house = c.house;
            theme = c.region == null ? null : c.region.id();
        } catch (IllegalStateException e) {
            if (tell) plugin.getLogger().warning("駐點被擋住了，擺不下商團，一分鐘後再試｜The caravan's spot is blocked. Trying again in a minute");
            wait = 60;
            return false;
        } catch (RuntimeException | LinkageError e) {
            // 沒料到的錯：講清楚一次就好，不要每秒洗後台
            if (!broken) plugin.getLogger().log(java.util.logging.Level.WARNING, "駐點開不了張，每分鐘會再試一次，請把這段貼給作者｜The settled caravan could not open. Trying again every minute", e);
            broken = true;
            wait = 60;
            return false;
        }
        broken = false;
        beaten = false;
        if (fresh && !same) {
            plugin.trips++;
            left = period();
            plugin.saveDemand();
            Caravan c = here;
            if (tell) c.whenReady(() -> plugin.tell(c, "restocked", "@house." + house));
        }
        // 貨進好了才知道架上有什麼。新的一批先記下位置，免得中途關服
        if (fresh && !here.ready()) save();
        here.whenReady(this::save);
        return true;
    }

    // ==================== 存檔 ====================

    private File file() { return new File(plugin.getDataFolder(), "home.yml"); }

    /** 存不起來的商品，每種只提醒一次。 */
    private final java.util.Set<String> lost = new java.util.HashSet<>();

    void save() {
        if (!set()) return;
        if (here != null) shelves = here.shelves();
        YamlConfiguration y = new YamlConfiguration();
        y.set("world", world);
        y.set("x", x);
        y.set("y", this.y);
        y.set("z", z);
        y.set("seconds-left", left);
        y.set("house", house);
        y.set("theme", theme);
        y.set("size", layout.size.id());
        y.set("style", layout.style == null ? null : layout.style.id());
        y.set("seed", layout.seed);
        y.set("beaten", beaten);
        for (int i = 0; shelves != null && i < shelves.size(); i++) {
            Shelf s = shelves.get(i);
            if (s.name != null) y.set("shelves.s" + i + ".name", s.name);
            List<String> lines = new ArrayList<>();
            for (int j = 0; j < s.trades.size(); j++) {
                MerchantRecipe r = s.trades.get(j);
                StringBuilder b = new StringBuilder(s.keys.get(j)).append(' ').append(r.getUses()).append(' ').append(r.getMaxUses());
                List<ItemStack> all = new ArrayList<>(List.of(r.getResult()));
                all.addAll(r.getIngredients());
                boolean whole = true;
                for (ItemStack in : all) {
                    String one = Server.IT.pack(in);
                    if (one == null) whole = false;
                    else b.append(' ').append(one);
                }
                if (!whole) {
                    // 現在照賣，只是重開伺服器後不會在架上
                    if (lost.add(s.keys.get(j))) plugin.getLogger().warning("有一件商品存不起來，重開後不會在架上｜One item could not be saved and will be gone after a restart: " + s.keys.get(j));
                    continue;
                }
                lines.add(b.toString());
            }
            y.set("shelves.s" + i + ".trades", lines);
        }
        try {
            y.save(file());
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save home.yml: " + e.getMessage());
        }
    }

    void load() {
        if (!file().exists()) return;
        YamlConfiguration y = new YamlConfiguration();
        try {
            y.load(file());
        } catch (IOException | org.bukkit.configuration.InvalidConfigurationException e) {
            plugin.getLogger().warning("Could not read home.yml: " + e.getMessage());
            return;
        }
        world = y.getString("world");
        x = y.getDouble("x", 0);
        this.y = y.getDouble("y", 64);
        z = y.getDouble("z", 0);
        left = y.getLong("seconds-left", 0);
        house = y.getInt("house", 0);
        theme = y.getString("theme");
        // 2.27 以前沒有種子，改成混搭
        boolean old = !y.isSet("seed");
        layout = new Layout(CampSize.of(y.getString("size")), old ? null : Layout.Style.of(y.getString("style")), old ? Math.round(x) * 31L + Math.round(z) : y.getLong("seed", 0));
        beaten = y.getBoolean("beaten", false);
        // 等世界都載好再開張
        wait = 3;
        ConfigurationSection all = y.getConfigurationSection("shelves");
        if (all == null) return;
        shelves = new ArrayList<>();
        for (int i = 0; all.contains("s" + i); i++) {
            List<MerchantRecipe> trades = new ArrayList<>();
            List<String> keys = new ArrayList<>();
            for (String line : all.getStringList("s" + i + ".trades")) {
                try {
                    String[] p = line.split(" ");
                    MerchantRecipe r = new MerchantRecipe(Server.unpack(p[3]), Integer.parseInt(p[1]), Integer.parseInt(p[2]), false, 0, 0f);
                    for (int j = 4; j < p.length; j++) r.addIngredient(Server.unpack(p[j]));
                    trades.add(r);
                    keys.add(p[0]);
                } catch (RuntimeException e) {
                    plugin.getLogger().warning("One saved trade could not be read: " + e.getMessage());
                }
            }
            shelves.add(new Shelf(all.getString("s" + i + ".name"), trades, keys));
        }
    }
}
