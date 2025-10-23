/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2025 SteamWar.de-Serverteam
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

package de.steamwar.bausystem.features.autostart;

import de.steamwar.bausystem.Permission;
import de.steamwar.bausystem.linkage.specific.BauGuiItem;
import de.steamwar.linkage.Linked;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

@Linked
public class AutoStartGuiItem extends BauGuiItem {

    public AutoStartGuiItem() {
        super(24);
    }

    @Override
    public ItemStack getItem(Player player) {
        ItemStack itemStack = AutostartListener.getWandItem(player);
        itemStack.setType(Material.FIREWORK_STAR);
        return itemStack;
    }

    @Override
    public boolean click(ClickType click, Player p) {
        p.closeInventory();
        p.performCommand("timer");
        return false;
    }

    @Override
    public Permission permission() {
        return Permission.BUILD;
    }
}
