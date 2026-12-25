package me.danny.caravan;

import org.bukkit.HeightMap;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.regex.Pattern;

/**
 * 在已經載入的地形上，往目標找一段走得通的路。一次只算幾格，分散在好幾刻做完，不會卡。
 * 一格深的水涉過去，更深的搭船，不爬超過一格、不進洞、不踩作物，喜歡走小徑，也喜歡旁邊空曠的地方。
 */
final class Route {
    /** 一次找多遠，和最多看幾格。 */
    static final int AHEAD = 30, MOST = 2600;

    private static final class Spot {
        final int x, z;
        final double y;
        double cost;
        Spot from;
        boolean closed, wet;

        Spot(int x, double y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private record Try(Spot spot, double cost, double score) {}

    private final World world;
    private final double goalX, goalZ, start;
    private final Map<Long, Spot> seen = new HashMap<>();
    private final PriorityQueue<Try> todo = new PriorityQueue<>((a, b) -> Double.compare(a.score, b.score));
    private Spot best;
    private int looked;
    private boolean done;
    /** 碰到還沒載入的地方。 */
    boolean edge;

    /** y 是腳底高度。 */
    Route(World world, double x, double y, double z, double goalX, double goalZ) {
        this.world = world;
        this.goalX = goalX;
        this.goalZ = goalZ;
        Spot s = new Spot((int) Math.floor(x), y, (int) Math.floor(z));
        start = far(s);
        best = s;
        seen.put(key(s.x, s.z), s);
        todo.add(new Try(s, 0, start));
    }

    private double far(Spot s) { return Math.hypot(s.x + 0.5 - goalX, s.z + 0.5 - goalZ); }

    private static long key(int x, int z) { return (long) x << 32 | z & 0xffffffffL; }

    private static final int[][] WAYS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    /** 往下看幾格。回傳 true 表示找完了。 */
    boolean run(int budget) {
        while (!done && budget-- > 0) {
            Try t = todo.poll();
            if (t == null || ++looked > MOST) return done = true;
            Spot s = t.spot;
            // 後來找到更近的走法，這筆是舊的
            if (s.closed || t.cost > s.cost) { budget++; looked--; continue; }
            s.closed = true;
            double far = far(s);
            if (far < far(best)) best = s;
            if (start - far >= AHEAD || far < 2) return done = true;
            Spot[] next = new Spot[4];
            int tight = 0;
            for (int i = 0; i < 4; i++) if ((next[i] = step(s, WAYS[i])) == null) tight++;
            for (int i = 0; i < 8; i++) {
                Spot n;
                if (i < 4) n = next[i];
                // 斜走時兩邊都要走得過，才不會切到牆角
                else if (next[WAYS[i][0] > 0 ? 0 : 1] == null || next[WAYS[i][1] > 0 ? 2 : 3] == null) continue;
                else n = step(s, WAYS[i]);
                if (n == null || n.closed) continue;
                double cost = s.cost + (i < 4 ? 1 : 1.414) * (path(n) ? 0.6 : 1) + (n.wet ? s.wet ? 0.6 : 5 : 0) + Math.abs(n.y - s.y) * 0.8 + tight * 0.6;
                if (n.from != null && cost >= n.cost) continue;
                n.from = s;
                n.cost = cost;
                todo.add(new Try(n, cost, cost + far(n) * 1.2));
            }
        }
        return done;
    }

    private Spot step(Spot s, int[] way) {
        int x = s.x + way[0], z = s.z + way[1];
        long k = key(x, z);
        Spot old = seen.get(k);
        if (old != null) return Math.abs(old.y - s.y) <= 1.01 ? old : null;
        if (seen.containsKey(k)) return null;
        if (!world.isChunkLoaded(x >> 4, z >> 4)) {
            edge = true;
            return null;
        }
        double y = foot(world, x, s.y, z);
        if (Double.isNaN(y)) {
            // 從低一點或高一點的鄰格也許上得來，所以只記住完全站不了的
            return null;
        }
        Spot n = new Spot(x, y, z);
        n.wet = world.getBlockAt(x, (int) Math.floor(y + 0.01), z).getType() == Material.WATER;
        seen.put(k, n);
        return n;
    }

    private boolean path(Spot s) { return world.getBlockAt(s.x, (int) Math.ceil(s.y) - 1, s.z).getType() == Material.DIRT_PATH; }

    /** 目標沒有近多少。 */
    boolean stuck() { return start - far(best) < 6 && far(best) > 12; }

    /** 每個轉折點 x、y、z，磨過角。第一點是出發的地方。 */
    List<double[]> path() {
        List<double[]> raw = new ArrayList<>();
        for (Spot s = best; s != null; s = s.from) raw.add(new double[]{s.x + 0.5, s.y, s.z + 0.5});
        Collections.reverse(raw);
        List<double[]> out = new ArrayList<>();
        for (int i = 0; i < raw.size(); i++) {
            double[] b = raw.get(i);
            if (i == 0 || i == raw.size() - 1) { out.add(b); continue; }
            double[] a = raw.get(i - 1), c = raw.get(i + 1);
            out.add(new double[]{(a[0] + b[0] * 2 + c[0]) / 4, b[1], (a[2] + b[2] * 2 + c[2]) / 4});
        }
        return out;
    }

    // ==================== 這格能不能走 ====================

    private static final Pattern FLOOR = Pattern.compile("WATER|LAVA|.*(_LEAVES|FENCE|_GATE|_WALL|_PANE|_BARS|CAMPFIRE|_BED|CHEST|TRAPDOOR|_DOOR)|MAGMA_BLOCK|FARMLAND|CACTUS|BAMBOO|SCAFFOLDING|LILY_PAD|POWDER_SNOW|POINTED_DRIPSTONE|.*AZALEA|HOPPER|.*CAULDRON");
    private static final Pattern FEET = Pattern.compile("WATER|LAVA|.*FIRE|SWEET_BERRY_BUSH|WITHER_ROSE|COBWEB|POWDER_SNOW|.*SEAGRASS|KELP.*|BUBBLE_COLUMN|WHEAT|CARROTS|POTATOES|BEETROOTS|.*_STEM|.*_PLATE|TRIPWIRE|.*RAIL|.*PORTAL|END_GATEWAY|REDSTONE.*|REPEATER|COMPARATOR|TORCHFLOWER_CROP|PITCHER_CROP|LADDER|SCULK.*");
    private static final Map<Material, Integer> KINDS = new HashMap<>();

    /** 1：不能當地面。2：腳不能踏進去。 */
    private static int kind(Material m) {
        Integer k = KINDS.get(m);
        if (k == null) KINDS.put(m, k = (FLOOR.matcher(m.name()).matches() ? 1 : 0) | (FEET.matcher(m.name()).matches() ? 2 : 0));
        return k;
    }

    /** 從 y 那麼高的地方走過來，這格的腳底多高；走不過去就是 NaN。呼叫前要確定區塊已經載入。 */
    static double foot(World w, int x, double y, int z) {
        int by = (int) Math.floor(y + 0.01);
        for (int off : new int[]{0, 1, -1}) {
            Block feet = w.getBlockAt(x, by + off, z);
            Block bed = w.getBlockAt(x, by + off - 1, z);
            if (feet.getType() == Material.WATER) {
                Block air = w.getBlockAt(x, by + off + 1, z);
                if (!air.isPassable() || air.isLiquid() || !w.getBlockAt(x, by + off + 2, z).isPassable()) return Double.NaN;
                // 一格深的水涉過去，更深的搭船；船底略高過水面
                boolean shallow = bed.getType() != Material.WATER;
                double at = shallow ? by + off : by + off + FLOAT;
                if (shallow ? !bed.getType().isSolid() || (kind(bed.getType()) & 1) != 0 : !boats) return Double.NaN;
                return Math.abs(at - y) > 1.01 || roofed(w, x, at, z) ? Double.NaN : at;
            }
            if (bed.getType() == Material.WATER) continue;
            if ((kind(feet.getType()) & 2) != 0) return Double.NaN;
            double at = CaravanPlugin.level(w, x, by + off, z);
            if (Double.isNaN(at) || Math.abs(at - y) > 1.01) continue;
            if ((kind(w.getBlockAt(x, by + off - 1, z).getType()) & 1) != 0 || !feet.isPassable() && (kind(feet.getType()) & 1) != 0) return Double.NaN;
            Block head = w.getBlockAt(x, by + off + 1, z);
            if (!head.isPassable() || head.isLiquid()) return Double.NaN;
            return roofed(w, x, at, z) ? Double.NaN : at;
        }
        return Double.NaN;
    }

    /** 屋裡、山洞裡、橋底下不走；樹下可以。 */
    private static boolean roofed(World w, int x, double at, int z) {
        int top = w.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
        return top > at + 1.5 && !CaravanPlugin.wild(w.getBlockAt(x, top, z).getType());
    }

    /** 坐在船上時，腳比那格水的底部高多少。 */
    private static final double FLOAT = 0.95;
    /** 能不能搭船，由設定決定。 */
    static boolean boats = true;

    /** 這個位置是在深水上，要搭船。 */
    static boolean afloat(World w, double x, double y, double z) {
        int bx = (int) Math.floor(x), by = (int) Math.floor(y), bz = (int) Math.floor(z);
        return w.getBlockAt(bx, by, bz).getType() == Material.WATER && w.getBlockAt(bx, by - 1, bz).getType() == Material.WATER;
    }
}
