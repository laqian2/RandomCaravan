package me.qian2.caravan;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.EntitySnapshot;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Pillager;
import org.bukkit.entity.Player;
import org.bukkit.entity.Raider;
import org.bukkit.entity.TraderLlama;
import org.bukkit.entity.Vindicator;
import org.bukkit.entity.WanderingTrader;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.inventory.meta.SpawnEggMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/** 一趟商團：生成、交易、反擊、離開。實體都設為不存檔，關服或當機後不會殘留。 */
final class Caravan {
    enum Role { MERCHANT, PACK, MELEE, ARCHER, CAPTAIN, SHOW }

    private static final int MEMORY_SECONDS = 10;

    /** 商會編號，對應 lang 的 house.*。 */
    final int house;
    final Location center;
    final CampSize size;
    final Layout layout;
    /** 和平難度，沒有護衛。 */
    final boolean peaceful;
    long secondsLeft;
    Affix.Tier bestAffix;
    boolean dragonEgg, hasPet;
    Extras.Region region;
    /** 復仇隊的等級，0 是平常的護衛。 */
    int revenge;
    /** 這批貨高價收購的東西；沒有就是 null。 */
    ItemStack wanted;
    int reward;

    private final CaravanPlugin plugin;
    /** 正在趕路的隊形；紮營的就是 null。 */
    final March road;
    /** 上次的貨架；沒有就是 null。 */
    private List<Home.Shelf> saved;
    /** 駐點重開時沿用上次的主題，null 代表隨機。 */
    private String theme;
    /** 每位商人的名稱與商品種類，順序和 merchants 相同。 */
    private final List<Home.Shelf> shelves = new ArrayList<>();
    private final World world;
    private final Map<UUID, Role> roles = new HashMap<>();
    private final Map<UUID, Location> posts = new HashMap<>();
    private final Camp camp = new Camp();
    /** 牽在商人身邊的動物，就是貨架上那隻。賣掉就不見。 */
    record Pet(Mob mob, int merchant, int trade) {}

    private final List<Pet> pets = new ArrayList<>();
    /** 營地裡的走動；關掉就是 null，大家站在原地。 */
    private CampLife life;
    private final List<WanderingTrader> merchants = new ArrayList<>();
    private final List<TraderLlama> llamas = new ArrayList<>();
    private final List<Mob> guards = new ArrayList<>();
    /** 這趟有沒有帶護衛。 */
    private boolean armed;
    private final List<ItemFactory.Goods> offered = new ArrayList<>();
    private final Set<String> goodsKeys = new HashSet<>();
    private final Set<String> soldKeys = new HashSet<>();
    /** 這批已經有人在賣的東西，其他商人就不重複賣。 */
    private final Set<String> used = new HashSet<>();
    private final Set<Long> chunks = new HashSet<>();
    /** 仇恨名單 → 已脫離範圍幾秒 */
    private final Map<UUID, Integer> hostile = new HashMap<>();
    private Watch watch;
    private final Map<UUID, Long> lastHit = new HashMap<>();
    /** 這趟動過手的人，之後不能再交易 */
    private final Set<UUID> banned = new HashSet<>();

    /** 長期駐點用：不會因為時間到而離開。house 小於 0 表示隨機；saved 是上次的貨架，沒有就重新進貨。 */
    Caravan(CaravanPlugin plugin, Location center, Layout layout, int house, String theme, List<Home.Shelf> saved, boolean trip, Random rng) {
        this(plugin, center, layout, Long.MAX_VALUE / 2, house, theme, saved, trip, rng);
    }

    Caravan(CaravanPlugin plugin, Location center, Layout layout, int minutes, String from, Random rng) {
        this(plugin, center, layout, minutes * 60L, -1, from, null, true, rng);
    }

    /** 同一隊人、同一個地方，貨全部換新。停留時間和動過手的人照舊。 */
    Caravan(CaravanPlugin plugin, Caravan old, Random rng) {
        this(plugin, old.center, old.layout, old.secondsLeft, old.house, old.region == null ? null : old.region.id(), null, false, rng);
        banned.addAll(old.banned);
    }

    /** trip 為 false 是換貨，不算新的一趟，通緝不會少算。 */
    private Caravan(CaravanPlugin plugin, Location center, Layout layout, long seconds, int house, String theme, List<Home.Shelf> saved, boolean trip, Random rng) {
        this(plugin, null, center, layout, seconds, house, theme, saved, trip, rng);
    }

    /** 在路上走的那種：沒有營地，跟著 road 走，不強制載入區塊。要不要收起來由 Roads 決定。 */
    Caravan(CaravanPlugin plugin, March road, Layout layout, int house, String theme, List<Home.Shelf> saved, boolean trip, Random rng) {
        this(plugin, road, road.gate(), layout, Long.MAX_VALUE / 2, house, theme, saved, trip, rng);
    }

    private Caravan(CaravanPlugin plugin, March road, Location center, Layout layout, long seconds, int house, String theme, List<Home.Shelf> saved, boolean trip, Random rng) {
        this.road = road;
        this.theme = theme;
        this.plugin = plugin;
        this.saved = saved;
        this.center = center;
        this.world = center.getWorld();
        // 駐點重開時只存了種子，到這裡才看地形
        this.layout = road != null || layout.planned ? layout : Planner.here(plugin, center, layout);
        this.size = layout.size;
        this.peaceful = peaceful(world);
        this.secondsLeft = seconds;
        this.house = house < 0 ? rng.nextInt(8) : house;
        try {
            // 沒地方站的話現在就要講，不能等到一半
            spot(0, 0);
            plan(rng, trip);
            while (atOnce && !ready()) next();
        } catch (RuntimeException | LinkageError e) {
            todo.clear();
            remove();
            throw e;
        }
    }

    // ==================== 分批到場 ====================

    /** 一次做完，只有模擬測試會打開。 */
    static boolean atOnce = Boolean.getBoolean("caravan.at-once");
    /** 一刻最多花多久在準備上（奈秒）。做完一件還有時間才做下一件。 */
    private static final long SLICE = 4_000_000;

    /** 還沒做的事。進貨和擺營地很花時間，分散在好幾刻做，伺服器才不會頓一下。 */
    private final java.util.ArrayDeque<Step> todo = new java.util.ArrayDeque<>();
    /** 一小步。回傳 true 表示還沒做完，再來一次。 */
    private interface Step { boolean run(); }

    private static Step once(Runnable r) {
        return () -> {
            r.run();
            return false;
        };
    }

    private boolean working;
    /** 全部到齊後要做的，例如通知玩家。 */
    private final List<Runnable> after = new ArrayList<>();
    /** 這批貨做過藏寶圖了沒。同時有兩支在進貨時要各記各的。 */
    private boolean mapMade;

    /** 貨進好、人也到齊了。 */
    boolean ready() { return todo.isEmpty() && !working && !asleep; }

    /** 到齊後才做；已經到齊就馬上做。中途被收掉就不會做。 */
    void whenReady(Runnable r) {
        if (ready()) r.run();
        else after.add(r);
    }

    private void next() {
        Step job = todo.poll();
        working = true;
        plugin.oddities.mapMade = mapMade;
        plugin.oddities.mapFrom = center;
        try {
            if (job.run()) todo.addFirst(job);
        } finally {
            working = false;
            mapMade = plugin.oddities.mapMade;
            plugin.oddities.mapFrom = null;
        }
        if (!ready()) return;
        List<Runnable> last = new ArrayList<>(after);
        after.clear();
        last.forEach(Runnable::run);
    }

    private void prepare() {
        long until = System.nanoTime() + SLICE;
        try {
            do next(); while (!ready() && System.nanoTime() < until);
        } catch (RuntimeException | LinkageError e) {
            todo.clear();
            after.clear();
            plugin.failed(this, e);
        }
    }

    /** 和平難度生不出護衛，硬生會出錯。 */
    static boolean peaceful(World w) { return w.getDifficulty() == org.bukkit.Difficulty.PEACEFUL; }

    /** 設定的數量，小一點的營地有自己的上限，寫在 camp.medium 和 camp.small。 */
    private int fit(int want, String what, int fallback) {
        return size == CampSize.LARGE ? want : Math.min(want, Math.max(0, plugin.getConfig().getInt("camp." + size.id() + "." + what, fallback)));
    }

    /** 每兩隻羊駝共用一根樁，用真的拴繩綁著。關掉營地擺設就不綁，在原地附近走。 */
    private List<double[]> posts() {
        List<double[]> out = new ArrayList<>();
        boolean show = plugin.getConfig().getBoolean("show-camp", true);
        for (int i = 0; i < llamas.size(); i++) {
            double[] at = layout.post(i);
            out.add(at);
            if (!show) continue;
            if (i % 2 == 0) camp.post(spot(at));
            llamas.get(i).setLeashHolder(camp.lastPost());
        }
        return out;
    }

    /** 真的會擺出來的東西。 */
    List<Layout.Prop> props() { return plugin.getConfig().getBoolean("show-camp", true) ? layout.props : List.of(); }

    /** 擺設的錨點：放在底下最高的那格，低的那側由腳和布補到地上。 */
    private Location seat(Layout.Prop p) {
        Location at = spot(p.x(), p.z());
        double hi = at.getY();
        for (int x = (int) Math.floor(p.x()) - 3; x <= p.x() + 3; x++) for (int z = (int) Math.floor(p.z()) - 3; z <= p.z() + 3; z++) {
            Location g = p.covers(x, z) ? CaravanPlugin.surface(world, center.getX() + x, center.getZ() + z, at.getY()) : null;
            if (g != null && g.getY() - at.getY() <= 1.01) hi = Math.max(hi, g.getY());
        }
        // 錨點在格子中央，擺設可能放在兩格之間
        at.setX(center.getX() + p.x());
        at.setZ(center.getZ() + p.z());
        at.setY(hi);
        return at;
    }

    private Location spot(double[] at) { return spot(at[0], at[1]); }

    private <T extends Mob> T place(Class<T> type, double[] at, Role role) { return place(type, at[0], at[1], role); }

    // ==================== 生成 ====================

    /** 貨架備好、還沒站上去的商人。 */
    private record Stand(double[] at, java.util.function.Consumer<WanderingTrader> look, List<MerchantRecipe> trades) {}

    /** 排好要做的事：先一位一位進貨，全部備妥才讓人和帳篷出現，順序跟貨架一樣。 */
    private void plan(Random rng, boolean trip) {
        ConfigurationSection c = plugin.getConfig();
        region = plugin.sells("specialties") ? plugin.extras.region(theme, rng) : null;
        if (saved == null && c.getBoolean("buying", true)) chooseWanted(c, rng);
        if (!orders.isEmpty()) {
            wanted = orders.get(0).item();
            reward = orders.get(0).pays();
        }
        // 客座商人排在最後面，先分出來
        List<Home.Shelf> guests = this.saved == null ? List.of() : this.saved.stream().filter(s -> guest(s.name())).toList();
        List<Home.Shelf> saved = this.saved == null ? null : this.saved.stream().filter(s -> !guest(s.name())).toList();
        boolean buyerCame = saved != null && !saved.isEmpty() && BUYER.equals(saved.get(saved.size() - 1).name());
        stalls = saved != null ? saved.size() - (buyerCame ? 1 : 0) : Math.max(1, fit(clamp(c.getInt("merchant-count", 4), 1, 5), "merchants", 2));
        int n = stalls;
        boolean decorate = road == null && c.getBoolean("show-camp", true);
        List<String> types = new ArrayList<>();
        ConfigurationSection all = c.getConfigurationSection("merchants.types");
        if (all != null) types.addAll(all.getKeys(false));
        java.util.Collections.shuffle(types, rng);
        // 寫了 comes 的商人照自己的機率來，例如裝備商；其他人平分剩下的位子
        for (String t : new ArrayList<>(types)) {
            double comes = all.getDouble(t + ".comes", -1);
            if (comes < 0) continue;
            types.remove(t);
            if (rng.nextDouble() * 100 < comes) types.add(0, t);
        }
        List<Stand> stands = new ArrayList<>();
        for (int i = 0, next = 0; i < n; i++) {
            int me = i;
            boolean leader = i == n / 2;
            ConfigurationSection type = leader || types.isEmpty() ? null : all.getConfigurationSection(types.get(next++ % types.size()));
            String title = leader ? null : saved != null ? saved.get(i).name() : type == null ? null : type.getString("name");
            int[] from = {0};
            List<MerchantRecipe> trades = new ArrayList<>();
            todo.add(once(() -> from[0] = offered.size()));
            if (saved != null) todo.add(once(() -> trades.addAll(restore(saved.get(me)))));
            else stock(todo, trades, rng, leader, type, c.getInt("reroll.price", 10));
            todo.add(once(() -> {
                int before = from[0];
                shelves.add(new Home.Shelf(title, List.of(), offered.subList(before, offered.size()).stream().map(ItemFactory.Goods::key).toList()));
                stands.add(new Stand(layout.merchant(me, n), t -> {
                    if (leader) label(t, "leader", "house." + house);
                    else name(t, title);
                }, trades));
            }));
        }
        if (buyerCame || saved == null && !orders.isEmpty()) todo.add(once(() -> {
            // 收購員站在貨車旁邊，買到的直接上車
            int before = offered.size();
            List<MerchantRecipe> trades = buyerCame ? restore(saved.get(saved.size() - 1)) : orderBook(c);
            shelves.add(new Home.Shelf(BUYER, List.of(), offered.subList(before, offered.size()).stream().map(ItemFactory.Goods::key).toList()));
            stands.add(new Stand(layout.buyer(n), t -> name(t, BUYER), trades));
        }));
        todo.add(once(() -> invite(guests, stands)));
        List<Runnable> show = new ArrayList<>();
        if (decorate) {
            show.add(() -> camp.fireside(spot(0, 1)));
            List<String> cloth = region == null || region.tents().isEmpty() ? c.getStringList("camp.tent-cloth") : region.tents();
            String[] cloths = cloth.isEmpty() ? new String[]{"brown_terracotta"} : cloth.toArray(new String[0]);
            int k = 0;
            for (Layout.Prop p : props()) {
                String color = cloths[Math.floorMod(k++ * 3 + (int) layout.seed, cloths.length)];
                show.add(() -> camp.put(p.kind(), turned(seat(p), p.yaw()), color, new Random(layout.seed + p.hashCode())));
            }
        }
        show.add(() -> {
            for (Stand x : stands) {
                WanderingTrader t = place(WanderingTrader.class, x.at, Role.MERCHANT);
                t.setAI(false);
                t.setDespawnDelay(0);
                x.look.accept(t);
                t.setCustomNameVisible(true);
                t.setRecipes(x.trades);
                merchants.add(t);
            }
        });
        show.add(() -> animals(c, rng));
        show.add(() -> guards(c));
        // 收購員和客座商人不會帶動物
        for (int i = 0; i < n; i++) {
            int me = i;
            show.add(() -> showAnimals(me));
        }
        show.add(() -> {
            if (this.saved == null && trip) plugin.grudges.visit(center);
            if (road != null) road.line(this, stalls, merchants, llamas, guards, pets, camp);
            else if (plugin.getConfig().getBoolean("lively", true)) life = new CampLife(plugin, this, center, merchants, llamas, posts(), guards, pets, this::role);
            countTrades();
        });
        // 路上的隊伍要排好才能讓人看到，所以同一刻全部出現
        if (road != null) todo.add(once(() -> show.forEach(Runnable::run)));
        else for (Runnable x : show) todo.add(once(x));
    }

    private void animals(ConfigurationSection c, Random rng) {
        TraderLlama.Color[] colors = TraderLlama.Color.values();
        int animals = fit(clamp(c.getInt("merchants.llamas", 2), 0, 4), "llamas", 1);
        for (int i = 0; i < animals; i++) {
            TraderLlama l = place(TraderLlama.class, layout.llama(i), Role.PACK);
            l.setAI(false);
            l.setAdult();
            l.setColor(colors[rng.nextInt(colors.length)]);
            l.setCarryingChest(true);
            llamas.add(l);
        }
    }

    private void guards(ConfigurationSection c) {
        int melee = fit(clamp(c.getInt("guards.melee", 3), 0, 12), "melee", 0), archers = fit(clamp(c.getInt("guards.archers", 2), 0, 12), "archers", 1);
        double strength = plugin.level("guard-strength", 10), health = c.getDouble("guards.health", 90) * strength;
        if (strength <= 0 || peaceful) return;
        // 有人搶過商團而且還沒算帳：這趟帶更多、更硬的人來
        revenge = plugin.grudges.worst(center);
        if (revenge > 0) {
            health *= 1 + c.getDouble("raid.revenge-health", 0.4) * revenge;
            melee = clamp(melee + revenge, 0, 12);
            archers = clamp(archers + revenge / 2, 0, 12);
        }
        if (c.getBoolean("guards.captain", true)) {
            Mob boss = place(Vindicator.class, layout.captain, Role.CAPTAIN);
            guard(boss, revenge > 0 ? "avenger" : "captain", health * c.getDouble("guards.captain-health", 2), Material.NETHERITE_AXE);
            if (revenge > 0) {
                attr(boss, "scale", 1.2 + 0.1 * revenge);
                plugin.bars.add(boss, Lang.text("avenger"), org.bukkit.boss.BarColor.RED);
            }
        }
        for (int i = 0; i < melee; i++) {
            // 站在兩側，不擋客人
            guard(place(Vindicator.class, layout.guard(i, melee + archers), Role.MELEE), "guard", health, Material.IRON_AXE);
        }
        for (int i = 0; i < archers; i++) {
            guard(place(Pillager.class, layout.guard(melee + i, melee + archers), Role.ARCHER), "archer", health, Material.CROSSBOW);
        }
    }

    /** 一般商人有幾位，不含收購員和客座商人。 */
    private int stalls;
    private static final String GUEST = "GUEST";

    private static boolean guest(String shelf) { return shelf != null && shelf.startsWith("guest:"); }

    /** 其他插件的商人，例如釣魚插件的魚販。貨架名稱存成「guest:代號:名字」，駐點重開時才認得回來。 */
    private void invite(List<Home.Shelf> before, List<Stand> stands) {
        if (!plugin.getConfig().getBoolean("guests", true)) return;
        List<Home.Shelf> come = new ArrayList<>(before);
        if (saved == null) {
            me.qian2.caravan.api.CaravanStockEvent e = new me.qian2.caravan.api.CaravanStockEvent(center, region == null ? null : region.id());
            Bukkit.getPluginManager().callEvent(e);
            for (var s : e.getStalls()) come.add(new Home.Shelf("guest:" + s.id() + ":" + s.name(), s.trades(), java.util.Collections.nCopies(s.trades().size(), GUEST)));
        }
        for (int i = 0; i < come.size() && i < size.guests; i++) {
            Home.Shelf s = come.get(i);
            String[] p = s.name().split(":", 3);
            stands.add(new Stand(layout.guest(i, stalls), t -> {
                t.addScoreboardTag(me.qian2.caravan.api.CaravanStockEvent.TAG + p[1]);
                t.setCustomName(p[2]);
            }, s.trades()));
            for (MerchantRecipe r : s.trades()) offered.add(new ItemFactory.Goods(r.getResult(), 0, null, 1, GUEST, null));
            shelves.add(new Home.Shelf(s.name(), List.of(), s.keys()));
        }
    }

    private static Location turned(Location at, double yaw) {
        Location l = at.clone();
        l.setYaw((float) yaw);
        return l;
    }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }

    /** 營地裡某個位置的地面，並在停留期間保持該區塊載入（票據不會寫進存檔）。 */
    private Location spot(double dx, double dz) {
        if (road != null) return center.clone();
        Location at = CaravanPlugin.surface(world, center.getX() + dx, center.getZ() + dz, center.getY());
        // 剛好有樹就往旁邊讓一點
        for (int r = 1; at == null && r <= 2; r++) for (int i = 0; at == null && i < 8; i++)
            at = CaravanPlugin.surface(world, center.getX() + dx + Math.round(Math.cos(i * Math.PI / 4)) * r, center.getZ() + dz + Math.round(Math.sin(i * Math.PI / 4)) * r, center.getY());
        if (at == null) at = CaravanPlugin.surface(world, center.getX(), center.getZ(), center.getY());
        if (at == null) throw new IllegalStateException("no_ground");
        int cx = at.getBlockX() >> 4, cz = at.getBlockZ() >> 4;
        if (chunks.add(((long) cx << 32) | (cz & 0xffffffffL))) world.addPluginChunkTicket(cx, cz, plugin);
        return at;
    }

    /** 設定檔裡的商人名稱：lang:代號 或直接寫文字。 */
    private static void name(Mob e, String name) {
        if (name == null) label(e, "merchant.0", null);
        else if (name.startsWith("lang:")) label(e, name.substring(5), null);
        else e.setCustomName(name);
    }

    private <T extends Mob> T place(Class<T> type, double dx, double dz, Role role) {
        Location at = spot(dx, dz);
        plugin.spawning = true;
        T e;
        try {
            e = world.spawn(at, type);
        } finally {
            plugin.spawning = false;
        }
        roles.put(e.getUniqueId(), role);
        posts.put(e.getUniqueId(), at);
        e.setPersistent(false);
        e.addScoreboardTag(Camp.TAG);
        e.setRemoveWhenFarAway(false);
        e.setCanPickupItems(false);
        return e;
    }

    private void guard(Mob g, String title, double health, Material weapon) {
        ConfigurationSection c = plugin.getConfig();
        guards.add(g);
        label(g, title, null);
        g.setCustomNameVisible(true);
        attr(g, "max_health", Math.min(1024, health));
        armed = true;
        AttributeInstance max = g.getAttribute(attribute("max_health"));
        g.setHealth(max == null ? 20 : max.getValue());
        attr(g, "armor", c.getDouble("guards.armor", 10));
        attr(g, "armor_toughness", c.getDouble("guards.toughness", 4));
        attr(g, "knockback_resistance", 0.6);
        attr(g, "follow_range", c.getDouble("guards.leash", 64));
        if (!(g instanceof Pillager)) attr(g, "movement_speed", c.getDouble("guards.speed", 0.42));
        if (g instanceof Raider r) {
            r.setCanJoinRaid(false);
            r.setPatrolLeader(false);
        }
        g.getEquipment().setItemInMainHand(new ItemStack(weapon, 1));
        g.getEquipment().setItemInMainHandDropChance(0f);
        g.setAware(false);
    }

    /** 名牌：有資源包會依玩家語言顯示，沒有就用預設語言。 */
    private static void label(Mob e, String key, String arg) {
        Server.IT.label(e, key, arg);
    }

    private static Attribute attribute(String key) {
        return Registry.ATTRIBUTE.get(NamespacedKey.minecraft(key));
    }

    private static void attr(LivingEntity e, String key, double value) {
        Attribute a = attribute(key);
        AttributeInstance i = a == null ? null : e.getAttribute(a);
        if (i != null) i.setBaseValue(value);
    }

    /** 進貨要做的事，一件商品一步，排進 to。type 為 null 代表商隊長：賣特產、福袋、紀念品、寵物和龍蛋。 */
    private void stock(java.util.Collection<Step> to, List<MerchantRecipe> recipes, Random rng, boolean leader, ConfigurationSection type, int reroll) {
        ConfigurationSection c = plugin.getConfig();
        if (leader) {
            for (int i = 0; region != null && i < c.getInt("themes.leader", 6); i++) to.add(once(() -> offer(recipes, () -> plugin.extras.specialty(region, used, null))));
            if (region != null && plugin.sells("odd-items")) for (String kind : region.also()) to.add(once(() -> {
                for (SpecialItems.Entry e : plugin.special.pickSeveral(kind, 1)) offer(recipes, () -> plugin.special.build(e));
            }));
        }
        int[] range = leader ? plugin.intRange("merchants.leader-goods", 3, 6) : plugin.intRange("merchants.goods", 9, 14);
        int[] count = {range[0] + rng.nextInt(Math.max(1, range[1] - range[0] + 1))};
        String theme = type == null ? null : type.getString("goods");
        double loyal = c.getDouble("merchants.theme-share", 85);
        if (!leader && region != null) {
            // 特產算在一般商品裡，貨架不會變長
            int[] local = plugin.intRange("themes.per-merchant", 4, 6);
            int n = Math.min(count[0], local[0] + rng.nextInt(Math.max(1, local[1] - local[0] + 1)));
            for (int i = 0; i < n; i++) to.add(once(() -> { if (offer(recipes, () -> plugin.extras.specialty(region, used, theme))) count[0]--; }));
        }
        to.add(() -> {
            if (count[0]-- <= 0) return false;
            offer(recipes, () -> plugin.items.random(used, rng.nextDouble() * 100 < loyal ? theme : null));
            return count[0] > 0;
        });
        if (plugin.sells("affix-gear") && type != null) {
            // pieces 是專門賣裝備的；gear: true 的偶爾帶一件
            int[] pieces = {0, 0};
            if (type.contains("pieces")) {
                List<Double> p = type.getDoubleList("pieces");
                pieces[0] = p.isEmpty() ? type.getInt("pieces", 0) : p.get(0).intValue() + rng.nextInt(Math.max(1, p.get(p.size() - 1).intValue() - p.get(0).intValue() + 1));
            } else if (type.getBoolean("gear", false) && rng.nextDouble() * 100 < c.getDouble("affix.chance", 25)) pieces[0] = 1;
            // 撞到收購員正在收的東西就重抽
            pieces[1] = pieces[0] * 4;
            to.add(() -> {
                if (pieces[0] <= 0 || pieces[1]-- <= 0) return false;
                Affix.Tier tier = plugin.items.randomTier();
                if (!offer(recipes, () -> plugin.items.affixed(tier))) return true;
                pieces[0]--;
                if (bestAffix == null || tier.ordinal() > bestAffix.ordinal()) bestAffix = tier;
                return true;
            });
        }
        // 招牌商品，例如建築師固定賣 2 種頭顱組合包和 4 種單顆：「類別 數量」
        for (String known : type == null || !plugin.sells("odd-items") ? List.<String>of() : type.getStringList("specialty")) {
            String[] k = known.trim().split("\\s+");
            if (k[0].startsWith("head") && !plugin.sells("heads")) continue;
            List<SpecialItems.Entry> picked = new ArrayList<>();
            to.add(once(() -> picked.addAll(plugin.special.pickSeveral(k[0], k.length > 1 ? Integer.parseInt(k[1]) : 3))));
            to.add(() -> {
                if (picked.isEmpty()) return false;
                SpecialItems.Entry e = picked.remove(0);
                offer(recipes, () -> plugin.special.build(e));
                return !picked.isEmpty();
            });
        }
        Set<String> kinds = new HashSet<>();
        int odd = c.getInt("oddities.per-merchant", 3);
        int[] done = {0, 0};
        to.add(() -> {
            if (done[0]++ >= odd * 3 || done[1] >= odd) return false;
            if (offer(recipes, () -> plugin.oddities.random(kinds, type == null ? null : type.getName(), type == null ? List.of() : type.getStringList("oddities")))) done[1]++;
            return true;
        });
        if (leader) {
            if (plugin.sells("pets") && rng.nextDouble() * 100 < c.getDouble("pets.chance", 50)) to.add(once(() -> hasPet = offer(recipes, () -> plugin.extras.pet())));
            if (plugin.sells("souvenirs")) to.add(once(() -> offer(recipes, () -> plugin.oddities.souvenir(house, plugin.trips + 1))));
            int bags = plugin.sells("lucky-bags") ? c.getInt("lucky-bag.count", 3) : 0;
            for (int i = 0; i < bags; i++) to.add(once(() -> offer(recipes, () -> plugin.extras.luckyBag())));
            if (plugin.sells("dragon-egg") && rng.nextDouble() * 100 < c.getDouble("barter.dragon-egg-chance", 3)) to.add(once(() -> dragonEgg = offer(recipes, () -> plugin.items.treasure(Material.DRAGON_EGG))));
        }
        // 貴到這個程度就不再換了
        if (plugin.sells("reroll") && reroll > 0 && reroll <= c.getInt("reroll.max", 200)) to.add(once(() -> recipes.add(reroll(reroll))));
    }

    private List<MerchantRecipe> restore(Home.Shelf s) {
        for (int i = 0; i < s.trades().size(); i++) {
            if (s.keys().get(i).equals(WANTED) || s.keys().get(i).equals(BUY)) buying.add(s.trades().get(i).getIngredients().get(0).getType());
            if (s.keys().get(i).equals(WANTED)) {
                wanted = s.trades().get(i).getIngredients().get(0);
                reward = s.trades().get(i).getResult().getAmount();
            } else if (!s.keys().get(i).equals(REROLL) && !s.keys().get(i).equals(BUY)) goodsKeys.add(s.keys().get(i));
            offered.add(new ItemFactory.Goods(s.trades().get(i).getResult(), 0, null, 1, s.keys().get(i), null));
        }
        return s.trades();
    }

    /** 目前貨架的樣子，包含已經賣掉幾個。貨還沒進好就是上次存的那份，新的一批是 null。 */
    List<Home.Shelf> shelves() {
        if (!ready()) return saved;
        List<Home.Shelf> out = new ArrayList<>();
        for (int i = 0; i < merchants.size(); i++) out.add(new Home.Shelf(shelves.get(i).name(), merchants.get(i).getRecipes(), shelves.get(i).keys()));
        return out;
    }

    /** 有人正在交易或打架，先別換貨。 */
    boolean fighting() { return !hostile.isEmpty(); }

    boolean trading() { return merchants.stream().anyMatch(WanderingTrader::isTrading); }

    /** 收起來再出現時要接著算的事：動過手的人、正在特價的貨、開張多久。 */
    void resume(Caravan old, boolean same) {
        banned.addAll(old.banned);
        // 換過貨的，特價和開張時間重算
        if (!same) return;
        sales.putAll(old.sales);
        open = old.open;
    }

    /** 有人被指令清掉了，不是區塊卸載。 */
    boolean killed() {
        for (List<? extends Mob> all : List.of(merchants, llamas)) for (Mob m : all) {
            Location at = m.getLocation();
            if (!m.isValid() && world.isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4)) return true;
        }
        return false;
    }

    /** 是不是商隊長。 */
    boolean isLeader(UUID id) { return roles.get(id) == Role.MERCHANT && shelfName(id) == null; }

    boolean busy() { return !hostile.isEmpty() || merchants.stream().anyMatch(WanderingTrader::isTrading); }

    private static final String WANTED = "WANTED", BUY = "BUY", REROLL = "REROLL", BUYER = "lang:buyer";
    /** 收購員這批在收的東西，其他商人就不賣，免得左手買右手賣。 */
    private final Set<Material> buying = new HashSet<>();

    // ==================== 換一批貨 ====================

    /** 每位商人最底下那格：買了就當場換掉整架商品，下次更貴。price 是綠寶石。 */
    private MerchantRecipe reroll(int price) {
        ItemStack ticket = Oddities.give("paper", Lang.style(Lang.tr("reroll"), "yellow"), null, List.of(Lang.gray("reroll.lore"), Lang.gray("reroll.lore2")), "max_stack_size=1", "enchantment_glint_override=true");
        MerchantRecipe r = new MerchantRecipe(ticket, 0, 1, false, 0, 0f);
        int[] one = PriceModel.single(price);
        r.addIngredient(new ItemStack(one[0] == 1 ? Material.EMERALD_BLOCK : Material.EMERALD, one[1]));
        offered.add(new ItemFactory.Goods(ticket, price, null, 1, REROLL, null));
        return r;
    }

    private static int cost(MerchantRecipe r) {
        int sum = 0;
        for (ItemStack i : r.getIngredients()) sum += i.getAmount() * (i.getType() == Material.EMERALD_BLOCK ? 9 : 1);
        return sum;
    }

    /** 有沒有人剛買了換貨。 */
    private void checkRerolls() {
        for (int i = 0; i < merchants.size(); i++) {
            int at = shelves.get(i).keys().lastIndexOf(REROLL);
            if (at < 0) continue;
            List<MerchantRecipe> now = merchants.get(i).getRecipes();
            if (at < now.size() && now.get(at).getUses() > 0) restock(i, now, now.get(at));
        }
    }

    private void restock(int i, List<MerchantRecipe> old, MerchantRecipe ticket) {
        WanderingTrader t = merchants.get(i);
        countTrades();
        Player buyer = t.getTrader() instanceof Player p ? p : null;
        // 換貨單用過就收走
        for (Player p : world.getPlayers()) {
            if (p != buyer && p.getLocation().distanceSquared(t.getLocation()) > 100) continue;
            if (p.getItemOnCursor() != null && p.getItemOnCursor().isSimilar(ticket.getResult())) p.setItemOnCursor(null);
            p.getInventory().removeItem(ticket.getResult());
        }
        if (buyer != null) buyer.closeInventory();
        Home.Shelf before = shelves.get(i);
        List<Pet> led = pets.stream().filter(p -> p.merchant == i).toList();
        led.forEach(this::release);
        pets.removeAll(led);
        offered.removeIf(g -> old.stream().anyMatch(r -> r.getResult() == g.item() || r.getResult().isSimilar(g.item())));
        boolean leader = before.name() == null && i == stalls / 2;
        ConfigurationSection type = null, all = plugin.getConfig().getConfigurationSection("merchants.types");
        if (!leader && all != null) for (String k : all.getKeys(false)) if (String.valueOf(all.getString(k + ".name")).equals(before.name())) type = all.getConfigurationSection(k);
        int from = offered.size(), next = (int) Math.ceil(cost(ticket) * Math.max(1, plugin.getConfig().getDouble("reroll.raise", 2)));
        plugin.oddities.mapFrom = center;
        try {
            // 換貨是玩家當場買的，馬上要看到
            List<Step> steps = new ArrayList<>();
            List<MerchantRecipe> fresh = new ArrayList<>();
            stock(steps, fresh, plugin.rng, leader, type, next);
            for (Step x : steps) while (x.run()) { }
            t.setRecipes(fresh);
        } finally {
            plugin.oddities.mapFrom = null;
        }
        shelves.set(i, new Home.Shelf(before.name(), List.of(), offered.subList(from, offered.size()).stream().map(ItemFactory.Goods::key).toList()));
        // 舊貨以後還可以再抽到；沒賣掉也不算滯銷
        List<String> keys = shelves.get(i).keys();
        for (String k : before.keys()) if (!keys.contains(k)) {
            used.remove(k);
            goodsKeys.remove(k);
        }
        counted.keySet().removeIf(k -> k.startsWith(i + ":"));
        sales.keySet().removeIf(k -> k.startsWith(i + ":"));
        countTrades();
        showAnimals(i);
        if (life != null) for (Pet p : pets) if (p.merchant == i) life.lead(p);
        world.playSound(t.getLocation(), "minecraft:block.barrel.open", 1f, 1f);
        world.playSound(t.getLocation(), "minecraft:entity.wandering_trader.yes", 1f, 1f);
        world.spawnParticle(Particle.HAPPY_VILLAGER, t.getLocation().add(0, 1.4, 0), 12, 0.5, 0.6, 0.5, 0);
        if (buyer == null) return;
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (plugin.camps.contains(this) && t.isValid() && buyer.isOnline() && !isBanned(buyer.getUniqueId())) {
                charge(buyer, t);
                buyer.openMerchant(t, true);
            }
        });
    }

    /** 從 advanced.yml 的 wanted.items 抽一樣：「物品 數量 = 綠寶石」。 */
    private void chooseWanted(ConfigurationSection c, Random rng) {
        List<String> lines = new ArrayList<>(c.getStringList("wanted.items"));
        java.util.Collections.shuffle(lines, rng);
        int most = fit(clamp(c.getInt("wanted.orders", 8), 1, 20), "orders", 0);
        for (String line : lines) {
            if (orders.size() >= most) return;
            try {
                String[] p = line.split("=");
                String[] what = p[0].trim().split("\\s+");
                Material m = Material.matchMaterial(what[0]);
                if (m == null) throw new IllegalArgumentException("unknown item");
                if (!buying.add(m)) continue;
                // 第一樣是這批的頭條，照原價；其他的打折收
                double pay = Double.parseDouble(p[1].trim()) * (orders.isEmpty() ? 1 : c.getDouble("wanted.others-pay", 0.7)) * Math.max(0.1, plugin.level("price-level", 100));
                orders.add(new Order(new ItemStack(m, Math.max(1, Math.min(m.getMaxStackSize(), Integer.parseInt(what[1])))), Math.max(1, Math.min(64, (int) Math.round(pay)))));
            } catch (RuntimeException e) {
                plugin.getLogger().warning("Skipped a wanted.items line: " + line);
            }
        }
    }

    private record Order(ItemStack item, int pays) {}

    private final List<Order> orders = new ArrayList<>();

    /** 收購員的帳本：玩家交東西，他給綠寶石。 */
    private List<MerchantRecipe> orderBook(ConfigurationSection c) {
        List<MerchantRecipe> out = new ArrayList<>();
        for (Order o : orders) {
            boolean first = out.isEmpty();
            MerchantRecipe buy = new MerchantRecipe(new ItemStack(Material.EMERALD, o.pays), 0, Math.max(1, c.getInt("wanted.times", 3)), false, 0, 0f);
            buy.addIngredient(o.item);
            out.add(buy);
            offered.add(new ItemFactory.Goods(new ItemStack(Material.EMERALD, o.pays), o.pays, null, 1, first ? WANTED : BUY, null));
        }
        return out;
    }

    /** 做不出來的商品跳過就好，不能讓整團商人都出不來。 */
    private boolean offer(List<MerchantRecipe> recipes, java.util.function.Supplier<ItemFactory.Goods> make) {
        try {
            return add(recipes, make.get());
        } catch (RuntimeException | LinkageError e) {
            plugin.getLogger().log(java.util.logging.Level.WARNING, "有一件商品做不出來，先跳過，請把這段貼給作者｜Skipped goods that could not be made", e);
            return false;
        }
    }

    private boolean add(List<MerchantRecipe> recipes, ItemFactory.Goods g) {
        // 正在收購的東西這批不賣，不然買來轉手就賺
        if (g == null || buying.contains(g.item().getType())) return false;
        for (ItemFactory.Goods o : offered) if (o.item().isSimilar(g.item())) return false;
        recipes.add(recipe(g));
        return true;
    }

    private MerchantRecipe recipe(ItemFactory.Goods g) {
        MerchantRecipe r = new MerchantRecipe(g.item(), 0, g.stock(), false, 0, 0f);
        goodsKeys.add(g.key());
        offered.add(g);
        if (g.barter() != null) {
            int[] one = PriceModel.single(g.price());
            r.addIngredient(g.barter());
            r.addIngredient(new ItemStack(one[0] == 1 ? Material.EMERALD_BLOCK : Material.EMERALD, one[1]));
            return r;
        }
        int[] p = PriceModel.payment(g.price());
        r.addIngredient(new ItemStack(p[0] == 1 ? Material.EMERALD_BLOCK : Material.EMERALD, p[1]));
        if (p[3] > 0) r.addIngredient(new ItemStack(p[2] == 1 ? Material.EMERALD_BLOCK : Material.EMERALD, p[3]));
        return r;
    }

    /** 成交的是哪一種商品（供需用）。 */
    String keyOf(ItemStack result) {
        for (ItemFactory.Goods g : offered) if (g.item().isSimilar(result)) return g.key();
        return result.getType().name();
    }

    /** 成交一次。 */
    void traded(String key) {
        if (key.equals(WANTED) || key.equals(BUY) || key.equals(REROLL) || key.equals(GUEST)) return;
        soldKeys.add(key);
        plugin.demand.bought(key);
    }

    private final Map<String, Integer> counted = new HashMap<>();

    /** 沒有成交事件的伺服器：比對每項商品的已售次數。第一次只記下起點，駐點重開時才不會重算。 */
    private void countTrades() {
        if (Server.PAPER) return;
        for (int i = 0; i < merchants.size(); i++) {
            List<MerchantRecipe> now = merchants.get(i).getRecipes();
            for (int j = 0; j < now.size(); j++) {
                Integer before = counted.put(i + ":" + j, now.get(j).getUses());
                for (int n = before == null ? 0 : now.get(j).getUses() - before; n > 0; n--) traded(shelves.get(i).keys().get(j));
            }
        }
    }

    // ==================== 牽著賣的動物 ====================

    private static final Set<String> ANIMALS = Set.of("PET", "ODD_BABY", "ODD_HORSE");

    /** 把貨架上的動物牽出來給人看。用生怪蛋裡的資料生出來，所以體型和樣子跟買到的一樣。 */
    private void showAnimals(int i) {
        int most = fit(clamp(plugin.getConfig().getInt("camp.animals", 5), 0, 12), "animals", 2);
        if (most > 0) {
            List<MerchantRecipe> trades = merchants.get(i).getRecipes();
            List<String> keys = shelves.get(i).keys();
            for (int j = 0, mine = 0; j < trades.size() && j < keys.size() && mine < 2 && pets.size() < most; j++) {
                MerchantRecipe r = trades.get(j);
                if (!ANIMALS.contains(keys.get(j)) || r.getUses() >= r.getMaxUses() || !(r.getResult().getItemMeta() instanceof SpawnEggMeta egg)) continue;
                try {
                    if (lead(egg, i, j, mine)) mine++;
                } catch (RuntimeException | LinkageError e) {
                    plugin.getLogger().log(java.util.logging.Level.WARNING, "有一隻動物牽不出來，照樣可以買｜One animal could not be shown, but it is still for sale", e);
                }
            }
        }
    }

    private boolean lead(SpawnEggMeta egg, int merchant, int trade, int nth) {
        EntitySnapshot look = whole(egg.getSpawnedEntity());
        // 水裡的動物離開水會死，就不牽出來
        if (look == null || r(merchant, trade).getResult().getType().name().contains("NAUTILUS")) return false;
        Location by = merchants.get(merchant).getLocation();
        // 站在商人旁邊空著的地方，不擠進帳篷和貨堆；第二隻站另一邊
        Location at = by;
        for (int i = 0; i < 8 && at == by && road == null; i++) {
            double a = Math.toRadians(nth * 180 + (i % 2 == 0 ? 1 : -1) * (i + 1) / 2 * 45), x = by.getX() + Math.cos(a) * 1.4, z = by.getZ() + Math.sin(a) * 1.4;
            int cx = (int) Math.round(x - center.getX()), cz = (int) Math.round(z - center.getZ());
            if (Layout.fire(cx, cz) || props().stream().anyMatch(p -> p.covers(cx, cz))) continue;
            Location free = CaravanPlugin.surface(world, x, z, by.getY());
            if (free != null && Math.abs(free.getY() - by.getY()) <= 1.01) at = free;
        }
        plugin.spawning = true;
        org.bukkit.entity.Entity e;
        try {
            e = look.createEntity(at);
        } finally {
            plugin.spawning = false;
        }
        if (!(e instanceof Mob m)) {
            if (e != null) e.remove();
            return false;
        }
        roles.put(m.getUniqueId(), Role.SHOW);
        m.setPersistent(false);
        m.addScoreboardTag(Camp.TAG);
        m.setRemoveWhenFarAway(false);
        m.setCanPickupItems(false);
        m.setAI(false);
        // 太大隻會把攤位塞滿，營地裡先縮小一點
        String kind = r(merchant, trade).getResult().getType().name().replace("_SPAWN_EGG", "");
        double most = switch (kind) {
            case "HAPPY_GHAST" -> 0.4;
            case "SNIFFER" -> 0.9;
            case "HORSE", "CAMEL", "POLAR_BEAR", "DONKEY", "MULE", "TURTLE", "PANDA", "SKELETON_HORSE" -> 1.2;
            default -> 1.7;
        };
        AttributeInstance size = m.getAttribute(attribute("scale"));
        if (size != null && size.getValue() > most) size.setBaseValue(most);
        m.setLeashHolder(merchants.get(merchant));
        pets.add(new Pet(m, merchant, trade));
        return true;
    }

    /** 生怪蛋給的生物資料少了生物代號，直接生出來體型、幼年、馬的能力全都會不見，所以補上代號再生。 */
    static EntitySnapshot whole(EntitySnapshot look) {
        if (look == null) return null;
        String data = look.getAsString().trim();
        if (!data.startsWith("{")) return look;
        String rest = data.substring(1).trim();
        return Bukkit.getEntityFactory().createEntitySnapshot("{id:\"" + look.getEntityType().getKey() + "\"" + (rest.startsWith("}") ? "" : ",") + rest);
    }

    private MerchantRecipe r(int merchant, int trade) { return merchants.get(merchant).getRecipes().get(trade); }

    /** 被買走的就讓牠離開。 */
    private void soldAnimals() {
        for (Pet p : new ArrayList<>(pets)) {
            MerchantRecipe r = r(p.merchant, p.trade);
            if (r.getUses() < r.getMaxUses()) continue;
            Location at = p.mob.getLocation();
            world.spawnParticle(Particle.HEART, at.clone().add(0, 1, 0), 5, 0.4, 0.4, 0.4, 0);
            world.spawnParticle(Particle.CLOUD, at.clone().add(0, 0.5, 0), 8, 0.3, 0.3, 0.3, 0.02);
            world.playSound(at, "minecraft:entity.item.pickup", 0.8f, 0.8f);
            release(p);
            pets.remove(p);
        }
    }

    /** 先解開牽繩再移除，才不會掉一條拴繩。 */
    private void release(Pet p) {
        roles.remove(p.mob.getUniqueId());
        p.mob.setLeashHolder(null);
        p.mob.remove();
    }

    // ==================== 每秒更新 ====================

    /** 回傳 true 表示該離開了。 */
    boolean tick() {
        if (asleep) return --secondsLeft <= 0 || awaited() && !wake();
        if (!ready()) return false;
        countTrades();
        soldAnimals();
        if (++open % 60 == 0) markDown();
        if (revenge > 0) hunt();
        if (hostile.isEmpty()) {
            secondsLeft--;
            if (armed && !guards.isEmpty()) guardMonsters();
        } else fight();
        if (life == null && road == null) for (WanderingTrader t : merchants) face(t);
        camp.tick();
        for (TraderLlama l : llamas) if (!l.isValid()) return true;
        for (WanderingTrader t : merchants) if (!t.isValid()) return true;
        if (secondsLeft <= 0) return true;
        double far = quiet();
        alone = far <= 0 || road != null || busy() || someone(far) ? 0 : alone + 1;
        if (alone >= 30) sleep();
        return false;
    }

    // ==================== 附近沒人的時候 ====================

    /** 收起來等人：貨架和時間都還在，實體和區塊放掉。 */
    private boolean asleep;
    /** 附近連續幾秒沒有人。 */
    private int alone;

    private double quiet() { return plugin.getConfig().getDouble("camp.sleep-distance", 160); }

    private boolean someone(double far) {
        for (Player p : world.getPlayers()) if (Visits.within(p.getLocation(), center, far)) return true;
        return false;
    }

    /** 有人走近，而且營地那一帶已經載入了。早一點擺好，才不會在眼前冒出來。 */
    private boolean awaited() {
        double far = quiet();
        if (far > 0 && !someone(Math.max(far * 0.5, far - 32))) return false;
        for (int x = center.getBlockX() - size.w >> 4; x <= center.getBlockX() + size.w >> 4; x++)
            for (int z = center.getBlockZ() - size.d >> 4; z <= center.getBlockZ() + size.d >> 4; z++) if (!world.isChunkLoaded(x, z)) return false;
        return true;
    }

    private void sleep() {
        countTrades();
        saved = shelves();
        theme = region == null ? null : region.id();
        remove();
        roles.clear();
        posts.clear();
        shelves.clear();
        offered.clear();
        counted.clear();
        life = null;
        watch = null;
        alone = 0;
        asleep = true;
    }

    /** 原樣擺回去；地方被蓋掉了就回傳 false。 */
    private boolean wake() {
        asleep = false;
        try {
            spot(0, 0);
            plan(plugin.rng, false);
            return true;
        } catch (IllegalStateException e) {
            asleep = true;
            todo.clear();
            remove();
            return false;
        }
    }

    /** 靠近的怪物交給護衛。 */
    private void guardMonsters() {
        if (watch == null) watch = new Watch(plugin, world);
        guards.removeIf(g -> !g.isValid());
        boolean marching = road != null;
        watch.tick(center, marching ? 6 : size.w, marching ? 6 : size.d, !marching || !road.afloat(), guards, g -> {
            if (life != null) life.back(g);
            else if (!marching && posts.get(g.getUniqueId()) != null) g.teleport(posts.get(g.getUniqueId()));
        });
    }

    /** 這個護衛正在追怪物，先別帶著他走。 */
    boolean chasing(UUID guard) { return watch != null && watch.busy(guard); }

    /** 有護衛正在打怪。 */
    boolean chasing() { return watch != null && watch.active(); }

    /** 這隻怪物是護衛正要對付的。 */
    boolean prey(Entity e) { return watch != null && watch.prey(e); }

    /** 每刻一次。 */
    void step() {
        if (asleep) return;
        if (!ready()) {
            prepare();
            return;
        }
        checkRerolls();
        if (life != null) life.tick(!hostile.isEmpty());
        if (road != null) road.tick(!hostile.isEmpty());
    }

    private void face(LivingEntity e) {
        Player best = null;
        double dist = 100;
        Location at = e.getLocation();
        for (Player p : world.getPlayers()) {
            double d = p.getLocation().distanceSquared(at);
            if (d < dist) { dist = d; best = p; }
        }
        if (best == null) return;
        double dx = best.getLocation().getX() - at.getX(), dz = best.getLocation().getZ() - at.getZ();
        e.setRotation((float) Math.toDegrees(Math.atan2(-dx, dz)), 0f);
    }

    /** 被認出來的人還有幾秒可以付贖金。 */
    private final Map<UUID, Integer> warned = new HashMap<>();

    /** 復仇隊看到欠債的人：先給他時間付贖金，不付就打。 */
    private void hunt() {
        double see = plugin.getConfig().getDouble("raid.notice-distance", 20);
        int wait = Math.max(0, plugin.getConfig().getInt("raid.warning-seconds", 15));
        for (Player p : plugin.grudges.owing(center)) {
            UUID id = p.getUniqueId();
            if (hostile.containsKey(id) || !p.getWorld().equals(world) || p.isDead() || !fightable(p) || p.getLocation().distanceSquared(center) > see * see) continue;
            Integer left = warned.get(id);
            if (left == null) {
                warned.put(id, left = wait);
                p.sendMessage(Lang.spoken("§c", Lang.chat(p, "spotted", "@house." + house, p.getName())));
                if (wait > 0) p.sendMessage("§e" + Lang.chat(p, "ransom", plugin.grudges.debt(id), wait));
                world.playSound(center, "minecraft:event.raid.horn", 8f, 1f);
            }
            if (left > 0) {
                warned.put(id, left - 1);
                continue;
            }
            // 已經喊過話了，不用再罵一次
            banned.add(id);
            provoke(p);
        }
    }

    /** 贖金付清：這趟也不再追究。 */
    void forgive(Player p) {
        warned.remove(p.getUniqueId());
        banned.remove(p.getUniqueId());
        if (hostile.remove(p.getUniqueId()) != null && hostile.isEmpty()) calm();
    }

    /** 開張幾秒了。 */
    private long open;
    /** 正在特價的，「商人:格子」對應折扣幾 %。 */
    private final Map<String, Integer> sales = new HashMap<>();

    /** 擺很久一個都沒賣掉的一般商品，挑一樣打折。 */
    private void markDown() {
        ConfigurationSection c = plugin.getConfig();
        long every = Math.max(1, c.getLong("sale.after-minutes", 4)) * 60;
        if (!c.getBoolean("sales", true) || open % every != 0 || sales.size() >= c.getInt("sale.most", 3) || !hostile.isEmpty()) return;
        List<int[]> ready = unsold(false);
        if (ready.isEmpty()) return;
        int[] one = ready.get(plugin.rng.nextInt(ready.size()));
        double[] off = plugin.range("sale.off", 20, 40);
        // 折扣取整到 5%，看起來才像特價
        int percent = clamp((int) Math.round((off[0] + plugin.rng.nextDouble() * (off[1] - off[0])) / 5) * 5, 5, 90);
        sales.put(one[0] + ":" + one[1], percent);
        plugin.gossip.shout(merchants.get(one[0]).getLocation(), this, offer(one));
    }

    /** 還沒賣出半個、只收綠寶石的一般商品。cut：已經在特價的，或還沒特價的。 */
    private List<int[]> unsold(boolean cut) {
        List<int[]> out = new ArrayList<>();
        for (int i = 0; i < merchants.size(); i++) {
            Home.Shelf s = shelves.get(i);
            if (BUYER.equals(s.name()) || guest(s.name())) continue;
            List<MerchantRecipe> now = merchants.get(i).getRecipes();
            for (int j = 0; j < now.size() && j < s.keys().size(); j++) {
                MerchantRecipe r = now.get(j);
                boolean on = sales.containsKey(i + ":" + j);
                // 折下來要真的有差，太便宜的不用打折
                if (on != cut || (on ? r.getUses() >= r.getMaxUses() : r.getUses() > 0) || !s.keys().get(j).equals(r.getResult().getType().name())
                        || r.getIngredients().stream().anyMatch(x -> !x.getType().name().startsWith("EMERALD")) || cost(r) < 8) continue;
                out.add(new int[]{i, j});
            }
        }
        return out;
    }

    /** 特價少收幾個第一格的東西。 */
    private int cut(int merchant, int trade, MerchantRecipe r) {
        Integer percent = sales.get(merchant + ":" + trade);
        if (percent == null) return 0;
        ItemStack first = r.getIngredients().get(0);
        double less = cost(r) * percent / 100.0 / (first.getType() == Material.EMERALD_BLOCK ? 9 : 1);
        return Math.min(first.getAmount() - 1, Math.max(1, (int) Math.round(less)));
    }

    private Offer offer(int[] at) {
        MerchantRecipe r = r(at[0], at[1]);
        int less = cut(at[0], at[1], r) * (r.getIngredients().get(0).getType() == Material.EMERALD_BLOCK ? 9 : 1);
        return new Offer(shelves.get(at[0]).name(), r.getResult().getType(), cost(r) - less, cost(r));
    }

    /** 給八卦用：一樣滯銷的，或一樣特價的，只講別人的。剛開張不算滯銷。 */
    Offer stale(boolean cut, String me, Random rng) {
        if (!cut && open < 120) return null;
        List<int[]> all = unsold(cut);
        all.removeIf(x -> java.util.Objects.equals(shelves.get(x[0]).name(), me));
        return all.isEmpty() ? null : offer(all.get(rng.nextInt(all.size())));
    }

    /** 通緝犯看到的價格比較貴。流浪商人一次只接一位客人，所以每次打開前改就好，用的是原版村民漲價的欄位。 */
    void charge(Player p, Entity merchant) {
        if (!(merchant instanceof WanderingTrader t)) return;
        // 別人正在跟他交易：這時改價會改到那個人的，通緝犯就能靠朋友點一下變回原價
        if (t.isTrading() && !p.equals(t.getTrader())) return;
        double more = plugin.grudges.wanted(p.getUniqueId()) ? plugin.getConfig().getDouble("raid.wanted-price", 50) / 100 : 0;
        boolean told = false, guest = guest(shelfName(t.getUniqueId()));
        int at = merchants.indexOf(t), slot = -1;
        for (MerchantRecipe r : t.getRecipes()) {
            slot++;
            ItemStack first = r.getIngredients().get(0);
            if (guest) {
                // 客座商人不一定收綠寶石，所以是交的東西變多
                int extra = more <= 0 ? 0 : (int) Math.ceil(first.getAmount() * more - 0.0001);
                r.setSpecialPrice(Math.max(0, Math.min(first.getMaxStackSize() - first.getAmount(), extra)));
                told |= extra > 0;
                continue;
            }
            boolean block = first.getType() == Material.EMERALD_BLOCK;
            if (!block && first.getType() != Material.EMERALD) continue;
            int extra = more <= 0 ? 0 : (int) Math.ceil(cost(r) * more / (block ? 9 : 1) - 0.0001);
            // 特價用原版的折扣欄位，交易畫面會把原價劃掉。通緝犯沒有特價
            r.setSpecialPrice(more > 0 ? Math.min(64 - first.getAmount(), extra) : -cut(at, slot, r));
            told |= extra > 0;
        }
        if (told) p.sendMessage("§e" + Lang.chat(p, "dearer", Math.round(more * 100), plugin.grudges.debt(p.getUniqueId())));
    }

    /** 護衛全滅：記下是誰幹的，貨車上掉一部分貨。 */
    void robbed() {
        loot = 0;
        try {
            ItemStack crate = plunder();
            if (crate != null) world.dropItem(spot(0, 5).add(0, 0.6, 0), crate);
            ItemStack prize = trophy();
            if (prize != null) {
                world.dropItem(spot(0, 5).add(0, 0.6, 0), prize);
                for (UUID id : banned) if (Bukkit.getPlayer(id) instanceof Player p) p.sendMessage("§e" + Lang.chat(p, "trophy"));
            }
        } catch (RuntimeException | LinkageError e) {
            plugin.getLogger().log(java.util.logging.Level.WARNING, "戰利品做不出來，請把這段貼給作者｜Could not make the plunder", e);
        }
        List<Player> who = new ArrayList<>();
        for (UUID id : banned) if (Bukkit.getPlayer(id) != null) who.add(Bukkit.getPlayer(id));
        for (Player p : who) {
            plugin.grudges.robbed(p, loot / who.size());
            if (plugin.grudges.debt(p.getUniqueId()) > 0) p.sendMessage("§e" + Lang.chat(p, "outlaw", plugin.grudges.debt(p.getUniqueId())));
        }
    }

    private double loot;

    /**
     * 架上還沒賣掉的特別商品掉一件，價值算進贖金。能掉到多好的裝備看營地大小，再好的和龍蛋商人會先帶走。
     * 復仇隊每級多抽一次，留最值錢的。
     */
    private ItemStack trophy() {
        ConfigurationSection c = plugin.getConfig();
        String most = String.valueOf(c.get("raid.trophy." + size.id())).toUpperCase(java.util.Locale.ROOT);
        // 手動寫 off 沒加引號會被讀成 false
        if (most.equals("OFF") || most.equals("FALSE")) return null;
        int cap = -1;
        for (Affix.Tier t : Affix.Tier.values()) if (t.name().equals(most)) cap = t.ordinal();
        List<MerchantRecipe> gear = new ArrayList<>(), odd = new ArrayList<>();
        for (int i = 0; i < merchants.size(); i++) {
            List<MerchantRecipe> now = merchants.get(i).getRecipes();
            List<String> keys = shelves.get(i).keys();
            for (int j = 0; j < now.size() && j < keys.size(); j++) {
                MerchantRecipe r = now.get(j);
                String k = keys.get(j);
                if (r.getUses() >= r.getMaxUses()) continue;
                // 紀念品只是一塊皮，不算
                if (k.equals("PET") || k.startsWith("ODD_") && !k.equals("ODD_SOUVENIR")) odd.add(r);
                else if (k.startsWith("AFFIX_") && Affix.Tier.valueOf(k.substring(6)).ordinal() <= cap) gear.add(r);
            }
        }
        MerchantRecipe best = null;
        for (int i = 0; i <= revenge; i++) {
            boolean wantGear = plugin.rng.nextDouble() * 100 < c.getDouble("raid.trophy.gear-chance", 30);
            List<MerchantRecipe> from = odd.isEmpty() || wantGear && !gear.isEmpty() ? gear : odd;
            if (from.isEmpty()) return null;
            MerchantRecipe r = from.get(plugin.rng.nextInt(from.size()));
            if (best == null || value(r) > value(best)) best = r;
        }
        loot += value(best);
        return best.getResult().clone();
    }

    /** 整份值多少綠寶石，第二貨幣照行情換算。 */
    private double value(MerchantRecipe r) {
        double sum = 0;
        for (ItemStack i : r.getIngredients()) {
            if (i == null) continue;
            sum += i.getType() == Material.EMERALD ? i.getAmount() : i.getType() == Material.EMERALD_BLOCK ? i.getAmount() * 9 : plugin.items.worth(i);
        }
        return sum;
    }

    /** 沒賣完的一般貨抽一部分，每樣一份。要用稀有物換的和龍蛋，商人會先帶走。 */
    private ItemStack plunder() {
        ConfigurationSection c = plugin.getConfig();
        List<MerchantRecipe> left = new ArrayList<>();
        double worth = 0;
        for (int i = 0; i < merchants.size(); i++) {
            List<MerchantRecipe> now = merchants.get(i).getRecipes();
            List<String> keys = shelves.get(i).keys();
            for (int j = 0; j < now.size() && j < keys.size(); j++) {
                MerchantRecipe r = now.get(j);
                String k = keys.get(j);
                if (k.equals(WANTED) || k.equals(BUY) || k.equals(REROLL) || k.equals(GUEST) || r.getUses() >= r.getMaxUses() || r.getResult().getType() == Material.DRAGON_EGG
                        || r.getIngredients().stream().anyMatch(x -> !x.getType().name().startsWith("EMERALD"))) continue;
                left.add(r);
                worth += cost(r);
            }
        }
        double share = (c.getDouble("raid.loot", 20) + c.getDouble("raid.loot-revenge", 5) * revenge) / 100, room = worth * Math.max(0, Math.min(1, share));
        java.util.Collections.shuffle(left);
        List<ItemStack> take = new ArrayList<>();
        for (MerchantRecipe r : left) {
            if (take.size() >= 27) break;
            if (cost(r) > room) continue;
            room -= cost(r);
            loot += cost(r);
            take.add(r.getResult().clone());
        }
        return take.isEmpty() ? null : Oddities.crate(Lang.style(Lang.tr("plunder"), "gold"), List.of(Lang.gray("challenge.open"), Lang.gray("plunder.lore", Lang.tr("house." + house))), take);
    }

    private void fight() {
        double leash = plugin.getConfig().getDouble("guards.leash", 64);
        List<Player> targets = new ArrayList<>();
        for (UUID id : new ArrayList<>(hostile.keySet())) {
            Player p = Bukkit.getPlayer(id);
            boolean near = p != null && !p.isDead() && p.getWorld().equals(world)
                    && p.getLocation().distanceSquared(center) < leash * leash && fightable(p);
            if (near) {
                hostile.put(id, 0);
                targets.add(p);
            } else if ((p != null && p.isDead() && avenged(p)) || hostile.merge(id, 1, Integer::sum) >= MEMORY_SECONDS) {
                hostile.remove(id);
                if (p != null) p.sendMessage("§7" + Lang.chat(p, "calm"));
            }
        }
        guards.removeIf(g -> !g.isValid());
        if (hostile.isEmpty()) {
            calm();
            return;
        }
        for (Mob g : guards) {
            Player near = null;
            double dist = Double.MAX_VALUE;
            for (Player p : targets) {
                double d = p.getLocation().distanceSquared(g.getLocation());
                if (d < dist) { dist = d; near = p; }
            }
            if (near != null && !near.equals(g.getTarget())) g.setTarget(near);
        }
    }

    /** 被護衛打倒。復仇隊的話就算還清了，之後可以正常買東西。 */
    private boolean avenged(Player p) {
        if (revenge > 0 && plugin.grudges.grudge(p.getUniqueId()) > 0) {
            plugin.grudges.settle(p);
            banned.remove(p.getUniqueId());
            p.sendMessage("§e" + Lang.chat(p, "settled"));
        }
        return true;
    }

    private void calm() {
        for (Mob g : guards) {
            g.setTarget(null);
            g.setAware(false);
            Location post = posts.get(g.getUniqueId());
            if (post != null && road == null) g.teleport(post);
            AttributeInstance max = g.getAttribute(attribute("max_health"));
            if (max != null) g.setHealth(max.getValue());
        }
    }

    // ==================== 反擊 ====================

    static boolean fightable(Player p) {
        return p.getGameMode() == GameMode.SURVIVAL || p.getGameMode() == GameMode.ADVENTURE;
    }

    void provoke(Player p) {
        // 沒有護衛（和平難度，或設定關掉）就只是打不動，不喊打也不記仇
        if (!fightable(p) || !armed) return;
        boolean first = banned.add(p.getUniqueId());
        boolean fresh = hostile.put(p.getUniqueId(), 0) == null;
        if (first) {
            p.closeInventory();
            p.sendMessage(Lang.spoken("§c", Lang.chat(p, "provoke", "@house." + house)));
        }
        if (!fresh) return;
        if (watch != null) watch.drop();
        world.playSound(center, "minecraft:event.raid.horn", 8f, 1f);
        for (Mob g : guards) {
            if (!g.isValid()) continue;
            g.setAware(true);
            g.setTarget(p);
        }
    }

    /** 護衛全滅：商人帶著貨逃走，避免變成免費搶貨。 */
    boolean guardDied(Mob g) {
        guards.remove(g);
        return guards.isEmpty();
    }

    boolean landHit(UUID id) {
        long now = System.nanoTime();
        Long last = lastHit.get(id);
        if (last != null && now - last < plugin.getConfig().getLong("guards.hit-interval-ms", 600) * 1_000_000L) return false;
        lastHit.put(id, now);
        return true;
    }

    /** before 是原價，沒特價就跟 price 一樣。 */
    record Offer(String merchant, Material item, int price, int before) {}

    /** 別的攤位上最值得一提的東西，給閒聊用。 */
    Offer brag(String me, Random rng) {
        List<Offer> good = new ArrayList<>();
        for (int i = 0; i < merchants.size(); i++) {
            Home.Shelf s = shelves.get(i);
            if (java.util.Objects.equals(s.name(), me) || BUYER.equals(s.name()) || guest(s.name())) continue;
            List<MerchantRecipe> now = merchants.get(i).getRecipes();
            for (int j = 0; j < now.size() && j < s.keys().size(); j++) {
                MerchantRecipe r = now.get(j);
                // 只講一般商品，而且還沒賣完；要拿稀有物換的不好用一個數字講
                if (!s.keys().get(j).equals(r.getResult().getType().name()) || r.getUses() >= r.getMaxUses() || r.getIngredients().stream().anyMatch(x -> !x.getType().name().startsWith("EMERALD"))) continue;
                // 一整疊的雜貨沒什麼好講的，要單價夠高
                if (cost(r) >= 8 * r.getResult().getAmount()) good.add(offer(new int[]{i, j}));
            }
        }
        return good.isEmpty() ? null : good.get(rng.nextInt(good.size()));
    }

    /** 商人在設定檔裡的名稱；商隊長回傳 null。 */
    String merchantName(UUID id) {
        String name = shelfName(id);
        return guest(name) ? name.split(":", 3)[2] : name;
    }

    private String shelfName(UUID id) {
        for (int i = 0; i < merchants.size() && i < shelves.size(); i++) if (merchants.get(i).getUniqueId().equals(id)) return shelves.get(i).name();
        return null;
    }

    Role role(UUID id) { return roles.get(id); }
    boolean isHostile(UUID id) { return hostile.containsKey(id); }
    boolean isBanned(UUID id) { return banned.contains(id) && plugin.getConfig().getBoolean("guards.ban-attackers", true); }

    /** 這個實體是不是目前商團的一份子。 */
    boolean owns(Entity e) { return roles.containsKey(e.getUniqueId()) || camp.contains(e); }

    // ==================== 離開 ====================

    void settleDemand() {
        // 還沒開張，不能算滯銷
        if (!ready() && !asleep) return;
        countTrades();
        for (String k : goodsKeys) if (!soldKeys.contains(k)) plugin.demand.unsold(k);
    }

    void remove() {
        todo.clear();
        after.clear();
        pets.forEach(this::release);
        pets.clear();
        // 先解繩再拆樁，才不會掉拴繩
        for (TraderLlama l : llamas) l.setLeashHolder(null);
        List<Mob> all = new ArrayList<>(merchants);
        all.addAll(llamas);
        all.addAll(guards);
        for (Mob m : all) {
            if (m.isValid()) world.spawnParticle(Particle.CLOUD, m.getLocation().add(0, 1, 0), 12, 0.3, 0.6, 0.3, 0.02);
            m.remove();
        }
        // 生成中途失敗時，連還沒歸類的也一起清掉
        for (UUID id : roles.keySet()) {
            org.bukkit.entity.Entity e = Bukkit.getEntity(id);
            if (e != null) e.remove();
        }
        camp.remove();
        for (long k : chunks) world.removePluginChunkTicket((int) (k >> 32), (int) k, plugin);
        chunks.clear();
        merchants.clear();
        llamas.clear();
        guards.clear();
    }
}
