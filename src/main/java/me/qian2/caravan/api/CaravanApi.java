package me.qian2.caravan.api;

import me.qian2.caravan.CaravanPlugin;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/** 給其他插件用的入口。 For other plugins. */
public final class CaravanApi {
    private CaravanApi() {}

    /**
     * 做一件商團的商品：items 資料夾的類別（box、charm、horse……）、lucky-bag 福袋、gear rare 詞條裝備。
     * 類別後面可以加代號指定哪一件，例如 compass caravan。
     * Makes one caravan item: a category from the items folder, lucky-bag, or gear with a tier such as "gear rare".
     * Add an id after the category for one exact item, such as "compass caravan".
     *
     * @return 沒有這種東西，或伺服器關掉了，就回傳 null。 Null if unknown or switched off.
     */
    public static ItemStack item(String what) { return JavaPlugin.getPlugin(CaravanPlugin.class).make(what); }

    /** 所有正在趕路的商團，沒有就是空的。 Every caravan on the road, empty if there is none. */
    public static java.util.List<Traveler> travelers() { return JavaPlugin.getPlugin(CaravanPlugin.class).travelers(); }
}
