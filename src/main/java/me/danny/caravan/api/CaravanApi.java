package me.danny.caravan.api;

import me.danny.caravan.CaravanPlugin;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/** 給其他插件用的入口。 For other plugins. */
public final class CaravanApi {
    private CaravanApi() {}

    /**
     * 做一件商團的商品：items 資料夾的類別（box、charm、horse……）、lucky-bag 福袋、gear rare 詞條裝備。
     * Makes one caravan item: a category from the items folder, lucky-bag, or gear with a tier such as "gear rare".
     *
     * @return 沒有這種東西，或伺服器關掉了，就回傳 null。 Null if unknown or switched off.
     */
    public static ItemStack item(String what) { return JavaPlugin.getPlugin(CaravanPlugin.class).make(what); }

    /** 所有正在趕路的商團，沒有就是空的。 Every caravan on the road, empty if there is none. */
    public static java.util.List<Traveler> travelers() { return JavaPlugin.getPlugin(CaravanPlugin.class).travelers(); }
}
