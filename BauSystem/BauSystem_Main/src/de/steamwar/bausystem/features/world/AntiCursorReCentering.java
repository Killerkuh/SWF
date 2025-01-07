/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2023  SteamWar.de-Serverteam
 *
 *   This program is free software: you can redistribute it and/or modify
 *   it under the terms of the GNU Affero General Public License as published by
 *   the Free Software Foundation, either version 3 of the License, or
 *   (at your option) any later version.
 *
 *   This program is distributed in the hope that it will be useful,
 *   but WITHOUT ANY WARRANTY; without even the implied warranty of
 *   MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *   GNU Affero General Public License for more details.
 *
 *   You should have received a copy of the GNU Affero General Public License
 *   along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package de.steamwar.bausystem.features.world;

import de.steamwar.Reflection;
import com.comphenix.tinyprotocol.TinyProtocol;
import de.steamwar.bausystem.BauSystem;
import de.steamwar.linkage.Linked;
import de.steamwar.linkage.api.Enable;
import org.bukkit.Bukkit;
import org.bukkit.event.inventory.InventoryType;

@Linked
public class AntiCursorReCentering implements Enable {

    @Override
    public void enable() {
        Class<?> closeWindow = Reflection.getClass("net.minecraft.network.protocol.game.ClientboundContainerClosePacket");
        TinyProtocol.instance.addFilter(closeWindow, (player, object) -> {
            if (player.getOpenInventory().getTopInventory().getType() == InventoryType.CRAFTING) {
                return object;
            }
            Bukkit.getScheduler().runTaskLater(BauSystem.getInstance(), () -> {
                if (player.getOpenInventory().getTopInventory().getType() == InventoryType.CRAFTING) {
                    TinyProtocol.instance.sendPacket(player, object);
                }
            }, 0);
            return null;
        });
    }
}
