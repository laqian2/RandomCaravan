package me.danny.caravan;

import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.Locale;
import java.util.regex.Pattern;

/** 商團會去的地方，以及在那裡怎麼找地面。 */
enum Place {
    LAND, OCEAN, NETHER, END;

    static final int NONE = Integer.MIN_VALUE;
    private static final Pattern UNDERWATER = Pattern.compile("WATER|KELP|KELP_PLANT|SEAGRASS|TALL_SEAGRASS|BUBBLE_COLUMN");

    /** 設定檔用的名字。 */
    String id() { return name().toLowerCase(Locale.ROOT); }

    static boolean wet(Material m) { return UNDERWATER.matcher(m.name()).matches(); }

    static Place of(Location at) {
        return switch (at.getWorld().getEnvironment()) {
            case NETHER -> NETHER;
            case THE_END -> END;
            default -> wet(at.getWorld().getBlockAt(at.getBlockX(), at.getBlockY(), at.getBlockZ()).getType()) ? OCEAN : LAND;
        };
    }

    /** 這一柱的地面高度（最高的實心方塊），沒有就回傳 NONE。near 和 range 只有地獄用得到，因為上面還有天花板。 */
    int ground(World w, int x, int z, int near, int range) {
        switch (this) {
            case OCEAN -> {
                int y = w.getHighestBlockYAt(x, z, HeightMap.OCEAN_FLOOR);
                // 至少 6 格深，帳篷才不會露出水面
                return wet(w.getBlockAt(x, y + 1, z).getType()) && wet(w.getBlockAt(x, y + 6, z).getType()) ? y : NONE;
            }
            case NETHER -> {
                int clear = 0;
                for (int y = near + range + 5; y >= near - range; y--) {
                    Block b = w.getBlockAt(x, y, z);
                    if (b.isPassable() && !b.isLiquid()) clear++;
                    else if (clear >= 5 && b.getType().isSolid()) return y;
                    else clear = 0;
                }
                return NONE;
            }
            default -> {
                int y = w.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING);
                // 終界外圍是虛空
                return this == END && !w.getBlockAt(x, y, z).getType().isSolid() ? NONE : y;
            }
        }
    }
}
