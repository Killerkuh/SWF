/*
 * This file is a part of the SteamWar software.
 *
 * Copyright (C) 2020  SteamWar.de-Serverteam
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package de.steamwar.bausystem.region.dynamic;

import de.steamwar.bausystem.region.Region;
import de.steamwar.bausystem.shared.Pair;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

import java.util.Optional;

public class MovementListener implements Listener {

    private static final int tileSize = 19;
    private static final int minTile = -1023;
    private static final int maxTile = 1023;

    public static Pair<Integer, Integer> fromLocation(Location location) {
        int x = (location.getBlockX() + 9) / tileSize;
        int z = (location.getBlockZ() + 9) / tileSize;
        if (location.getX() < -9) x--;
        if (location.getZ() < -9) z--;
        if (x < minTile || z < minTile) return null;
        if (x > maxTile || z > maxTile) return null;
        return new Pair<>(x, z);
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Pair<Integer, Integer> tile = fromLocation(event.getTo());
        Region region = Region.getRegion(event.getTo());
        if (tile != null) {
            event.getPlayer().spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(tile.getKey() + " : " + tile.getValue() + "   " + region.getType()));
        } else {
            event.getPlayer().spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText("NONE   " + region.getType()));
        }
    }
}
