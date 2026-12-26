package me.danny.caravan;

import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.TranslatableComponent;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Mob;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/** Spigot 的做法。少數文字只能用設定的語言，不能每位玩家不同。 */
final class SpigotServer extends Server {
    /** Spigot 的名牌只收純文字，所以統一用設定檔的語言。 */
    @Override
    void label(Mob e, String key, String arg) {
        e.setCustomName(arg == null ? Lang.text(key) : String.format(Lang.text(key), Lang.text(arg)));
    }

    @Override
    void send(CommandSender to, String[] parts) {
        BaseComponent out = new TextComponent("");
        out.setColor(ChatColor.GRAY);
        for (int i = 0; i < parts.length; i++) out.addExtra(i % 2 == 0 ? new TextComponent(parts[i]) : new TranslatableComponent(parts[i]));
        to.spigot().sendMessage(out);
    }

    @Override
    String nameKey(Material m) { return m.getTranslationKey(); }

    @Override
    void conceal(ItemStack bag) {
        ItemMeta meta = bag.getItemMeta();
        try {
            meta.addItemFlags(ItemFlag.valueOf("HIDE_BUNDLE_CONTENTS"));
        } catch (IllegalArgumentException old) {
            return;
        }
        bag.setItemMeta(meta);
    }

    /** Spigot 不能直接做任意結構的地圖，所以先找位置，再自己畫上圖示。 */
    /** Spigot 沒有成交事件，改由商團每秒看各項商品的已售次數。 */
    @Override
    void listen(CaravanPlugin plugin) {}

    @Override
    byte[] bytes(ItemStack i) {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        try (BukkitObjectOutputStream out = new BukkitObjectOutputStream(b)) {
            out.writeObject(i);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return b.toByteArray();
    }

    static ItemStack read(byte[] b) {
        try (BukkitObjectInputStream in = new BukkitObjectInputStream(new ByteArrayInputStream(b))) {
            return (ItemStack) in.readObject();
        } catch (IOException | ClassNotFoundException e) {
            throw new IllegalArgumentException(e);
        }
    }
}
