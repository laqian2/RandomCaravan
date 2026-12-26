package me.danny.caravan;

import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * 看地形規劃一座營地：中間是營火，周圍散著幾個小角落，每個角落抽一件主要的擺設和一兩件小東西，
 * 各自找平的地方放。角落之間留走道，所以不會擠成一團；中間有樹、有坡也沒關係。
 */
final class Planner {
    private final CaravanPlugin plugin;
    private final World world;
    private final int cx, cz, W, D;
    private final CampSize size;
    private final CaravanPlugin.Pick pick;
    private final List<String> ground;
    private final Layout out;
    private final Random rng;
    /** 每格的腳底高度：NaN 不能用，正無限大是還沒看。 */
    private final double[][] floor;
    private boolean[][] reach;
    private double y;
    private int paved, looked, open;

    private Planner(CaravanPlugin plugin, World world, int x, int z, Layout wish, CaravanPlugin.Pick pick, List<String> ground) {
        this.plugin = plugin;
        this.world = world;
        this.pick = pick;
        this.ground = ground;
        cx = x;
        cz = z;
        size = wish.size;
        W = size.w;
        D = size.d;
        out = new Layout(size, wish.style, wish.seed);
        rng = new Random(wish.seed);
        floor = new double[2 * W + 1][2 * D + 1];
        for (double[] row : floor) java.util.Arrays.fill(row, Double.POSITIVE_INFINITY);
    }

    /** 規劃好的營地，和它的中心。 */
    record Plan(Location at, Layout layout) {}

    /** 放得下就回傳，不然是 null。先看營火那一小塊，不行馬上放棄，所以找很多地方也不花時間。 */
    static Plan at(CaravanPlugin plugin, World w, int x, int z, Layout wish, CaravanPlugin.Pick pick, List<String> ground, int[] tries) {
        if (w.getEnvironment() != World.Environment.NORMAL || !w.isChunkLoaded(x >> 4, z >> 4)) return null;
        Planner p = new Planner(plugin, w, x, z, wish, pick, ground);
        int top = w.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
        // 中間剛好在樹枝底下：往下找地面
        for (int down = 0; down < 24 && CaravanPlugin.wild(w.getBlockAt(x, top, z).getType()); down++) top--;
        // 半磚、地毯是鋪在地面上的
        if (CaravanPlugin.low(w.getBlockAt(x, top, z))) top--;
        p.y = top + 1;
        if (!p.hearth() || tries[0]-- <= 0) return null;
        if (!p.place(size(wish).least) || p.paving()) return null;
        double level = p.look(0, 0);
        return new Plan(new Location(w, x + 0.5, level, z + 0.5), p.out);
    }

    private static CampSize size(Layout l) { return l.size; }

    /** 地點已經決定了，例如駐點重開：能放幾個算幾個，都放不下就圍在營火邊。 */
    static Layout here(CaravanPlugin plugin, Location at, Layout wish) {
        Planner p = new Planner(plugin, at.getWorld(), at.getBlockX(), at.getBlockZ(), wish, CaravanPlugin.Pick.CHOSEN, plugin.getConfig().getStringList("spawn.ground"));
        p.y = at.getY();
        // 剛開機時旁邊的區塊還沒載入，會以為沒地方放；只讀這一次，之後照原本的方式留著
        for (int cx = p.cx - p.W >> 4; cx <= p.cx + p.W >> 4; cx++) for (int cz = p.cz - p.D >> 4; cz <= p.cz + p.D >> 4; cz++)
            if (!p.world.isChunkLoaded(cx, cz)) p.world.getChunkAt(cx, cz);
        p.place(0);
        return p.out;
    }

    // ==================== 地面 ====================

    /** 這格的腳底高度，不能放東西就是 NaN。看過一次就記住。 */
    private double look(int x, int z) {
        if (Math.abs(x) > W || Math.abs(z) > D) return Double.NaN;
        double known = floor[x + W][z + D];
        return known != Double.POSITIVE_INFINITY ? known : (floor[x + W][z + D] = measure(cx + x, cz + z));
    }

    private double measure(int x, int z) {
        if (!world.isChunkLoaded(x >> 4, z >> 4)) return Double.NaN;
        int base = (int) Math.floor(y) - 1;
        for (int off : new int[]{0, 1, -1, 2, -2, 3, -3}) {
            int f = base + off;
            if (!CaravanPlugin.stands(world, x, f, z, ground, pick)) continue;
            // 屋頂、山洞和屋裡不行；樹下可以
            int top = world.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
            if (top > f + 2 && !CaravanPlugin.wild(world.getBlockAt(x, top, z).getType())) return Double.NaN;
            // 橋和屋頂：底下是空的
            if (pick != CaravanPlugin.Pick.CHOSEN) for (int down = 1; down <= 3; down++) if (world.getBlockAt(x, f - down, z).isPassable()) return Double.NaN;
            looked++;
            if (!ground.contains(world.getBlockAt(x, f, z).getType().name()) || CaravanPlugin.low(world.getBlockAt(x, f + 1, z))) paved++;
            double at = CaravanPlugin.level(world, x, f + 1, z);
            return Double.isNaN(at) ? f + 1 : at;
        }
        return Double.NaN;
    }

    /** 幾乎沒有鋪面就該照野外的標準；只是草地上有條小路的話，也要離高的建築遠一點。 */
    private boolean paving() {
        if (pick != CaravanPlugin.Pick.PAVED) return false;
        return CaravanPlugin.raised(world, cx, (int) y, cz, size) || paved * 100 < looked * 3 || paved * 10 < looked * 4 && plugin.towers(world, cx, (int) y, cz, size, ground);
    }

    private boolean hearth() {
        double lo = 1e9, hi = -1e9;
        for (int x = -2; x <= 2; x++) for (int z = -1; z <= 3; z++) {
            double h = look(x, z);
            if (Double.isNaN(h)) return false;
            lo = Math.min(lo, h);
            hi = Math.max(hi, h);
        }
        return hi - lo <= 1.01;
    }

    /** 從營火走得到哪些格子，已經放下的擺設會擋路。 */
    private void flood() {
        reach = new boolean[2 * W + 1][2 * D + 1];
        open = 0;
        ArrayDeque<int[]> todo = new ArrayDeque<>();
        for (int[] s : new int[][]{{0, -1}, {-2, -1}, {2, -1}, {0, 4}, {3, 1}, {-3, 1}}) if (free(s[0], s[1])) {
            reach[s[0] + W][s[1] + D] = true;
            todo.add(s);
            break;
        }
        while (!todo.isEmpty()) {
            int[] s = todo.poll();
            open++;
            for (int[] k : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = s[0] + k[0], z = s[1] + k[1];
                if (Math.abs(x) > W || Math.abs(z) > D || reach[x + W][z + D] || !free(x, z) || Math.abs(look(x, z) - look(s[0], s[1])) > 1.01) continue;
                reach[x + W][z + D] = true;
                todo.add(new int[]{x, z});
            }
        }
    }

    private boolean reached(double x, double z) {
        int i = (int) Math.round(x), j = (int) Math.round(z);
        return Math.abs(i) <= W && Math.abs(j) <= D && reach[i + W][j + D];
    }

    private boolean free(int x, int z) {
        if (Double.isNaN(look(x, z)) || Layout.fire(x, z)) return false;
        for (Layout.Prop p : out.props) if (p.covers(x, z)) return false;
        for (double[] p : out.posts) if (Math.hypot(p[0] - x, p[1] - z) < 0.9) return false;
        return true;
    }

    /** 一件擺設底下有多不平；放不下就是 99。 */
    private double rough(Layout.Prop p, List<Layout.Prop> with) {
        double lo = 1e9, hi = -1e9;
        for (int x = (int) Math.floor(p.x()) - 3; x <= p.x() + 3; x++) for (int z = (int) Math.floor(p.z()) - 3; z <= p.z() + 3; z++) {
            if (!p.covers(x, z)) continue;
            // 隔著牆的地方走不到，不能擺
            if (!free(x, z) || !reached(x, z)) return 99;
            for (Layout.Prop o : with) if (o.covers(x, z)) return 99;
            lo = Math.min(lo, look(x, z));
            hi = Math.max(hi, look(x, z));
        }
        // 大件要停在平地上，不然得架在木樁上；小東西各自貼地，差一格沒關係
        return lo > hi || hi - lo > (p.kind().big() ? 0.51 : 1.01) ? 99 : hi - lo;
    }

    // ==================== 放角落 ====================

    private record Nook(double x, double z, double yaw, List<Layout.Prop> props, List<double[]> stands, double score) {}

    /** 以角落自己為準的位置轉成營地的位置。 */
    private static double[] turn(double x, double z, double yaw, double lx, double lz) {
        double t = Math.toRadians(yaw);
        return new double[]{x + lx * Math.cos(t) - lz * Math.sin(t), z + lx * Math.sin(t) + lz * Math.cos(t)};
    }

    private boolean place(int least) {
        FileConfiguration c = plugin.getConfig();
        flood();
        // 硬塞得下，但走動的地方太小，就換小一號的營地
        if (least > 0 && open < size.room) return false;
        boolean show = c.getBoolean("show-camp", true);
        int want = size.least + rng.nextInt(size.most - size.least + 1), budget = (int) (Math.max(40, Math.min(300, c.getInt("camp.pieces", 170))) * size.share);
        List<Layout.Kind> mains = mains(c, want), small = small(c);
        List<double[]> spots = shape(want);
        List<Nook> done = new ArrayList<>();
        for (int i = 0; i < want + 3 && done.size() < want; i++) {
            Layout.Kind main = mains.get(done.size());
            // 別的角落已經有的小東西，換一種
            Layout.Kind had = main;
            if (SMALL.contains(main) && done.stream().anyMatch(n -> n.props.stream().anyMatch(p -> p.kind() == had)))
                main = small.stream().filter(k -> k != Layout.Kind.BAGS).findFirst().orElse(Layout.Kind.BEDROLLS);
            if (main.cost > budget) main = Layout.Kind.BEDROLLS;
            // 照隊形排，排不進去的隨便找個方向
            double[] ideal = i < spots.size() ? spots.get(i) : polar(rng.nextDouble() * 360, size.near + rng.nextDouble() * (size.far - size.near));
            Nook n = nook(main, ideal, small, budget, done);
            if (n == null && main != Layout.Kind.BEDROLLS) n = nook(Layout.Kind.BEDROLLS, ideal, small, budget, done);
            if (n == null) continue;
            done.add(n);
            for (Layout.Prop p : n.props) {
                budget -= p.kind().cost;
                small.remove(p.kind());
                if (show) out.props.add(p);
            }
        }
        if (done.size() < least) return false;
        pen(done, budget, show);
        // 擺完再走一遍，被圍住走不到的角落不要站人
        flood();
        for (Nook n : done) out.nooks.add(new double[]{n.x, n.z});
        for (int k = 0; k < 2; k++) for (Nook n : done) {
            if (n.stands.size() <= k || !reached(n.stands.get(k)[0], n.stands.get(k)[1])) continue;
            // 收購員守著貨
            if (k == 0 && out.buyer == null && done.size() > 1 && n.props.get(0).kind().cargo()) out.buyer = n.stands.get(0);
            else out.stands.add(n.stands.get(k));
        }
        if (least > 0 && out.stands.isEmpty()) return false;
        edges(done);
        if (rng.nextBoolean()) out.leader[0] = -out.leader[0];
        if (!reached(out.leader[0], out.leader[1])) out.leader[0] = -out.leader[0];
        for (int[] at : new int[][]{{3, 5}, {-3, 5}, {4, 3}, {-4, 3}, {0, 5}, {4, -1}, {-4, -1}}) if (reached(at[0], at[1])) {
            out.captain[0] = at[0];
            out.captain[1] = at[1];
            break;
        }
        out.planned = true;
        return true;
    }

    private double[] polar(double degrees, double r) {
        double a = Math.toRadians(degrees);
        return new double[]{Math.cos(a) * r, 1 + Math.sin(a) * r};
    }

    /** 隊形：圍成一圈、沿路兩排、前後兩群。整個再隨便轉個方向。 */
    private List<double[]> shape(int n) {
        List<double[]> all = new ArrayList<>();
        double base = rng.nextDouble() * 360, r = size.near + rng.nextDouble() * (size.far - size.near) * 0.6;
        int kind = n < 3 ? 0 : rng.nextInt(3);
        for (int i = 0; i < n; i++) switch (kind) {
            case 0 -> all.add(polar(base + i * 360.0 / n + rng.nextInt(31) - 15, r + rng.nextDouble() * 1.5));
            case 1 -> {
                double x = (i - (n - 1) / 2.0) * size.apart * 0.72, z = (i % 2 == 0 ? -1 : 1) * size.clear * 0.95, t = Math.toRadians(base);
                all.add(new double[]{x * Math.cos(t) - z * Math.sin(t), 1 + x * Math.sin(t) + z * Math.cos(t)});
            }
            default -> all.add(polar(base + i % 2 * 180 + new int[]{0, 58, -58}[i / 2 % 3], r + rng.nextDouble()));
        }
        return all;
    }

    /** 每個角落的主角。一定有一處睡覺、一處放貨，其他混著來，盡量不重複。 */
    private List<Layout.Kind> mains(FileConfiguration c, int n) {
        int tents = Math.max(0, Math.min(3, c.getInt("camp.tents", 3))), wagons = c.getBoolean("camp.wagon", true) ? size == CampSize.LARGE ? 2 : 1 : 0;
        List<Layout.Kind> all = new ArrayList<>();
        if (out.style != null) {
            // 指定樣式的，全部用那一種，留一處給雜事
            Layout.Kind k = out.style.kind;
            int most = k == Layout.Kind.TENT ? tents : k == Layout.Kind.WAGON ? wagons + (wagons > 0 ? 1 : 0) : 9;
            for (int i = 0; i < n; i++) all.add(i < most && (i < 2 || i < n - 1) ? k : Layout.Kind.BEDROLLS);
            for (int i = 0; i < n; i++) if (all.get(i) != k) all.set(i, chores(c).get(i % chores(c).size()));
            return all;
        }
        List<String> on = c.getStringList("camp.styles." + size.id());
        List<Layout.Kind> sleep = new ArrayList<>(List.of(Layout.Kind.BEDROLLS)), cargo = new ArrayList<>(List.of(Layout.Kind.CRATES));
        for (Layout.Style s : Layout.Style.values()) {
            if (!on.isEmpty() && !on.contains(s.id())) continue;
            // 有大件的就讓大件常出現一點
            int times = s == Layout.Style.TENTS ? Math.min(2, tents) : s == Layout.Style.WAGONS ? wagons : 1;
            for (int i = 0; i < times; i++) (s == Layout.Style.TENTS || s == Layout.Style.LEANTO ? sleep : cargo).add(s.kind);
        }
        List<Layout.Kind> life = chores(c);
        for (List<Layout.Kind> l : List.of(sleep, cargo, life)) Collections.shuffle(l, rng);
        List<List<Layout.Kind>> turns = new ArrayList<>(List.of(sleep, cargo));
        Collections.shuffle(turns, rng);
        turns.add(life);
        while (turns.size() < n) turns.add(List.of(sleep, cargo, life).get(rng.nextInt(3)));
        for (int i = 0; i < n; i++) {
            List<Layout.Kind> from = turns.get(i).isEmpty() ? List.of(Layout.Kind.BEDROLLS) : turns.get(i);
            Layout.Kind k = from.get(0);
            if (!turns.get(i).isEmpty()) turns.get(i).remove(0);
            all.add(k);
        }
        return all;
    }

    private static final List<Layout.Kind> SMALL = List.of(Layout.Kind.POT, Layout.Kind.LINE, Layout.Kind.WOODPILE, Layout.Kind.WHEEL, Layout.Kind.TABLE, Layout.Kind.CRATES, Layout.Kind.BAGS);

    /** 設定檔留下的小東西。 */
    private List<Layout.Kind> small(FileConfiguration c) {
        List<String> on = c.getStringList("camp.corners");
        List<Layout.Kind> all = new ArrayList<>(SMALL.stream().filter(k -> !c.isSet("camp.corners") || on.contains(k.id())).toList());
        // 麻袋到處都有
        if (all.contains(Layout.Kind.BAGS)) all.addAll(List.of(Layout.Kind.BAGS, Layout.Kind.BAGS));
        Collections.shuffle(all, rng);
        return all;
    }

    /** 生活的角落：煮飯、晾衣服、劈柴、修輪子、看地圖。 */
    private List<Layout.Kind> chores(FileConfiguration c) {
        List<Layout.Kind> all = new ArrayList<>(small(c).stream().filter(k -> k != Layout.Kind.BAGS && k != Layout.Kind.CRATES).toList());
        return all.isEmpty() ? new ArrayList<>(List.of(Layout.Kind.BEDROLLS)) : all;
    }

    /** 在理想位置附近找一塊最平的地，放主角和小東西。找不到就是 null。 */
    private Nook nook(Layout.Kind main, double[] ideal, List<Layout.Kind> small, int budget, List<Nook> done) {
        Nook best = null;
        double turn = rng.nextInt(81) - 40;
        // 大件多找幾次平地，也可以離理想位置遠一點
        for (int t = 0; t < (main.big() ? 70 : 26); t++) {
            double a = rng.nextDouble() * Math.PI * 2, r = t == 0 ? 0 : rng.nextDouble() * (t < 26 ? 4.5 : 9);
            int x = (int) Math.round(ideal[0] + Math.cos(a) * r), z = (int) Math.round(ideal[1] + Math.sin(a) * r);
            if (Math.abs(x) > W - 2 || Math.abs(z) > D - 2 || Math.hypot(x, z - 1) < size.clear || done.stream().anyMatch(n -> Math.hypot(n.x - x, n.z - z) < size.apart)) continue;
            // 大致面向營火，但每個角落歪一點
            double yaw = Math.toDegrees(Math.atan2(x, 1 - z)) + turn;
            Layout.Prop p = new Layout.Prop(main, x, z, yaw);
            double rough = rough(p, List.of());
            if (rough > 90) continue;
            double score = rough * 4 + r * 0.4;
            if (best != null && score >= best.score) continue;
            List<double[]> stands = new ArrayList<>();
            int side = rng.nextBoolean() ? 1 : -1;
            for (int k : new int[]{side, -side}) for (double lz = main.d + 1; lz < main.d + 2.6; lz += 0.5) {
                double[] s = turn(x, z, yaw, k * 1.2, lz);
                if (p.covers((int) Math.round(s[0]), (int) Math.round(s[1])) || !reached(s[0], s[1]) || Math.hypot(s[0], s[1] - 1) < 3) continue;
                stands.add(s);
                break;
            }
            if (stands.isEmpty()) continue;
            best = new Nook(x, z, yaw, new ArrayList<>(List.of(p)), stands, score);
            if (score < 0.5) break;
        }
        if (best != null) dress(best, small, budget - main.cost);
        return best;
    }

    /** 主角旁邊再放一兩件小東西。 */
    private void dress(Nook n, List<Layout.Kind> small, int budget) {
        Layout.Prop main = n.props.get(0);
        int want = main.kind().cost < 12 ? 2 : rng.nextInt(5) == 0 ? 2 : 1, side = rng.nextBoolean() ? 1 : -1;
        for (Layout.Kind k : new ArrayList<>(small)) {
            if (n.props.size() > want) return;
            if (k == main.kind() || k.cost > budget || n.props.stream().anyMatch(p -> p.kind() == k)) continue;
            for (int s : new int[]{side, -side}) {
                double lx = s * (main.kind().w + k.w + 0.6), turned = main.yaw() + rng.nextInt(61) - 30;
                double[] at = turn(n.x, n.z, n.yaw, lx, rng.nextDouble() * 1.6 - 0.6);
                Layout.Prop p = new Layout.Prop(k, Math.round(at[0]), Math.round(at[1]), turned);
                if (n.stands.stream().anyMatch(q -> p.covers((int) Math.round(q[0]), (int) Math.round(q[1]))) || rough(p, n.props) > 90) continue;
                n.props.add(p);
                budget -= k.cost;
                side = -s;
                break;
            }
        }
    }

    /** 拴牲口的地方：木樁、水槽和乾草。 */
    private void pen(List<Nook> done, int budget, boolean show) {
        for (int t = 0; t < 60; t++) {
            double r = size.clear - 0.8 + rng.nextDouble() * (size.far - size.clear + 1);
            double[] at = polar(rng.nextDouble() * 360, r);
            int x = (int) Math.round(at[0]), z = (int) Math.round(at[1]);
            double apart = t < 40 ? size.apart * 0.8 : 4.6;
            if (Math.abs(x) > W - 2 || Math.abs(z) > D - 2 || done.stream().anyMatch(n -> Math.hypot(n.x - x, n.z - z) < apart)) continue;
            double yaw = Math.toDegrees(Math.atan2(x, 1 - z)) + rng.nextInt(61) - 30;
            boolean open = true;
            for (int i = -1; i <= 1 && open; i++) for (int j = -1; j <= 1 && open; j++) open = reached(x + i, z + j) && free(x + i, z + j);
            if (!open) continue;
            out.posts.add(new double[]{x, z});
            for (int k = 0; k < 4; k++) out.llamas.add(turn(x, z, yaw, k % 2 == 0 ? -1.3 : 1.3, k < 2 ? 0.9 : -0.9));
            for (int side : new int[]{1, -1}) {
                double[] q = turn(x, z, yaw, side * 2.6, -0.4);
                if (out.posts.size() < 2 && free((int) Math.round(q[0]), (int) Math.round(q[1]))) out.posts.add(new double[]{Math.round(q[0]), Math.round(q[1])});
            }
            Layout.Prop trough = new Layout.Prop(Layout.Kind.TROUGH, turn(x, z, yaw, 0, -2.2)[0], turn(x, z, yaw, 0, -2.2)[1], yaw);
            if (show && trough.kind().cost <= budget && rough(trough, List.of()) < 90) out.props.add(trough);
            return;
        }
    }

    /** 外圍巡邏的點，和打架時躲的地方。 */
    private void edges(List<Nook> done) {
        for (int i = 0; i < 12; i++) {
            double a = Math.toRadians(i * 30 + 15);
            for (double k = 1; k > 0.45; k -= 0.12) {
                int x = (int) Math.round(Math.cos(a) * (W - 1) * k), z = (int) Math.round(Math.sin(a) * (D - 1) * k);
                if (!reached(x, z) || out.stands.stream().anyMatch(s -> Math.hypot(s[0] - x, s[1] - z) < 2) || out.rounds.stream().anyMatch(r -> r[0] == x && r[1] == z)) continue;
                out.rounds.add(new int[]{x, z});
                break;
            }
        }
        for (Nook n : done) for (double[] l : new double[][]{{0, -1}, {1, -0.6}, {-1, -0.6}, {1, 0.3}, {-1, 0.3}}) {
            Layout.Kind k = n.props.get(0).kind();
            double[] at = turn(n.x, n.z, n.yaw, l[0] * (k.w + 1.2), l[1] * (k.d + 1.2));
            if (reached(at[0], at[1])) out.hide.add(new int[]{(int) Math.round(at[0]), (int) Math.round(at[1])});
        }
    }
}
