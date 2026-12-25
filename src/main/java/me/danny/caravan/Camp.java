package me.danny.caravan;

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

/** 旅行隊過夜的營地：帳篷、攤棚、斜棚、推車、營火、貨車。全部是不存檔、沒有碰撞的展示實體，不會改動地形。座標以錨點腳下中心為原點，+z 是正面，會跟著錨點的 yaw 一起轉。 */
final class Camp {
    static final String TAG = "random_caravan";
    private static final String POST = "stripped_spruce_log", WOOD = "spruce_planks", DARK = "dark_oak_planks", CANVAS = "white_terracotta";

    private final List<Entity> pieces = new ArrayList<>();
    private Location fire;

    void put(Layout.Kind kind, Location at, String cloth) {
        switch (kind) {
            case TENT -> tent(at, cloth);
            case WAGON -> wagon(at);
            case STALL -> stall(at, cloth);
            case LEANTO -> leanTo(at, cloth);
            case CART -> cart(at, cloth);
        }
    }

    /** 攤棚：條紋棚布、前面一張櫃台，商人站在棚子底下。 */
    private void stall(Location at, String cloth) {
        double tilt = Math.toRadians(14);
        for (int side = -1; side <= 1; side += 2) {
            box(at, POST, side * 1.2, 1.2, 1.0, 0.09, 2.4, 0.09);
            box(at, POST, side * 1.2, 1.4, -0.85, 0.09, 2.8, 0.09);
        }
        for (int i = 0; i < 4; i++) {
            String strip = i % 2 == 0 ? cloth : CANVAS;
            double x = (i - 1.5) * 0.66;
            piece(at, strip, x, 2.62, 0.08, 0.66, 0.05, 2.25, tilt, 0, false);
            // 棚子前緣垂下來的布
            box(at, strip, x, 2.23, 1.17, 0.66, 0.26, 0.04);
        }
        box(at, DARK, 0, 0.42, 1.0, 2.2, 0.84, 0.4);
        box(at, WOOD, 0, 0.89, 1.0, 2.4, 0.1, 0.6);
        box(at, "hay_block", -0.75, 1.1, 1.0, 0.34, 0.32, 0.34);
        box(at, "barrel[facing=up]", 0.8, 1.13, 1.0, 0.36, 0.38, 0.36);
    }

    /** 斜棚：前高後低一片布，底下兩個睡袋。 */
    private void leanTo(Location at, String cloth) {
        double tilt = -Math.atan2(1.6, 2.2);
        for (int side = -1; side <= 1; side += 2) {
            box(at, POST, side * 1.55, 1.05, 1.1, 0.1, 2.1, 0.1);
            piece(at, POST, side * 1.55, 1.28, 0, 0.08, 0.08, 2.75, tilt, 0, false);
        }
        box(at, POST, 0, 2.1, 1.1, 3.5, 0.09, 0.09);
        for (int i = -1; i <= 1; i++) piece(at, i == 0 ? CANVAS : cloth, i * 1.08, 1.34, 0, 1.08, 0.05, 2.9, tilt, 0, false);
        for (int side = -1; side <= 1; side += 2) {
            box(at, side < 0 ? cloth : "gray_wool", side * 0.7, 0.08, 0.1, 0.75, 0.14, 1.7);
            box(at, "white_wool", side * 0.7, 0.18, -0.6, 0.6, 0.12, 0.32);
        }
        lantern(at, 0, 1.8, 1.1, 0.5);
    }

    /** 兩輪手推車，載著貨，插一把布傘。車把朝 +x。 */
    private void cart(Location at, String cloth) {
        box(at, WOOD, 0, 0.66, 0, 1.7, 0.1, 1.0);
        for (int side = -1; side <= 1; side += 2) {
            box(at, DARK, 0, 0.86, side * 0.5, 1.7, 0.3, 0.07);
            piece(at, DARK, -0.15, 0.45, side * 0.62, 0.64, 0.64, 0.09, 0, 0, false);
            piece(at, DARK, -0.15, 0.45, side * 0.625, 0.64, 0.64, 0.09, 0, Math.PI / 4, false);
            box(at, POST, -0.15, 0.45, side * 0.66, 0.15, 0.15, 0.12);
            box(at, POST, 1.3, 0.7, side * 0.38, 1.0, 0.08, 0.08);
        }
        box(at, DARK, -0.82, 0.86, 0, 0.07, 0.3, 1.0);
        // 停著的時候撐住車把的腳
        box(at, POST, 1.0, 0.33, 0, 0.09, 0.66, 0.09);
        box(at, "barrel[facing=up]", -0.45, 1.0, -0.15, 0.56, 0.58, 0.56);
        box(at, "hay_block", 0.3, 0.96, 0.12, 0.6, 0.5, 0.56);
        box(at, POST, 0, 1.7, -0.2, 0.08, 2.0, 0.08);
        box(at, cloth, 0, 2.55, -0.2, 2.0, 0.06, 2.0);
        box(at, CANVAS, 0, 2.63, -0.2, 1.4, 0.1, 1.4);
        box(at, cloth, 0, 2.73, -0.2, 0.7, 0.1, 0.7);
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
            // 前後交叉的木桿，尖端露出屋脊
            for (int end = -1; end <= 1; end += 2) {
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
        box(at, cloth, -0.45, 0.09, -0.25, 0.75, 0.16, 1.8);
        box(at, "white_wool", -0.45, 0.2, -0.95, 0.6, 0.12, 0.34);
        lantern(at, 0, high - 0.36, 0.75, 0.5);
    }

    /** 營火和三張圓木座椅。 */
    void fireside(Location at) {
        fire = at.clone().add(0, 0.8, 0);
        piece(at, "campfire[lit=true]", 0, 0.5, 0, 1, 1, 1, 0, 0, true);
        box(at, "spruce_log[axis=x]", 0, 0.2, 1.7, 1.5, 0.4, 0.42);
        box(at, "spruce_log[axis=z]", -1.75, 0.2, 0.1, 0.42, 0.4, 1.4);
        box(at, "spruce_log[axis=z]", 1.75, 0.2, 0.1, 0.42, 0.4, 1.4);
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
        fire = null;
    }

    boolean contains(Entity e) { return pieces.contains(e); }

    // ==================== 積木 ====================

    private void lantern(Location at, double x, double y, double z, double size) {
        piece(at, "lantern[hanging=true]", x, y, z, size, size, size, 0, 0, true);
    }

    private void box(Location at, String block, double x, double y, double z, double sx, double sy, double sz) {
        piece(at, block, x, y, z, sx, sy, sz, 0, 0, false);
    }

    /** x y z 是這塊的中心；rx、rz 是弧度，一次只會用其中一個。 */
    private void piece(Location at, String block, double x, double y, double z, double sx, double sy, double sz, double rx, double rz, boolean glow) {
        // 方塊展示的原點在角落，先算出旋轉後的中心，再推回平移量
        double cx = sx / 2, cy = sy / 2, cz = sz / 2;
        double ox = cx * Math.cos(rz) - cy * Math.sin(rz), t = cx * Math.sin(rz) + cy * Math.cos(rz);
        double oy = t * Math.cos(rx) - cz * Math.sin(rx), oz = t * Math.sin(rx) + cz * Math.cos(rx);
        BlockDisplay d = add(at.getWorld().spawn(at, BlockDisplay.class));
        d.setBlock(Bukkit.createBlockData("minecraft:" + block));
        d.setTransformation(new Transformation(new Vector3f((float) (x - ox), (float) (y - oy), (float) (z - oz)),
                rx != 0 ? new Quaternionf().rotationX((float) rx) : new Quaternionf().rotationZ((float) rz),
                new Vector3f((float) sx, (float) sy, (float) sz), new Quaternionf()));
        if (glow) d.setBrightness(new Display.Brightness(15, 15));
    }

    private <T extends Entity> T add(T e) {
        e.setPersistent(false);
        e.addScoreboardTag(TAG);
        pieces.add(e);
        return e;
    }
}
