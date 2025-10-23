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

package de.steamwar.bausystem.features.region.items;

import de.steamwar.bausystem.BauSystem;
import de.steamwar.bausystem.Permission;
import de.steamwar.bausystem.features.region.TestblockCommand;
import de.steamwar.bausystem.linkage.specific.BauGuiItem;
import de.steamwar.inventory.SWItem;
import de.steamwar.inventory.SchematicSelector;
import de.steamwar.linkage.Linked;
import de.steamwar.linkage.LinkedInstance;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

@Linked
public class TestblockBauGuiItem extends BauGuiItem {

    @LinkedInstance
    public TestblockCommand testblockCommand;

    public TestblockBauGuiItem() {
        super(5);
    }

    @Override
    public ItemStack getItem(Player player) {
        return new SWItem(Material.END_STONE, BauSystem.MESSAGE.parse("REGION_ITEM_TESTBLOCK", player)).getItemStack();
    }

    @Override
    public boolean click(ClickType click, Player p) {
        if (click == ClickType.LEFT) {
            p.closeInventory();
            testblockCommand.schematicTestblockCommand(p);
        } else {
            SchematicSelector selector = new SchematicSelector(p, SchematicSelector.selectSchematic(), node -> {
                p.closeInventory();
                testblockCommand.schematicTestblockCommand(p, node);
            });
            selector.open();
        }
        return false;
    }

    @Override
    public Permission permission() {
        return Permission.BUILD;
    }
}
