package me.danny.caravan.api;

import org.bukkit.Location;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.MerchantRecipe;

import java.util.ArrayList;
import java.util.List;

/**
 * 商團進貨時觸發，其他插件可以在這時加一位自己的商人。
 * Fired when the caravan stocks up. Other plugins can add a merchant of their own here.
 *
 * <p>客座商人身上有 {@code caravan_guest_<id>} 標籤，用來認出自己的那位。
 * Guest merchants carry the scoreboard tag {@code caravan_guest_<id>}.
 */
public final class CaravanStockEvent extends Event {
    /** 大營最多幾位，中營 2 位、小營 1 位，多的不會出現。 Most in a full camp. Medium takes 2, small takes 1. */
    public static final int MOST = 3;
    public static final String TAG = "caravan_guest_";
    private static final HandlerList HANDLERS = new HandlerList();

    public record Stall(String id, String name, List<MerchantRecipe> trades) {}

    private final Location camp;
    private final String theme;
    private final List<Stall> stalls = new ArrayList<>();

    public CaravanStockEvent(Location camp, String theme) {
        this.camp = camp;
        this.theme = theme;
    }

    /** 營地中心。 Centre of the camp. */
    public Location getCamp() { return camp.clone(); }

    /** 這趟的生態域主題，例如 ocean；沒有就是 null。 Biome theme of this visit, or null. */
    public String getTheme() { return theme; }

    /** id 只能用小寫英文、數字和底線。沒有商品就不會出現。 */
    public void addStall(String id, String name, List<MerchantRecipe> trades) {
        if (!id.matches("[a-z0-9_]+")) throw new IllegalArgumentException("stall id: " + id);
        if (!trades.isEmpty()) stalls.add(new Stall(id, name, List.copyOf(trades)));
    }

    public List<Stall> getStalls() { return List.copyOf(stalls); }

    @Override
    public HandlerList getHandlers() { return HANDLERS; }

    public static HandlerList getHandlerList() { return HANDLERS; }
}
