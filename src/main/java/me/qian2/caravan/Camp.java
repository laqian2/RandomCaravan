package me.qian2.caravan;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** 旅行隊過夜的營地：帳篷、斜棚、推車、營火、貨車。全部是不存檔、沒有碰撞的展示實體，不會改動地形。座標以錨點腳下中心為原點，+z 是正面，會跟著錨點的 yaw 一起轉。 */
final class Camp {
    static final String TAG = "random_caravan";
    private static final String POST = "stripped_spruce_log", WOOD = "spruce_planks", DARK = "dark_oak_planks", CANVAS = "white_terracotta";

    private final List<Entity> pieces = new ArrayList<>();
    /** 會轉的輪子，每輪兩塊，交叉成八角形。 */
    private final List<BlockDisplay> wheels = new ArrayList<>();
    private Location fire;

    /** rng 決定小地方的變化，同一座營地每次都一樣。 */
    void put(Layout.Kind kind, Location at, String cloth, java.util.Random rng) {
        switch (kind) {
            case TENT -> tent(at, cloth);
            case WAGON -> wagon(at);
            case LEANTO -> leanTo(at, cloth);
            case CART -> cart(at, cloth);
            case BEDROLLS -> bedrolls(at, cloth, rng);
            case CRATES -> crates(at, rng);
            case BAGS -> bags(at, rng);
            case POT -> pot(at, rng);
            case LINE -> line(at, cloth, rng);
            case WOODPILE -> woodpile(at, rng);
            case WHEEL -> wheel(at, rng);
            case TABLE -> table(at, rng);
            case TROUGH -> trough(at);
        }
    }

    /** 這個位置的地面比錨點低多少；一樣高或更高就是 0。x、z 以擺設自己為準。 */
    private static double gap(Location at, double x, double z) {
        double t = Math.toRadians(at.getYaw());
        Location g = CaravanPlugin.surface(at.getWorld(), at.getX() + x * Math.cos(t) - z * Math.sin(t), at.getZ() + x * Math.sin(t) + z * Math.cos(t), at.getY());
        return g == null ? 0 : Math.max(0, Math.min(3, at.getY() - g.getY()));
    }

    /** 這一小塊範圍裡最低的地面，比錨點低多少。 */
    private static double deepest(Location at, double x, double z, double rx, double rz) {
        double down = 0;
        for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) down = Math.max(down, gap(at, x + i * rx, z + k * rz));
        return down;
    }

    /** 一根站到地上的木桿，high 是桿頂。 */
    private void leg(Location at, double x, double high, double z, double thick) {
        double down = deepest(at, x, z, 0.12, 0.12);
        box(at, POST, x, (high - down) / 2, z, thick, high + down, thick);
    }

    /** 地面比較低的那邊，布往下多垂一段。 */
    private void hem(Location at, String cloth, double x, double z, double wx, double wz) {
        // 一段布會跨過好幾格，照最低的那格垂；多出來的埋在土裡看不到
        double down = deepest(at, x, z, wx / 2 + 0.05, wz / 2 + 0.05);
        if (down > 0.05) box(at, cloth, x, -down / 2, z, wx, down, wz);
    }

    /** 輪子底下墊木頭，車才是平的。 */
    private void chock(Location at, double x, double z) {
        double down = gap(at, x, z);
        if (down > 0.05) box(at, "spruce_log", x, -down / 2, z, 0.44, down, 0.44);
    }

    // ==================== 小東西 ====================

    /** 直接放在地上的一塊，lift 是墊高多少。 */
    private void on(Location at, String block, double x, double z, double sx, double sy, double sz, double lift) {
        box(at, block, x, sy / 2 + lift - gap(at, x, z), z, sx, sy, sz);
    }

    /** 麻袋：袋身和綁起來的袋口。 */
    private void sack(Location at, double x, double z, double size) {
        on(at, "packed_mud", x, z, size, size * 1.05, size * 0.9, 0);
        on(at, "packed_mud", x, z, size * 0.4, size * 0.24, size * 0.36, size * 1.05);
    }

    private void bags(Location at, java.util.Random rng) {
        double m = rng.nextBoolean() ? 1 : -1;
        sack(at, m * -0.3, 0.05, 0.52);
        sack(at, m * 0.28, -0.12, 0.44);
        sack(at, m * 0.1, 0.42, 0.36);
    }

    private static final String[] ROLLS = {"gray_wool", "brown_wool", "light_gray_wool"};

    /** 露天睡袋，兩三個並排，旁邊一個收起來的捲。 */
    private void bedrolls(Location at, String cloth, java.util.Random rng) {
        int n = 2 + rng.nextInt(2);
        for (int i = 0; i < n; i++) {
            double x = (i - (n - 1) / 2.0) * 1.0, z = rng.nextDouble() * 0.3 - 0.15;
            on(at, i == 0 ? cloth : ROLLS[rng.nextInt(ROLLS.length)], x, z, 0.72, 0.14, 1.6, 0.01);
            // 枕頭跟著睡袋，不看自己底下的地面
            box(at, "white_wool", x, 0.2 - gap(at, x, z), z - 0.62, 0.56, 0.12, 0.3);
        }
        if (n == 2) on(at, "brown_wool", 1.25, -0.5, 0.34, 0.34, 0.7, 0);
    }

    /** 卸下來的貨：木桶、木箱和麻袋。 */
    private void crates(Location at, java.util.Random rng) {
        double m = rng.nextBoolean() ? 1 : -1;
        on(at, "barrel[facing=up]", m * -0.75, -0.2, 0.78, 0.8, 0.78, 0);
        on(at, WOOD, m * 0.2, -0.3, 0.86, 0.62, 0.72, 0);
        on(at, DARK, m * 0.2, -0.3, 0.9, 0.07, 0.76, 0.28);
        if (rng.nextBoolean()) on(at, "barrel[facing=south]", m * 0.15, -0.3, 0.6, 0.6, 0.6, 0.63);
        else on(at, "hay_block", m * 0.2, -0.3, 0.62, 0.5, 0.6, 0.63);
        sack(at, m * 0.98, 0.1, 0.46);
        if (rng.nextInt(3) > 0) on(at, "barrel[facing=east]", m * -0.55, 0.62, 0.62, 0.6, 0.56, 0);
    }

    /** 三腳架吊著一鍋湯。 */
    private void pot(Location at, java.util.Random rng) {
        double tilt = Math.toRadians(19);
        for (int side = -1; side <= 1; side += 2) piece(at, POST, side * 0.29, 0.82, 0.12, 0.08, 1.75, 0.08, 0, side * tilt, false);
        piece(at, POST, 0, 0.82, -0.28, 0.08, 1.75, 0.08, tilt, 0, false);
        // 哪隻腳踩空就接長
        for (double[] foot : new double[][]{{-0.58, 0.12}, {0.58, 0.12}, {0, -0.57}}) if (deepest(at, foot[0], foot[1], 0.08, 0.08) > 0.05) leg(at, foot[0], 0.04, foot[1], 0.08);
        piece(at, "campfire[lit=true]", 0, 0.28 - gap(at, 0, 0), 0, 0.56, 0.56, 0.56, 0, 0, true);
        box(at, "cauldron", 0, 0.72, 0, 0.5, 0.5, 0.5);
        box(at, rng.nextBoolean() ? "brown_mushroom_block" : "orange_terracotta", 0, 0.86, 0, 0.36, 0.03, 0.36);
        box(at, DARK, 0, 1.22, 0, 0.035, 0.6, 0.035);
        double m = rng.nextBoolean() ? 1 : -1;
        on(at, "spruce_log", m * 0.86, 0.35, 0.4, 0.36, 0.4, 0);
    }

    /** 兩根木桿拉一條繩，晾著毯子和衣服。 */
    private void line(Location at, String cloth, java.util.Random rng) {
        for (int side = -1; side <= 1; side += 2) leg(at, side * 1.7, 1.75, 0, 0.1);
        box(at, "white_wool", 0, 1.64, 0, 3.4, 0.03, 0.03);
        String[] hang = {cloth, "white_wool", ROLLS[rng.nextInt(ROLLS.length)]};
        int from = rng.nextInt(3);
        double x = -1.1;
        for (int i = 0; i < 3; i++) {
            double w = 0.45 + rng.nextDouble() * 0.35, h = 0.5 + rng.nextDouble() * 0.4;
            box(at, hang[(from + i) % 3], x, 1.65 - h / 2, 0, w, h, 0.05);
            x += 1.0 + rng.nextDouble() * 0.15;
        }
    }

    /** 劈好的柴，和砍到一半的木墩。 */
    private void woodpile(Location at, java.util.Random rng) {
        double m = rng.nextBoolean() ? 1 : -1;
        String log = rng.nextBoolean() ? "spruce_log[axis=z]" : "oak_log[axis=z]";
        double[] low = new double[3];
        for (int row = 0; row < 3; row++) for (int i = 0; i < 3 - row; i++) {
            double x = m * (-0.7 + (i - (2 - row) / 2.0) * 0.36);
            // 上面的木頭靠在下面比較高的那根
            low[i] = row == 0 ? gap(at, x, 0) : Math.min(low[i], low[i + 1]);
            box(at, log, x, 0.16 + row * 0.31 - low[i], 0, 0.33, 0.32, 1.0);
        }
        on(at, "oak_log", m * 0.75, 0.1, 0.52, 0.44, 0.52, 0);
        double down = gap(at, m * 0.75, 0.1);
        piece(at, POST, m * 0.92, 0.72 - down, 0.1, 0.06, 0.7, 0.06, 0, -m * Math.toRadians(35), false);
        box(at, "iron_block", m * 0.76, 0.49 - down, 0.1, 0.26, 0.16, 0.05);
    }

    /** 修到一半的車輪，靠在木箱上。 */
    private void wheel(Location at, java.util.Random rng) {
        double m = rng.nextBoolean() ? 1 : -1;
        on(at, WOOD, m * -0.35, -0.3, 0.7, 0.55, 0.5, 0);
        double down = gap(at, m * -0.2, 0.05);
        for (int k = 0; k < 2; k++) piece(at, DARK, m * -0.2, 0.44 - down, 0.03 + k * 0.005, 0.62, 0.62, 0.09, 0, k * Math.PI / 4, false);
        box(at, POST, m * -0.2, 0.44 - down, 0.08, 0.15, 0.15, 0.12);
        on(at, "spruce_log", m * 0.75, 0.1, 0.42, 0.38, 0.42, 0);
        for (int i = 0; i < 2; i++) on(at, WOOD, m * 0.25 + i * 0.05, 0.55 - i * 0.12, 1.1, 0.06, 0.16, i * 0.06);
        box(at, "iron_block", m * 0.75, 0.42 - gap(at, m * 0.75, 0.1), 0.1, 0.24, 0.08, 0.1);
    }

    /** 木箱當桌子，攤著一張地圖，點一根蠟燭，兩邊是木墩。 */
    private void table(Location at, java.util.Random rng) {
        on(at, "barrel[facing=up]", 0, 0, 0.6, 0.52, 0.6, 0);
        double down = gap(at, 0, 0);
        box(at, WOOD, 0, 0.55 - down, 0, 1.15, 0.07, 0.8);
        box(at, CANVAS, -0.12, 0.592 - down, 0.04, 0.62, 0.012, 0.5);
        piece(at, "candle[candles=" + (1 + rng.nextInt(3)) + ",lit=true]", 0.4, 0.835 - down, -0.2, 0.5, 0.5, 0.5, 0, 0, true);
        for (int side = -1; side <= 1; side += 2) on(at, "spruce_log", side * 1.02, 0.1 * side, 0.42, 0.38, 0.42, 0);
    }

    /** 水槽和一捆乾草。 */
    private void trough(Location at) {
        on(at, WOOD, -0.45, 0, 1.4, 0.12, 0.6, 0.06);
        double down = gap(at, -0.45, 0);
        for (int side = -1; side <= 1; side += 2) {
            box(at, DARK, -0.45, 0.28 - down, side * 0.28, 1.4, 0.36, 0.07);
            box(at, DARK, -0.45 + side * 0.68, 0.24 - down, 0, 0.07, 0.48, 0.6);
        }
        box(at, "light_blue_stained_glass", -0.45, 0.36 - down, 0, 1.3, 0.02, 0.5);
        on(at, "hay_block", 0.85, 0, 0.8, 0.7, 0.8, 0);
    }

    private Entity post;

    /** 拴牲口的木樁。原點放在樁頂，繩子才會綁在上面。 */
    void post(Location at) {
        Location top = at.clone().add(0, 0.95, 0);
        box(top, POST, 0, -0.43, 0, 0.16, 1.06, 0.16);
        post = pieces.get(pieces.size() - 1);
        box(top, DARK, 0, 0.0, 0, 0.24, 0.1, 0.24);
    }

    Entity lastPost() { return post; }

    /** 斜棚：前高後低一片布，底下兩個睡袋。 */
    private void leanTo(Location at, String cloth) {
        // 布從前面的橫桿一路拉到後面的地上
        double high = 2.1, front = 1.1, back = -1.5, run = front - back, len = Math.hypot(high, run), tilt = -Math.atan2(high, run), mid = (front + back) / 2;
        for (int side = -1; side <= 1; side += 2) {
            leg(at, side * 1.55, high, front, 0.1);
            piece(at, POST, side * 1.55, high / 2 - 0.05, mid, 0.08, 0.08, len, tilt, 0, false);
            // 釘在地上的短木樁
            leg(at, side * 1.55, 0.22, back, 0.1);
        }
        box(at, POST, 0, high, front, 3.5, 0.09, 0.09);
        for (int i = -1; i <= 1; i++) {
            String c = i == 0 ? CANVAS : cloth;
            piece(at, c, i * 1.08, high / 2, mid, 1.08, 0.05, len, tilt, 0, false);
            hem(at, c, i * 1.08, back, 1.08, 0.05);
        }
        for (int side = -1; side <= 1; side += 2) {
            double down = gap(at, side * 0.7, 0.1);
            box(at, side < 0 ? cloth : "gray_wool", side * 0.7, 0.08 - down, 0.2, 0.75, 0.14, 1.5);
            box(at, "white_wool", side * 0.7, 0.18 - down, -0.4, 0.6, 0.12, 0.32);
        }
        lantern(at, 0, 1.8, 1.1, 0.5);
    }

    /** 兩輪手推車，載著貨，車後睡一個人。車把朝 +x。 */
    private void cart(Location at, String cloth) {
        box(at, WOOD, 0, 0.66, 0, 1.7, 0.1, 1.0);
        for (int side = -1; side <= 1; side += 2) {
            box(at, DARK, 0, 0.86, side * 0.5, 1.7, 0.3, 0.07);
            piece(at, DARK, -0.15, 0.45, side * 0.62, 0.64, 0.64, 0.09, 0, 0, false);
            piece(at, DARK, -0.15, 0.45, side * 0.625, 0.64, 0.64, 0.09, 0, Math.PI / 4, false);
            chock(at, -0.15, side * 0.62);
            box(at, POST, -0.15, 0.45, side * 0.66, 0.15, 0.15, 0.12);
            box(at, POST, 1.3, 0.7, side * 0.38, 1.0, 0.08, 0.08);
        }
        box(at, DARK, -0.82, 0.86, 0, 0.07, 0.3, 1.0);
        // 停著的時候撐住車把的腳
        leg(at, 1.0, 0.66, 0, 0.09);
        box(at, "barrel[facing=up]", -0.45, 1.0, -0.15, 0.56, 0.58, 0.56);
        box(at, "hay_block", 0.3, 0.96, 0.12, 0.6, 0.5, 0.56);
        // 貨上蓋一塊布，車把掛盞燈，後面鋪睡袋
        box(at, cloth, 0.3, 1.23, 0.12, 0.7, 0.05, 0.66);
        lantern(at, 1.75, 0.45, 0.38, 0.45);
        double down = gap(at, 0, -1.25);
        box(at, cloth, 0, 0.08 - down, -1.25, 1.7, 0.14, 0.7);
        box(at, "white_wool", -0.65, 0.18 - down, -1.25, 0.32, 0.12, 0.56);
    }

    /** A 字帳篷：正面朝向錨點的 yaw，裡面有床鋪和一盞吊燈。 */
    void tent(Location at, String cloth) {
        double half = 1.3, high = 2.1, slope = Math.hypot(half, high), tilt = Math.atan2(high, half);
        for (int side = -1; side <= 1; side += 2) {
            for (int k = 0; k < 2; k++) {
                // 從屋脊往下的第 k 段
                double along = slope * (k + 0.5) / 2, x = side * Math.cos(tilt) * along, y = high - Math.sin(tilt) * along;
                for (int z = -1; z <= 1; z++) {
                    piece(at, z == 0 ? CANVAS : cloth, x, y, z * 0.95, slope / 2, 0.06, 0.95, 0, -side * tilt, false);
                }
            }
            for (int z = -1; z <= 1; z++) hem(at, z == 0 ? CANVAS : cloth, side * (half - 0.03), z * 0.95, 0.06, 0.95);
            // 前後交叉的木桿，尖端露出屋脊
            for (int end = -1; end <= 1; end += 2) {
                if (deepest(at, side * (half + 0.05), end * 1.46, 0.12, 0.12) > 0.05) leg(at, side * (half + 0.05), 0.05, end * 1.46, 0.09);
                double mid = slope / 2 - 0.12;
                piece(at, POST, side * Math.cos(tilt) * mid, high - Math.sin(tilt) * mid, end * 1.46, slope + 0.42, 0.09, 0.09, 0, -side * tilt, false);
            }
        }
        box(at, POST, 0, high + 0.02, 0, 0.09, 0.09, 3.2);
        // 背面布牆，往上逐段變窄
        for (int k = 0; k < 6; k++) {
            double top = high * (k + 1) / 6;
            // 寬度取這段的上緣，才不會從斜面穿出來；最頂端由屋脊蓋住
            if (k < 5) box(at, CANVAS, 0, top - high / 12, -1.36, 2 * half * (1 - top / high), high / 6, 0.05);
        }
        for (int x = -1; x <= 1; x++) hem(at, CANVAS, x * 0.86, -1.36, 0.86, 0.05);
        double down = gap(at, -0.45, -0.25);
        box(at, cloth, -0.45, 0.09 - down, -0.25, 0.75, 0.16, 1.8);
        box(at, "white_wool", -0.45, 0.2 - down, -0.95, 0.6, 0.12, 0.34);
        lantern(at, 0, high - 0.36, 0.75, 0.5);
    }

    /** 營火和三張圓木座椅。 */
    void fireside(Location at) {
        fire = at.clone().add(0, 0.8, 0);
        piece(at, "campfire[lit=true]", 0, 0.5, 0, 1, 1, 1, 0, 0, true);
        box(at, "spruce_log[axis=x]", 0, 0.2 - gap(at, 0, 1.7), 1.7, 1.5, 0.4, 0.42);
        for (int side = -1; side <= 1; side += 2) box(at, "spruce_log[axis=z]", side * 1.75, 0.2 - gap(at, side * 1.75, 0.1), 0.1, 0.42, 0.4, 1.4);
    }

    /** 有布篷的貨車，車身沿 x 方向。 */
    void wagon(Location at) {
        for (int i = -1; i <= 1; i++) {
            box(at, WOOD, i * 0.95, 0.74, 0, 0.95, 0.12, 1.5);
            for (int side = -1; side <= 1; side += 2) {
                box(at, DARK, i * 0.95, 0.98, side * 0.74, 0.95, 0.36, 0.07);
                box(at, CANVAS, i * 0.95, 1.5, side * 0.72, 0.95, 0.7, 0.05);
                // 兩片斜頂
                piece(at, CANVAS, i * 0.95, 2.04, side * 0.37, 0.95, 0.05, 0.86, side * Math.toRadians(27), 0, false);
            }
        }
        for (int x = -1; x <= 1; x += 2) for (int z = -1; z <= 1; z += 2) {
            // 兩片正方形錯開 45 度，看起來接近圓輪
            piece(at, DARK, x * 0.95, 0.42, z * 0.86, 0.62, 0.62, 0.09, 0, 0, false);
            piece(at, DARK, x * 0.95, 0.42, z * 0.865, 0.62, 0.62, 0.09, 0, Math.PI / 4, false);
            box(at, POST, x * 0.95, 0.42, z * 0.9, 0.16, 0.16, 0.12);
            chock(at, x * 0.95, z * 0.86);
        }
        box(at, POST, 2.0, 0.6, 0, 1.2, 0.1, 0.1);
        box(at, "barrel[facing=up]", -0.9, 1.1, 0, 0.62, 0.62, 0.62);
        box(at, "hay_block", 0.1, 1.1, 0.2, 0.62, 0.6, 0.62);
    }

    /** 每秒一縷煙。 */
    void tick() {
        if (fire != null) fire.getWorld().spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, fire, 0, 0, 0.07, 0, 1);
    }

    void remove() {
        for (Entity e : pieces) e.remove();
        pieces.clear();
        wheels.clear();
        cart.clear();
        fire = null;
    }

    boolean contains(Entity e) { return pieces.contains(e); }

    // ==================== 路上的推車 ====================

    /** 羊駝拉的兩輪車，車頭朝 +z，原點在輪軸正下方。每一塊的原點都一樣，所以一起移動就不會散開。 */
    void roadCart(Location ground) {
        int from = pieces.size();
        // 光線看的是展示實體在哪一格。上坡時原點會滑進土裡，整台變黑，所以放高一格、造型往下畫
        Location at = ground.clone().add(0, LIFT, 0);
        down = LIFT;
        box(at, WOOD, 0, 0.66, 0, 1.0, 0.1, 1.7);
        for (int side = -1; side <= 1; side += 2) {
            box(at, DARK, side * 0.5, 0.86, 0, 0.07, 0.3, 1.7);
            box(at, POST, side * 0.38, 0.72, 1.45, 0.08, 0.08, 1.3);
            for (int k = 0; k < 2; k++) {
                piece(at, DARK, side * (0.62 + k * 0.005), 0.32, 0, 0.09, 0.56, 0.56, k * Math.PI / 4, 0, false);
                wheels.add((BlockDisplay) pieces.get(pieces.size() - 1));
            }
        }
        box(at, DARK, 0, 0.86, -0.82, 1.0, 0.3, 0.07);
        box(at, "barrel[facing=up]", -0.18, 1.0, -0.45, 0.56, 0.58, 0.56);
        box(at, "hay_block", 0.12, 0.96, 0.3, 0.62, 0.5, 0.6);
        lantern(at, 0, 0.45, -0.98, 0.42);
        down = 0;
        cart.addAll(pieces.subList(from, pieces.size()));
        for (Entity e : cart) ((Display) e).setTeleportDuration(3);
        for (BlockDisplay w : wheels) w.setInterpolationDuration(3);
    }

    /** 小船：船底、兩舷、船頭船尾。w、len 是裡面多寬多長，原點是乘客的腳底，船頭朝 +z。 */
    List<Entity> boat(Location at, double w, double len) {
        int from = pieces.size();
        box(at, DARK, 0, -0.04, 0, w, 0.08, len);
        for (int side = -1; side <= 1; side += 2) {
            box(at, WOOD, side * (w / 2 + 0.05), 0.08, 0, 0.1, 0.4, len);
            // 船頭船尾窄一點，才不像木箱
            box(at, WOOD, 0, 0.1, side * (len / 2 + 0.09), w * 0.72, 0.44, 0.18);
        }
        List<Entity> boat = new ArrayList<>(pieces.subList(from, pieces.size()));
        for (Entity e : boat) ((Display) e).setTeleportDuration(3);
        return boat;
    }

    void scrap(List<Entity> boat) {
        boat.forEach(Entity::remove);
        pieces.removeAll(boat);
    }

    private final List<Entity> cart = new ArrayList<>();

    /** 每三刻叫一次，中間由玩家的遊戲自己補滑順。turn 是輪子轉了幾弧度。 */
    void drive(Location ground, double turn) {
        Location at = ground.clone().add(0, LIFT, 0);
        for (Entity e : cart) e.teleport(at);
        for (int i = 0; i < wheels.size(); i++) {
            BlockDisplay w = wheels.get(i);
            w.setInterpolationDelay(0);
            w.setTransformation(shape((i < 2 ? -1 : 1) * (0.62 + i % 2 * 0.005), 0.32 - LIFT, 0, 0.09, 0.56, 0.56, turn % (Math.PI * 2) + i % 2 * Math.PI / 4, 0));
        }
    }

    // ==================== 積木 ====================

    private static final int LIFT = 1;
    /** 正在擺的東西，實體比造型高多少。 */
    private double down;

    private void lantern(Location at, double x, double y, double z, double size) {
        piece(at, "lantern[hanging=true]", x, y, z, size, size, size, 0, 0, true);
    }

    private void box(Location at, String block, double x, double y, double z, double sx, double sy, double sz) {
        piece(at, block, x, y, z, sx, sy, sz, 0, 0, false);
    }

    /** x y z 是這塊的中心；rx、rz 是弧度，一次只會用其中一個。 */
    private void piece(Location at, String block, double x, double y, double z, double sx, double sy, double sz, double rx, double rz, boolean glow) {
        BlockDisplay d = add(at.getWorld().spawn(at, BlockDisplay.class));
        d.setBlock(Bukkit.createBlockData("minecraft:" + block));
        d.setTransformation(shape(x, y - down, z, sx, sy, sz, rx, rz));
        if (glow) d.setBrightness(new Display.Brightness(15, 15));
    }

    private static Transformation shape(double x, double y, double z, double sx, double sy, double sz, double rx, double rz) {
        // 方塊展示的原點在角落，先算出旋轉後的中心，再推回平移量
        double cx = sx / 2, cy = sy / 2, cz = sz / 2;
        double ox = cx * Math.cos(rz) - cy * Math.sin(rz), t = cx * Math.sin(rz) + cy * Math.cos(rz);
        double oy = t * Math.cos(rx) - cz * Math.sin(rx), oz = t * Math.sin(rx) + cz * Math.cos(rx);
        return new Transformation(new Vector3f((float) (x - ox), (float) (y - oy), (float) (z - oz)),
                rx != 0 ? new Quaternionf().rotationX((float) rx) : new Quaternionf().rotationZ((float) rz),
                new Vector3f((float) sx, (float) sy, (float) sz), new Quaternionf());
    }

    private <T extends Entity> T add(T e) {
        e.setPersistent(false);
        e.addScoreboardTag(TAG);
        pieces.add(e);
        return e;
    }
}
