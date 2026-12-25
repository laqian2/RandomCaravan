package me.danny.caravan.api;

import org.bukkit.Location;

/**
 * 一支正在趕路的商團現在的樣子，給其他插件指路用。
 * One caravan on the road right now, so other plugins can point the way.
 *
 * @param at       現在的位置。附近沒人時高度只是估計。 Where it is. The height is a guess while nobody is near.
 * @param goal     要去的地方。 Where it is heading.
 * @param goalName 目的地的名字，用伺服器的語言。 Name of the destination in the server language.
 * @param camped   停下來紮營了。 True while it is camping.
 */
public record Traveler(Location at, Location goal, String goalName, boolean camped) {}
