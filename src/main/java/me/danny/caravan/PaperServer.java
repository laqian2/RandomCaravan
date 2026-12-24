package me.danny.caravan;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import io.papermc.paper.event.player.PlayerTradeEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Mob;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.generator.structure.Structure;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.map.MapCursor;

import java.util.List;

/** Paper 的做法。在 Spigot 上不會被載入。 */
final class PaperServer extends Server {
    @Override
    void label(Mob e, String key, String arg) {
        e.customName(arg == null ? Component.translatable("caravan." + key, Lang.text(key))
                : Component.translatable("caravan." + key, Lang.text(key), Component.translatable("caravan." + arg, Lang.text(arg))));
    }

    @Override
    void send(CommandSender to, String[] parts) {
        Component out = Component.text("", NamedTextColor.GRAY);
        for (int i = 0; i < parts.length; i++) out = out.append(i % 2 == 0 ? Component.text(parts[i]) : Component.translatable(parts[i]));
        to.sendMessage(out);
    }

    @Override
    String nameKey(Material m) { return m.translationKey(); }

    @Override
    void conceal(ItemStack bag) {
        bag.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay().addHiddenComponents(DataComponentTypes.BUNDLE_CONTENTS));
    }

    @Override
    ItemStack map(Location from, Structure place, MapCursor.Type icon, String iconId, int radius, String name, String lore) {
        ItemStack item = Bukkit.createExplorerMap(from.getWorld(), from, place, icon, radius, true);
        if (item == null) return null;
        ItemMeta meta = item.getItemMeta();
        meta.displayName(text(name, null));
        meta.lore(List.of(text(lore, NamedTextColor.GRAY)));
        item.setItemMeta(meta);
        return item;
    }

    private static Component text(String key, NamedTextColor color) {
        Component c = (key.startsWith("lang:") ? Component.translatable("caravan." + key.substring(5), Lang.text(key.substring(5))) : Component.text(key)).decoration(TextDecoration.ITALIC, false);
        return color == null ? c : c.color(color);
    }

    @Override
    void listen(CaravanPlugin plugin) { plugin.getServer().getPluginManager().registerEvents(new Trades(plugin), plugin); }

    @Override
    byte[] bytes(ItemStack i) { return i.serializeAsBytes(); }

    static ItemStack read(byte[] b) { return ItemStack.deserializeBytes(b); }

    static final class Trades implements Listener {
        private final CaravanPlugin plugin;

        Trades(CaravanPlugin plugin) { this.plugin = plugin; }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onTrade(PlayerTradeEvent e) {
            if (plugin.active != null && plugin.active.role(e.getVillager().getUniqueId()) != null) plugin.active.traded(plugin.active.keyOf(e.getTrade().getResult()));
        }
    }
}
